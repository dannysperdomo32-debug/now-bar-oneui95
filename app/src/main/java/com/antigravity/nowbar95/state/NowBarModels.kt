package com.antigravity.nowbar95.state

import android.app.PendingIntent
import androidx.compose.ui.graphics.Color

enum class LiveActivityType(
    val title: String,
    val shortLabel: String,
    val accentColor: Color
) {
    STOPWATCH("Cronómetro", "Crono", Color(0xFFFF8A3D)),
    MUSIC("Música", "Música", Color(0xFF4F8DFF)),
    RECORDER("Grabadora", "Voz", Color(0xFFFF4D6D)),
    FLASHLIGHT("Linterna", "Luz", Color(0xFFFACC15))
}

/**
 * Ephemeral in-memory representation of a real Android notification or media session.
 * Never persisted to disk.
 */
data class LiveNotificationItem(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val isMedia: Boolean,
    val isOngoing: Boolean,
    val postedAt: Long,
    val contentIntent: PendingIntent? = null
) {
    val accentColor: Color
        get() = when {
            isMedia -> Color(0xFF38BDF8)
            isOngoing -> Color(0xFF34D399)
            else -> Color(0xFFA78BFA)
        }

    val fingerprint: String
        get() = "$packageName|${title.trim().lowercase()}|${text.trim().lowercase()}"
}

sealed class PillStackEntry {
    data class Demo(val type: LiveActivityType) : PillStackEntry()
    data class RealNotification(val item: LiveNotificationItem) : PillStackEntry()
}

data class DemoTrack(
    val title: String,
    val artist: String,
    val durationSec: Int,
    val colorStart: Color,
    val colorEnd: Color
)

data class GoalMomentState(
    val active: Boolean = false,
    val homeTeam: String = "COL",
    val awayTeam: String = "ARG",
    val homeScore: Int = 2,
    val awayScore: Int = 1,
    val minute: String = "89'",
    val scorer: String = "¡GOL de Colombia!"
)

data class NowBarUiState(
    val enabledActivities: Set<LiveActivityType> = setOf(
        LiveActivityType.STOPWATCH,
        LiveActivityType.MUSIC,
        LiveActivityType.RECORDER,
        LiveActivityType.FLASHLIGHT
    ),
    val realNotificationsEnabled: Boolean = false,
    val realNotificationPermissionGranted: Boolean = false,
    val realNotifications: List<LiveNotificationItem> = emptyList(),

    val currentActivityIndex: Int = 0,
    val isExpanded: Boolean = false,
    val isPillHidden: Boolean = false,
    val autoHideWithoutNotifications: Boolean = false,
    val isOverlayRunning: Boolean = false,

    // Cronómetro
    val stopwatchRunning: Boolean = true,
    val stopwatchElapsedMs: Long = 124_300L,

    // Música
    val musicTrackIndex: Int = 0,
    val musicPlaying: Boolean = true,
    val musicPositionSec: Int = 78,

    // Grabadora de voz
    val recorderRunning: Boolean = true,
    val recorderElapsedSec: Int = 43,

    // Linterna
    val flashlightOn: Boolean = false,
    val flashlightHardwareAvailable: Boolean = true,
    val flashlightStatusMessage: String = "Listo vía CameraManager",

    // Moment effect (gol simulado)
    val momentEffect: GoalMomentState = GoalMomentState(),
    val lastGoalCount: Int = 0
) {
    val activeList: List<LiveActivityType>
        get() = LiveActivityType.entries.filter { it in enabledActivities }

    val pillStack: List<PillStackEntry>
        get() = buildList {
            activeList.forEach { add(PillStackEntry.Demo(it)) }
            if (realNotificationsEnabled) {
                realNotifications.forEach { add(PillStackEntry.RealNotification(it)) }
            }
        }

    val currentEntry: PillStackEntry?
        get() {
            val stack = pillStack
            if (stack.isEmpty()) return null
            return stack[currentActivityIndex.coerceIn(0, stack.lastIndex)]
        }

    companion object {
        val DEMO_TRACKS = listOf(
            DemoTrack(
                title = "Midnight Pulse",
                artist = "Galaxy Sessions",
                durationSec = 214,
                colorStart = Color(0xFF2563EB),
                colorEnd = Color(0xFF7C3AED)
            ),
            DemoTrack(
                title = "Horizonte Azul",
                artist = "Café Neon",
                durationSec = 198,
                colorStart = Color(0xFF0891B2),
                colorEnd = Color(0xFF4F46E5)
            ),
            DemoTrack(
                title = "Brisa Nocturna",
                artist = "Synthwave CO",
                durationSec = 242,
                colorStart = Color(0xFFDB2777),
                colorEnd = Color(0xFF6366F1)
            )
        )
    }
}

fun formatStopwatch(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    val tenths = (ms % 1000L) / 100L
    return String.format("%02d:%02d.%d", mins, secs, tenths)
}

fun formatStopwatchShort(ms: Long): String {
    val totalSec = ms / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%02d:%02d", mins, secs)
}

fun formatSeconds(sec: Int): String {
    val m = (sec.coerceAtLeast(0)) / 60
    val s = (sec.coerceAtLeast(0)) % 60
    return String.format("%02d:%02d", m, s)
}
