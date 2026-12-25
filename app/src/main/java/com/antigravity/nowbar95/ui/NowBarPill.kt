package com.antigravity.nowbar95.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.nowbar95.state.LiveActivityType
import com.antigravity.nowbar95.state.LiveNotificationItem
import com.antigravity.nowbar95.state.NowBarController
import com.antigravity.nowbar95.state.NowBarUiState
import com.antigravity.nowbar95.state.PillStackEntry
import com.antigravity.nowbar95.state.formatSeconds
import com.antigravity.nowbar95.state.formatStopwatch
import com.antigravity.nowbar95.state.formatStopwatchShort
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun OneUi95NowBarPill(
    state: NowBarUiState,
    modifier: Modifier = Modifier,
    isOverlayMode: Boolean = false,
    onCollapseRequest: (() -> Unit)? = null
) {
    val stack = state.pillStack
    val current = state.currentEntry
    val safeIndex = if (stack.isEmpty()) 0 else state.currentActivityIndex.coerceIn(0, stack.lastIndex)
    val hasMultiple = stack.size > 1 && !state.momentEffect.active && !state.isExpanded

    // Hidden mode: tiny 1-tap camera cutout handle so touches elsewhere pass through cleanly
    if (state.isPillHidden && !state.momentEffect.active) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .height(26.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xD9000000))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(999.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        NowBarController.wakeAndOpenPill(expand = true)
                    }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    Modifier
                        .size(4.dp)
                        .background(Color.White.copy(alpha = 0.35f), CircleShape)
                )
                SimulatedCameraCutout(size = 16.dp)
                Box(
                    Modifier
                        .size(4.dp)
                        .background(Color(0xFF10B981).copy(alpha = 0.65f), CircleShape)
                )
            }
        }
        return
    }

    val cornerRadius by animateDpAsState(
        targetValue = if (state.isExpanded) 28.dp else 999.dp,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
        label = "pill_corner"
    )

    val momentPulse by animateFloatAsState(
        targetValue = if (state.momentEffect.active) 1.035f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "moment_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pill_fx")
    val shimmerPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_phase"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val borderBrush = if (state.momentEffect.active) {
        val shift = shimmerPhase * 320f
        Brush.linearGradient(
            colors = listOf(
                Color(0xFF10B981),
                Color(0xFFFACC15),
                Color(0xFF22D3EE),
                Color(0xFF10B981)
            ),
            start = Offset(shift - 120f, 0f),
            end = Offset(shift + 220f, 80f)
        )
    } else {
        Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.28f),
                Color.White.copy(alpha = 0.16f),
                Color.White.copy(alpha = 0.26f)
            )
        )
    }

    val swipeThresholdPx = with(LocalDensity.current) { 28.dp.toPx() }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        if (state.momentEffect.active) {
            Box(
                modifier = Modifier
                    .widthIn(min = 240.dp, max = 330.dp)
                    .height(48.dp)
                    .scale(1.06f)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0x5510B981),
                                Color(0x55FACC15),
                                Color(0x5522D3EE)
                            )
                        ),
                        shape = RoundedCornerShape(999.dp)
                    )
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (hasMultiple) {
                val leftEntry = stack[(safeIndex - 1 + stack.size) % stack.size]
                LateralEdgeIndicator(
                    sideIsLeft = true,
                    activeIndex = safeIndex,
                    totalCount = stack.size,
                    accentColor = entryAccentColor(leftEntry)
                )
                Spacer(Modifier.width(5.dp))
            }

            Surface(
                modifier = Modifier
                    .scale(momentPulse)
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = 0.82f,
                            stiffness = Spring.StiffnessMediumLow
                        )
                    )
                    .then(
                        if (!state.isExpanded && stack.size > 1 && !state.momentEffect.active) {
                            Modifier.pointerInput(stack.size) {
                                detectHorizontalDragGestures(
                                    onDragStart = { dragAccumulated = 0f },
                                    onDragEnd = {
                                        if (dragAccumulated <= -swipeThresholdPx) {
                                            NowBarController.nextActivity()
                                        } else if (dragAccumulated >= swipeThresholdPx) {
                                            NowBarController.previousActivity()
                                        }
                                        dragAccumulated = 0f
                                    },
                                    onDragCancel = { dragAccumulated = 0f },
                                    onHorizontalDrag = { _, dragAmount ->
                                        dragAccumulated += dragAmount
                                    }
                                )
                            }
                        } else {
                            Modifier
                        }
                    )
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
                        if (state.momentEffect.active) {
                            NowBarController.dismissMomentEffect()
                        } else {
                            NowBarController.toggleExpanded()
                        }
                    },
                shape = RoundedCornerShape(cornerRadius),
                color = Color(0xFF000000),
                border = BorderStroke(if (state.momentEffect.active) 1.5.dp else 1.dp, borderBrush),
                shadowElevation = if (isOverlayMode) 14.dp else 6.dp
            ) {
                when {
                    state.momentEffect.active -> {
                        GoalMomentContent(state, wavePhase)
                    }
                    state.isExpanded && current != null -> {
                        ExpandedNowBarContent(
                            state = state,
                            current = current,
                            safeIndex = safeIndex,
                            wavePhase = wavePhase,
                            onCollapse = {
                                NowBarController.setExpanded(false)
                                onCollapseRequest?.invoke()
                            }
                        )
                    }
                    current != null -> {
                        CollapsedNowBarContent(
                            state = state,
                            current = current,
                            wavePhase = wavePhase
                        )
                    }
                    else -> {
                        EmptyCutoutPill()
                    }
                }
            }

            if (hasMultiple) {
                val rightEntry = stack[(safeIndex + 1) % stack.size]
                Spacer(Modifier.width(5.dp))
                LateralEdgeIndicator(
                    sideIsLeft = false,
                    activeIndex = safeIndex,
                    totalCount = stack.size,
                    accentColor = entryAccentColor(rightEntry)
                )
            }
        }
    }
}

