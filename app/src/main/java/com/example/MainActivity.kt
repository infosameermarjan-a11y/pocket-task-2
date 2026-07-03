package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.screens.ContributorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DeletionScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.ModifierScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.viewmodel.AppScreen
import com.example.ui.viewmodel.QuizViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: QuizViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                val currentScreen by viewModel.currentScreen.collectAsState()
                
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        // Implements the Editorial bottom navigation bar
                        // It is hidden during active Gameplay to maximize user focus
                        if (currentScreen != AppScreen.Gameplay) {
                            EditorialBottomNavigation(
                                viewModel = viewModel,
                                currentScreen = currentScreen,
                                onNavigate = { screen ->
                                    viewModel.navigateTo(screen)
                                },
                                onPlayClick = {
                                    // Instantly play the currently configured category
                                    viewModel.startGameplay(viewModel.gameplayCategory.value)
                                }
                            )
                        }
                    }
                ) { innerPadding ->
                    AppNavigation(
                        viewModel = viewModel,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

@Composable
fun AppNavigation(
    viewModel: QuizViewModel,
    modifier: Modifier = Modifier
) {
    val currentScreen by viewModel.currentScreen.collectAsState()

    // Handle system back gesture gracefully
    if (currentScreen != AppScreen.Dashboard) {
        BackHandler {
            viewModel.navigateTo(AppScreen.Dashboard)
        }
    }

    when (val screen = currentScreen) {
        is AppScreen.Dashboard -> {
            DashboardScreen(
                viewModel = viewModel,
                modifier = modifier
            )
        }
        is AppScreen.Contributor -> {
            ContributorScreen(
                viewModel = viewModel,
                modifier = modifier
            )
        }
        is AppScreen.Modifier -> {
            ModifierScreen(
                viewModel = viewModel,
                quizItem = screen.quizItem,
                modifier = modifier
            )
        }
        is AppScreen.Deletion -> {
            DeletionScreen(
                viewModel = viewModel,
                modifier = modifier
            )
        }
        is AppScreen.Gameplay -> {
            GameplayScreen(
                viewModel = viewModel,
                modifier = modifier
            )
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Composable
fun EditorialBottomNavigation(
    viewModel: QuizViewModel,
    currentScreen: AppScreen,
    onNavigate: (AppScreen) -> Unit,
    onPlayClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val selectedTheme by viewModel.selectedTheme.collectAsState()
    val primaryColor = selectedTheme.primary
    val secondaryColor = selectedTheme.secondary

    Row(
        modifier = modifier
            .fillMaxWidth()
            .border(width = 1.dp, color = primaryColor)
            .background(Color.White)
            .navigationBarsPadding()
            .height(72.dp)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        // 1. Dashboard
        val isDash = currentScreen is AppScreen.Dashboard
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { onNavigate(AppScreen.Dashboard) }
                .testTag("nav_dashboard_tab")
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .then(
                        if (isDash) {
                            Modifier.background(primaryColor, RoundedCornerShape(2.dp))
                        } else {
                            Modifier.border(2.dp, primaryColor, RoundedCornerShape(2.dp))
                        }
                    )
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "DASHBOARD",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDash) primaryColor else secondaryColor
            )
        }

        // 2. Personalize
        val isContribute = currentScreen is AppScreen.Contributor
        Column(
            modifier = Modifier
                .weight(1.1f)
                .fillMaxHeight()
                .clickable { onNavigate(AppScreen.Contributor) }
                .testTag("nav_personalize_tab")
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(2.dp, primaryColor, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                // Creative dynamic duo-color palette indicator
                Row(
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(modifier = Modifier.size(4.dp).background(primaryColor, RoundedCornerShape(1.dp)))
                    Box(modifier = Modifier.size(4.dp).background(secondaryColor, RoundedCornerShape(1.dp)))
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "PERSONALIZE",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = if (isContribute) primaryColor else secondaryColor
            )
        }

        // 3. Play (Raised bold editorial button)
        Column(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxHeight()
                .clickable { onPlayClick() }
                .testTag("nav_play_tab")
                .padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .offset(y = (-14).dp)
                    .size(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(primaryColor),
                contentAlignment = Alignment.Center
            ) {
                // White play triangle pointing right
                Canvas(modifier = Modifier.size(14.dp)) {
                    val path = Path().apply {
                        moveTo(0f, 0f)
                        lineTo(size.width, size.height / 2f)
                        lineTo(0f, size.height)
                        close()
                    }
                    drawPath(path = path, color = Color.White)
                }
            }
            Text(
                text = "PLAY",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = primaryColor,
                modifier = Modifier.offset(y = (-8).dp)
            )
        }

        // 4. Modify
        val isModify = currentScreen is AppScreen.Modifier
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { onNavigate(AppScreen.Dashboard) } // Guide back to dashboard to select
                .testTag("nav_modify_tab")
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(2.dp, primaryColor, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.6f)
                        .height(2.dp)
                        .background(primaryColor)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "MODIFY",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = if (isModify) primaryColor else secondaryColor
            )
        }

        // 5. Delete
        val isDelete = currentScreen is AppScreen.Deletion
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clickable { onNavigate(AppScreen.Deletion) }
                .testTag("nav_delete_tab")
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(16.dp)
                    .border(2.dp, primaryColor, RoundedCornerShape(2.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "✕",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = primaryColor
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "DELETE",
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                color = if (isDelete) primaryColor else secondaryColor
            )
        }
    }
}
