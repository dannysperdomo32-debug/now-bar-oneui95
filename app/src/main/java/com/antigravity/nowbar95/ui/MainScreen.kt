package com.antigravity.nowbar95.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.Swipe
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.antigravity.nowbar95.state.LiveActivityType
import com.antigravity.nowbar95.state.NowBarController
import com.antigravity.nowbar95.state.NowBarUiState
import com.antigravity.nowbar95.state.formatSeconds
import com.antigravity.nowbar95.state.formatStopwatchShort

@Composable
fun MainScreen(
    hasOverlayPermission: Boolean,
    hasNotificationPermission: Boolean,
    onToggleOverlay: () -> Unit,
    onRequestOverlayPermission: () -> Unit,
    onToggleRealNotifications: (Boolean) -> Unit,
    onOpenNotificationSettings: () -> Unit
) {
    val state by NowBarController.state.collectAsState()
    val scroll = rememberScrollState()
    val stackSize = state.pillStack.size
    val safeIndex = if (stackSize == 0) 0 else state.currentActivityIndex.coerceIn(0, stackSize - 1)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF090B10))
            .statusBarsPadding()
            .verticalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Column(modifier = Modifier.padding(top = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(0xFF10B981), CircleShape)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "PROTOTIPO INTERACTIVO • ONE UI 9.5",
                    color = Color(0xFF6EE7B7),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = "Now Bar Live Pill",
                color = Color.White,
                fontSize = 27.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Vista previa y overlay flotante de prueba (sin modificar el sistema).",
                color = Color(0xFF94A3B8),
                fontSize = 12.5.sp
            )
        }

        // Simulated Phone Top Screen Frame
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF0E121B),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF06080D), Color(0xFF111827), Color(0xFF0B0F17))
                        )
                    )
                    .padding(top = 12.dp, bottom = 18.dp, start = 12.dp, end = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .padding(horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "9:41",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.SignalCellularAlt,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Icon(
                                    Icons.Rounded.Wifi,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.8f),
                                    modifier = Modifier.size(13.dp)
                                )
                                Icon(
                                    Icons.Rounded.BatteryFull,
                                    contentDescription = null,
                                    tint = Color.White.copy(alpha = 0.85f),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        OneUi95NowBarPill(state = state)
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .background(Color.White.copy(alpha = 0.06f), RoundedCornerShape(999.dp))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Swipe,
                            contentDescription = null,
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = when {
                                state.isPillHidden && !state.momentEffect.active ->
                                    "Píldora oculta · Toca la cámara superior para abrir"
                                stackSize > 1 ->
                                    "Desliza la píldora ◄ ► (${safeIndex + 1}/$stackSize) · Toca para expandir"
                                else ->
                                    "Toca la píldora para expandir controles"
                            },
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Simular gol (Moment effect)
        Button(
            onClick = { NowBarController.triggerGoalMoment() },
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF10B981),
                contentColor = Color(0xFF04140E)
            )
        ) {
            Icon(Icons.Rounded.SportsSoccer, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Simular gol (Moment effect)",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Quick 1-tap Hide/Open + Simulate Notification wake test
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (state.isPillHidden) {
                        NowBarController.wakeAndOpenPill(expand = true)
                    } else {
                        NowBarController.hidePill()
                    }
                },
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
            ) {
                Text(
                    text = if (state.isPillHidden) "Abrir píldora" else "Ocultar píldora",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = { NowBarController.simulateIncomingNotification() },
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF8B5CF6).copy(alpha = 0.6f))
            ) {
                Text(
                    text = "Simular notificación",
                    color = Color(0xFFC4B5FD),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Real Notifications Card (NotificationListenerService)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF121722),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x26A78BFA), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = Color(0xFFC4B5FD),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Notificaciones reales",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (state.realNotificationsEnabled) {
                                    "En memoria: ${state.realNotifications.size} activa(s)"
                                } else {
                                    "Solo en RAM durante la sesión"
                                },
                                color = Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Switch(
                        checked = state.realNotificationsEnabled,
                        onCheckedChange = onToggleRealNotifications,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF8B5CF6)
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))

                // Clear permission status badge
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (hasNotificationPermission) Color(0x1F10B981) else Color(0x1FF59E0B),
                            RoundedCornerShape(12.dp)
                        )
                        .border(
                            1.dp,
                            if (hasNotificationPermission) Color(0x4D10B981) else Color(0x4DF59E0B),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(
                                    if (hasNotificationPermission) Color(0xFF10B981) else Color(0xFFF59E0B),
                                    CircleShape
                                )
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (hasNotificationPermission) {
                                "Acceso a notificaciones: Activo"
                            } else {
                                "Acceso a notificaciones: Inactivo"
                            },
                            color = if (hasNotificationPermission) Color(0xFF6EE7B7) else Color(0xFFFCD34D),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (state.realNotifications.isNotEmpty()) {
                        Text(
                            text = "Limpiar",
                            color = Color(0xFF93C5FD),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable { NowBarController.clearRealNotifications() }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Auto-hide when there are no real notifications
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.04f))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Auto-ocultar sin notificaciones",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "Se oculta hasta recibir una notificación o tocarla",
                            color = Color(0xFF94A3B8),
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = state.autoHideWithoutNotifications,
                        onCheckedChange = { NowBarController.setAutoHideWithoutNotifications(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF10B981)
                        )
                    )
                }

                Spacer(Modifier.height(10.dp))

                OutlinedButton(
                    onClick = onOpenNotificationSettings,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Abrir Acceso a notificaciones",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Permiso sensible opcional. En Android 13+/One UI, tras instalar el APK manualmente, quizá debas habilitar \"Permitir ajustes restringidos\" en la info de la app.",
                    color = Color(0xFF7C8B9E),
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
            }
        }

        // Floating Overlay Mode Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF121722),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0x264F8DFF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Layers,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Modo flotante (Overlay)",
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = when {
                                    state.isOverlayRunning -> "Activo sobre otras apps"
                                    hasOverlayPermission -> "Listo para activar"
                                    else -> "Requiere permiso SYSTEM_ALERT_WINDOW"
                                },
                                color = if (state.isOverlayRunning) Color(0xFF34D399) else Color(0xFF94A3B8),
                                fontSize = 12.sp
                            )
                        }
                    }

                    Switch(
                        checked = state.isOverlayRunning,
                        onCheckedChange = { onToggleOverlay() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = Color(0xFF4F8DFF)
                        )
                    )
                }

                if (!hasOverlayPermission) {
                    Spacer(Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x1FFACC15))
                            .border(1.dp, Color(0x44FACC15), RoundedCornerShape(12.dp))
                            .clickable { onRequestOverlayPermission() }
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "Sin permiso de superposición: puedes probar todo aquí dentro o tocar aquí para concederlo.",
                            color = Color(0xFFFDE68A),
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }

        // Activity Toggles Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = Color(0xFF121722),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Actividades en vivo (${state.activeList.size}/4)",
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.SemiBold
                )

                ActivityToggleRow(
                    icon = Icons.Rounded.Timer,
                    type = LiveActivityType.STOPWATCH,
                    subtitle = "${formatStopwatchShort(state.stopwatchElapsedMs)} • ${if (state.stopwatchRunning) "En marcha" else "En pausa"}",
                    checked = LiveActivityType.STOPWATCH in state.enabledActivities,
                    onCheckedChange = { NowBarController.setActivityEnabled(LiveActivityType.STOPWATCH, it) }
                )

                ActivityToggleRow(
                    icon = Icons.Rounded.MusicNote,
                    type = LiveActivityType.MUSIC,
                    subtitle = "${NowBarUiState.DEMO_TRACKS[state.musicTrackIndex].title} • ${if (state.musicPlaying) "Reproduciendo" else "Pausada"}",
                    checked = LiveActivityType.MUSIC in state.enabledActivities,
                    onCheckedChange = { NowBarController.setActivityEnabled(LiveActivityType.MUSIC, it) }
                )

                ActivityToggleRow(
                    icon = Icons.Rounded.Mic,
                    type = LiveActivityType.RECORDER,
                    subtitle = "${formatSeconds(state.recorderElapsedSec)} • ${if (state.recorderRunning) "Grabando" else "En pausa"}",
                    checked = LiveActivityType.RECORDER in state.enabledActivities,
                    onCheckedChange = { NowBarController.setActivityEnabled(LiveActivityType.RECORDER, it) }
                )

                ActivityToggleRow(
                    icon = Icons.Rounded.FlashlightOn,
                    type = LiveActivityType.FLASHLIGHT,
                    subtitle = state.flashlightStatusMessage,
                    checked = LiveActivityType.FLASHLIGHT in state.enabledActivities,
                    onCheckedChange = { NowBarController.setActivityEnabled(LiveActivityType.FLASHLIGHT, it) }
                )
            }
        }

        // Disclaimer
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF0E131E),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = Color(0xFF64748B),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Aviso: esta app es un simulador y overlay de prueba en Jetpack Compose. No reemplaza ni modifica la Now Bar nativa del sistema Samsung One UI.",
                    color = Color(0xFF8B99AE),
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun ActivityToggleRow(
    icon: ImageVector,
    type: LiveActivityType,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.04f))
            .clickable {
                if (checked) NowBarController.selectActivity(type)
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .background(type.accentColor.copy(alpha = 0.16f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = type.accentColor, modifier = Modifier.size(19.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column {
                Text(
                    text = type.title,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = Color(0xFF94A3B8),
                    fontSize = 11.5.sp,
                    maxLines = 1
                )
            }
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = type.accentColor
            )
        )
    }
}
