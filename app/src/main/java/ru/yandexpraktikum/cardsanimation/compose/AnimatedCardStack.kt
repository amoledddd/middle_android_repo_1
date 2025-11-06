package ru.yandexpraktikum.cardsanimation.compose

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import ru.yandexpraktikum.cardsanimation.model.CardData

data class CardSwapAnimationState(
    val isAnimating: Boolean = false,
    val animationStep: Int = 0
)
fun calculateCardRotation(
    cardIndex: Int,
    cardCount: Int,
    isRotated: Boolean
): Float {
    if (cardCount <= 1) return 0f

    return if (isRotated) {
        val angleStep = 180f / (cardCount - 1)
        90f - (cardIndex * angleStep)
    } else {
        val angleStep = 45f / (cardCount - 1)
        22.5f - (cardIndex * angleStep)
    }
}

@Composable
fun AnimatedCardStack(cards: List<CardData>) {
    var currentCards by remember { mutableStateOf(cards) }
    val cardCount = currentCards.size
    var isRotated by remember { mutableStateOf(false) }
    var verticalDragOffset by remember { mutableStateOf(0f) }
    var horizontalDragOffset by remember { mutableStateOf(0f) }
    var animationState by remember { mutableStateOf(CardSwapAnimationState()) }

    val density = LocalDensity.current
    val thresholdPx = with(density) { 100.dp.toPx() }

    Box(
        modifier = Modifier.pointerInput(Unit) {
            var totalDrag = Offset.Zero
            detectDragGestures(
                onDragStart = {
                    totalDrag = Offset.Zero
                    verticalDragOffset = 0f
                    horizontalDragOffset = 0f
                },
                onDragEnd = {
                    if (!animationState.isAnimating) {
                        handleDragEnd(
                            horizontalDragOffset = horizontalDragOffset,
                            verticalDragOffset = verticalDragOffset,
                            thresholdPx = thresholdPx,
                            onVerticalSwipe = { isUp ->
                                if (isUp) {
                                    isRotated = true
                                } else {
                                    isRotated = false
                                }
                            },
                            onHorizontalSwipe = {
                                animationState = CardSwapAnimationState(isAnimating = true, animationStep = 1)
                            }
                        )
                    }
                    verticalDragOffset = 0f
                    horizontalDragOffset = 0f
                }
            ) { _, dragAmount ->
                totalDrag += dragAmount
                verticalDragOffset += dragAmount.y
                horizontalDragOffset += dragAmount.x
            }
        },
        contentAlignment = Alignment.Center
    ) {
        currentCards.forEachIndexed { i, cardData ->
            key(cardData.imageResId) {
                val targetRotation = calculateCardRotation(i, cardCount, isRotated)

                val finalRotationForCard = if (animationState.isAnimating && i == 0) {
                    calculateCardRotation(cardCount - 1, cardCount, isRotated)
                } else {
                    targetRotation
                }

                AnimatedCard(
                    cardIndex = i,
                    targetRotation = targetRotation,
                    cardData = cardData,
                    isAnimating = animationState.isAnimating && i == 0,
                    animationStep = animationState.animationStep,
                    finalRotation = finalRotationForCard,
                    onAnimationStepComplete = { step ->
                        handleAnimationStepComplete(
                            step = step,
                            cardIndex = i,
                            onStepChange = { newStep ->
                                animationState = CardSwapAnimationState(isAnimating = true, animationStep = newStep)
                            },
                            onAnimationComplete = {
                                currentCards = reorderCards(currentCards)
                                animationState = CardSwapAnimationState(isAnimating = false, animationStep = 0)
                            }
                        )
                    }
                )
            }
        }
    }
}

fun reorderCards(cards: List<CardData>): List<CardData> {
    return cards.drop(1) + cards.first()
}

fun handleAnimationStepComplete(
    step: Int,
    cardIndex: Int,
    onStepChange: (Int) -> Unit,
    onAnimationComplete: () -> Unit
) {
    if (cardIndex == 0) {
        when (step) {
            1 -> onStepChange(2)
            2 -> onStepChange(3)
            3 -> onAnimationComplete()
        }
    }
}

private fun handleDragEnd(
    horizontalDragOffset: Float,
    verticalDragOffset: Float,
    thresholdPx: Float,
    onVerticalSwipe: (Boolean) -> Unit,
    onHorizontalSwipe: () -> Unit
) {
    val absX = kotlin.math.abs(horizontalDragOffset)
    val absY = kotlin.math.abs(verticalDragOffset)

    if (absX > absY) {
        if (absX > thresholdPx) {
            onHorizontalSwipe()
        }
    } else if (absY > absX) {
        when {
            verticalDragOffset < -thresholdPx -> onVerticalSwipe(true)  // вверх
            verticalDragOffset > thresholdPx -> onVerticalSwipe(false) // вниз
        }
    }
}