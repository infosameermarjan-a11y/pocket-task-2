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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.viewmodel.AppColorTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.QuizViewModel

@Composable
fun ContributorScreen(
    viewModel: QuizViewModel,
    modifier: Modifier = Modifier
) {
    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()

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
                                .testTag("personalize_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = primaryColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Text(
                            text = "PERSONALIZE",
                            fontWeight = FontWeight.Black,
                            fontSize = 28.sp,
                            fontFamily = FontFamily.SansSerif,
                            letterSpacing = (-1).sp,
                            color = primaryColor
                        )
                    }
                    Text(
                        text = "STYLING",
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
            verticalArrangement = Arrangement.spacedBy(28.dp)
        ) {
            // Theme Selector
            Column {
                Text(
                    text = "CHOOSE COLOR SCHEME",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = secondaryColor
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                // Color theme option grid
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppColorTheme.values().forEach { theme ->
                        val isSelected = selectedTheme == theme
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) theme.primary else Color(0xFFE0E0E0),
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .background(
                                    color = if (isSelected) theme.primary.copy(alpha = 0.05f) else Color.White,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .clickable { viewModel.selectTheme(theme) }
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("theme_option_${theme.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Dynamic theme circular color preview indicator
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .border(1.dp, Color(0xFFCCCCCC), RoundedCornerShape(10.dp))
                                        .background(theme.primary, RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(8.dp)
                                                .background(Color.White, RoundedCornerShape(4.dp))
                                        )
                                    }
                                }
                                Text(
                                    text = theme.displayName.uppercase(),
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = if (isSelected) theme.primary else Color(0xFF333333),
                                    letterSpacing = 0.5.sp
                                )
                            }
                            // Visual color tags
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(modifier = Modifier.size(24.dp, 8.dp).background(theme.primary, RoundedCornerShape(2.dp)))
                                Box(modifier = Modifier.size(24.dp, 8.dp).background(theme.secondary, RoundedCornerShape(2.dp)))
                            }
                        }
                    }
                }
            }

            // Live Aesthetic Preview Card
            Column {
                Text(
                    text = "LIVE ACTIVE PREVIEW",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = secondaryColor
                )
                Spacer(modifier = Modifier.height(12.dp))
                
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, primaryColor, RoundedCornerShape(6.dp))
                        .background(Color.White)
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "POCKET TASK PREVIEW",
                                fontWeight = FontWeight.Black,
                                fontSize = 14.sp,
                                letterSpacing = (-0.5).sp,
                                color = primaryColor
                            )
                            Box(
                                modifier = Modifier
                                    .background(primaryColor, RoundedCornerShape(3.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "5 Qs",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 8.sp
                                )
                            }
                        }
                        
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(primaryColor.copy(alpha = 0.2f))
                        )
                        
                        Text(
                            text = "This preview displays your interactive color styling, contrast values, and daily curriculum query layout limits.",
                            fontSize = 11.sp,
                            color = secondaryColor,
                            lineHeight = 16.sp
                        )
                        
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(primaryColor, RoundedCornerShape(3.dp))
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "PRIMARY",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(1.dp, primaryColor, RoundedCornerShape(3.dp))
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "SECONDARY",
                                    color = primaryColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }
            }

            // Manual Refresh Action Button
            Column {
                Button(
                    onClick = { viewModel.manualResetDailyPools() },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = primaryColor,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(4.dp),
                    enabled = !isGenerating,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("refresh_pool_button")
                ) {
                    if (isGenerating) {
                        CircularProgressIndicator(
                            color = Color.White,
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "AUTOGENERATING QUESTIONS...",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                    } else {
                        Text(
                            text = "REFRESH QUIZ POOL",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            letterSpacing = 1.sp
                        )
                    }
                }
                
                Spacer(modifier = Modifier.height(6.dp))
                
                Text(
                    text = "Generates fresh questions immediately from Wikipedia and Oxford Dictionary via Gemini, resetting daily completion state.",
                    fontSize = 10.sp,
                    color = secondaryColor,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                    lineHeight = 14.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
