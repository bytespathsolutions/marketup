
package com.bytespath.marketplace.ui.screens.onboarding

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Shape
import android.annotation.SuppressLint
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private data class SkeletonColors(
    val background: Color,
    val surface: Color,
    val base: Color,
    val highlight: Color,
    val accent: Color,
    val header: Color,
    val headerShape: Color,
    val text: Color,
    val secondaryText: Color
)

@Composable
private fun rememberSkeletonColors(): SkeletonColors {
    val scheme = MaterialTheme.colorScheme
    val isDark = scheme.background.luminance() < 0.5f

    val base = scheme.surfaceVariant
    val highlight = if (isDark) {
        lerp(base, scheme.onSurface, 0.22f)
    } else {
        lerp(base, scheme.surface, 0.75f)
    }

    return SkeletonColors(
        background = scheme.background,
        surface = scheme.surface,
        base = base,
        highlight = highlight,
        accent = scheme.primary,
        header = scheme.primaryContainer.copy(alpha = 0.42f),
        headerShape = scheme.primary.copy(alpha = if (isDark) 0.12f else 0.09f),
        text = scheme.onSurface,
        secondaryText = scheme.onSurfaceVariant
    )
}

@Composable
fun SplashScreen(
    isHomeReady: Boolean,
    onTimeout: () -> Unit
) {
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds++
        }
    }

    LaunchedEffect(isHomeReady) {
        if (isHomeReady) {
            delay(50)
            onTimeout()
        }
    }

    val loadingMessage = when {
        elapsedSeconds >= 8 -> "Just a moment away from faster sales..."
        elapsedSeconds >= 6 -> "Getting your content studio ready..."
        elapsedSeconds >= 4 -> "Setting up your workspace..."
        elapsedSeconds >= 2 -> "Loading up the engine..."
        else -> "Warming up MarketUp..."
    }

    SplashArtwork(
        loadingMessage = loadingMessage,
        showBottomNavigation = !isHomeReady
    )
}

@SuppressLint("UnusedBoxWithConstraintsScope")
@Composable
fun SplashArtwork(
    @Suppress("UNUSED_PARAMETER")
    loadingMessage: String = "Warming up MarketUp...",
    showBottomNavigation: Boolean = true
) {
    val colors = rememberSkeletonColors()
    val shimmerTransition = rememberInfiniteTransition(label = "skeleton_shimmer")

    val shimmerOffset by shimmerTransition.animateFloat(
        initialValue = -500f,
        targetValue = 1500f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = 1500,
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_offset"
    )

    val shimmerBrush = Brush.linearGradient(
        colors = listOf(
            colors.base,
            colors.highlight,
            colors.base
        ),
        start = Offset(shimmerOffset, 0f),
        end = Offset(shimmerOffset + 350f, 350f)
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        val compact = maxHeight < 780.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            WorkspaceSkeleton(
                shimmerBrush = shimmerBrush,
                colors = colors,
                compact = compact
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(
                        horizontal = 20.dp,
                        vertical = if (compact) 12.dp else 16.dp
                    ),
                verticalArrangement = Arrangement.spacedBy(
                    if (compact) 13.dp else 17.dp
                )
            ) {
                OverviewSkeleton(
                    shimmerBrush = shimmerBrush,
                    colors = colors,
                    compact = compact
                )

                QuotaSkeleton(
                    shimmerBrush = shimmerBrush,
                    colors = colors,
                    compact = compact
                )

                ConnectedAccountsSkeleton(
                    shimmerBrush = shimmerBrush,
                    colors = colors,
                    compact = compact
                )

                TourSkeleton(
                    shimmerBrush = shimmerBrush,
                    colors = colors,
                    compact = compact
                )

                RecentContentSkeleton(
                    shimmerBrush = shimmerBrush,
                    colors = colors,
                    compact = compact
                )
            }
        }

        // Fixed bottom navigation. It stays anchored and does not scroll.
        if (showBottomNavigation) {
            BottomNavigationSkeleton(
                shimmerBrush = shimmerBrush,
                colors = colors,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 3.dp)
            )
        }
    }
}

