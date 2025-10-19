package com.cleanphoto.swipereview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.consume
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.ContentDescription
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Minimal data model for a reviewable item. In a real app, you would include an image/model reference.
 */
data class ReviewItem(
    val id: String,
    val title: String = ""
)

/**
 * Decision type for the current card.
 */
private enum class Decision { Keep, Delete, None }

/**
 * SwipeReviewScreen
 * - Vertical drag: drag above upper threshold => Delete, below lower threshold => Keep
 * - Haptic feedback when crossing thresholds
 * - Visual feedback labels (Delete/Keep) with color and alpha based on drag distance
 * - Accessibility: buttons for keep/delete and TalkBack descriptions + custom actions
 */
@Composable
fun SwipeReviewScreen(
    items: List<ReviewItem>,
    modifier: Modifier = Modifier,
    onKeep: (ReviewItem) -> Unit,
    onDelete: (ReviewItem) -> Unit,
    // Tuning
    thresholdFraction: Float = 0.22f, // fraction of container height
    cardCornerRadius: Dp = 16.dp,
) {
    var index by remember(items) { mutableStateOf(0) }
    val count = items.size
    val current = items.getOrNull(index)
    val previous = items.getOrNull(index - 1)
    val next = items.getOrNull(index + 1)

    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    var containerHeightPx by remember { mutableStateOf(1) }
    val density = LocalDensity.current

    val offsetY = remember(index) { Animatable(0f) }

    var crossedUp by remember(index) { mutableStateOf(false) }
    var crossedDown by remember(index) { mutableStateOf(false) }

    val thresholdPx: Float = remember(containerHeightPx, thresholdFraction) {
        (containerHeightPx * thresholdFraction).coerceAtLeast(56f)
    }

    // Gestures and animation
    fun resetCrossingStates() {
        crossedUp = false
        crossedDown = false
    }

    fun performDecision(decision: Decision) {
        val item = current ?: return
        when (decision) {
            Decision.Keep -> onKeep(item)
            Decision.Delete -> onDelete(item)
            Decision.None -> Unit
        }
        index = (index + 1).coerceAtMost(count) // advance; after last, will be null
        resetCrossingStates()
    }

    Box(
        modifier
            .fillMaxSize()
            .semantics(mergeDescendants = false) {
                val positionText = if (current != null) {
                    "Photo ${index + 1} of $count"
                } else if (count == 0) {
                    "No items"
                } else {
                    "End of list"
                }
                contentDescription = positionText + ". Swipe up to delete, swipe down to keep."
            }
    ) {
        // Previous preview (lightweight)
        if (previous != null) {
            PreviewCard(
                label = "Previous",
                color = Color(0xFFB0BEC5),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .fillMaxWidth(0.85f)
                    .height(120.dp)
                    .clip(RoundedCornerShape(cardCornerRadius))
            )
        }

        // Next preview (lightweight)
        if (next != null) {
            PreviewCard(
                label = "Next",
                color = Color(0xFFA5D6A7),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = 24.dp)
                    .fillMaxWidth(0.85f)
                    .height(120.dp)
                    .clip(RoundedCornerShape(cardCornerRadius))
            )
        }

        // Main card stack area
        Box(
            Modifier
                .fillMaxSize()
                .onSizeChanged { containerHeightPx = it.height }
        ) {
            if (current != null) {
                val progressUp = remember(offsetY.value, thresholdPx) {
                    (abs(minOf(0f, offsetY.value)) / thresholdPx).coerceIn(0f, 1f)
                }
                val progressDown = remember(offsetY.value, thresholdPx) {
                    (maxOf(0f, offsetY.value) / thresholdPx).coerceIn(0f, 1f)
                }

                val scaleForNext: Float = 0.95f + 0.05f * (progressDown)
                val scaleForPrev: Float = 0.95f + 0.05f * (progressUp)

                // Next/Prev scale feedback
                if (next != null) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 24.dp)
                            .size(12.dp)
                            .scale(scaleForNext)
                    ) {}
                }
                if (previous != null) {
                    Box(
                        Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 24.dp)
                            .size(12.dp)
                            .scale(scaleForPrev)
                    ) {}
                }

                val dragModifier = Modifier.pointerInput(current.id) {
                    detectDragGestures(
                        onDragStart = {
                            // stop any ongoing animation for a responsive feel
                            if (!offsetY.isRunning) return@detectDragGestures
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            val newY = offsetY.value + dragAmount.y
                            scope.launch { offsetY.snapTo(newY) }

                            if (!crossedUp && offsetY.value < -thresholdPx) {
                                crossedUp = true
                                crossedDown = false
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else if (!crossedDown && offsetY.value > thresholdPx) {
                                crossedDown = true
                                crossedUp = false
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            } else if (abs(offsetY.value) < thresholdPx * 0.8f) {
                                // if user moves back near center, allow haptic to trigger again later
                                resetCrossingStates()
                            }
                        },
                        onDragEnd = {
                            val dy = offsetY.value
                            when {
                                dy < -thresholdPx -> {
                                    // delete (up)
                                    scope.launch {
                                        offsetY.animateTo(-containerHeightPx.toFloat(), tween(180))
                                        performDecision(Decision.Delete)
                                        offsetY.snapTo(0f)
                                    }
                                }

                                dy > thresholdPx -> {
                                    // keep (down)
                                    scope.launch {
                                        offsetY.animateTo(containerHeightPx.toFloat(), tween(180))
                                        performDecision(Decision.Keep)
                                        offsetY.snapTo(0f)
                                    }
                                }

                                else -> {
                                    // spring back
                                    scope.launch {
                                        offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                    }
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch { offsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium)) }
                        }
                    )
                }

                val cardSemantics = Modifier.semantics(mergeDescendants = true) {
                    role = Role.Image
                    contentDescription = buildString {
                        append("Photo ${index + 1} of $count")
                        if (current.title.isNotEmpty()) append(": ${current.title}")
                        append(". Swipe up to delete, swipe down to keep.")
                    }
                    customActions = listOf(
                        CustomAccessibilityAction(label = "Delete") {
                            scope.launch {
                                offsetY.snapTo(0f)
                                offsetY.animateTo(-containerHeightPx.toFloat(), tween(180))
                                performDecision(Decision.Delete)
                                offsetY.snapTo(0f)
                            }
                            true
                        },
                        CustomAccessibilityAction(label = "Keep") {
                            scope.launch {
                                offsetY.snapTo(0f)
                                offsetY.animateTo(containerHeightPx.toFloat(), tween(180))
                                performDecision(Decision.Keep)
                                offsetY.snapTo(0f)
                            }
                            true
                        }
                    )
                }

                // Main current card
                Surface(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp)
                        .offset { IntOffset(0, offsetY.value.roundToInt()) }
                        .clip(RoundedCornerShape(cardCornerRadius))
                        .then(dragModifier)
                        .then(cardSemantics),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 6.dp
                ) {
                    // Placeholder content for the photo; in a real app, show the image.
                    Box(Modifier.fillMaxSize().background(Color(0xFFEEEEEE)))
                }

                // Visual feedback overlays
                DeleteKeepLabels(
                    modifier = Modifier.fillMaxSize(),
                    upProgress = progressUp,
                    downProgress = progressDown
                )
            } else {
                // Empty state
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        "You're all caught up",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }

        // Accessible action buttons (always present)
        AccessibleActionsBar(
            enabled = current != null,
            onKeep = {
                if (current == null) return@AccessibleActionsBar
                scope.launch {
                    offsetY.snapTo(0f)
                    offsetY.animateTo(containerHeightPx.toFloat(), tween(180))
                    performDecision(Decision.Keep)
                    offsetY.snapTo(0f)
                }
            },
            onDelete = {
                if (current == null) return@AccessibleActionsBar
                scope.launch {
                    offsetY.snapTo(0f)
                    offsetY.animateTo(-containerHeightPx.toFloat(), tween(180))
                    performDecision(Decision.Delete)
                    offsetY.snapTo(0f)
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(bottom = 24.dp)
        )
    }
}

