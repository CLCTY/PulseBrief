package com.pulsebrief.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import kotlinx.coroutines.launch

/**
 * Samsung One UI 9 pull-to-expand header with Apple-style progressive blur:
 * - Default state: Compact left-aligned title (56dp + status bar), matching One UI default.
 * - Pull down at top: Smoothly expands into the large centered One UI viewing header (~204dp).
 * - Content scrolls full-bleed BEHIND the header with progressive Gaussian blur (no harsh cutoff).
 */
@Composable
fun OneUiCollapsingScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    collapsedHeight: Dp = 56.dp,
    extraExpandHeight: Dp = 148.dp,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (topContentPadding: Dp) -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val hazeState = LocalHazeState.current
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    val maxExpandPx = remember(extraExpandHeight, density) {
        with(density) { extraExpandHeight.toPx().coerceAtLeast(1f) }
    }
    // 0f = compact (default), maxExpandPx = expanded large centered title
    val expandAnim = remember { Animatable(0f) }

    val nestedScrollConnection = remember(maxExpandPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                // Collapse expanded header first when scrolling up
                if (delta < 0f && expandAnim.value > 0f) {
                    val target = (expandAnim.value + delta).coerceIn(0f, maxExpandPx)
                    val consumed = target - expandAnim.value
                    scope.launch { expandAnim.snapTo(target) }
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                val delta = available.y
                // Pull down at the top of list to expand into large One UI header
                if (delta > 0f && expandAnim.value < maxExpandPx) {
                    val dampedDelta = delta * 0.72f
                    val target = (expandAnim.value + dampedDelta).coerceIn(0f, maxExpandPx)
                    val consumedY = target - expandAnim.value
                    scope.launch { expandAnim.snapTo(target) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val fraction = (expandAnim.value / maxExpandPx).coerceIn(0f, 1f)
                if (fraction > 0.02f && fraction < 0.98f) {
                    val target = if (fraction >= 0.42f) maxExpandPx else 0f
                    expandAnim.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = 0.86f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                return Velocity.Zero
            }
        }
    }

    val expandFraction = (expandAnim.value / maxExpandPx).coerceIn(0f, 1f)
    val currentExpandDp = with(density) { expandAnim.value.toDp() }
    val headerVisualHeight = statusBarTop + collapsedHeight + currentExpandDp
    // Extra feather zone below header for Apple-like progressive blur fade
    val blurOverlayHeight = headerVisualHeight + 22.dp

    val bgColor = MaterialTheme.colorScheme.background
    val headerHazeStyle = remember(bgColor) {
        HazeStyle(
            backgroundColor = bgColor,
            tint = HazeTint(bgColor.copy(alpha = 0.56f)),
            blurRadius = 24.dp,
            noiseFactor = 0.02f
        )
    }

    val compactAlpha = (1f - expandFraction * 1.9f).coerceIn(0f, 1f)
    val expandedAlpha = ((expandFraction - 0.35f) / 0.65f).coerceIn(0f, 1f)
    val expandedScale = 0.92f + expandFraction * 0.08f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .nestedScroll(nestedScrollConnection)
    ) {
        // 1. Full-bleed scrollable content (source for both top bar & bottom dock blur)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        ) {
            content(headerVisualHeight + 6.dp)
        }

        // 2. Apple-style progressive blur top bar overlay
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(blurOverlayHeight)
                .hazeEffect(state = hazeState, style = headerHazeStyle) {
                    progressive = HazeProgressive.verticalGradient(
                        startIntensity = 1f,
                        endIntensity = 0f,
                        easing = EaseOut
                    )
                }
                .background(
                    Brush.verticalGradient(
                        colorStops = arrayOf(
                            0.0f to bgColor.copy(alpha = 0.72f),
                            0.62f to bgColor.copy(alpha = 0.34f),
                            1.0f to Color.Transparent
                        )
                    )
                )
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(headerVisualHeight)
                    .padding(top = statusBarTop)
            ) {
                // Expanded centered large title (revealed when pulling down)
                if (expandFraction > 0.05f) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(horizontal = 24.dp)
                            .graphicsLayer {
                                alpha = expandedAlpha
                                scaleX = expandedScale
                                scaleY = expandedScale
                                translationY = (1f - expandFraction) * 18f
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontSize = 34.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Compact left-aligned top bar (default state) + persistent trailing actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(collapsedHeight)
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (navigationIcon != null) {
                        navigationIcon()
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp)
                            .graphicsLayer {
                                alpha = compactAlpha
                                translationY = expandFraction * 8f
                            }
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!subtitle.isNullOrBlank()) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        content = actions
                    )
                }
            }
        }
    }
}
