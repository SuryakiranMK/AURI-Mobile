package com.metrolist.shared.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.metrolist.shared.generated.resources.Res
import com.metrolist.shared.generated.resources.playing_from
import com.metrolist.shared.generated.resources.save
import com.metrolist.shared.ui.navigation.NavigationBackHandler
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import kotlin.math.roundToInt

private enum class QueueStage { Player, Preview, Queue }

// Collapse the measured slot and fade its contents together as the handle moves.
private fun Modifier.reveal(fraction: Float): Modifier =
    clipToBounds().alpha(fraction).layout { measurable, constraints ->
        val child = measurable.measure(constraints.copy(minHeight = 0))
        layout(child.width, (child.height * fraction).roundToInt()) { child.place(0, 0) }
    }

@Composable
internal fun PlayerQueueTransition(
    queueName: String,
    backEnabled: Boolean,
    onSaveQueue: () -> Unit,
    header: @Composable () -> Unit,
    artwork: @Composable (Modifier) -> Unit,
    metadata: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    transport: @Composable () -> Unit,
    compactControls: @Composable () -> Unit,
    queue: @Composable (collapse: () -> Unit) -> Unit,
) {
    val state =
        rememberSaveable(saver = AnchoredDraggableState.Saver()) {
            AnchoredDraggableState(QueueStage.Player)
        }
    val scope = rememberCoroutineScope()
    val goTo: (QueueStage) -> Unit = { stage -> scope.launch { state.animateTo(stage) } }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val availableHeight =
            maxHeight - WindowInsets.statusBars.asPaddingValues().calculateTopPadding() -
                WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val compactHeight = minOf(64.dp, availableHeight * 0.20f)
        val peek = minOf(58.dp, availableHeight * 0.20f)
        val travel = (availableHeight - compactHeight - peek).coerceAtLeast(1.dp)
        val travelPx = with(density) { travel.toPx() }
        val anchors =
            remember(travelPx) {
                DraggableAnchors {
                    QueueStage.Player at 0f
                    QueueStage.Preview at -travelPx * 0.45f
                    QueueStage.Queue at -travelPx
                }
            }
        SideEffect { if (state.anchors != anchors) state.updateAnchors(anchors, state.targetValue) }
        val progress = (-(state.offset.takeIf { it.isFinite() } ?: 0f) / travelPx).coerceIn(0f, 1f)
        val first = (progress / 0.45f).coerceIn(0f, 1f)
        val second = ((progress - 0.45f) / 0.55f).coerceIn(0f, 1f)
        val stepDown = { goTo(if (progress > 0.46f) QueueStage.Preview else QueueStage.Player) }
        NavigationBackHandler(enabled = backEnabled && progress > 0f) { stepDown() }
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = progress * 0.42f)))
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth().height(availableHeight - peek - travel * progress).clipToBounds()) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .padding(bottom = lerp(14.dp, 0.dp, second)),
                ) {
                    if (second < 1f) Box(Modifier.reveal(1f - second)) { header() }
                    BoxWithConstraints(
                        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = lerp(20.dp, 12.dp, second)),
                        contentAlignment = BiasAlignment(-second, 0f),
                    ) {
                        val side = lerp(minOf(maxWidth, maxHeight), minOf(48.dp, maxHeight), second)
                        artwork(Modifier.size(side))
                    }
                    if (second < 1f) {
                        Box(Modifier.reveal(1f - second).padding(bottom = lerp(10.dp, 0.dp, first))) { metadata() }
                        if (first < 1f) Box(Modifier.reveal(1f - first)) { actions() }
                        Box(Modifier.reveal(1f - second)) { transport() }
                    }
                }
                if (second > 0.8f) {
                    Box(
                        Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth()
                            .padding(start = 68.dp)
                            .alpha(((second - 0.8f) / 0.2f).coerceIn(0f, 1f)),
                    ) { compactControls() }
                }
            }
            Column(Modifier.fillMaxWidth().weight(1f)) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(peek)
                            .anchoredDraggable(state, Orientation.Vertical)
                            .clickable(role = Role.Button) {
                                goTo(
                                    when (state.settledValue) {
                                        QueueStage.Player -> QueueStage.Preview
                                        QueueStage.Preview -> QueueStage.Queue
                                        QueueStage.Queue -> QueueStage.Preview
                                    },
                                )
                            },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Spacer(Modifier.size(36.dp, 4.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.55f)))
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Column(if (first > 0.5f) Modifier.weight(1f) else Modifier) {
                            if (first > 0.5f) {
                                Text(
                                    stringResource(Res.string.playing_from),
                                    color = Color.White.copy(alpha = 0.7f),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                )
                            }
                            Text(
                                queueName,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (first > 0.5f) {
                            TextButton(onClick = onSaveQueue) { Text(stringResource(Res.string.save), color = Color.White) }
                        }
                    }
                }
                if (progress > 0f) queue(stepDown)
            }
        }
    }
}
