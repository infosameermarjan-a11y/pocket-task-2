package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.QuizViewModel

@Composable
fun DeletionScreen(
    viewModel: QuizViewModel,
    modifier: Modifier = Modifier
) {
    val allItems by viewModel.allQuizItems.collectAsState()

    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val primaryColor = selectedTheme.primary
    val secondaryColor = selectedTheme.secondary

    // Group items by category
    val categories = listOf("Language", "Animals", "Science", "Mathematics")
    val groupedItems = categories.associateWith { cat ->
        allItems.filter { it.category.equals(cat, ignoreCase = true) }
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
                                .testTag("deletion_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "DELETE",
                            fontWeight = FontWeight.Black,
                            fontSize = 32.sp,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = (-1).sp,
                            color = primaryColor
                        )
                    }
                    Text(
                        text = "ARCHIVE",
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
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text(
                    text = "TAP AN ICON ON THE RIGHT TO PERMANENTLY REMOVE ITEMS FROM LOCAL PERSISTENCE.",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.5.sp,
                    color = secondaryColor,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }

            categories.forEach { category ->
                val itemsInCat = groupedItems[category] ?: emptyList()

                item {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = category.uppercase(),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Black,
                            color = primaryColor,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(primaryColor)
                        )
                    }
                }

                if (itemsInCat.isEmpty()) {
                    item {
                        Text(
                            text = "NO QUESTIONS INSIDE THIS CATEGORY.",
                            fontSize = 11.sp,
                            color = Color(0xFF999999),
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    }
                } else {
                    items(itemsInCat, key = { it.id }) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .padding(vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = 12.dp)
                             ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .background(primaryColor, RoundedCornerShape(2.dp))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    ) {
                                        val gradesBadge = when (item.difficulty.trim().lowercase()) {
                                            "easy" -> "GR 5-9"
                                            "medium" -> "GR 10-11"
                                            "hard" -> "GR 12-13"
                                            else -> ""
                                        }
                                        val displayText = if (gradesBadge.isNotEmpty()) "${item.difficulty.uppercase()} ($gradesBadge)" else item.difficulty.uppercase()
                                        Text(
                                            text = displayText,
                                            fontSize = 8.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            letterSpacing = 0.5.sp
                                        )
                                    }
                                    if (item.isCustom) {
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Box(
                                            modifier = Modifier
                                                .background(Color(0xFFF0F0F0), RoundedCornerShape(2.dp))
                                                .padding(horizontal = 5.dp, vertical = 2.dp)
                                        ) {
                                            Text(
                                                text = "CUSTOM",
                                                fontSize = 8.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryColor,
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = item.questionText,
                                    fontSize = 13.sp,
                                    color = Color(0xFF333333),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 17.sp
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "ANSWER: ${item.correctAnswer.uppercase()}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = secondaryColor
                                )
                            }

                            // Minimalist Action Button to Delete Instantly
                            IconButton(
                                onClick = { viewModel.deleteQuizItemById(item.id) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .border(1.dp, primaryColor, RoundedCornerShape(4.dp))
                                    .testTag("delete_item_button_${item.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Delete Item",
                                    tint = primaryColor,
                                    modifier = Modifier.size(16.dp)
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
            }

            item {
                Spacer(modifier = Modifier.height(40.dp))
            }
        }
    }
}
