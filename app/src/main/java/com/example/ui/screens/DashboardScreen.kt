package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.SwipeToDismissRow
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.QuizViewModel

@Composable
fun DashboardScreen(
    viewModel: QuizViewModel,
    modifier: Modifier = Modifier
) {
    val globalDifficulty by viewModel.globalDifficulty.collectAsState()
    val allItems by viewModel.allQuizItems.collectAsState()
    val scoreRecords by viewModel.allScoreRecords.collectAsState()
    val searchQuery by viewModel.searchQuery.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()

    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val primaryColor = selectedTheme.primary
    val secondaryColor = selectedTheme.secondary

    val customGeminiApiKey by viewModel.customGeminiApiKey.collectAsState()
    var showApiKeyDialog by remember { mutableStateOf(false) }

    var activeDifficultyFilter by remember { mutableStateOf("All") }

    val filteredItems = allItems.filter { item ->
        val matchesSearch = item.questionText.contains(searchQuery, ignoreCase = true) ||
                item.correctAnswer.contains(searchQuery, ignoreCase = true) ||
                item.category.contains(searchQuery, ignoreCase = true)
        
        val matchesDifficulty = if (activeDifficultyFilter == "All") {
            true
        } else {
            item.difficulty.equals(activeDifficultyFilter, ignoreCase = true)
        }
        matchesSearch && matchesDifficulty
    }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(horizontal = 24.dp)
                    .padding(top = 28.dp, bottom = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "POCKET TASK",
                        fontWeight = FontWeight.Black,
                        fontSize = 32.sp,
                        fontFamily = FontFamily.SansSerif,
                        letterSpacing = (-1).sp,
                        color = primaryColor
                    )
                    val isGeminiConfigured = viewModel.isGeminiConfigured
                    Box(
                        modifier = Modifier
                            .background(
                                color = if (isGeminiConfigured) Color(0xFFE8F5E9) else Color(0xFFFFEBEE),
                                shape = RoundedCornerShape(20.dp)
                            )
                            .clickable { showApiKeyDialog = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        color = if (isGeminiConfigured) Color(0xFF4CAF50) else Color(0xFFF44336),
                                        shape = androidx.compose.foundation.shape.CircleShape
                                    )
                            )
                            Text(
                                text = if (isGeminiConfigured) "GEMINI ONLINE" else "GEMINI OFFLINE",
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isGeminiConfigured) Color(0xFF2E7D32) else Color(0xFFC62828),
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Thin, bold obsidian black header accent line
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp)
                        .background(primaryColor)
                )
            }
        },
        containerColor = Color.White,
        modifier = modifier
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            // Section 1: Global Difficulty Setting
            item {
                Column {
                    Text(
                        text = "GLOBAL DIFFICULTY",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = secondaryColor
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val difficulties = listOf("Easy", "Medium", "Hard")
                        difficulties.forEach { diff ->
                            val isSelected = globalDifficulty.equals(diff, ignoreCase = true)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(
                                        width = 1.dp,
                                        color = primaryColor,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .background(
                                        color = if (isSelected) primaryColor else Color.White,
                                        shape = RoundedCornerShape(4.dp)
                                    )
                                    .clickable { viewModel.setGlobalDifficulty(diff) }
                                    .padding(vertical = 10.dp)
                                    .testTag("difficulty_toggle_$diff"),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = diff.uppercase(),
                                        color = if (isSelected) Color.White else primaryColor,
                                        fontWeight = FontWeight.Black,
                                        fontSize = 11.sp,
                                        letterSpacing = 0.5.sp
                                    )
                                    val gradesSubtitle = when (diff) {
                                        "Easy" -> "GRADES 5-9"
                                        "Medium" -> "GRADES 10-11"
                                        "Hard" -> "GRADES 12-13"
                                        else -> ""
                                    }
                                    Text(
                                        text = gradesSubtitle,
                                        color = if (isSelected) Color.White.copy(alpha = 0.75f) else secondaryColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 8.sp,
                                        letterSpacing = 0.2.sp,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 2: Category Quiz Grid (2x2)
            item {
                Column {
                    val categories = listOf("Language", "Animals", "Science", "Mathematics")
                    
                    // Render 2x2 Grid using columns of rows
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (i in categories.indices step 2) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                for (j in 0..1) {
                                    val index = i + j
                                    if (index < categories.size) {
                                        val category = categories[index]
                                        val record = scoreRecords.find { it.category.equals(category, ignoreCase = true) }
                                        val correctCount = record?.correctCount ?: 0
                                        val hasQuestions = allItems.any {
                                            it.category.equals(category, ignoreCase = true) &&
                                            it.difficulty.equals(globalDifficulty, ignoreCase = true)
                                        }

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(1.dp, primaryColor, RoundedCornerShape(4.dp))
                                                .background(Color.White)
                                                .then(
                                                    if (hasQuestions) {
                                                        Modifier.clickable { viewModel.startGameplay(category) }
                                                    } else {
                                                        Modifier
                                                    }
                                                )
                                                .testTag("start_quiz_$category")
                                                .padding(14.dp)
                                        ) {
                                            Column {
                                                Text(
                                                    text = category.uppercase(),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = secondaryColor,
                                                    letterSpacing = 0.5.sp
                                                )
                                                Spacer(modifier = Modifier.height(6.dp))
                                                if (hasQuestions) {
                                                    Text(
                                                        text = "$correctCount Correct",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = primaryColor
                                                    )
                                                } else {
                                                    Text(
                                                        text = "EMPTY",
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF999999)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stylish, modern refresh button below categories
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .border(
                                width = 1.dp,
                                color = if (isGenerating) primaryColor.copy(alpha = 0.5f) else primaryColor,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .background(
                                color = if (isGenerating) primaryColor.copy(alpha = 0.05f) else Color.White,
                                shape = RoundedCornerShape(4.dp)
                            )
                            .clickable(enabled = !isGenerating) { viewModel.manualResetDailyPools() }
                            .testTag("reset_daily_pools_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = primaryColor
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "REGENERATING QUESTIONS...",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = primaryColor
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Refresh Icon",
                                    tint = primaryColor,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "GENERATE NEW QUESTIONS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = primaryColor
                                )
                            }
                        }
                    }
                }
            }

            // Section 3: Search and Learning Repository Header
            item {
                Column {
                    Text(
                        text = "DAILY REVIEW ITEMS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = secondaryColor
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    // Clean flat outlined text field for search
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { viewModel.setSearchQuery(it) },
                        placeholder = { Text("Search words, facts, or questions...", fontSize = 12.sp, color = Color(0xFF999999)) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            unfocusedBorderColor = primaryColor,
                            focusedContainerColor = Color(0xFFF9F9F9),
                            unfocusedContainerColor = Color(0xFFF9F9F9)
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_field")
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    // Difficulty filters for feed
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val filters = listOf("All", "Easy", "Medium", "Hard")
                        filters.forEach { filter ->
                            val isSelected = activeDifficultyFilter == filter
                            Box(
                                modifier = Modifier
                                    .border(
                                        width = 1.dp,
                                        color = primaryColor,
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .background(
                                        color = if (isSelected) primaryColor else Color.Transparent,
                                        shape = RoundedCornerShape(20.dp)
                                    )
                                    .clickable { activeDifficultyFilter = filter }
                                    .padding(horizontal = 14.dp, vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.uppercase(),
                                    color = if (isSelected) Color.White else primaryColor,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            if (filteredItems.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No educational entries found.\nTry a different search or customize your own!",
                            color = Color(0xFF999999),
                            fontSize = 13.sp,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                itemsIndexed(filteredItems, key = { _, item -> item.id }) { index, item ->
                    SwipeToDismissRow(
                        onSwipeRight = {
                            viewModel.markItemAsMastered(item.id)
                        },
                        onSwipeLeft = {
                            viewModel.deleteQuizItemById(item.id)
                        }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .clickable { viewModel.navigateTo(AppScreen.Modifier(item)) }
                                .padding(vertical = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.correctAnswer.uppercase(),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.2).sp,
                                        color = primaryColor
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val formattedDifficulty = when (item.difficulty.trim().lowercase()) {
                                        "easy" -> "Easy (Gr 5-9)"
                                        "medium" -> "Medium (Gr 10-11)"
                                        "hard" -> "Hard (Gr 12-13)"
                                        else -> item.difficulty
                                    }
                                    Text(
                                        text = "${item.category} • $formattedDifficulty",
                                        fontSize = 10.sp,
                                        color = secondaryColor,
                                        fontStyle = FontStyle.Italic
                                    )
                                }
                                
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (item.isMastered) {
                                        Text(
                                            text = "✓ MASTERED",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF548235),
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                    
                                    // Custom Editorial index badge "01", "02", "03"...
                                    val formattedIndex = String.format("%02d", index + 1)
                                    Box(
                                        modifier = Modifier
                                            .background(Color(0xFFF0F0F0), RoundedCornerShape(2.dp))
                                            .padding(horizontal = 6.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = formattedIndex,
                                            fontSize = 10.sp,
                                            fontFamily = FontFamily.Monospace,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryColor
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = item.questionText,
                                fontSize = 13.sp,
                                color = Color(0xFF333333),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(1.dp)
                            .background(Color(0xFFEEEEEE))
                    )
                }
            }

            // Mastery control block at bottom
            item {
                val masteredCount = allItems.count { it.isMastered }
                if (masteredCount > 0) {
                    OutlinedButton(
                        onClick = { viewModel.unmasterAllItems() },
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = primaryColor
                        ),
                        border = BorderStroke(1.dp, primaryColor),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 32.dp)
                    ) {
                        Text(
                            text = "UNMASTER ALL ITEMS ($masteredCount)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.height(32.dp))
                }
            }
        }
    }

    if (showApiKeyDialog) {
        var enteredKey by remember { mutableStateOf(customGeminiApiKey) }
        AlertDialog(
            onDismissRequest = { showApiKeyDialog = false },
            title = {
                Text(
                    text = "Gemini API Configuration",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = primaryColor
                )
            },
            text = {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Android's strict app sandboxing prevents apps from automatically reading API keys or credentials from other installed apps (including Google's Gemini app) for your security.",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                    Text(
                        text = "To enable online quiz generation, please obtain a free API key from Google AI Studio and paste it below. It will be stored securely only on your phone.",
                        fontSize = 13.sp,
                        color = Color.DarkGray
                    )
                    OutlinedTextField(
                        value = enteredKey,
                        onValueChange = { enteredKey = it },
                        label = { Text("Gemini API Key") },
                        placeholder = { Text("Paste AI Studio API key here...") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = primaryColor,
                            focusedLabelColor = primaryColor,
                            cursorColor = primaryColor
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveCustomGeminiApiKey(enteredKey)
                        showApiKeyDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text("Save Key", color = Color.White)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (customGeminiApiKey.isNotEmpty()) {
                        TextButton(
                            onClick = {
                                viewModel.saveCustomGeminiApiKey("")
                                enteredKey = ""
                                showApiKeyDialog = false
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = Color.Red)
                        ) {
                            Text("Clear Key")
                        }
                    }
                    TextButton(
                        onClick = { showApiKeyDialog = false },
                        colors = ButtonDefaults.textButtonColors(contentColor = primaryColor)
                    ) {
                        Text("Cancel")
                    }
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(8.dp)
        )
    }
}