private fun entryAccentColor(entry: PillStackEntry): Color = when (entry) {
    is PillStackEntry.Demo -> entry.type.accentColor
    is PillStackEntry.RealNotification -> entry.item.accentColor
}

private fun entryTitle(entry: PillStackEntry): String = when (entry) {
    is PillStackEntry.Demo -> entry.type.title
    is PillStackEntry.RealNotification -> entry.item.appName
}

private fun entryShortLabel(entry: PillStackEntry): String = when (entry) {
    is PillStackEntry.Demo -> entry.type.shortLabel
    is PillStackEntry.RealNotification -> entry.item.appName.take(8)
}

@Composable
private fun LateralEdgeIndicator(
    sideIsLeft: Boolean,
    activeIndex: Int,
    totalCount: Int,
    accentColor: Color
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height(14.dp)
                .background(accentColor.copy(alpha = 0.72f), CircleShape)
                .border(0.6.dp, Color.White.copy(alpha = 0.25f), CircleShape)
        )
        if (sideIsLeft && activeIndex > 0) {
            Box(
                modifier = Modifier
                    .size(3.5.dp)
                    .background(Color.White.copy(alpha = 0.35f), CircleShape)
            )
        } else if (!sideIsLeft && activeIndex < totalCount - 1) {
            Box(
                modifier = Modifier
                    .size(3.5.dp)
                    .background(Color.White.copy(alpha = 0.35f), CircleShape)
            )
        }
    }
}

@Composable
private fun SimulatedCameraCutout(size: Dp = 18.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .background(Color(0xFF05070B), CircleShape)
            .border(1.dp, Color(0xFF1E293B), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(size * 0.42f)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF1D4ED8).copy(alpha = 0.35f), Color(0xFF020408))
                    ),
                    CircleShape
                )
        )
    }
}

@Composable
private fun EmptyCutoutPill() {
    Row(
        modifier = Modifier
            .height(34.dp)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(Modifier.size(6.dp).background(Color.White.copy(alpha = 0.3f), CircleShape))
        SimulatedCameraCutout(18.dp)
        Text(
            text = "Sin activas",
            color = Color.White.copy(alpha = 0.55f),
            fontSize = 11.sp
        )
    }
}