@Composable
private fun WorkspaceSkeleton(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    compact: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 158.dp else 174.dp)
            .clip(
                RoundedCornerShape(
                    bottomStart = 32.dp,
                    bottomEnd = 32.dp
                )
            )
            .background(colors.header)
    ) {
        Box(
            modifier = Modifier
                .size(290.dp)
                .offset(x = 190.dp, y = (-100).dp)
                .clip(CircleShape)
                .background(colors.headerShape)
        )

        Box(
            modifier = Modifier
                .size(230.dp)
                .offset(x = (-100).dp, y = 95.dp)
                .clip(CircleShape)
                .background(colors.headerShape)
        )

        Box(
            modifier = Modifier
                .size(160.dp)
                .align(Alignment.TopEnd)
                .offset(x = 35.dp, y = (-45).dp)
                .clip(CircleShape)
                .background(colors.headerShape)
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = 22.dp,
                    vertical = if (compact) 17.dp else 21.dp
                ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SkeletonBlock(shimmerBrush, 145.dp, 13.dp)
                    SkeletonBlock(shimmerBrush, 250.dp, 30.dp)
                    SkeletonBlock(shimmerBrush, 205.dp, 18.dp)
                }

            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SkeletonBlock(shimmerBrush, 265.dp, 23.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SkeletonBlock(shimmerBrush, 14.dp, 20.dp, CircleShape)
                    SkeletonBlock(shimmerBrush, 110.dp, 18.dp)
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 9.dp)
                .width(36.dp)
                .height(4.dp)
                .clip(CircleShape)
                .background(colors.secondaryText.copy(alpha = 0.35f))
        )
    }
}

@Composable
private fun OverviewSkeleton(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    compact: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(if (compact) 13.dp else 17.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SkeletonBlock(
                shimmerBrush,
                190.dp,
                29.dp
            )

            SkeletonBlock(
                shimmerBrush,
                100.dp,
                31.dp,
                RoundedCornerShape(30.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(4) { index ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    SkeletonBlock(
                        shimmerBrush,
                        26.dp,
                        26.dp,
                        CircleShape
                    )

                    SkeletonBlock(
                        shimmerBrush,
                        22.dp,
                        25.dp
                    )

                    SkeletonBlock(
                        shimmerBrush,
                        when (index) {
                            0 -> 74.dp
                            1 -> 65.dp
                            2 -> 72.dp
                            else -> 68.dp
                        },
                        17.dp
                    )
                }

                if (index != 3) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(57.dp)
                            .background(colors.base.copy(alpha = 0.55f))
                    )
                }
            }
        }
    }
}

@Composable
private fun QuotaSkeleton(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    compact: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        QuotaCardSkeleton(
            shimmerBrush = shimmerBrush,
            colors = colors,
            modifier = Modifier.weight(1f),
            compact = compact
        )

        QuotaCardSkeleton(
            shimmerBrush = shimmerBrush,
            colors = colors,
            modifier = Modifier.weight(1f),
            compact = compact
        )
    }
}

@Composable
private fun QuotaCardSkeleton(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    modifier: Modifier,
    compact: Boolean
) {
    Surface(
        modifier = modifier.height(if (compact) 116.dp else 126.dp),
        shape = RoundedCornerShape(25.dp),
        color = colors.surface
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = 14.dp,
                vertical = 13.dp
            ),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SkeletonBlock(
                    shimmerBrush,
                    36.dp,
                    36.dp,
                    CircleShape
                )

                SkeletonBlock(
                    shimmerBrush,
                    75.dp,
                    18.dp
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SkeletonBlock(shimmerBrush, 125.dp, 23.dp)
                SkeletonBlock(shimmerBrush, 95.dp, 16.dp)
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape)
                    .background(colors.base)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.38f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(shimmerBrush)
                )
            }
        }
    }
}

