package com.example.ui.viewmodel

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.local.AppDatabase
import com.example.data.model.QuizItem
import com.example.data.model.ScoreRecord
import com.example.data.repository.QuizRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

enum class AppColorTheme(val displayName: String, val primary: Color, val secondary: Color) {
    MINIMAL("Classic Slate", Color(0xFF111111), Color(0xFF666666)),
    FOREST("Sinharaja Green", Color(0xFF1E5631), Color(0xFF4C9A2A)),
    TEA("Ceylon Amber", Color(0xFF8B4513), Color(0xFFCD853F)),
    INDIGO("Royal Indigo", Color(0xFF1B365D), Color(0xFF4A90E2))
}

class QuizViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: QuizRepository
    private val prefs = application.getSharedPreferences("app_prefs", Context.MODE_PRIVATE)

    // Global State
    private val _globalDifficulty = MutableStateFlow("Easy")
    val globalDifficulty: StateFlow<String> = _globalDifficulty.asStateFlow()

    // All Items from Room
    val allQuizItems: StateFlow<List<QuizItem>>

    // Score Records from Room
    val allScoreRecords: StateFlow<List<ScoreRecord>>

    // Search Query for Feed
    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    // Screen Navigation / Editor state
    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Dashboard)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    private val _editingQuizItem = MutableStateFlow<QuizItem?>(null)
    val editingQuizItem: StateFlow<QuizItem?> = _editingQuizItem.asStateFlow()

    // Gameplay Arena State
    private val _gameplayCategory = MutableStateFlow("Language")
    val gameplayCategory: StateFlow<String> = _gameplayCategory.asStateFlow()

    private val _currentQuestionIndex = MutableStateFlow(0)
    val currentQuestionIndex: StateFlow<Int> = _currentQuestionIndex.asStateFlow()

    private val _selectedChoice = MutableStateFlow<String?>(null)
    val selectedChoice: StateFlow<String?> = _selectedChoice.asStateFlow()

    private val _showCorrectAnswer = MutableStateFlow(false)
    val showCorrectAnswer: StateFlow<Boolean> = _showCorrectAnswer.asStateFlow()

    // Personalization settings
    private val _selectedTheme = MutableStateFlow(AppColorTheme.MINIMAL)
    val selectedTheme: StateFlow<AppColorTheme> = _selectedTheme.asStateFlow()

    private val _maxQuestionCount = MutableStateFlow(10)
    val maxQuestionCount: StateFlow<Int> = _maxQuestionCount.asStateFlow()

    // Loading / Generation status
    private val _isGenerating = MutableStateFlow(false)
    val isGenerating: StateFlow<Boolean> = _isGenerating.asStateFlow()

    private val _customGeminiApiKey = MutableStateFlow(prefs.getString("custom_gemini_api_key", "") ?: "")
    val customGeminiApiKey: StateFlow<String> = _customGeminiApiKey.asStateFlow()

    fun saveCustomGeminiApiKey(key: String) {
        prefs.edit().putString("custom_gemini_api_key", key).apply()
        _customGeminiApiKey.value = key
    }

    fun getActiveGeminiApiKey(): String {
        val customKey = _customGeminiApiKey.value
        if (customKey.isNotBlank()) {
            return customKey.trim()
        }
        val buildKey = BuildConfig.GEMINI_API_KEY
        return if (buildKey != "MY_GEMINI_API_KEY") buildKey else ""
    }

    val isGeminiConfigured: Boolean
        get() {
            val key = getActiveGeminiApiKey()
            return key.isNotEmpty()
        }

    init {
        val database = AppDatabase.getDatabase(application)
        repository = QuizRepository(database.quizDao())

        // Load personalization preferences
        val savedThemeName = prefs.getString("theme_name", AppColorTheme.MINIMAL.name) ?: AppColorTheme.MINIMAL.name
        _selectedTheme.value = try {
            AppColorTheme.valueOf(savedThemeName)
        } catch (e: Exception) {
            AppColorTheme.MINIMAL
        }

        _maxQuestionCount.value = 10

        // Stream Quiz Items
        allQuizItems = repository.allQuizItems.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Stream Score Records
        allScoreRecords = repository.allScoreRecords.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        viewModelScope.launch {
            // Seed base academic data if Room is empty
            repository.checkAndSeedDatabase()
            // Verify and check daily reset
            checkDailyTimestampReset()
        }
    }

    // Theme and question count set helpers
    fun selectTheme(theme: AppColorTheme) {
        _selectedTheme.value = theme
        prefs.edit().putString("theme_name", theme.name).apply()
    }

    fun setMaxQuestionCount(count: Int) {
        _maxQuestionCount.value = 10
        prefs.edit().putInt("max_question_count", 10).apply()
    }

    // Screen navigation helpers
    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
        if (screen is AppScreen.Modifier) {
            _editingQuizItem.value = screen.quizItem
        } else {
            _editingQuizItem.value = null
        }
    }

    // Update global difficulty
    fun setGlobalDifficulty(difficulty: String) {
        _globalDifficulty.value = difficulty
        // Reset gameplay index since difficulty has updated
        resetGameplayState()
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    // Get current date string
    private fun getCurrentDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    // Automatically check daily timestamp comparison and reset progress if it's a new day
    private suspend fun checkDailyTimestampReset() {
        val todayStr = getCurrentDateString()
        val records = repository.allScoreRecords.first()
        if (records.isNotEmpty()) {
            val sampleRecord = records.first()
            if (sampleRecord.dateString != todayStr) {
                _isGenerating.value = true
                performResetAndGeneration(todayStr)
                _isGenerating.value = false
            } else {
                _isGenerating.value = true
                fillMissingQuestionsOnly()
                _isGenerating.value = false
            }
        } else {
            _isGenerating.value = true
            performResetAndGeneration(todayStr)
            _isGenerating.value = false
        }
    }

    private suspend fun fillMissingQuestionsOnly() {
        try {
            val updatedItems = repository.allQuizItems.first()
            val targetLimit = _maxQuestionCount.value

            val categoriesList = listOf("Language", "Animals", "Science", "Mathematics")
            val difficultiesList = listOf("Easy", "Medium", "Hard")

            val missingMap = mutableMapOf<Pair<String, String>, Int>()
            var totalMissing = 0

            for (cat in categoriesList) {
                for (diff in difficultiesList) {
                    val count = updatedItems.count {
                        it.category.equals(cat, ignoreCase = true) && it.difficulty.equals(diff, ignoreCase = true)
                    }
                    if (count < targetLimit) {
                        val missing = targetLimit - count
                        missingMap[Pair(cat, diff)] = missing
                        totalMissing += missing
                    }
                }
            }

            if (totalMissing > 0) {
                val newQuestions = fetchAutoGeneratedQuestions(missingMap)
                if (newQuestions.isNotEmpty()) {
                    for (q in newQuestions) {
                        repository.insertQuizItem(q)
                    }
                }
            }
        } catch (e: Exception) {
            Log.e("QuizViewModel", "Error filling missing questions: ${e.message}")
        }
    }

    // Pre-populate empty score records for today
    private suspend fun initializeEmptyScoreRecords(dateStr: String) {
        val categories = listOf("Language", "Animals", "Science", "Mathematics")
        for (cat in categories) {
            repository.insertScoreRecord(
                ScoreRecord(
                    category = cat,
                    dateString = dateStr,
                    completedCount = 0,
                    correctCount = 0,
                    answeredIdsCsv = ""
                )
            )
        }
    }

    // Shared reset and generation logic
    private suspend fun performResetAndGeneration(dateStr: String) {
        repository.clearScoreRecords()
        initializeEmptyScoreRecords(dateStr)

        // 1. Unmaster all remaining items across all categories and difficulties first
        try {
            val currentItems = repository.allQuizItems.first()
            for (item in currentItems) {
                if (item.isMastered) {
                    repository.updateQuizItem(item.copy(isMastered = false))
                }
            }
        } catch (e: Exception) {
            Log.e("QuizViewModel", "Error unmastering items: ${e.message}")
        }

        // 2. Calculate how many questions we need to generate to reach target limit for each combination
        val updatedItems = repository.allQuizItems.first()
        val targetLimit = _maxQuestionCount.value

        val categoriesList = listOf("Language", "Animals", "Science", "Mathematics")
        val difficultiesList = listOf("Easy", "Medium", "Hard")

        val missingMap = mutableMapOf<Pair<String, String>, Int>()
        var totalMissing = 0

        for (cat in categoriesList) {
            for (diff in difficultiesList) {
                val count = updatedItems.count {
                    it.category.equals(cat, ignoreCase = true) && it.difficulty.equals(diff, ignoreCase = true)
                }
                if (count < targetLimit) {
                    val missing = targetLimit - count
                    missingMap[Pair(cat, diff)] = missing
                    totalMissing += missing
                }
            }
        }

        // 3. Generate brand-new questions to fill the gaps if there are any missing!
        if (totalMissing > 0) {
            try {
                val newQuestions = fetchAutoGeneratedQuestions(missingMap)
                if (newQuestions.isNotEmpty()) {
                    for (q in newQuestions) {
                        repository.insertQuizItem(q)
                    }
                }
            } catch (e: Exception) {
                Log.e("QuizViewModel", "Error manually generating: ${e.message}")
            }
        }

        resetGameplayState()
    }

    // Manually refresh / reset daily questions pools at any time
    fun manualResetDailyPools() {
        viewModelScope.launch {
            _isGenerating.value = true
            try {
                val todayStr = getCurrentDateString()
                repository.clearScoreRecords()
                initializeEmptyScoreRecords(todayStr)

                // 1. Unmaster any remaining items
                val currentItems = repository.allQuizItems.first()
                for (item in currentItems) {
                    if (item.isMastered) {
                        repository.updateQuizItem(item.copy(isMastered = false))
                    }
                }

                // 2. Prepare to fetch brand new questions for the active difficulty
                val activeDiff = _globalDifficulty.value
                val categoriesList = listOf("Language", "Animals", "Science", "Mathematics")
                val targetLimit = _maxQuestionCount.value

                val missingMap = mutableMapOf<Pair<String, String>, Int>()
                for (cat in categoriesList) {
                    missingMap[Pair(cat, activeDiff)] = targetLimit
                }

                val newQuestions = fetchAutoGeneratedQuestions(missingMap)
                if (newQuestions.isNotEmpty()) {
                    // Delete old non-custom questions for the active difficulty
                    for (item in currentItems) {
                        if (!item.isCustom && item.difficulty.equals(activeDiff, ignoreCase = true)) {
                            repository.deleteQuizItemById(item.id)
                        }
                    }
                    // Insert the fresh ones
                    for (q in newQuestions) {
                        repository.insertQuizItem(q)
                    }
                } else {
                    Log.w("QuizViewModel", "No new questions returned from Gemini during refresh.")
                }
            } catch (e: Exception) {
                Log.e("QuizViewModel", "Error in manualResetDailyPools: ${e.message}", e)
            } finally {
                resetGameplayState()
                _isGenerating.value = false
            }
        }
    }

    // Call Gemini API to generate fresh questions from Oxford Dictionary & Wikipedia
    private suspend fun fetchAutoGeneratedQuestions(missingMap: Map<Pair<String, String>, Int>): List<QuizItem> = withContext(Dispatchers.IO) {
        val apiKey = getActiveGeminiApiKey()
        if (apiKey.isEmpty()) {
            Log.e("QuizViewModel", "Gemini API key is empty or not set.")
            return@withContext getLocalFallbackQuestions(missingMap)
        }

        val requirementsStr = missingMap.entries.joinToString("\n") { (key, missingCount) ->
            "- Category: ${key.first}, Difficulty: ${key.second} -> generate exactly $missingCount questions"
        }

        val totalToGenerate = missingMap.values.sum()

        val prompt = """
            You are a professional educational quiz generator for the Sri Lankan school curriculum.
            Generate exactly $totalToGenerate high-quality multiple choice questions based on information from Wikipedia or Oxford Dictionary.
            
            Specifically, you must generate the exact number of questions for each category and difficulty specified below:
            $requirementsStr

            For each question, ensure:
            - It specifies the source (either 'Wikipedia' or 'Oxford Dictionary') clearly inside the question text or a brief introductory prefix (e.g. 'Wikipedia: Ceylon Junglefowl is...'). Half of the questions must be from Wikipedia, and half from Oxford Dictionary.
            - The difficulty level matches the requested difficulty. It must be strictly one of: 'Easy', 'Medium', 'Hard'.
            - The grade mapping is:
              - 'Easy': suitable for Grades 5 to 9
              - 'Medium': suitable for Grades 10 to 11
              - 'Hard': suitable for Grades 12 to 13
            - Specify the single correct answer and exactly 3 wrong answers.

            Generate exactly $totalToGenerate items. Output ONLY a valid JSON array matching this structure:
            [
              {
                "category": "Language",
                "difficulty": "Easy",
                "questionText": "Oxford Dictionary: What is the meaning of 'lucid'?",
                "correctAnswer": "Expressed clearly; easy to understand",
                "wrongAnswer1": "Vague or ambiguous",
                "wrongAnswer2": "Dark or obscure",
                "wrongAnswer3": "Difficult to follow"
              }
            ]
        """.trimIndent()

        val client = OkHttpClient.Builder()
            .connectTimeout(60, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(60, TimeUnit.SECONDS)
            .build()

        val requestJson = JSONObject().apply {
            put("contents", JSONArray().apply {
                put(JSONObject().apply {
                    put("parts", JSONArray().apply {
                        put(JSONObject().apply {
                            put("text", prompt)
                        })
                    })
                })
            })
            put("generationConfig", JSONObject().apply {
                put("responseMimeType", "application/json")
            })
        }

        val mediaType = "application/json; charset=utf-8".toMediaType()
        val requestBody = requestJson.toString().toRequestBody(mediaType)

        val request = Request.Builder()
            .url("https://generativelanguage.googleapis.com/v1beta/models/gemini-3.5-flash:generateContent?key=$apiKey")
            .post(requestBody)
            .build()

        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.e("QuizViewModel", "Gemini API error: Code ${response.code} - ${response.message}")
                    return@withContext getLocalFallbackQuestions(missingMap)
                }
                val responseBody = response.body?.string() ?: return@withContext getLocalFallbackQuestions(missingMap)
                Log.d("QuizViewModel", "Response body: $responseBody")

                val jsonObject = JSONObject(responseBody)
                val candidates = jsonObject.optJSONArray("candidates")
                val content = candidates?.optJSONObject(0)?.optJSONObject("content")
                val parts = content?.optJSONArray("parts")
                val textResponse = parts?.optJSONObject(0)?.optString("text") ?: ""

                Log.d("QuizViewModel", "Raw text response: $textResponse")

                val parsedList = mutableListOf<QuizItem>()
                val jsonArray = JSONArray(textResponse.trim())
                for (i in 0 until jsonArray.length()) {
                    val itemObj = jsonArray.getJSONObject(i)
                    parsedList.add(
                        QuizItem(
                            category = itemObj.optString("category", "Science"),
                            difficulty = itemObj.optString("difficulty", "Easy"),
                            questionText = itemObj.optString("questionText", ""),
                            correctAnswer = itemObj.optString("correctAnswer", ""),
                            wrongAnswer1 = itemObj.optString("wrongAnswer1", ""),
                            wrongAnswer2 = itemObj.optString("wrongAnswer2", ""),
                            wrongAnswer3 = itemObj.optString("wrongAnswer3", ""),
                            isCustom = false,
                            isMastered = false
                        )
                    )
                }
                parsedList
            }
        } catch (e: Exception) {
            Log.e("QuizViewModel", "Failed to generate questions: ${e.message}", e)
            getLocalFallbackQuestions(missingMap)
        }
    }

    // High-quality offline local questions helper representing Wikipedia and Oxford sources
    private fun getLocalFallbackQuestions(missingMap: Map<Pair<String, String>, Int>): List<QuizItem> {
        val fallbackPool = listOf(
            // === LANGUAGE ===
            // Easy
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Oxford Dictionary: What is the meaning of 'lucid'?", correctAnswer = "Expressed clearly; easy to understand", wrongAnswer1 = "Vague or ambiguous", wrongAnswer2 = "Dark or obscure", wrongAnswer3 = "Difficult to follow"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Wikipedia: The English language belongs to which language family?", correctAnswer = "West Germanic", wrongAnswer1 = "Romance", wrongAnswer2 = "Slavic", wrongAnswer3 = "Semitic"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Oxford Dictionary: Which word is a synonym of 'benevolent'?", correctAnswer = "Kind-hearted", wrongAnswer1 = "Hostile", wrongAnswer2 = "Selfish", wrongAnswer3 = "Greedy"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Wikipedia: The Latin alphabet is derived from which historical writing system?", correctAnswer = "Greek alphabet", wrongAnswer1 = "Egyptian hieroglyphs", wrongAnswer2 = "Phoenician alphabet", wrongAnswer3 = "Cuneiform"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Oxford Dictionary: What is the correct definition of 'ephemeral'?", correctAnswer = "Lasting for a very short time", wrongAnswer1 = "Eternal and unchanging", wrongAnswer2 = "Extremely heavy", wrongAnswer3 = "Spacious and open"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Wikipedia: English is the official language of how many sovereign countries as of 2024?", correctAnswer = "Over 50", wrongAnswer1 = "Less than 10", wrongAnswer2 = "Exactly 100", wrongAnswer3 = "None"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Oxford Dictionary: What is the meaning of 'gregarious'?", correctAnswer = "Fond of company; sociable", wrongAnswer1 = "Extremely angry", wrongAnswer2 = "Quiet and reserved", wrongAnswer3 = "Shallow and superficial"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Wikipedia: Which Old English epic poem is one of the most important works of Anglo-Saxon literature?", correctAnswer = "Beowulf", wrongAnswer1 = "The Odyssey", wrongAnswer2 = "The Canterbury Tales", wrongAnswer3 = "Paradise Lost"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Oxford Dictionary: What is the antonym of 'frugal'?", correctAnswer = "Extravagant", wrongAnswer1 = "Thrifty", wrongAnswer2 = "Generous", wrongAnswer3 = "Careful"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Wikipedia: Who is widely regarded as the greatest writer in the English language?", correctAnswer = "William Shakespeare", wrongAnswer1 = "Charles Dickens", wrongAnswer2 = "Geoffrey Chaucer", wrongAnswer3 = "John Milton"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Oxford Dictionary: What does 'perseverance' mean?", correctAnswer = "Persistence in doing something despite difficulty", wrongAnswer1 = "Giving up easily", wrongAnswer2 = "A state of confusion", wrongAnswer3 = "Extreme physical speed"),
            QuizItem(category = "Language", difficulty = "Easy", questionText = "Wikipedia: Which alphabet is used to write the Russian language?", correctAnswer = "Cyrillic", wrongAnswer1 = "Latin", wrongAnswer2 = "Greek", wrongAnswer3 = "Arabic"),

            // Medium
            QuizItem(category = "Language", difficulty = "Medium", questionText = "GCE O/L Syllabus: Which poetic technique is used in the phrase 'the whispering leaves of Sinharaja'?", correctAnswer = "Personification", wrongAnswer1 = "Metaphor", wrongAnswer2 = "Simile", wrongAnswer3 = "Alliteration"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Oxford Dictionary: What is the precise definition of 'juxtaposition'?", correctAnswer = "Two things being placed close together with contrasting effect", wrongAnswer1 = "A sudden explosion", wrongAnswer2 = "A state of balance and harmony", wrongAnswer3 = "A mathematical sequence"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Wikipedia: The Great Vowel Shift was a major change in the pronunciation of the English language that took place in which country?", correctAnswer = "England", wrongAnswer1 = "United States", wrongAnswer2 = "Australia", wrongAnswer3 = "Canada"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Oxford Dictionary: What does the term 'ambiguous' refer to?", correctAnswer = "Open to more than one interpretation", wrongAnswer1 = "Extremely clear and precise", wrongAnswer2 = "Having a pleasant smell", wrongAnswer3 = "Moving in a circular path"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Wikipedia: What was the primary language of administration in England following the Norman Conquest in 1066?", correctAnswer = "Anglo-Norman / French", wrongAnswer1 = "Old English", wrongAnswer2 = "Latin", wrongAnswer3 = "Middle English"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Oxford Dictionary: What is the meaning of 'ubiquitous'?", correctAnswer = "Present, appearing, or found everywhere", wrongAnswer1 = "Extremely rare and precious", wrongAnswer2 = "Very loud and noisy", wrongAnswer3 = "Soft and flexible"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Wikipedia: Which century marks the transition from Middle English to Early Modern English?", correctAnswer = "Late 15th Century", wrongAnswer1 = "12th Century", wrongAnswer2 = "10th Century", wrongAnswer3 = "18th Century"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Oxford Dictionary: What is the synonym of 'recalcitrant'?", correctAnswer = "Obstinately uncooperative", wrongAnswer1 = "Very enthusiastic", wrongAnswer2 = "Fragile and weak", wrongAnswer3 = "Polite and obedient"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Wikipedia: The word 'vocabulary' originates from which classical language?", correctAnswer = "Latin", wrongAnswer1 = "Sanskrit", wrongAnswer2 = "Old Norse", wrongAnswer3 = "Classical Greek"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Oxford Dictionary: What is the antonym of 'lethargic'?", correctAnswer = "Energetic", wrongAnswer1 = "Lazy", wrongAnswer2 = "Sleepy", wrongAnswer3 = "Passive"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Wikipedia: Who wrote the famous dictionary published in 1755, titled 'A Dictionary of the English Language'?", correctAnswer = "Samuel Johnson", wrongAnswer1 = "Noah Webster", wrongAnswer2 = "James Murray", wrongAnswer3 = "William Shakespeare"),
            QuizItem(category = "Language", difficulty = "Medium", questionText = "Oxford Dictionary: What does 'capricious' mean?", correctAnswer = "Given to sudden changes of mood or behavior", wrongAnswer1 = "Extremely careful", wrongAnswer2 = "Very heavy and solid", wrongAnswer3 = "Friendly and helpful"),

            // Hard
            QuizItem(category = "Language", difficulty = "Hard", questionText = "GCE A/L General English: Identify the correct definition of the word 'anachronism'.", correctAnswer = "A thing belonging to a period other than that in which it exists", wrongAnswer1 = "A detailed historical record in chronological order", wrongAnswer2 = "The study of ancient scriptures", wrongAnswer3 = "A state of disorder due to absence of authority"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "GCE A/L English Literature: Which prominent writer wrote the famous Sri Lankan English novel 'Reef'?", correctAnswer = "Romesh Gunesekera", wrongAnswer1 = "Michael Ondaatje", wrongAnswer2 = "Carl Muller", wrongAnswer3 = "Punyakante Wijenaike"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Oxford Dictionary: What is the definition of 'solipsism'?", correctAnswer = "The view that the self is all that can be known to exist", wrongAnswer1 = "The belief in multiple deities", wrongAnswer2 = "The study of solar eclipses", wrongAnswer3 = "A linguistic speech impediment"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Wikipedia: What is the term for a word that is spelled the same way backwards as forwards?", correctAnswer = "Palindrome", wrongAnswer1 = "Anagram", wrongAnswer2 = "Homophone", wrongAnswer3 = "Portmanteau"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Oxford Dictionary: What is the meaning of 'obsequious'?", correctAnswer = "Obedient or attentive to an excessive or servile degree", wrongAnswer1 = "Extremely stubborn", wrongAnswer2 = "Loud and boisterous", wrongAnswer3 = "Rare and mystical"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Wikipedia: Who formulated the famous 'Grimm's Law' of linguistics?", correctAnswer = "Jacob Grimm", wrongAnswer1 = "Noam Chomsky", wrongAnswer2 = "Ferdinand de Saussure", wrongAnswer3 = "William Jones"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Oxford Dictionary: What does 'cacophony' mean?", correctAnswer = "A harsh, discordant mixture of sounds", wrongAnswer1 = "A beautiful, harmonious melody", wrongAnswer2 = "A state of complete silence", wrongAnswer3 = "A mathematical formula for soundwaves"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Wikipedia: Which work is widely considered the first novel written in the English language?", correctAnswer = "Robinson Crusoe", wrongAnswer1 = "Pride and Prejudice", wrongAnswer2 = "Moby Dick", wrongAnswer3 = "The Great Gatsby"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Oxford Dictionary: What is the synonym of 'pulchritude'?", correctAnswer = "Physical beauty", wrongAnswer1 = "Extreme poverty", wrongAnswer2 = "Deep wisdom", wrongAnswer3 = "Loud laughter"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Wikipedia: In linguistics, what does the 'Sapir-Whorf hypothesis' propose?", correctAnswer = "The structure of a language affects its speakers' world view", wrongAnswer1 = "All human languages share a universal grammar", wrongAnswer2 = "Language acquisition is purely biological", wrongAnswer3 = "Languages evolve at a fixed constant rate"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Oxford Dictionary: What is the antonym of 'nadir'?", correctAnswer = "Zenith", wrongAnswer1 = "Abyss", wrongAnswer2 = "Horizone", wrongAnswer3 = "Apex"),
            QuizItem(category = "Language", difficulty = "Hard", questionText = "Wikipedia: The famous modern novel 'Ulysses', written in stream-of-consciousness, was penned by which author?", correctAnswer = "James Joyce", wrongAnswer1 = "Virginia Woolf", wrongAnswer2 = "George Orwell", wrongAnswer3 = "F. Scott Fitzgerald"),

            // === ANIMALS ===
            // Easy
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Wikipedia: Which beautiful bird is designated as the National Bird of Sri Lanka?", correctAnswer = "Ceylon Junglefowl", wrongAnswer1 = "Sri Lanka Blue Magpie", wrongAnswer2 = "Indian Peafowl", wrongAnswer3 = "House Crow"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Wikipedia: Which endemic subspecies of Asian elephant is native to Sri Lanka?", correctAnswer = "Elephas maximus maximus", wrongAnswer1 = "Elephas maximus indicus", wrongAnswer2 = "Elephas maximus sumatranus", wrongAnswer3 = "Loxodonta africana"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Oxford Dictionary: What is the meaning of the adjective 'feline'?", correctAnswer = "Relating to or affecting cats", wrongAnswer1 = "Relating to or affecting dogs", wrongAnswer2 = "Relating to birds", wrongAnswer3 = "Relating to reptiles"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Wikipedia: What is the largest mammal species in the world, often seen in the seas south of Sri Lanka?", correctAnswer = "Blue Whale", wrongAnswer1 = "Humpback Whale", wrongAnswer2 = "Sperm Whale", wrongAnswer3 = "Killer Whale"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Oxford Dictionary: What is the correct term for a baby kangaroo?", correctAnswer = "Joey", wrongAnswer1 = "Cub", wrongAnswer2 = "Fawn", wrongAnswer3 = "Calf"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Wikipedia: Which bird is famous for its long migration patterns and belongs to the family Anatidae?", correctAnswer = "Wild Duck", wrongAnswer1 = "Golden Eagle", wrongAnswer2 = "Barn Owl", wrongAnswer3 = "Peregrine Falcon"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Oxford Dictionary: Which word refers to animals that are active primarily during the night?", correctAnswer = "Nocturnal", wrongAnswer1 = "Diurnal", wrongAnswer2 = "Crepuscular", wrongAnswer3 = "Hibernating"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Wikipedia: What is the only group of mammals capable of sustained, powered flight?", correctAnswer = "Bats", wrongAnswer1 = "Flying Squirrels", wrongAnswer2 = "Sugar Gliders", wrongAnswer3 = "Flying Lemurs"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Oxford Dictionary: What is the term for a group of lions?", correctAnswer = "Pride", wrongAnswer1 = "Pack", wrongAnswer2 = "Flock", wrongAnswer3 = "Herd"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Wikipedia: Which invertebrate is famous for having eight arms and three hearts?", correctAnswer = "Octopus", wrongAnswer1 = "Squid", wrongAnswer2 = "Starfish", wrongAnswer3 = "Jellyfish"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Oxford Dictionary: What does the term 'herbivore' describe?", correctAnswer = "An animal that feeds on plants", wrongAnswer1 = "An animal that feeds on meat", wrongAnswer2 = "An animal that feeds on both", wrongAnswer3 = "An animal that feeds on insects"),
            QuizItem(category = "Animals", difficulty = "Easy", questionText = "Wikipedia: What is the fastest land animal in the world, capable of speeds up to 120 km/h?", correctAnswer = "Cheetah", wrongAnswer1 = "Leopard", wrongAnswer2 = "Pronghorn", wrongAnswer3 = "Lion"),

            // Medium
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Wikipedia: Which famous national park in Sri Lanka is renowned for the highest density of the endemic Sri Lankan Leopard?", correctAnswer = "Yala National Park", wrongAnswer1 = "Wilpattu National Park", wrongAnswer2 = "Udawalawe National Park", wrongAnswer3 = "Kumana National Park"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Wikipedia: Which unique endemic nocturnal primate is found in the wet-zone rainforests of Sri Lanka?", correctAnswer = "Red Slender Loris", wrongAnswer1 = "Toque Macaque", wrongAnswer2 = "Purple-faced Langur", wrongAnswer3 = "Golden Palm Civet"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Oxford Dictionary: What is the precise definition of 'marsupial'?", correctAnswer = "A mammal whose young are carried in a pouch", wrongAnswer1 = "A mammal that lays eggs", wrongAnswer2 = "A cold-blooded aquatic animal", wrongAnswer3 = "An animal with a shell"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Wikipedia: The giant panda's diet consists almost entirely of which plant?", correctAnswer = "Bamboo", wrongAnswer1 = "Eucalyptus", wrongAnswer2 = "Sugar Cane", wrongAnswer3 = "Oak Leaves"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Oxford Dictionary: What is the definition of 'amphibian'?", correctAnswer = "A cold-blooded vertebrate that can live both on land and in water", wrongAnswer1 = "A warm-blooded feathered creature", wrongAnswer2 = "An organism with an exoskeleton", wrongAnswer3 = "A water-dwelling microscopic bacteria"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Wikipedia: Which famous lizard species is the largest living species of lizard in the world?", correctAnswer = "Komodo Dragon", wrongAnswer1 = "Gila Monster", wrongAnswer2 = "Green Iguana", wrongAnswer3 = "Monitor Lizard"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Oxford Dictionary: What is the meaning of the biological term 'mimicry'?", correctAnswer = "The close external resemblance of an animal to another or to natural objects", wrongAnswer1 = "The process of shedding skin", wrongAnswer2 = "The sound made by birds during mating season", wrongAnswer3 = "A type of hibernation pattern"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Wikipedia: Which shark species is widely considered the largest predatory fish in the ocean?", correctAnswer = "Great White Shark", wrongAnswer1 = "Whale Shark", wrongAnswer2 = "Hammerhead Shark", wrongAnswer3 = "Bull Shark"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Oxford Dictionary: What is the collective noun for a group of owls?", correctAnswer = "Parliament", wrongAnswer1 = "Colony", wrongAnswer2 = "Murder", wrongAnswer3 = "School"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Wikipedia: Honeybees communicate the location of food sources to other hive members using which behavior?", correctAnswer = "Waggle Dance", wrongAnswer1 = "High-frequency Buzzing", wrongAnswer2 = "Pheromone Trails", wrongAnswer3 = "Tail Flapping"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Oxford Dictionary: What is the term for an animal that eats both plants and animals?", correctAnswer = "Omnivore", wrongAnswer1 = "Carnivore", wrongAnswer2 = "Herbivore", wrongAnswer3 = "Detritivore"),
            QuizItem(category = "Animals", difficulty = "Medium", questionText = "Wikipedia: Which bird species is famous for having the largest wingspan of any living bird, averaging over 3 meters?", correctAnswer = "Wandering Albatross", wrongAnswer1 = "Andean Condor", wrongAnswer2 = "Golden Eagle", wrongAnswer3 = "Mute Swan"),

            // Hard
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Wikipedia: Identify the endemic agamid lizard species commonly known as the 'Hump-nosed lizard' in Sri Lanka.", correctAnswer = "Lyriocephalus scutatus", wrongAnswer1 = "Calotes calotes", wrongAnswer2 = "Ceratophora tennentii", wrongAnswer3 = "Varanus salvator"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Wikipedia: In wildlife taxonomy, the Sri Lankan sloth bear is classified as which distinct subspecies?", correctAnswer = "Melursus ursinus inornatus", wrongAnswer1 = "Melursus ursinus ursinus", wrongAnswer2 = "Ursus arctos", wrongAnswer3 = "Ursus thibetanus"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Oxford Dictionary: What is the definition of 'monotreme'?", correctAnswer = "A primitive mammal that lays large yolky eggs", wrongAnswer1 = "An animal with a single chambered stomach", wrongAnswer2 = "A species that lives in caves", wrongAnswer3 = "An insect with a single pair of wings"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Wikipedia: The coelacanth was famously thought to be extinct since the end of which geological period before being rediscovered?", correctAnswer = "Cretaceous", wrongAnswer1 = "Permian", wrongAnswer2 = "Jurassic", wrongAnswer3 = "Devonian"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Oxford Dictionary: What is the meaning of 'echolocation'?", correctAnswer = "The location of objects by reflected sound, used by animals like bats and dolphins", wrongAnswer1 = "The mapping of earthquake epicenters", wrongAnswer2 = "The chemical communication system of ants", wrongAnswer3 = "A type of deep-sea navigation system"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Wikipedia: Which superfamily do all humans, chimpanzees, gorillas, and gibbons belong to?", correctAnswer = "Hominoidea", wrongAnswer1 = "Cercopithecoidea", wrongAnswer2 = "Lemuroidea", wrongAnswer3 = "Platyrrhini"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Oxford Dictionary: What does the term 'parthenogenesis' describe in animal biology?", correctAnswer = "Reproduction from an ovum without fertilization", wrongAnswer1 = "The process of cell division in tissue repair", wrongAnswer2 = "The transformation of a larva into an adult", wrongAnswer3 = "The fusion of two distinct animal species"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Wikipedia: The tuatara, a reptile endemic to New Zealand, is the sole surviving member of which ancient order?", correctAnswer = "Rhynchocephalia", wrongAnswer1 = "Squamata", wrongAnswer2 = "Crocodilia", wrongAnswer3 = "Testudines"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Oxford Dictionary: What is the meaning of the ecological term 'symbiosis'?", correctAnswer = "Interaction between two different organisms living in close physical association", wrongAnswer1 = "The gradual breakdown of organic matter", wrongAnswer2 = "The process of animal migration", wrongAnswer3 = "The evolutionary extinction of a species"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Wikipedia: Which biological family does the domestic cat belong to, encompassing all lions, tigers, and cheetahs?", correctAnswer = "Felidae", wrongAnswer1 = "Canidae", wrongAnswer2 = "Ursidae", wrongAnswer3 = "Hyaenidae"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Oxford Dictionary: What does the term 'endothermic' mean in animal physiology?", correctAnswer = "Capable of the internal generation of heat", wrongAnswer1 = "Dependent on external sources of body heat", wrongAnswer2 = "Living entirely underground", wrongAnswer3 = "Having a single-chambered heart"),
            QuizItem(category = "Animals", difficulty = "Hard", questionText = "Wikipedia: The famous 'Blue-ringed octopus' possesses a venom containing which lethal neurotoxin?", correctAnswer = "Tetrodotoxin", wrongAnswer1 = "Cobratoxin", wrongAnswer2 = "Batrachotoxin", wrongAnswer3 = "Apitoxin"),

            // === SCIENCE ===
            // Easy
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Wikipedia: Which atmospheric gas is primarily absorbed by plants during the light-independent reactions of photosynthesis?", correctAnswer = "Carbon Dioxide", wrongAnswer1 = "Oxygen", wrongAnswer2 = "Nitrogen", wrongAnswer3 = "Hydrogen"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Wikipedia: What is the SI unit of force, named after the legendary physicist who formulated the laws of motion?", correctAnswer = "Newton", wrongAnswer1 = "Joule", wrongAnswer2 = "Pascal", wrongAnswer3 = "Watt"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Oxford Dictionary: What is the definition of 'gravity'?", correctAnswer = "The force that attracts a body toward the center of the earth", wrongAnswer1 = "The speed at which an object travels in a vacuum", wrongAnswer2 = "The chemical reaction that binds atoms together", wrongAnswer3 = "The pressure exerted by the atmosphere"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Wikipedia: Which planet in our solar system is known as the 'Red Planet'?", correctAnswer = "Mars", wrongAnswer1 = "Venus", wrongAnswer2 = "Jupiter", wrongAnswer3 = "Saturn"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Oxford Dictionary: What is the meaning of 'photosynthesis'?", correctAnswer = "The process by which plants use sunlight to synthesize nutrients", wrongAnswer1 = "The division of cells in animal tissue", wrongAnswer2 = "The evaporation of water from leaves", wrongAnswer3 = "The absorption of minerals from soil"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Wikipedia: What is the chemical formula of water?", correctAnswer = "H₂O", wrongAnswer1 = "CO₂", wrongAnswer2 = "NaCl", wrongAnswer3 = "O₂"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Oxford Dictionary: What does 'kinetic energy' refer to?", correctAnswer = "Energy which a body possesses by virtue of being in motion", wrongAnswer1 = "Energy stored within a physical body at rest", wrongAnswer2 = "Energy transmitted through electromagnetic waves", wrongAnswer3 = "Energy released during nuclear fission"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Wikipedia: Which organ in the human body is responsible for pumping blood throughout the circulatory system?", correctAnswer = "Heart", wrongAnswer1 = "Lungs", wrongAnswer2 = "Brain", wrongAnswer3 = "Liver"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Oxford Dictionary: What is the definition of an 'atom'?", correctAnswer = "The basic unit of a chemical element", wrongAnswer1 = "A compound of multiple molecules", wrongAnswer2 = "A subatomic particle with a positive charge", wrongAnswer3 = "The cell nucleus of a living organism"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Wikipedia: What is the primary source of energy for Earth's climate system?", correctAnswer = "The Sun", wrongAnswer1 = "Geothermal vents", wrongAnswer2 = "Wind currents", wrongAnswer3 = "Tectonic plates"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Oxford Dictionary: What is the definition of 'temperature'?", correctAnswer = "The degree or intensity of heat present in a substance", wrongAnswer1 = "The density of a liquid at boiling point", wrongAnswer2 = "The pressure of a gas in a closed chamber", wrongAnswer3 = "The electrical resistance of a metal wire"),
            QuizItem(category = "Science", difficulty = "Easy", questionText = "Wikipedia: How many states of matter are commonly observed in daily life on Earth?", correctAnswer = "Three", wrongAnswer1 = "Two", wrongAnswer2 = "Five", wrongAnswer3 = "Ten"),

            // Medium
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Wikipedia: What is the chemical formula of limestone (Calcium Carbonate), abundantly found in Sri Lanka?", correctAnswer = "CaCO₃", wrongAnswer1 = "CaO", wrongAnswer2 = "Ca(OH)₂", wrongAnswer3 = "CaCl₂"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Wikipedia: What is the equivalent resistance when two identical resistors of 6 ohms are connected in parallel?", correctAnswer = "3 Ω", wrongAnswer1 = "12 Ω", wrongAnswer2 = "9 Ω", wrongAnswer3 = "1.5 Ω"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Oxford Dictionary: What is the definition of 'catalyst'?", correctAnswer = "A substance that increases the rate of a chemical reaction without undergoing permanent change", wrongAnswer1 = "A chemical that completely stops a reaction from occurring", wrongAnswer2 = "A compound formed at the end of a synthesis reaction", wrongAnswer3 = "A type of thermometer used in scientific laboratories"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Wikipedia: Which cell organelle is widely known as the 'powerhouse of the cell'?", correctAnswer = "Mitochondrion", wrongAnswer1 = "Nucleus", wrongAnswer2 = "Ribosome", wrongAnswer3 = "Golgi Apparatus"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Oxford Dictionary: What does the term 'velocity' mean?", correctAnswer = "The speed of something in a given direction", wrongAnswer1 = "The rate of change of acceleration", wrongAnswer2 = "The total distance traveled by an object", wrongAnswer3 = "The mass of an object multiplied by its speed"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Wikipedia: What is the atomic number of Carbon, the fundamental basis of all organic life?", correctAnswer = "6", wrongAnswer1 = "8", wrongAnswer2 = "12", wrongAnswer3 = "14"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Oxford Dictionary: What is the meaning of 'osmosis'?", correctAnswer = "The passage of solvent molecules through a semipermeable membrane into a more concentrated solution", wrongAnswer1 = "The evaporation of sweat from human skin", wrongAnswer2 = "The chemical reaction between an acid and a base", wrongAnswer3 = "The cooling of a heated metal rod"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Wikipedia: Who proposed the Theory of General Relativity?", correctAnswer = "Albert Einstein", wrongAnswer1 = "Isaac Newton", wrongAnswer2 = "Niels Bohr", wrongAnswer3 = "Max Planck"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Oxford Dictionary: What does the term 'refraction' describe?", correctAnswer = "The bending of a wave when it enters a medium where its speed is different", wrongAnswer1 = "The bouncing of light off a reflective mirror", wrongAnswer2 = "The splitting of an atom during a nuclear reaction", wrongAnswer3 = "The absorption of sound waves by heavy walls"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Wikipedia: Which gas makes up approximately 78% of the Earth's atmosphere by volume?", correctAnswer = "Nitrogen", wrongAnswer1 = "Oxygen", wrongAnswer2 = "Argon", wrongAnswer3 = "Carbon Dioxide"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Oxford Dictionary: What is the definition of 'viscosity'?", correctAnswer = "The state of being thick, sticky, and semi-fluid in consistency", wrongAnswer1 = "The ability of a metal to conduct electricity", wrongAnswer2 = "The melting point of a solid substance", wrongAnswer3 = "The rate of evaporation of a liquid"),
            QuizItem(category = "Science", difficulty = "Medium", questionText = "Wikipedia: What is the pH level of pure, distilled water at room temperature?", correctAnswer = "7", wrongAnswer1 = "5", wrongAnswer2 = "9", wrongAnswer3 = "0"),

            // Hard
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Wikipedia: Which organic compounds undergo nucleophilic addition reaction most readily?", correctAnswer = "Ethanal (Acetaldehyde)", wrongAnswer1 = "Propanone (Acetone)", wrongAnswer2 = "Ethyl Acetate", wrongAnswer3 = "Benzaldehyde"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Wikipedia: According to Stokes' Law, what is the terminal velocity condition for a sphere falling through a viscous fluid?", correctAnswer = "Viscous drag force + Buoyant force = Gravitational force", wrongAnswer1 = "Viscous drag force = Gravitational force", wrongAnswer2 = "Viscous drag force = Buoyant force", wrongAnswer3 = "Viscous drag force + Gravitational force = Buoyant force"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Oxford Dictionary: What is the definition of 'entropy'?", correctAnswer = "A thermodynamic quantity representing the unavailability of a system's thermal energy for conversion into mechanical work", wrongAnswer1 = "The total kinetic energy of all molecules in a substance", wrongAnswer2 = "The rate of heat transfer through solid conduction", wrongAnswer3 = "The pressure of a gas at absolute zero"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Wikipedia: The famous 'Heisenberg Uncertainty Principle' states that which two properties of a particle cannot be simultaneously measured?", correctAnswer = "Position and Momentum", wrongAnswer1 = "Mass and Velocity", wrongAnswer2 = "Charge and Spin", wrongAnswer3 = "Energy and Time"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Oxford Dictionary: What does the term 'endothermic' mean in chemistry?", correctAnswer = "Accompanied by or requiring the absorption of heat", wrongAnswer1 = "Accompanied by the release of heat", wrongAnswer2 = "Occurring at a constant atmospheric pressure", wrongAnswer3 = "Involving only gaseous reactants and products"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Wikipedia: What is the name of the process by which a heavy nucleus splits into two lighter nuclei?", correctAnswer = "Nuclear Fission", wrongAnswer1 = "Nuclear Fusion", wrongAnswer2 = "Radioactive Decay", wrongAnswer3 = "Alpha Emission"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Oxford Dictionary: What is the meaning of 'half-life' in physics?", correctAnswer = "The time taken for the radioactivity of a specified isotope to fall to half its original value", wrongAnswer1 = "The average lifespan of an elementary particle in motion", wrongAnswer2 = "The duration of a chemical reaction's transition state", wrongAnswer3 = "The age of a star at its peak brightness"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Wikipedia: Which fundamental force of nature is responsible for holding atomic nuclei together?", correctAnswer = "Strong Nuclear Force", wrongAnswer1 = "Electromagnetic Force", wrongAnswer2 = "Weak Nuclear Force", wrongAnswer3 = "Gravitational Force"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Oxford Dictionary: What is the definition of 'superconductivity'?", correctAnswer = "The property of zero electrical resistance in some materials when cooled below a critical temperature", wrongAnswer1 = "The ability of a substance to reflect all incoming light", wrongAnswer2 = "The maximum heat transfer capacity of a solid metal", wrongAnswer3 = "The speed of sound in a dense crystalline medium"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Wikipedia: Who is credited with the discovery of the double-helix structure of DNA alongside James Watson?", correctAnswer = "Francis Crick", wrongAnswer1 = "Rosalind Franklin", wrongAnswer2 = "Gregor Mendel", wrongAnswer3 = "Louis Pasteur"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Oxford Dictionary: What does 'stoichiometry' refer to in chemistry?", correctAnswer = "The relationship between the relative quantities of substances taking part in a reaction", wrongAnswer1 = "The study of chemical reaction rates", wrongAnswer2 = "The measurement of temperature changes in reactions", wrongAnswer3 = "The branch of chemistry dealing with radioactive isotopes"),
            QuizItem(category = "Science", difficulty = "Hard", questionText = "Wikipedia: What is the value of the speed of light in a vacuum, rounded to three significant figures?", correctAnswer = "3.00 x 10⁸ m/s", wrongAnswer1 = "1.50 x 10⁸ m/s", wrongAnswer2 = "6.00 x 10⁸ m/s", wrongAnswer3 = "9.00 x 10⁸ m/s"),

            // === MATHEMATICS ===
            // Easy
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Wikipedia: Solve the simple algebraic expression for the unknown x: 2x + 5 = 15.", correctAnswer = "x = 5", wrongAnswer1 = "x = 10", wrongAnswer2 = "x = 7.5", wrongAnswer3 = "x = 4"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Wikipedia: What is the sum of interior angles of a regular hexagon?", correctAnswer = "720 degrees", wrongAnswer1 = "180 degrees", wrongAnswer2 = "360 degrees", wrongAnswer3 = "540 degrees"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Oxford Dictionary: What is the definition of a 'prime number'?", correctAnswer = "A number that is divisible only by itself and 1", wrongAnswer1 = "Any positive integer that is even", wrongAnswer2 = "A number that can be divided by any odd number", wrongAnswer3 = "A fractional number with a terminating decimal"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Wikipedia: What is the value of Pi (π) rounded to two decimal places?", correctAnswer = "3.14", wrongAnswer1 = "3.12", wrongAnswer2 = "3.16", wrongAnswer3 = "3.18"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Oxford Dictionary: What does the term 'perimeter' mean?", correctAnswer = "The continuous line forming the boundary of a closed geometric figure", wrongAnswer1 = "The total area enclosed by a shape", wrongAnswer2 = "The distance from the center of a circle to its edge", wrongAnswer3 = "The line that divides a shape into two equal halves"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Wikipedia: What is the Roman numeral representation of the number 50?", correctAnswer = "L", wrongAnswer1 = "C", wrongAnswer2 = "D", wrongAnswer3 = "M"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Oxford Dictionary: What is a 'fraction'?", correctAnswer = "A numerical quantity that is not a whole number", wrongAnswer1 = "The sum of a sequence of integers", wrongAnswer2 = "A shape with five equal sides", wrongAnswer3 = "The slope of a straight line on a graph"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Wikipedia: In geometry, an angle greater than 90 degrees but less than 180 degrees is called what?", correctAnswer = "Obtuse Angle", wrongAnswer1 = "Acute Angle", wrongAnswer2 = "Right Angle", wrongAnswer3 = "Reflex Angle"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Oxford Dictionary: What is the 'mean' of a set of numbers?", correctAnswer = "The average value calculated by dividing the sum of the values by their count", wrongAnswer1 = "The value that appears most frequently in the set", wrongAnswer2 = "The middle number when the set is sorted in order", wrongAnswer3 = "The difference between the largest and smallest values"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Wikipedia: What is the square root of 144?", correctAnswer = "12", wrongAnswer1 = "14", wrongAnswer2 = "10", wrongAnswer3 = "16"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Oxford Dictionary: What is the definition of a 'ratio'?", correctAnswer = "The quantitative relation between two amounts showing the number of times one value contains or is contained within the other", wrongAnswer1 = "The total sum of a series of numbers", wrongAnswer2 = "A mathematical symbol representing infinity", wrongAnswer3 = "A geometric line that never intersects another"),
            QuizItem(category = "Mathematics", difficulty = "Easy", questionText = "Wikipedia: A triangle in which all three sides are of equal length is called what?", correctAnswer = "Equilateral Triangle", wrongAnswer1 = "Isosceles Triangle", wrongAnswer2 = "Scalene Triangle", wrongAnswer3 = "Right-angled Triangle"),

            // Medium
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Wikipedia: Solve the quadratic equation x² - 5x + 6 = 0 to find the values of x.", correctAnswer = "x = 2 or x = 3", wrongAnswer1 = "x = -2 or x = -3", wrongAnswer2 = "x = 1 or x = 5", wrongAnswer3 = "x = 0 or x = 6"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Wikipedia: Calculate the total surface area of a solid cylinder of base radius 7 cm and height 10 cm. (Take π = 22/7)", correctAnswer = "748 cm²", wrongAnswer1 = "440 cm²", wrongAnswer2 = "1540 cm²", wrongAnswer3 = "880 cm²"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Oxford Dictionary: What is the definition of 'hypotenuse'?", correctAnswer = "The longest side of a right-angled triangle, opposite the right angle", wrongAnswer1 = "The base of any geometric triangle", wrongAnswer2 = "The line passing through the center of a circle", wrongAnswer3 = "The angle between two intersecting curves"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Wikipedia: In trigonometry, what is the value of sine of 30 degrees (sin 30°)?", correctAnswer = "0.5", wrongAnswer1 = "1", wrongAnswer2 = "0.707", wrongAnswer3 = "0.866"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Oxford Dictionary: What does the term 'probability' refer to?", correctAnswer = "The extent to which an event is likely to occur, measured by the ratio of favorable cases to total cases", wrongAnswer1 = "The speed at which a random sequence grows", wrongAnswer2 = "The sum of all interior angles of a polygon", wrongAnswer3 = "The coordinate system used in graph plotting"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Wikipedia: Which famous theorem states that in a right-angled triangle, the square of the hypotenuse is equal to the sum of the squares of the other two sides?", correctAnswer = "Pythagorean Theorem", wrongAnswer1 = "Fermat's Last Theorem", wrongAnswer2 = "Euler's Theorem", wrongAnswer3 = "Thales' Theorem"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Oxford Dictionary: What is the definition of 'matrix'?", correctAnswer = "A rectangular array of quantities or expressions in rows and columns", wrongAnswer1 = "A sequence of prime numbers in ascending order", wrongAnswer2 = "A point where three or more lines intersect", wrongAnswer3 = "A mathematical representation of a sound wave"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Wikipedia: What is the sum of the first 100 positive integers?", correctAnswer = "5050", wrongAnswer1 = "5000", wrongAnswer2 = "5100", wrongAnswer3 = "4950"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Oxford Dictionary: What is the meaning of the mathematical term 'median'?", correctAnswer = "The middle number in a sorted, ascending or descending list of numbers", wrongAnswer1 = "The average of all values in a dataset", wrongAnswer2 = "The value that occurs most frequently in a dataset", wrongAnswer3 = "The difference between the maximum and minimum values"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Wikipedia: In coordinate geometry, what is the slope of the line represented by y = 3x - 5?", correctAnswer = "3", wrongAnswer1 = "-5", wrongAnswer2 = "5", wrongAnswer3 = "-3"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Oxford Dictionary: What is the definition of 'logarithm'?", correctAnswer = "The power to which a base must be raised to produce a given number", wrongAnswer1 = "The reciprocal of a trigonometric function", wrongAnswer2 = "The area under a curved line on a graph", wrongAnswer3 = "The total number of factors of an integer"),
            QuizItem(category = "Mathematics", difficulty = "Medium", questionText = "Wikipedia: If a fair six-sided die is rolled, what is the probability of getting an even number?", correctAnswer = "1/2", wrongAnswer1 = "1/3", wrongAnswer2 = "1/6", wrongAnswer3 = "2/3"),

            // Hard
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Wikipedia: Find the derivative of the product function f(x) = x * ln(x) with respect to x.", correctAnswer = "ln(x) + 1", wrongAnswer1 = "1/x", wrongAnswer2 = "ln(x)", wrongAnswer3 = "x * ln(x) + 1"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Wikipedia: What are the coordinates of the center of the circle represented by the equation: x² + y² - 4x + 6y - 12 = 0?", correctAnswer = "(2, -3)", wrongAnswer1 = "(-2, 3)", wrongAnswer2 = "(4, -6)", wrongAnswer3 = "(-4, 6)"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Oxford Dictionary: What is the definition of 'vector'?", correctAnswer = "A quantity having direction as well as magnitude, especially as determining the position of one point in space relative to another", wrongAnswer1 = "A line that curves continuously in a three-dimensional space", wrongAnswer2 = "A mathematical constant representing the Golden Ratio", wrongAnswer3 = "A set of numbers containing only complex imaginary values"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Wikipedia: What is the integral of 2x with respect to x, given an integration constant C?", correctAnswer = "x² + C", wrongAnswer1 = "2 + C", wrongAnswer2 = "2x² + C", wrongAnswer3 = "x + C"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Oxford Dictionary: What is the definition of 'derivative'?", correctAnswer = "The rate of change of a function with respect to a variable", wrongAnswer1 = "The total area enclosed beneath a curved graph", wrongAnswer2 = "The product of all integers up to a given number", wrongAnswer3 = "The point where a sequence approaches infinity"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Wikipedia: What famous mathematical conjecture, finally proven by Andrew Wiles in 1994, states that no three positive integers a, b, and c satisfy the equation aⁿ + bⁿ = cⁿ for n > 2?", correctAnswer = "Fermat's Last Theorem", wrongAnswer1 = "Goldbach's Conjecture", wrongAnswer2 = "Riemann Hypothesis", wrongAnswer3 = "Poincaré Conjecture"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Oxford Dictionary: What does the term 'asymptote' mean in calculus?", correctAnswer = "A line that continually approaches a given curve but does not meet it at any finite distance", wrongAnswer1 = "The point where a curve reaches its absolute maximum", wrongAnswer2 = "The intersection point of two perpendicular planes", wrongAnswer3 = "A method for calculating complex integrals"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Wikipedia: What is the determinant of a 2x2 matrix with rows [3, 4] and [1, 2]?", correctAnswer = "2", wrongAnswer1 = "10", wrongAnswer2 = "14", wrongAnswer3 = "-2"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Oxford Dictionary: What is the definition of a 'complex number'?", correctAnswer = "A number that can be expressed in the form a + bi, where a and b are real numbers, and i is the imaginary unit", wrongAnswer1 = "A number with more than ten prime factors", wrongAnswer2 = "An equation with multiple variables of high powers", wrongAnswer3 = "A fraction whose numerator is larger than the denominator"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Wikipedia: In probability theory, what does the 'Central Limit Theorem' state?", correctAnswer = "The distribution of sample means approximates a normal distribution as the sample size becomes large", wrongAnswer1 = "The sum of independent random events is always equal to zero", wrongAnswer2 = "The probability of mutually exclusive events is exactly one", wrongAnswer3 = "The variance of a random variable is inversely proportional to its mean"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Oxford Dictionary: What is the definition of 'factorial'?", correctAnswer = "The product of an integer and all the integers below it down to 1", wrongAnswer1 = "The sum of all divisors of a positive integer", wrongAnswer2 = "The process of factoring a complex algebraic equation", wrongAnswer3 = "A number that is both a square and a cube"),
            QuizItem(category = "Mathematics", difficulty = "Hard", questionText = "Wikipedia: What is the limit of (1 + 1/n)ⁿ as n approaches infinity?", correctAnswer = "e", wrongAnswer1 = "1", wrongAnswer2 = "infinity", wrongAnswer3 = "pi")
        )

        val result = mutableListOf<QuizItem>()
        for ((key, count) in missingMap) {
            val (category, difficulty) = key
            val matching = fallbackPool.filter {
                it.category.equals(category, ignoreCase = true) &&
                it.difficulty.equals(difficulty, ignoreCase = true)
            }.shuffled()
            result.addAll(matching.take(count))
        }
        return result
    }

    // Get filtered quiz items for the daily pool (up to maxQuestionCount) for current category & difficulty
    fun getDailyQuestionsForCategory(category: String, difficulty: String): List<QuizItem> {
        val allItems = allQuizItems.value
        val limit = _maxQuestionCount.value
        return allItems
            .filter { it.category.equals(category, ignoreCase = true) && it.difficulty.equals(difficulty, ignoreCase = true) && !it.isMastered }
            .take(limit)
    }

    // Gameplay Actions
    fun startGameplay(category: String) {
        _gameplayCategory.value = category
        resetGameplayState()
        navigateTo(AppScreen.Gameplay)
    }

    private fun resetGameplayState() {
        _currentQuestionIndex.value = 0
        _selectedChoice.value = null
        _showCorrectAnswer.value = false
    }

    fun submitAnswer(item: QuizItem, selectedAnswer: String) {
        if (_selectedChoice.value != null) return // Already answered this question

        _selectedChoice.value = selectedAnswer
        _showCorrectAnswer.value = true

        val isCorrect = selectedAnswer.equals(item.correctAnswer, ignoreCase = true)

        viewModelScope.launch {
            val currentRecord = repository.getScoreRecordByCategory(item.category)
            val todayStr = getCurrentDateString()
            val limit = _maxQuestionCount.value

            if (currentRecord != null) {
                val answeredIdsList = currentRecord.answeredIdsCsv.split(",").filter { it.isNotEmpty() }.toMutableList()
                if (!answeredIdsList.contains(item.id.toString())) {
                    answeredIdsList.add(item.id.toString())
                    val newCompleted = (currentRecord.completedCount + 1).coerceAtMost(limit)
                    val newCorrect = if (isCorrect) currentRecord.correctCount + 1 else currentRecord.correctCount

                    repository.insertScoreRecord(
                        ScoreRecord(
                            category = item.category,
                            dateString = todayStr,
                            completedCount = newCompleted,
                            correctCount = newCorrect,
                            answeredIdsCsv = answeredIdsList.joinToString(",")
                        )
                    )
                }
            } else {
                repository.insertScoreRecord(
                    ScoreRecord(
                        category = item.category,
                        dateString = todayStr,
                        completedCount = 1,
                        correctCount = if (isCorrect) 1 else 0,
                        answeredIdsCsv = item.id.toString()
                    )
                )
            }
        }
    }

    fun nextQuestion(totalQuestions: Int) {
        if (_currentQuestionIndex.value < totalQuestions - 1) {
            _currentQuestionIndex.value += 1
            _selectedChoice.value = null
            _showCorrectAnswer.value = false
        } else {
            // Completed the quiz pool for this category! Navigate back
            navigateTo(AppScreen.Dashboard)
        }
    }

    // Database CRUD actions

    // CREATE (Screen 2)
    fun createQuizItem(
        category: String,
        difficulty: String,
        questionText: String,
        correctAnswer: String,
        wrong1: String,
        wrong2: String,
        wrong3: String
    ) {
        viewModelScope.launch {
            repository.insertQuizItem(
                QuizItem(
                    category = category,
                    difficulty = difficulty,
                    questionText = questionText,
                    correctAnswer = correctAnswer,
                    wrongAnswer1 = wrong1,
                    wrongAnswer2 = wrong2,
                    wrongAnswer3 = wrong3,
                    isCustom = true,
                    isMastered = false
                )
            )
            navigateTo(AppScreen.Dashboard)
        }
    }

    // UPDATE (Screen 3)
    fun updateQuizItem(
        id: Int,
        category: String,
        difficulty: String,
        questionText: String,
        correctAnswer: String,
        wrong1: String,
        wrong2: String,
        wrong3: String,
        isCustom: Boolean,
        isMastered: Boolean
    ) {
        viewModelScope.launch {
            repository.updateQuizItem(
                QuizItem(
                    id = id,
                    category = category,
                    difficulty = difficulty,
                    questionText = questionText,
                    correctAnswer = correctAnswer,
                    wrongAnswer1 = wrong1,
                    wrongAnswer2 = wrong2,
                    wrongAnswer3 = wrong3,
                    isCustom = isCustom,
                    isMastered = isMastered
                )
            )
            navigateTo(AppScreen.Dashboard)
        }
    }

    // DELETE (Screen 4)
    fun deleteQuizItemById(id: Int) {
        viewModelScope.launch {
            repository.deleteQuizItemById(id)
        }
    }

    // MASTER / SWIPE TO MASTER (Custom components)
    fun markItemAsMastered(id: Int) {
        viewModelScope.launch {
            val item = repository.getQuizItemById(id)
            if (item != null) {
                repository.updateQuizItem(item.copy(isMastered = true))
            }
        }
    }

    fun unmasterAllItems() {
        viewModelScope.launch {
            val allItems = allQuizItems.value
            for (item in allItems) {
                if (item.isMastered) {
                    repository.updateQuizItem(item.copy(isMastered = false))
                }
            }
        }
    }
}

// Represent current screen state
sealed class AppScreen {
    object Dashboard : AppScreen()
    object Contributor : AppScreen()
    data class Modifier(val quizItem: QuizItem) : AppScreen()
    object Deletion : AppScreen()
    object Gameplay : AppScreen()
}
