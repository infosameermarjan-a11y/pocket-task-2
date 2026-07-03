package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.QuizItem
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.QuizViewModel

@Composable
fun ModifierScreen(
    viewModel: QuizViewModel,
    quizItem: QuizItem,
    modifier: Modifier = Modifier
) {
    val categories = listOf("Language", "Animals", "Science", "Mathematics")
    val difficulties = listOf("Easy", "Medium", "Hard")

    var selectedCategory by remember { mutableStateOf(quizItem.category) }
    var selectedDifficulty by remember { mutableStateOf(quizItem.difficulty) }
    var questionText by remember { mutableStateOf(quizItem.questionText) }
    var correctAnswer by remember { mutableStateOf(quizItem.correctAnswer) }
    var wrongAnswer1 by remember { mutableStateOf(quizItem.wrongAnswer1) }
    var wrongAnswer2 by remember { mutableStateOf(quizItem.wrongAnswer2) }
    var wrongAnswer3 by remember { mutableStateOf(quizItem.wrongAnswer3) }

    var errorMessage by remember { mutableStateOf("") }

    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val primaryColor = selectedTheme.primary
    val secondaryColor = selectedTheme.secondary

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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.navigateTo(AppScreen.Dashboard) },
                            modifier = Modifier
                                .size(36.dp)
                                .border(1.dp, primaryColor, RoundedCornerShape(4.dp))
                                .testTag("modifier_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "MODIFY",
                            fontWeight = FontWeight.Black,
                            fontSize = 32.sp,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = (-1).sp,
                            color = primaryColor
                        )
                    }
                    Text(
                        text = "ITEM #${quizItem.id}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp,
                        color = secondaryColor
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Category Selector
            Column {
                Text(
                    text = "CATEGORY",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = secondaryColor
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val isSelected = selectedCategory == cat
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
                                .clickable { selectedCategory = cat }
                                .padding(vertical = 10.dp)
                                .testTag("modifier_category_$cat"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.substring(0, 3).uppercase(),
                                color = if (isSelected) Color.White else primaryColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }
            }

            // Difficulty Selector
            Column {
                Text(
                    text = "DIFFICULTY TIER",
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
                    difficulties.forEach { diff ->
                        val isSelected = selectedDifficulty == diff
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
                                .clickable { selectedDifficulty = diff }
                                .padding(vertical = 10.dp)
                                .testTag("modifier_difficulty_$diff"),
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
                                    "Easy" -> "GR 5-9"
                                    "Medium" -> "GR 10-11"
                                    "Hard" -> "GR 12-13"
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

            // Question/Prompt Text Input
            Column {
                Text(
                    text = "QUESTION PROMPT / DESCRIPTION",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = secondaryColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    minLines = 3,
                    maxLines = 5,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = primaryColor,
                        unfocusedBorderColor = primaryColor,
                        focusedContainerColor = Color(0xFFF9F9F9),
                        unfocusedContainerColor = Color(0xFFF9F9F9)
                    ),
                    shape = RoundedCornerShape(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("modifier_question_input")
                )
            }

            // Correct Answer Input
            Column {
                Text(
                    text = "CORRECT ANSWER",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = secondaryColor
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = correctAnswer,
                    onValueChange = { correctAnswer = it },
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
                        .testTag("modifier_correct_input")
                )
            }

            // Wrong Answers
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    text = "INCORRECT DECOY OPTIONS (3 REQUIRED)",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = secondaryColor
                )
                
                OutlinedTextField(
                    value = wrongAnswer1,
                    onValueChange = { wrongAnswer1 = it },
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
                        .testTag("modifier_wrong_input_1")
                )

                OutlinedTextField(
                    value = wrongAnswer2,
                    onValueChange = { wrongAnswer2 = it },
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
                        .testTag("modifier_wrong_input_2")
                )

                OutlinedTextField(
                    value = wrongAnswer3,
                    onValueChange = { wrongAnswer3 = it },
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
                        .testTag("modifier_wrong_input_3")
                )
            }

            if (errorMessage.isNotEmpty()) {
                Text(
                    text = errorMessage,
                    color = Color(0xFFC00000),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            // Update Action Button
            Button(
                onClick = {
                    if (questionText.isBlank() || correctAnswer.isBlank() ||
                        wrongAnswer1.isBlank() || wrongAnswer2.isBlank() || wrongAnswer3.isBlank()
                    ) {
                        errorMessage = "ERROR: ALL FIELDS MUST BE COMPLETE."
                    } else {
                        errorMessage = ""
                        viewModel.updateQuizItem(
                            id = quizItem.id,
                            category = selectedCategory,
                            difficulty = selectedDifficulty,
                            questionText = questionText.trim(),
                            correctAnswer = correctAnswer.trim(),
                            wrong1 = wrongAnswer1.trim(),
                            wrong2 = wrongAnswer2.trim(),
                            wrong3 = wrongAnswer3.trim(),
                            isCustom = quizItem.isCustom,
                            isMastered = quizItem.isMastered
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = primaryColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("update_question_button")
            ) {
                Text(
                    text = "UPDATE ENTRY",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
