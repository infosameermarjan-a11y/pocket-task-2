package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

@Composable
fun SwipeToDismissRow(
    onSwipeRight: () -> Unit, // Mastered
    onSwipeLeft: () -> Unit,  // Delete
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    
    // Swipe threshold of 100dp for triggering the actions
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 100.dp.toPx() }

    // Dynamic styles based on drag direction
    val dragOffset = offsetX.value
    val backgroundColor = when {
        dragOffset > 0 -> Color(0xFFE2F0D9) // Soft pastel green (#E2F0D9)
        dragOffset < 0 -> Color(0xFFFCE4D6) // Soft pastel pink (#FCE4D6)
        else -> Color.White
    }
    
    val backgroundText = when {
        dragOffset > 0 -> "Mastered"
        dragOffset < 0 -> "Delete"
        else -> ""
    }

    val backgroundAlignment = when {
        dragOffset > 0 -> Alignment.CenterStart
        dragOffset < 0 -> Alignment.CenterEnd
        else -> Alignment.Center
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(Color.White)
    ) {
        // Background layer: displays actions based on horizontal swipe direction
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(backgroundColor)
                .padding(horizontal = 24.dp),
            contentAlignment = backgroundAlignment
        ) {
            if (backgroundText.isNotEmpty()) {
                Text(
                    text = backgroundText.uppercase(),
                    color = Color(0xFF111111),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp
                )
            }
        }

        // Foreground layer: acts as a flat white card resting over the background.
        // It consumes drag gestures and translates positions horizontally.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationX = offsetX.value
                }
                .background(Color.White)
                .pointerInput(Unit) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            scope.launch {
                                when {
                                    offsetX.value > swipeThresholdPx -> {
                                        onSwipeRight()
                                        offsetX.animateTo(0f)
                                    }
                                    offsetX.value < -swipeThresholdPx -> {
                                        onSwipeLeft()
                                        offsetX.animateTo(0f)
                                    }
                                    else -> {
                                        offsetX.animateTo(0f) // Snap back
                                    }
                                }
                            }
                        },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            scope.launch {
                                offsetX.snapTo(offsetX.value + dragAmount)
                            }
                        }
                    )
                }
        ) {
            content()
        }
    }
}
