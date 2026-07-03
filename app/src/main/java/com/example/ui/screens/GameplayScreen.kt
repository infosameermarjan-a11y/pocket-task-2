package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.QuizViewModel

@Composable
fun GameplayScreen(
    viewModel: QuizViewModel,
    modifier: Modifier = Modifier
) {
    val category by viewModel.gameplayCategory.collectAsState()
    val difficulty by viewModel.globalDifficulty.collectAsState()
    val currentIndex by viewModel.currentQuestionIndex.collectAsState()
    val selectedChoice by viewModel.selectedChoice.collectAsState()
    val showCorrectAnswer by viewModel.showCorrectAnswer.collectAsState()

    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val primaryColor = selectedTheme.primary
    val secondaryColor = selectedTheme.secondary

    // Retrieve daily questions for the current configuration
    val dailyQuestions = remember(category, difficulty) {
        viewModel.getDailyQuestionsForCategory(category, difficulty)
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
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = { viewModel.navigateTo(AppScreen.Dashboard) },
                            modifier = Modifier
                                .size(36.dp)
                                .border(1.dp, primaryColor, RoundedCornerShape(4.dp))
                                .testTag("gameplay_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "REVIEW",
                            fontWeight = FontWeight.Black,
                            fontSize = 32.sp,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = (-1).sp,
                            color = primaryColor
                        )
                    }
                    val gradesLabel = when (difficulty.trim().lowercase()) {
                        "easy" -> "GR 5-9"
                        "medium" -> "GR 10-11"
                        "hard" -> "GR 12-13"
                        else -> ""
                    }
                    val displayDifficulty = if (gradesLabel.isNotEmpty()) "${difficulty.uppercase()} ($gradesLabel)" else difficulty.uppercase()
                    Text(
                        text = "${category.uppercase()} • $displayDifficulty",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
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
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (dailyQuestions.isEmpty()) {
                // Empty state for zero questions
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 40.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "NO QUESTIONS FOUND",
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = primaryColor,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "All items in this pool have been swiped as 'Mastered' or are empty.\n\nGo to the portal to customize questions, unmaster existing questions, or try a different difficulty setting!",
                        fontSize = 13.sp,
                        color = secondaryColor,
                        textAlign = TextAlign.Center,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(horizontal = 16.dp)
                    )
                    Spacer(modifier = Modifier.height(30.dp))
                    Button(
                        onClick = { viewModel.navigateTo(AppScreen.Dashboard) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = primaryColor,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(4.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "BACK TO DASHBOARD",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
            } else {
                val item = dailyQuestions[currentIndex.coerceAtMost(dailyQuestions.size - 1)]

                // Shuffle choice options exactly once per question
                val choices = remember(item.id) {
                    item.getChoices(shuffled = true)
                }

                // Header status
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .background(primaryColor, RoundedCornerShape(2.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        val gradesBadge = when (difficulty.trim().lowercase()) {
                            "easy" -> "GR 5-9"
                            "medium" -> "GR 10-11"
                            "hard" -> "GR 12-13"
                            else -> ""
                        }
                        val displayText = if (gradesBadge.isNotEmpty()) "${difficulty.uppercase()} ($gradesBadge)" else difficulty.uppercase()
                        Text(
                            text = displayText,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            letterSpacing = 0.5.sp
                        )
                    }

                    Text(
                        text = "QUESTION ${currentIndex + 1} OF ${dailyQuestions.size}",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = secondaryColor,
                        letterSpacing = 1.5.sp
                    )
                }

                // Question Prompt Canvas with pristine Editorial styling
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1.3f)
                        .border(1.dp, primaryColor, RoundedCornerShape(4.dp))
                        .background(Color(0xFFF9F9F9))
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = item.questionText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = primaryColor,
                        lineHeight = 22.sp,
                        textAlign = TextAlign.Start
                    )
                }

                // Multiple choice options list
                Column(
                    modifier = Modifier
                        .weight(2.2f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    choices.forEachIndexed { optIndex, choice ->
                        val isSelected = selectedChoice == choice
                        val isCorrect = choice.equals(item.correctAnswer, ignoreCase = true)

                        // Highlight color styling
                        val (bgColor, borderColor, textColor) = when {
                            selectedChoice == null -> {
                                Triple(Color.White, primaryColor, primaryColor)
                            }
                            isCorrect -> {
                                Triple(Color(0xFFE2F0D9), Color(0xFF548235), primaryColor)
                            }
                            isSelected -> {
                                Triple(Color(0xFFFCE4D6), Color(0xFFC00000), primaryColor)
                            }
                            else -> {
                                Triple(Color.White, Color(0xFFEEEEEE), Color(0xFF999999))
                            }
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = 1.dp,
                                    color = borderColor,
                                    shape = RoundedCornerShape(4.dp)
                                )
                                .background(bgColor, RoundedCornerShape(4.dp))
                                .clickable(enabled = selectedChoice == null) {
                                    viewModel.submitAnswer(item, choice)
                                }
                                .padding(vertical = 14.dp, horizontal = 18.dp)
                                .testTag("choice_${optIndex}"),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = choice.uppercase(),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = textColor
                                )
                                if (showCorrectAnswer) {
                                    when {
                                        isCorrect -> {
                                            Text(
                                                text = "✓ CORRECT",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFF548235),
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                        isSelected -> {
                                            Text(
                                                text = "✕ INCORRECT",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color(0xFFC00000),
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Next Action panel
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 24.dp)
                ) {
                    if (selectedChoice != null) {
                        Button(
                            onClick = { viewModel.nextQuestion(dailyQuestions.size) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryColor,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("next_question_button")
                        ) {
                            Text(
                                text = if (currentIndex == dailyQuestions.size - 1) "FINISH REVIEW" else "NEXT QUESTION",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                letterSpacing = 1.sp
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.height(48.dp))
                    }
                }
            }
        }
    }
}
