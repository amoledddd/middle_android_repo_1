package ru.yandexpraktikum.cardsanimation.views

import android.content.Context
import android.util.AttributeSet
import android.view.GestureDetector
import android.view.MotionEvent
import android.util.Log
import android.widget.FrameLayout
import ru.yandexpraktikum.cardsanimation.model.CardData

class AnimatedCardStackView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : FrameLayout(context, attrs, defStyleAttr) {

    private var cardDataList: List<CardData> = emptyList()
    private val cards = mutableListOf<AnimatedCardView>()
    private var isRotated = false
    private var dragAccumX = 0f
    private var dragAccumY = 0f
    private var verticalDragOffset = 0f
    private var horizontalDragOffset = 0f
    private val verticalThresholdPx = 100f
    private val horizontalThresholdPx = 100f
    private var isAnimating = false
    private var animationStep = 0

    private val gestureDetector = GestureDetector(context, object : GestureDetector.SimpleOnGestureListener() {
        override fun onScroll(
            e1: MotionEvent?,
            e2: MotionEvent,
            distanceX: Float,
            distanceY: Float
        ): Boolean {
            dragAccumX += -distanceX
            dragAccumY += -distanceY
            horizontalDragOffset = dragAccumX
            verticalDragOffset = dragAccumY
            val absX = kotlin.math.abs(dragAccumX)
            val absY = kotlin.math.abs(dragAccumY)
            if (absX > absY) {
                Log.d("CardStackGesture", "onScroll: horizontal")
            } else if (absY > absX) {
                Log.d("CardStackGesture", "onScroll: vertical")
            }
            return true
        }

        override fun onFling(
            e1: MotionEvent?,
            e2: MotionEvent,
            velocityX: Float,
            velocityY: Float
        ): Boolean {
            val absVX = kotlin.math.abs(velocityX)
            val absVY = kotlin.math.abs(velocityY)
            if (absVX > absVY) {
                Log.d("CardStackGesture", "onFling: horizontal (vx=$velocityX)")
                handleHorizontalSwipe()
            } else if (absVY > absVX) {
                Log.d("CardStackGesture", "onFling: vertical (vy=$velocityY)")
                if (velocityY < 0) {
                    if (!isRotated) {
                        isRotated = true
                        updateCardPositions()
                    }
                } else if (velocityY > 0) {
                    if (isRotated) {
                        isRotated = false
                        updateCardPositions()
                    }
                }
            }
            return true
        }
    })

    fun setCards(newCardDataList: List<CardData>) {
        cardDataList = newCardDataList
        setupCards()
    }

    private fun setupCards() {
        clearCards()
        cardDataList.forEachIndexed { index, cardData ->
            val cardView = AnimatedCardView(context).apply {
                setCardData(cardData)
                setStackPosition(index)
            }
            cards.add(cardView)
            addView(cardView)
        }
        isRotated = false
        updateCardPositions()
    }

    private fun clearCards() {
        cards.clear()
        removeAllViews()
    }

    private fun updateCardPositions() {
        val cardCount = cards.size

        cards.forEachIndexed { index, cardView ->
            val baseRotation = if (cardCount > 1) {
                val angleStep = 45f / (cardCount - 1)
                22.5f - (index * angleStep)
            } else {
                0f
            }

            val targetRotation = if (isRotated) {
                val angleStep = if (cardCount > 1) 180f / (cardCount - 1) else 0f
                90f - (index * angleStep)
            } else {
                baseRotation
            }

            val cardWidth = 100f * resources.displayMetrics.density
            val cardHeight = 160f * resources.displayMetrics.density
            val sharedX = width / 2f - cardWidth / 2f
            val sharedY = height / 2f - cardHeight / 2f

            cardView.x = sharedX
            cardView.y = sharedY

            cardView.pivotX = cardWidth / 2f
            cardView.pivotY = cardHeight

            cardView.animateToRotation(targetRotation)
        }
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        if (changed) {
            updateCardPositions()
        }
    }

    private fun startCardSwapAnimation(bottomCard: AnimatedCardView) {
        if (isAnimating) return

        isAnimating = true
        animationStep = 1

        bottomCard.moveCardRight {
            animationStep = 2
            bringCardToFront(bottomCard)
            bottomCard.moveCardToTop {
                animationStep = 3
                reorderCardsData()
                animateAllCardsToFinalPositions()
            }
        }
    }

    private fun bringCardToFront(card: AnimatedCardView) {
        card.bringToFront()
        val maxElevation = (4 + cards.size + 20).toFloat() * resources.displayMetrics.density
        card.cardView.cardElevation = maxElevation
    }

    private fun reorderCardsData() {
        val reorderedCards = cardDataList.drop(1) + cardDataList.first()
        cardDataList = reorderedCards

        val bottomCardView = cards.removeAt(0)
        cards.add(bottomCardView)

        cards.forEachIndexed { index, cardView ->
            cardView.setCardData(cardDataList[index])
        }
    }

    private fun animateAllCardsToFinalPositions() {
        var completedAnimations = 0
        val totalAnimations = cards.size

        cards.forEachIndexed { index, cardView ->
            val finalRotation = calculateFinalRotation(index)

            cardView.adjustToFinalPosition(finalRotation, index) {
                completedAnimations++
                if (completedAnimations == totalAnimations) {
                    finalizeCardPositions()
                }
            }
        }
    }

    private fun calculateFinalRotation(cardIndex: Int): Float {
        val cardCount = cards.size
        return if (isRotated) {
            val angleStep = if (cardCount > 1) 180f / (cardCount - 1) else 0f
            90f - (cardIndex * angleStep)
        } else {
            val angleStep = if (cardCount > 1) 45f / (cardCount - 1) else 0f
            22.5f - (cardIndex * angleStep)
        }
    }

    private fun finalizeCardPositions() {
        cards.forEachIndexed { index, card ->
            card.setStackPosition(index)
            val correctRotation = calculateFinalRotation(index)
            card.rotation = correctRotation
        }

        isAnimating = false
        animationStep = 0
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_DOWN) {
            dragAccumX = 0f
            dragAccumY = 0f
            verticalDragOffset = 0f
            horizontalDragOffset = 0f
        }
        gestureDetector.onTouchEvent(event)
        if (event.action == MotionEvent.ACTION_UP || event.action == MotionEvent.ACTION_CANCEL) {
            handleDragEnd()
            dragAccumX = 0f
            dragAccumY = 0f
            verticalDragOffset = 0f
            horizontalDragOffset = 0f
        }
        return true
    }

    private fun handleDragEnd() {
        val absX = kotlin.math.abs(horizontalDragOffset)
        val absY = kotlin.math.abs(verticalDragOffset)

        if (absX > absY) {
            if (absX > horizontalThresholdPx) {
                handleHorizontalSwipe()
            }
        } else if (absY > absX) {
            when {
                verticalDragOffset < -verticalThresholdPx -> {
                    if (!isRotated) {
                        isRotated = true
                        updateCardPositions()
                    }
                }
                verticalDragOffset > verticalThresholdPx -> {
                    if (isRotated) {
                        isRotated = false
                        updateCardPositions()
                    }
                }
            }
        }
    }

    private fun handleHorizontalSwipe() {
        val bottomCard = cards.firstOrNull() ?: return
        startCardSwapAnimation(bottomCard)
    }
}