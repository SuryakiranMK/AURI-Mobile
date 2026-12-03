/**
 * Metrolist Project (C) 2026
 * Licensed under GPL-3.0 | See git history for contributors
 */

package com.metrolist.shared.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.mute
import com.metrolist.shared.generated.resources.pause
import com.metrolist.shared.generated.resources.play
import com.metrolist.shared.generated.resources.unmute
import com.metrolist.shared.ui.icons.MetrolistIcons
import com.metrolist.shared.ui.tv.tvFocusHighlight
import org.jetbrains.compose.resources.stringResource

@Composable
fun RotatingVinylDisk(
    isPlaying: Boolean,
    isLoading: Boolean,
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
    isListenTogetherGuest: Boolean = false,
    isMuted: Boolean = false,
    diameter: Dp = 44.dp,
    labelDiameter: Dp = (diameter.value * 0.54f).dp,
    nextThumbnailUrl: String? = null,
    artworkCrossfadeProgress: () -> Float = { 1f },
    onClick: (() -> Unit)? = null,
) {
    val actionLabel =
        stringResource(
            when {
                isListenTogetherGuest && isMuted -> Res.string.unmute
                isListenTogetherGuest -> Res.string.mute
                isPlaying -> Res.string.pause
                else -> Res.string.play
            },
        )

    var rotationAngle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(isPlaying && !isLoading) {
        if (isPlaying && !isLoading) {
            var lastTime = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    val dt = (now - lastTime) / 1_000_000_000f
                    lastTime = now
                    rotationAngle = (rotationAngle + dt * 60f) % 360f
                }
            }
        }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier =
            modifier
                .size(diameter)
                .testTag("mini_player_play")
                .tvFocusHighlight(CircleShape, scale = 1.08f, borderWidth = 4.dp)
                .semantics { contentDescription = actionLabel }
                .then(
                    if (onClick != null) {
                        Modifier.clickable(role = Role.Button, onClick = onClick)
                    } else {
                        Modifier
                    },
                ),
    ) {
        // Rotating Vinyl Disk
        Box(
            contentAlignment = Alignment.Center,
            modifier =
                Modifier
                    .size(diameter)
                    .graphicsLayer { rotationZ = rotationAngle }
                    .clip(CircleShape)
                    .drawBehind {
                        // Deep vinyl black background
                        drawCircle(color = Color(0xFF101012))

                        // Conic / sweep specular sheen representing light reflection across vinyl grooves
                        val sheenBrush =
                            Brush.sweepGradient(
                                0.00f to Color(0xFF101012),
                                0.22f to Color(0x30FFFFFF),
                                0.45f to Color(0xFF101012),
                                0.72f to Color(0x30FFFFFF),
                                1.00f to Color(0xFF101012),
                            )
                        drawCircle(brush = sheenBrush)

                        val centerOffset = Offset(size.width / 2f, size.height / 2f)
                        val maxRadius = size.minDimension / 2f

                        // Concentric vinyl grooves
                        val grooveColor1 = Color(0x28FFFFFF)
                        val grooveColor2 = Color(0x18FFFFFF)
                        val grooveRatios = floatArrayOf(0.56f, 0.63f, 0.70f, 0.77f, 0.84f, 0.91f)
                        grooveRatios.forEachIndexed { i, ratio ->
                            drawCircle(
                                color = if (i % 2 == 0) grooveColor1 else grooveColor2,
                                radius = maxRadius * ratio,
                                center = centerOffset,
                                style = Stroke(width = 0.8f),
                            )
                        }

                        // Outer vinyl rim
                        drawCircle(
                            color = Color(0x40FFFFFF),
                            radius = maxRadius - 1f,
                            center = centerOffset,
                            style = Stroke(width = 1.2f),
                        )
                    },
        ) {
            // Circular center label (Album Art)
            Box(
                contentAlignment = Alignment.Center,
                modifier =
                    Modifier
                        .size(labelDiameter)
                        .clip(CircleShape)
                        .border(0.75.dp, Color(0x55FFFFFF), CircleShape),
            ) {
                CrossfadeArtwork(
                    currentUrl = thumbnailUrl,
                    nextUrl = nextThumbnailUrl,
                    progress = artworkCrossfadeProgress,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )

                // Center spindle hole
                Box(
                    modifier =
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF0A0A0A))
                            .border(0.5.dp, Color(0x88FFFFFF), CircleShape),
                )
            }
        }

        // Overlay status indicator: loading or paused/muted
        if (isLoading) {
            Box(
                modifier =
                    Modifier
                        .size(diameter)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f)),
                contentAlignment = Alignment.Center,
            ) {
                AuriLoadingIndicator(Modifier.size(24.dp), color = Color.White)
            }
        } else if (isListenTogetherGuest || !isPlaying) {
            Box(
                modifier =
                    Modifier
                        .size(diameter)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.35f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector =
                        if (isListenTogetherGuest) {
                            if (isMuted) {
                                MetrolistIcons.AutoMirrored.Filled.VolumeUp
                            } else {
                                MetrolistIcons.AutoMirrored.Filled.VolumeOff
                            }
                        } else {
                            MetrolistIcons.Outlined.PlayArrow
                        },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}
