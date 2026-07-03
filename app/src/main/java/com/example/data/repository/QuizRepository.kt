package com.example.data.repository

import com.example.data.local.QuizDao
import com.example.data.model.QuizItem
import com.example.data.model.ScoreRecord
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class QuizRepository(private val quizDao: QuizDao) {

    val allQuizItems: Flow<List<QuizItem>> = quizDao.getAllQuizItemsFlow()
    val allScoreRecords: Flow<List<ScoreRecord>> = quizDao.getAllScoreRecordsFlow()

    suspend fun getQuizItemById(id: Int): QuizItem? {
        return quizDao.getQuizItemById(id)
    }

    suspend fun insertQuizItem(item: QuizItem): Long {
        return quizDao.insertQuizItem(item)
    }

    suspend fun updateQuizItem(item: QuizItem) {
        quizDao.updateQuizItem(item)
    }

    suspend fun deleteQuizItem(item: QuizItem) {
        quizDao.deleteQuizItem(item)
    }

    suspend fun deleteQuizItemById(id: Int) {
        quizDao.deleteQuizItemById(id)
    }

    suspend fun getScoreRecordByCategory(category: String): ScoreRecord? {
        return quizDao.getScoreRecordByCategory(category)
    }

    suspend fun insertScoreRecord(record: ScoreRecord) {
        quizDao.insertScoreRecord(record)
    }

    suspend fun clearScoreRecords() {
        quizDao.clearScoreRecords()
    }

    // Seeds initial academic content sourced from Sri Lankan curriculum/standards if database is empty
    suspend fun checkAndSeedDatabase() {
        val existingItems = allQuizItems.first()
        if (existingItems.isEmpty()) {
            val defaultItems = listOf(
                // ====== LANGUAGE (Sri Lankan curriculum / vocabulary / comprehension) ======
                // Easy (Grades 5 to 9)
                QuizItem(
                    category = "Language",
                    difficulty = "Easy",
                    questionText = "Sri Lankan English Vocabulary:\nIn local colloquial context, what is the word 'Kade' (කඩේ / கடை) commonly used to refer to in daily life?",
                    correctAnswer = "Boutique / Shop",
                    wrongAnswer1 = "School / Class",
                    wrongAnswer2 = "Temple / Kovil",
                    wrongAnswer3 = "Field / Ground"
                ),
                QuizItem(
                    category = "Language",
                    difficulty = "Easy",
                    questionText = "Grade 8 English Syllabus:\nIdentify the correct spelling of the word meaning 'essential' or 'highly important' in English writing.",
                    correctAnswer = "Indispensable",
                    wrongAnswer1 = "Indispenseble",
                    wrongAnswer2 = "Indispensible",
                    wrongAnswer3 = "Indispenseable"
                ),
                // Medium (Grades 10 to 11 - GCE O/L)
                QuizItem(
                    category = "Language",
                    difficulty = "Medium",
                    questionText = "GCE O/L English Literature:\nWhich poetic technique is used in the phrase 'the whispering leaves of Sinharaja'?",
                    correctAnswer = "Personification",
                    wrongAnswer1 = "Metaphor",
                    wrongAnswer2 = "Simile",
                    wrongAnswer3 = "Alliteration"
                ),
                QuizItem(
                    category = "Language",
                    difficulty = "Medium",
                    questionText = "Syllabus Grammar:\nChoose the correct prefix to form the antonym of the word 'regular' as taught in GCE O/L secondary classes.",
                    correctAnswer = "Ir-",
                    wrongAnswer1 = "Un-",
                    wrongAnswer2 = "In-",
                    wrongAnswer3 = "Dis-"
                ),
                // Hard (Grades 12 to 13 - GCE A/L)
                QuizItem(
                    category = "Language",
                    difficulty = "Hard",
                    questionText = "GCE A/L General English:\nIdentify the correct definition of the word 'anachronism' often found in Advanced Level reading comprehensions.",
                    correctAnswer = "A thing belonging to a period other than that in which it exists",
                    wrongAnswer1 = "A detailed historical record of events in chronological order",
                    wrongAnswer2 = "The study of ancient scriptures and writings",
                    wrongAnswer3 = "A state of disorder due to the absence of authority"
                ),
                QuizItem(
                    category = "Language",
                    difficulty = "Hard",
                    questionText = "GCE A/L English Literature:\nWhich prominent writer wrote the famous Sri Lankan English novel 'Reef', capturing the coastal life of the island?",
                    correctAnswer = "Romesh Gunesekera",
                    wrongAnswer1 = "Michael Ondaatje",
                    wrongAnswer2 = "Carl Muller",
                    wrongAnswer3 = "Punyakante Wijenaike"
                ),

                // ====== ANIMALS (Sri Lankan endemic fauna & general taxonomy) ======
                // Easy (Grades 5 to 9)
                QuizItem(
                    category = "Animals",
                    difficulty = "Easy",
                    questionText = "Grade 7 Science:\nWhich beautiful bird is designated as the National Bird of Sri Lanka, native to the island's dense forests?",
                    correctAnswer = "Ceylon Junglefowl",
                    wrongAnswer1 = "Sri Lanka Blue Magpie",
                    wrongAnswer2 = "Indian Peafowl",
                    wrongAnswer3 = "House Crow"
                ),
                QuizItem(
                    category = "Animals",
                    difficulty = "Easy",
                    questionText = "Grade 8 Science:\nWhich endemic subspecies of Asian elephant is native to Sri Lanka, distinguished by smaller ears and prominent head bulges?",
                    correctAnswer = "Elephas maximus maximus",
                    wrongAnswer1 = "Elephas maximus indicus",
                    wrongAnswer2 = "Elephas maximus sumatranus",
                    wrongAnswer3 = "Loxodonta africana"
                ),
                // Medium (Grades 10 to 11 - GCE O/L)
                QuizItem(
                    category = "Animals",
                    difficulty = "Medium",
                    questionText = "GCE O/L Biology:\nWhich famous national park in the southeastern arid zone of Sri Lanka is renowned for its high density of the endemic Sri Lankan Leopard?",
                    correctAnswer = "Yala National Park",
                    wrongAnswer1 = "Wilpattu National Park",
                    wrongAnswer2 = "Udawalawe National Park",
                    wrongAnswer3 = "Kumana National Park"
                ),
                QuizItem(
                    category = "Animals",
                    difficulty = "Medium",
                    questionText = "GCE O/L Biology:\nWhich unique endemic nocturnal primate, found in the wet-zone rainforests of Sri Lanka, has large forward-facing eyes and slender limbs?",
                    correctAnswer = "Red Slender Loris",
                    wrongAnswer1 = "Toque Macaque",
                    wrongAnswer2 = "Purple-faced Langur",
                    wrongAnswer3 = "Golden Palm Civet"
                ),
                // Hard (Grades 12 to 13 - GCE A/L)
                QuizItem(
                    category = "Animals",
                    difficulty = "Hard",
                    questionText = "GCE A/L Biology:\nIdentify the endemic agamid lizard species commonly known as the 'Hump-nosed lizard', restricted to Sri Lanka's wet-zone forest canopy.",
                    correctAnswer = "Lyriocephalus scutatus",
                    wrongAnswer1 = "Calotes calotes",
                    wrongAnswer2 = "Ceratophora tennentii",
                    wrongAnswer3 = "Varanus salvator"
                ),
                QuizItem(
                    category = "Animals",
                    difficulty = "Hard",
                    questionText = "GCE A/L Biology:\nIn wildlife taxonomy, the Sri Lankan sloth bear is classified as a distinct subspecies of the sloth bear. What is its scientific name?",
                    correctAnswer = "Melursus ursinus inornatus",
                    wrongAnswer1 = "Melursus ursinus ursinus",
                    wrongAnswer2 = "Ursus arctos",
                    wrongAnswer3 = "Ursus thibetanus"
                ),

                // ====== SCIENCE (Chemistry, Physics, Biology syllabi) ======
                // Easy (Grades 5 to 9)
                QuizItem(
                    category = "Science",
                    difficulty = "Easy",
                    questionText = "Grade 8 Science:\nWhich atmospheric gas is primarily absorbed by plants during the light-independent reactions of photosynthesis?",
                    correctAnswer = "Carbon Dioxide",
                    wrongAnswer1 = "Oxygen",
                    wrongAnswer2 = "Nitrogen",
                    wrongAnswer3 = "Hydrogen"
                ),
                QuizItem(
                    category = "Science",
                    difficulty = "Easy",
                    questionText = "Grade 9 Science:\nWhat is the SI unit of force, named after the legendary physicist who formulated the laws of motion?",
                    correctAnswer = "Newton",
                    wrongAnswer1 = "Joule",
                    wrongAnswer2 = "Pascal",
                    wrongAnswer3 = "Watt"
                ),
                // Medium (Grades 10 to 11 - GCE O/L)
                QuizItem(
                    category = "Science",
                    difficulty = "Medium",
                    questionText = "GCE O/L Science:\nWhat is the chemical formula of limestone (Calcium Carbonate), which is abundantly found in Sri Lanka's Miocene deposits in Jaffna?",
                    correctAnswer = "CaCO₃",
                    wrongAnswer1 = "CaO",
                    wrongAnswer2 = "Ca(OH)₂",
                    wrongAnswer3 = "CaCl₂"
                ),
                QuizItem(
                    category = "Science",
                    difficulty = "Medium",
                    questionText = "GCE O/L Science (Physics):\nWhat is the equivalent resistance when two identical resistors of 6 ohms are connected in parallel?",
                    correctAnswer = "3 Ω",
                    wrongAnswer1 = "12 Ω",
                    wrongAnswer2 = "9 Ω",
                    wrongAnswer3 = "1.5 Ω"
                ),
                // Hard (Grades 12 to 13 - GCE A/L)
                QuizItem(
                    category = "Science",
                    difficulty = "Hard",
                    questionText = "GCE A/L Chemistry:\nWhich of the following organic compounds undergoes nucleophilic addition reaction most readily due to lesser steric hindrance?",
                    correctAnswer = "Ethanal (Acetaldehyde)",
                    wrongAnswer1 = "Propanone (Acetone)",
                    wrongAnswer2 = "Ethyl Acetate",
                    wrongAnswer3 = "Benzaldehyde"
                ),
                QuizItem(
                    category = "Science",
                    difficulty = "Hard",
                    questionText = "GCE A/L Physics:\nAccording to Stokes' Law, what is the terminal velocity condition for a sphere falling through a viscous fluid?",
                    correctAnswer = "Viscous drag force + Buoyant force = Gravitational force",
                    wrongAnswer1 = "Viscous drag force = Gravitational force",
                    wrongAnswer2 = "Viscous drag force = Buoyant force",
                    wrongAnswer3 = "Viscous drag force + Gravitational force = Buoyant force"
                ),

                // ====== MATHEMATICS (Arithmetic, Algebra, Geometry, Calculus) ======
                // Easy (Grades 5 to 9)
                QuizItem(
                    category = "Mathematics",
                    difficulty = "Easy",
                    questionText = "Grade 7 Mathematics:\nSolve the simple algebraic expression for the unknown x:\n2x + 5 = 15",
                    correctAnswer = "x = 5",
                    wrongAnswer1 = "x = 10",
                    wrongAnswer2 = "x = 7.5",
                    wrongAnswer3 = "x = 4"
                ),
                QuizItem(
                    category = "Mathematics",
                    difficulty = "Easy",
                    questionText = "Grade 9 Mathematics:\nWhat is the sum of interior angles of a regular hexagon?",
                    correctAnswer = "720 degrees",
                    wrongAnswer1 = "180 degrees",
                    wrongAnswer2 = "360 degrees",
                    wrongAnswer3 = "540 degrees"
                ),
                // Medium (Grades 10 to 11 - GCE O/L)
                QuizItem(
                    category = "Mathematics",
                    difficulty = "Medium",
                    questionText = "GCE O/L Mathematics:\nSolve the quadratic equation x² - 5x + 6 = 0 to find the values of x.",
                    correctAnswer = "x = 2 or x = 3",
                    wrongAnswer1 = "x = -2 or x = -3",
                    wrongAnswer2 = "x = 1 or x = 5",
                    wrongAnswer3 = "x = 0 or x = 6"
                ),
                QuizItem(
                    category = "Mathematics",
                    difficulty = "Medium",
                    questionText = "GCE O/L Mathematics:\nCalculate the total surface area of a solid cylinder of base radius 7 cm and height 10 cm. (Take π = 22/7)",
                    correctAnswer = "748 cm²",
                    wrongAnswer1 = "440 cm²",
                    wrongAnswer2 = "1540 cm²",
                    wrongAnswer3 = "880 cm²"
                ),
                // Hard (Grades 12 to 13 - GCE A/L)
                QuizItem(
                    category = "Mathematics",
                    difficulty = "Hard",
                    questionText = "GCE A/L Combined Mathematics:\nFind the derivative of the product function f(x) = x * ln(x) with respect to x.",
                    correctAnswer = "ln(x) + 1",
                    wrongAnswer1 = "1/x",
                    wrongAnswer2 = "ln(x)",
                    wrongAnswer3 = "x * ln(x) + 1"
                ),
                QuizItem(
                    category = "Mathematics",
                    difficulty = "Hard",
                    questionText = "GCE A/L Combined Mathematics:\nWhat are the coordinates of the center of the circle represented by the equation:\nx² + y² - 4x + 6y - 12 = 0?",
                    correctAnswer = "(2, -3)",
                    wrongAnswer1 = "(-2, 3)",
                    wrongAnswer2 = "(4, -6)",
                    wrongAnswer3 = "(-4, 6)"
                )
            )
            for (item in defaultItems) {
                quizDao.insertQuizItem(item)
            }
        }
    }
}
