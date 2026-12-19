package com.pulsebrief.ui.components

import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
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
import kotlinx.coroutines.launch

/**
 * Samsung One UI 9 style collapsing header with M3E spring snap physics:
 * - Expanded: Large centered title in viewing zone (~220dp) pushing cards into the thumb zone.
 * - Collapsed: Compact left-aligned title in a clean 60dp top bar with trailing actions.
 */
@Composable
fun OneUiCollapsingScaffold(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    expandedHeight: Dp = 216.dp,
    collapsedHeight: Dp = 60.dp,
    navigationIcon: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (topContentPadding: Dp) -> Unit
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val maxCollapsePx = remember(expandedHeight, collapsedHeight, density) {
        with(density) { (expandedHeight - collapsedHeight).toPx().coerceAtLeast(1f) }
    }
    val offsetAnimatable = remember { Animatable(0f) }

    val nestedScrollConnection = remember(maxCollapsePx) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                val delta = available.y
                // Collapsing when scrolling up (delta < 0)
                if (delta < 0f && offsetAnimatable.value > -maxCollapsePx) {
                    val newOffset = (offsetAnimatable.value + delta).coerceIn(-maxCollapsePx, 0f)
                    val consumed = newOffset - offsetAnimatable.value
                    scope.launch { offsetAnimatable.snapTo(newOffset) }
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
                // Expanding when scrolling down at the top of list (delta > 0)
                if (delta > 0f && offsetAnimatable.value < 0f) {
                    val newOffset = (offsetAnimatable.value + delta).coerceIn(-maxCollapsePx, 0f)
                    val consumedY = newOffset - offsetAnimatable.value
                    scope.launch { offsetAnimatable.snapTo(newOffset) }
                    return Offset(0f, consumedY)
                }
                return Offset.Zero
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                val fraction = (-offsetAnimatable.value / maxCollapsePx).coerceIn(0f, 1f)
                if (fraction > 0.02f && fraction < 0.98f) {
                    val target = if (fraction >= 0.45f) -maxCollapsePx else 0f
                    offsetAnimatable.animateTo(
                        targetValue = target,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                }
                return Velocity.Zero
            }
        }
    }

    val collapseFraction = (-offsetAnimatable.value / maxCollapsePx).coerceIn(0f, 1f)
    val currentHeaderHeight = with(density) {
        (expandedHeight.toPx() + offsetAnimatable.value).toDp().coerceAtLeast(collapsedHeight)
    }

    val expandedAlpha = (1f - collapseFraction * 1.9f).coerceIn(0f, 1f)
    val expandedScale = 1f - collapseFraction * 0.12f
    val collapsedAlpha = ((collapseFraction - 0.42f) / 0.58f).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .nestedScroll(nestedScrollConnection)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            // Collapsing One UI 9 Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(currentHeaderHeight)
                    .background(MaterialTheme.colorScheme.background)
            ) {
                // Expanded centered large title (Samsung One UI viewing area)
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .graphicsLayer {
                            alpha = expandedAlpha
                            scaleX = expandedScale
                            scaleY = expandedScale
                            translationY = -collapseFraction * 36f
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Collapsed compact left-aligned top bar + persistent actions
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
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = 21.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = if (navigationIcon != null) 4.dp else 4.dp)
                            .graphicsLayer {
                                alpha = collapsedAlpha
                                translationY = (1f - collapsedAlpha) * 10f
                            }
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        content = actions
                    )
                }
            }

            // Main scrollable body
            Box(modifier = Modifier.weight(1f)) {
                content(8.dp)
            }
        }
    }
}