@Composable
private fun ConnectedAccountsSkeleton(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    compact: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonBlock(shimmerBrush, 190.dp, 28.dp)

            SkeletonBlock(
                shimmerBrush,
                90.dp,
                31.dp,
                RoundedCornerShape(30.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            repeat(2) {
                AccountSkeletonCard(
                    shimmerBrush = shimmerBrush,
                    colors = colors,
                    modifier = Modifier.weight(1f),
                    compact = compact
                )
            }
        }
    }
}

@Composable
private fun AccountSkeletonCard(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    modifier: Modifier,
    compact: Boolean
) {
    Surface(
        modifier = modifier.height(if (compact) 58.dp else 64.dp),
        shape = RoundedCornerShape(40.dp),
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            colors.base.copy(alpha = 0.7f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SkeletonBlock(
                shimmerBrush,
                38.dp,
                38.dp,
                CircleShape
            )

            Column(
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                SkeletonBlock(shimmerBrush, 75.dp, 13.dp)
                SkeletonBlock(shimmerBrush, 105.dp, 16.dp)
            }
        }
    }
}

@Composable
private fun TourSkeleton(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    compact: Boolean
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (compact) 55.dp else 61.dp),
        shape = RoundedCornerShape(50.dp),
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            colors.accent.copy(alpha = 0.65f)
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 13.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            SkeletonBlock(
                shimmerBrush,
                36.dp,
                36.dp,
                CircleShape
            )

            SkeletonBlock(shimmerBrush, 155.dp, 19.dp)

            Spacer(Modifier.weight(1f))

            SkeletonBlock(shimmerBrush, 75.dp, 18.dp)
            SkeletonBlock(shimmerBrush, 8.dp, 13.dp)
        }
    }
}

@Composable
private fun RecentContentSkeleton(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    compact: Boolean
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(if (compact) 10.dp else 13.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SkeletonBlock(shimmerBrush, 160.dp, 29.dp)

            SkeletonBlock(
                shimmerBrush,
                78.dp,
                32.dp,
                RoundedCornerShape(30.dp)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(25.dp),
            color = colors.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                colors.base.copy(alpha = 0.6f)
            )
        ) {
            Column(
                modifier = Modifier.padding(
                    horizontal = 17.dp,
                    vertical = 16.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SkeletonBlock(shimmerBrush, 185.dp, 22.dp)

                    SkeletonBlock(
                        shimmerBrush,
                        88.dp,
                        34.dp,
                        RoundedCornerShape(14.dp)
                    )
                }

                SkeletonBlock(shimmerBrush, 245.dp, 18.dp)
                SkeletonBlock(shimmerBrush, 180.dp, 15.dp)
            }
        }
    }
}

@Composable
private fun BottomNavigationSkeleton(
    shimmerBrush: Brush,
    colors: SkeletonColors,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(
                start = 14.dp,
                end = 14.dp,
                top = 6.dp,
                bottom = 14.dp
            ),
        shape = RoundedCornerShape(28.dp),
        color = colors.surface,
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            colors.base.copy(alpha = 0.7f)
        ),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = 9.dp,
                    vertical = 9.dp
                ),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(5) { index ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(59.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(
                            if (index == 0) {
                                colors.accent.copy(alpha = 0.16f)
                            } else {
                                Color.Transparent
                            }
                        )
                        .padding(vertical = 5.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SkeletonBlock(
                        shimmerBrush,
                        25.dp,
                        25.dp,
                        CircleShape
                    )

                    SkeletonBlock(
                        shimmerBrush,
                        when (index) {
                            0 -> 43.dp
                            1 -> 48.dp
                            2 -> 45.dp
                            3 -> 55.dp
                            else -> 48.dp
                        },
                        11.dp,
                        RoundedCornerShape(8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SkeletonBlock(
    shimmerBrush: Brush,
    width: Dp,
    height: Dp,
    shape: Shape = RoundedCornerShape(10.dp)
) {
    Box(
        modifier = Modifier
            .size(width = width, height = height)
            .clip(shape)
            .background(shimmerBrush)
    )
}