@Composable
private fun CollapsedNowBarContent(
    state: NowBarUiState,
    current: PillStackEntry,
    wavePhase: Float
) {
    AnimatedContent(
        targetState = current,
        transitionSpec = {
            (slideInHorizontally { it / 2 } + fadeIn(tween(180))) togetherWith
                (slideOutHorizontally { -it / 2 } + fadeOut(tween(140)))
        },
        label = "pill_activity_swap"
    ) { entry ->
        Row(
            modifier = Modifier
                .height(36.dp)
                .widthIn(min = 166.dp, max = 224.dp)
                .padding(horizontal = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            when (entry) {
                is PillStackEntry.Demo -> CollapsedDemoWings(state, entry.type, wavePhase)
                is PillStackEntry.RealNotification -> CollapsedRealNotificationWings(entry.item, wavePhase)
            }
        }
    }
}

@Composable
private fun CollapsedDemoWings(
    state: NowBarUiState,
    activity: LiveActivityType,
    wavePhase: Float
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.widthIn(min = 48.dp)
    ) {
        when (activity) {
            LiveActivityType.STOPWATCH -> {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = "Cronómetro",
                    tint = activity.accentColor,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    Modifier
                        .size(5.dp)
                        .background(
                            if (state.stopwatchRunning) activity.accentColor else Color.Gray,
                            CircleShape
                        )
                )
            }
            LiveActivityType.MUSIC -> {
                val track = NowBarUiState.DEMO_TRACKS[state.musicTrackIndex]
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .background(
                            Brush.linearGradient(listOf(track.colorStart, track.colorEnd)),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = "Música",
                        tint = Color.White,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            LiveActivityType.RECORDER -> {
                val pulseAlpha = if (state.recorderRunning) {
                    0.55f + 0.45f * ((sin(wavePhase) + 1f) / 2f)
                } else 0.45f
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .background(Color(0xFFFF4D6D).copy(alpha = pulseAlpha), CircleShape)
                )
                Spacer(Modifier.width(5.dp))
                Icon(
                    imageVector = Icons.Rounded.Mic,
                    contentDescription = "Grabadora",
                    tint = Color(0xFFFF4D6D),
                    modifier = Modifier.size(15.dp)
                )
            }
            LiveActivityType.FLASHLIGHT -> {
                val tint by animateColorAsState(
                    if (state.flashlightOn) Color(0xFFFACC15) else Color.White.copy(alpha = 0.65f),
                    label = "torch_tint"
                )
                Icon(
                    imageVector = if (state.flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    contentDescription = "Linterna",
                    tint = tint,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }

    SimulatedCameraCutout(size = 18.dp)

    Box(
        modifier = Modifier.widthIn(min = 52.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        when (activity) {
            LiveActivityType.STOPWATCH -> {
                Text(
                    text = formatStopwatchShort(state.stopwatchElapsedMs),
                    color = Color.White,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = FontFamily.Monospace
                )
            }
            LiveActivityType.MUSIC -> {
                MiniWaveformBars(
                    barCount = 4,
                    color = Color(0xFF60A5FA),
                    phase = wavePhase,
                    isAnimating = state.musicPlaying,
                    heightDp = 14.dp
                )
            }
            LiveActivityType.RECORDER -> {
                MiniWaveformBars(
                    barCount = 5,
                    color = Color(0xFFFF4D6D),
                    phase = wavePhase,
                    isAnimating = state.recorderRunning,
                    heightDp = 14.dp
                )
            }
            LiveActivityType.FLASHLIGHT -> {
                Text(
                    text = if (state.flashlightOn) "ON" else "OFF",
                    color = if (state.flashlightOn) Color(0xFFFACC15) else Color.White.copy(alpha = 0.55f),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun CollapsedRealNotificationWings(
    item: LiveNotificationItem,
    wavePhase: Float
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.widthIn(min = 52.dp, max = 72.dp)
    ) {
        Icon(
            imageVector = if (item.isMedia) Icons.Rounded.MusicNote else Icons.Rounded.Notifications,
            contentDescription = item.appName,
            tint = item.accentColor,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = item.appName.take(6),
            color = Color.White.copy(alpha = 0.85f),
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }

    SimulatedCameraCutout(size = 18.dp)

    Box(
        modifier = Modifier.widthIn(min = 52.dp, max = 76.dp),
        contentAlignment = Alignment.CenterEnd
    ) {
        if (item.isMedia) {
            MiniWaveformBars(
                barCount = 4,
                color = item.accentColor,
                phase = wavePhase,
                isAnimating = true,
                heightDp = 14.dp
            )
        } else {
            Text(
                text = if (item.isOngoing) "VIVO" else "NUEVA",
                color = item.accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GoalMomentContent(state: NowBarUiState, wavePhase: Float) {
    val g = state.momentEffect
    Row(
        modifier = Modifier
            .height(44.dp)
            .widthIn(min = 250.dp, max = 330.dp)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.SportsSoccer,
                contentDescription = "Gol",
                tint = Color(0xFFFACC15),
                modifier = Modifier
                    .size(20.dp)
                    .scale(0.95f + 0.12f * ((sin(wavePhase * 1.5f) + 1f) / 2f))
            )
            Spacer(Modifier.width(7.dp))
            Column {
                Text(
                    text = g.scorer,
                    color = Color(0xFF34D399),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
                Text(
                    text = "${g.homeTeam} ${g.homeScore} - ${g.awayScore} ${g.awayTeam} · ${g.minute}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Spacer(Modifier.width(10.dp))
        SimulatedCameraCutout(size = 16.dp)
        Spacer(Modifier.width(10.dp))

        Box(
            modifier = Modifier
                .background(Color(0x3310B981), RoundedCornerShape(999.dp))
                .border(1.dp, Color(0x8834D399), RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp)
        ) {
            Text(
                text = "MOMENT",
                color = Color(0xFF6EE7B7),
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp
            )
        }
    }
}

@Composable
private fun ExpandedNowBarContent(
    state: NowBarUiState,
    current: PillStackEntry,
    safeIndex: Int,
    wavePhase: Float,
    onCollapse: () -> Unit
) {
    val stack = state.pillStack
    Column(
        modifier = Modifier
            .widthIn(min = 296.dp, max = 342.dp)
            .padding(start = 14.dp, end = 14.dp, top = 10.dp, bottom = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(8.dp)
                        .background(entryAccentColor(current), CircleShape)
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = entryTitle(current),
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            SimulatedCameraCutout(size = 16.dp)

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VisibilityOff,
                    contentDescription = "Ocultar píldora",
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable { NowBarController.hidePill() }
                        .padding(4.dp)
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Contraer",
                    tint = Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .clickable { onCollapse() }
                        .padding(2.dp)
                )
            }
        }

        if (stack.size > 1) {
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                stack.forEachIndexed { idx, entry ->
                    val selected = idx == safeIndex
                    val accent = entryAccentColor(entry)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(
                                if (selected) accent.copy(alpha = 0.22f)
                                else Color.White.copy(alpha = 0.07f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) accent.copy(alpha = 0.75f)
                                else Color.Transparent,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { NowBarController.selectStackIndex(idx) }
                            .padding(horizontal = 11.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = entryShortLabel(entry),
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.6f),
                            fontSize = 10.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        when (current) {
            is PillStackEntry.Demo -> when (current.type) {
                LiveActivityType.STOPWATCH -> ExpandedStopwatch(state)
                LiveActivityType.MUSIC -> ExpandedMusic(state)
                LiveActivityType.RECORDER -> ExpandedRecorder(state, wavePhase)
                LiveActivityType.FLASHLIGHT -> ExpandedFlashlight(state)
            }
            is PillStackEntry.RealNotification -> ExpandedRealNotification(current.item, wavePhase, onCollapse)
        }
    }
}

@Composable
private fun ExpandedRealNotification(
    item: LiveNotificationItem,
    wavePhase: Float,
    onCollapse: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(item.accentColor.copy(alpha = 0.18f), RoundedCornerShape(14.dp))
                    .border(1.dp, item.accentColor.copy(alpha = 0.5f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (item.isMedia) Icons.Rounded.MusicNote else Icons.Rounded.Notifications,
                    contentDescription = null,
                    tint = item.accentColor,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.text,
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 12.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (item.isMedia) {
            Spacer(Modifier.height(10.dp))
            MiniWaveformBars(
                barCount = 18,
                color = item.accentColor,
                phase = wavePhase,
                isAnimating = true,
                heightDp = 18.dp,
                modifier = Modifier.fillMaxWidth()
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.1f))
                    .clickable { NowBarController.removeRealNotificationByKey(item.key) },
                contentAlignment = Alignment.Center
            ) {
                Text("Ocultar", color = Color.White.copy(alpha = 0.9f), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
            if (item.contentIntent != null) {
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(item.accentColor)
                        .clickable {
                            try {
                                item.contentIntent.send()
                                onCollapse()
                            } catch (_: Exception) {
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = Color.Black,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text("Abrir", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpandedStopwatch(state: NowBarUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = if (state.stopwatchRunning) "En marcha" else "En pausa",
                color = Color(0xFFFFA96B),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            Text(
                text = formatStopwatch(state.stopwatchElapsedMs),
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PillIconButton(
                icon = Icons.Rounded.Refresh,
                contentDesc = "Reiniciar",
                containerColor = Color.White.copy(alpha = 0.12f),
                iconTint = Color.White,
                onClick = { NowBarController.resetStopwatch() }
            )
            PillIconButton(
                icon = if (state.stopwatchRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDesc = if (state.stopwatchRunning) "Pausar" else "Iniciar",
                containerColor = Color(0xFFFF8A3D),
                iconTint = Color.Black,
                onClick = { NowBarController.toggleStopwatch() }
            )
        }
    }
}

@Composable
private fun ExpandedMusic(state: NowBarUiState) {
    val track = NowBarUiState.DEMO_TRACKS[state.musicTrackIndex]
    val progress = (state.musicPositionSec.toFloat() / track.durationSec.toFloat()).coerceIn(0f, 1f)

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .background(
                        Brush.linearGradient(listOf(track.colorStart, track.colorEnd)),
                        RoundedCornerShape(14.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = track.title,
                    color = Color.White,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    color = Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LinearProgressIndicator(
            progress = { progress },
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape),
            color = Color(0xFF60A5FA),
            trackColor = Color.White.copy(alpha = 0.16f)
        )

        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = formatSeconds(state.musicPositionSec),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 10.sp
            )
            Text(
                text = formatSeconds(track.durationSec),
                color = Color.White.copy(alpha = 0.55f),
                fontSize = 10.sp
            )
        }

        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { NowBarController.previousTrack() }) {
                Icon(Icons.Rounded.SkipPrevious, contentDescription = "Anterior", tint = Color.White)
            }
            Spacer(Modifier.width(10.dp))
            PillIconButton(
                icon = if (state.musicPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                contentDesc = if (state.musicPlaying) "Pausar" else "Reproducir",
                containerColor = Color(0xFF4F8DFF),
                iconTint = Color.White,
                onClick = { NowBarController.toggleMusicPlayPause() }
            )
            Spacer(Modifier.width(10.dp))
            IconButton(onClick = { NowBarController.nextTrack() }) {
                Icon(Icons.Rounded.SkipNext, contentDescription = "Siguiente", tint = Color.White)
            }
        }
    }
}

@Composable
private fun ExpandedRecorder(state: NowBarUiState, wavePhase: Float) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(9.dp)
                        .background(
                            if (state.recorderRunning) Color(0xFFFF4D6D) else Color.Gray,
                            CircleShape
                        )
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (state.recorderRunning) "Grabando audio…" else "Grabación en pausa",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = formatSeconds(state.recorderElapsedSec),
                color = Color(0xFFFF7A93),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }

        Spacer(Modifier.height(10.dp))
        MiniWaveformBars(
            barCount = 24,
            color = Color(0xFFFF4D6D),
            phase = wavePhase,
            isAnimating = state.recorderRunning,
            heightDp = 30.dp,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable { NowBarController.resetRecorder() },
                contentAlignment = Alignment.Center
            ) {
                Text("Reiniciar", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .weight(1.3f)
                    .height(38.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(Color(0xFFFF4D6D))
                    .clickable { NowBarController.toggleRecorder() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (state.recorderRunning) "Pausar" else "Reanudar",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun ExpandedFlashlight(state: NowBarUiState) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        if (state.flashlightOn) Color(0x33FACC15) else Color.White.copy(alpha = 0.08f),
                        CircleShape
                    )
                    .border(
                        1.dp,
                        if (state.flashlightOn) Color(0xFFFACC15) else Color.White.copy(alpha = 0.2f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (state.flashlightOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                    contentDescription = "Linterna",
                    tint = if (state.flashlightOn) Color(0xFFFACC15) else Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = if (state.flashlightOn) "Linterna encendida" else "Linterna apagada",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = state.flashlightStatusMessage,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 11.sp,
                    maxLines = 2
                )
            }
        }

        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(999.dp))
                .background(if (state.flashlightOn) Color(0xFFFACC15) else Color.White.copy(alpha = 0.14f))
                .clickable { NowBarController.toggleFlashlight() }
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Text(
                text = if (state.flashlightOn) "Apagar" else "Encender",
                color = if (state.flashlightOn) Color.Black else Color.White,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun PillIconButton(
    icon: ImageVector,
    contentDesc: String,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(containerColor)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(icon, contentDescription = contentDesc, tint = iconTint, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun MiniWaveformBars(
    barCount: Int,
    color: Color,
    phase: Float,
    isAnimating: Boolean,
    heightDp: Dp,
    modifier: Modifier = Modifier
) {
    val widthDp = if (modifier == Modifier) (barCount * 5).dp else Dp.Unspecified
    Canvas(
        modifier = modifier
            .then(if (widthDp != Dp.Unspecified) Modifier.width(widthDp) else Modifier)
            .height(heightDp)
    ) {
        val step = size.width / barCount
        val barWidth = (step * 0.56f).coerceIn(2.dp.toPx(), 4.5.dp.toPx())
        for (i in 0 until barCount) {
            val normalized = if (isAnimating) {
                val wave = sin(phase + i * 0.65f)
                0.28f + 0.72f * ((wave + 1f) / 2f)
            } else {
                0.22f
            }
            val barHeight = size.height * normalized
            val x = i * step + (step - barWidth) / 2f
            val y = (size.height - barHeight) / 2f
            drawRoundRect(
                color = color.copy(alpha = if (isAnimating) 0.95f else 0.45f),
                topLeft = Offset(x, y),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