@Composable
private fun PreviewCard(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = color.copy(alpha = 0.25f)
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = label,
                color = Color.Black.copy(alpha = 0.5f),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun DeleteKeepLabels(
    modifier: Modifier,
    upProgress: Float,
    downProgress: Float
) {
    Box(modifier) {
        // Delete label at the top (red)
        val deleteAlpha by animateFloatAsState(
            targetValue = upProgress,
            animationSpec = tween(80),
            label = "deleteAlpha"
        )
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = 40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFE53935).copy(alpha = deleteAlpha))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Delete",
                color = Color.White.copy(alpha = deleteAlpha.coerceAtLeast(0.6f)),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }

        // Keep label at the bottom (green)
        val keepAlpha by animateFloatAsState(
            targetValue = downProgress,
            animationSpec = tween(80),
            label = "keepAlpha"
        )
        Box(
            Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF43A047).copy(alpha = keepAlpha))
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Text(
                text = "Keep",
                color = Color.White.copy(alpha = keepAlpha.coerceAtLeast(0.6f)),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}

@Composable
private fun BoxScope.AccessibleActionsBar(
    enabled: Boolean,
    onKeep: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {
                contentDescription = "Actions: Keep or Delete"
            }
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Button(
            enabled = enabled,
            onClick = onKeep,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
            modifier = Modifier.weight(1f)
        ) { Text("Keep", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }

        Spacer(Modifier.size(12.dp))

        Button(
            enabled = enabled,
            onClick = onDelete,
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
            modifier = Modifier.weight(1f)
        ) { Text("Delete", color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
    }
}
