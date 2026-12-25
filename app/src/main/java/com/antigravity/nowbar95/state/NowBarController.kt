package com.antigravity.nowbar95.state

import android.content.Context
import com.antigravity.nowbar95.hardware.TorchController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

object NowBarController {

    private const val MAX_REAL_NOTIFICATIONS = 6

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(NowBarUiState())
    val state: StateFlow<NowBarUiState> = _state.asStateFlow()

    private var torchController: TorchController? = null
    private var tickerStarted = false
    private var momentJob: Job? = null
    private var secondAccumulatorMs = 0L

    fun init(context: Context) {
        if (torchController == null) {
            val appCtx = context.applicationContext
            torchController = TorchController(appCtx) { enabled, available, message ->
                _state.update {
                    it.copy(
                        flashlightOn = enabled,
                        flashlightHardwareAvailable = available,
                        flashlightStatusMessage = message
                    )
                }
            }
            val hasTorch = torchController?.hasHardwareTorch() == true
            _state.update {
                it.copy(
                    flashlightHardwareAvailable = hasTorch,
                    flashlightStatusMessage = if (hasTorch) "Listo vía CameraManager" else "Sin flash físico (modo simulado)"
                )
            }
        }
        startTickerIfNeeded()
    }

    private fun startTickerIfNeeded() {
        if (tickerStarted) return
        tickerStarted = true
        scope.launch {
            while (true) {
                delay(100L)
                secondAccumulatorMs += 100L
                val tickSecond = secondAccumulatorMs >= 1000L
                if (tickSecond) secondAccumulatorMs = 0L

                _state.update { s ->
                    val swActive = LiveActivityType.STOPWATCH in s.enabledActivities && s.stopwatchRunning
                    val musicActive = LiveActivityType.MUSIC in s.enabledActivities && s.musicPlaying
                    val recActive = LiveActivityType.RECORDER in s.enabledActivities && s.recorderRunning

                    var newMusicPos = s.musicPositionSec
                    var newTrackIdx = s.musicTrackIndex
                    if (tickSecond && musicActive) {
                        val dur = NowBarUiState.DEMO_TRACKS[s.musicTrackIndex].durationSec
                        if (newMusicPos + 1 >= dur) {
                            newMusicPos = 0
                            newTrackIdx = (s.musicTrackIndex + 1) % NowBarUiState.DEMO_TRACKS.size
                        } else {
                            newMusicPos += 1
                        }
                    }

                    s.copy(
                        stopwatchElapsedMs = if (swActive) s.stopwatchElapsedMs + 100L else s.stopwatchElapsedMs,
                        musicPositionSec = newMusicPos,
                        musicTrackIndex = newTrackIdx,
                        recorderElapsedSec = if (tickSecond && recActive) s.recorderElapsedSec + 1 else s.recorderElapsedSec
                    )
                }
            }
        }
    }

    fun setOverlayRunning(running: Boolean) {
        _state.update { it.copy(isOverlayRunning = running) }
    }

    fun setNotificationPermissionGranted(granted: Boolean) {
        _state.update {
            if (!granted) {
                it.copy(
                    realNotificationPermissionGranted = false,
                    realNotifications = emptyList(),
                    currentActivityIndex = clampIndex(it.currentActivityIndex, it.activeList.size)
                )
            } else {
                it.copy(realNotificationPermissionGranted = true)
            }
        }
    }

    fun setRealNotificationsEnabled(enabled: Boolean) {
        _state.update { s ->
            val newList = if (enabled) s.realNotifications else emptyList()
            val newStackSize = s.activeList.size + (if (enabled) newList.size else 0)
            s.copy(
                realNotificationsEnabled = enabled,
                realNotifications = newList,
                currentActivityIndex = clampIndex(s.currentActivityIndex, newStackSize),
                isExpanded = if (newStackSize == 0) false else s.isExpanded
            )
        }
    }

    /**
     * Replaces/updates the in-memory real notification list with deduplication and priority
     * ordering (media notifications first, then ongoing, then newest).
     * Never writes any text to disk.
     */
    fun upsertRealNotification(item: LiveNotificationItem) {
        _state.update { s ->
            if (!s.realNotificationsEnabled) return@update s
            val filtered = s.realNotifications.filterNot {
                it.key == item.key || it.fingerprint == item.fingerprint
            }
            val merged = (listOf(item) + filtered)
                .sortedWith(
                    compareByDescending<LiveNotificationItem> { it.isMedia }
                        .thenByDescending { it.isOngoing }
                        .thenByDescending { it.postedAt }
                )
                .take(MAX_REAL_NOTIFICATIONS)
            val newStackSize = s.activeList.size + merged.size
            s.copy(
                realNotifications = merged,
                currentActivityIndex = clampIndex(s.currentActivityIndex, newStackSize)
            )
        }
    }

    fun replaceRealNotifications(items: List<LiveNotificationItem>) {
        _state.update { s ->
            if (!s.realNotificationsEnabled) return@update s
            val deduped = items
                .distinctBy { it.fingerprint }
                .sortedWith(
                    compareByDescending<LiveNotificationItem> { it.isMedia }
                        .thenByDescending { it.isOngoing }
                        .thenByDescending { it.postedAt }
                )
                .take(MAX_REAL_NOTIFICATIONS)
            val newStackSize = s.activeList.size + deduped.size
            s.copy(
                realNotifications = deduped,
                currentActivityIndex = clampIndex(s.currentActivityIndex, newStackSize)
            )
        }
    }

    fun removeRealNotificationByKey(key: String) {
        _state.update { s ->
            val updated = s.realNotifications.filterNot { it.key == key }
            if (updated.size == s.realNotifications.size) return@update s
            val newStackSize = s.activeList.size + (if (s.realNotificationsEnabled) updated.size else 0)
            s.copy(
                realNotifications = updated,
                currentActivityIndex = clampIndex(s.currentActivityIndex, newStackSize),
                isExpanded = if (newStackSize == 0) false else s.isExpanded
            )
        }
    }

    fun clearRealNotifications() {
        _state.update { s ->
            s.copy(
                realNotifications = emptyList(),
                currentActivityIndex = clampIndex(s.currentActivityIndex, s.activeList.size)
            )
        }
    }

    fun toggleExpanded() {
        _state.update {
            if (it.momentEffect.active) {
                it.copy(momentEffect = it.momentEffect.copy(active = false))
            } else if (it.pillStack.isEmpty()) {
                it
            } else {
                it.copy(isExpanded = !it.isExpanded)
            }
        }
    }

    fun setExpanded(expanded: Boolean) {
        _state.update { it.copy(isExpanded = expanded) }
    }

    fun nextActivity() {
        _state.update { s ->
            val stack = s.pillStack
            if (stack.size <= 1) return@update s
            s.copy(currentActivityIndex = (s.currentActivityIndex + 1) % stack.size)
        }
    }

    fun previousActivity() {
        _state.update { s ->
            val stack = s.pillStack
            if (stack.size <= 1) return@update s
            s.copy(currentActivityIndex = (s.currentActivityIndex - 1 + stack.size) % stack.size)
        }
    }

    fun selectActivity(type: LiveActivityType) {
        _state.update { s ->
            val idx = s.pillStack.indexOfFirst { it is PillStackEntry.Demo && it.type == type }
            if (idx >= 0) s.copy(currentActivityIndex = idx) else s
        }
    }

    fun selectStackIndex(index: Int) {
        _state.update { s ->
            s.copy(currentActivityIndex = clampIndex(index, s.pillStack.size))
        }
    }

    fun setActivityEnabled(type: LiveActivityType, enabled: Boolean) {
        _state.update { s ->
            val updated = if (enabled) s.enabledActivities + type else s.enabledActivities - type
            val newActiveCount = LiveActivityType.entries.count { it in updated }
            val newStackSize = newActiveCount + (if (s.realNotificationsEnabled) s.realNotifications.size else 0)
            s.copy(
                enabledActivities = updated,
                currentActivityIndex = clampIndex(s.currentActivityIndex, newStackSize),
                isExpanded = if (newStackSize == 0) false else s.isExpanded
            )
        }
        if (!enabled && type == LiveActivityType.FLASHLIGHT && _state.value.flashlightOn) {
            toggleFlashlight()
        }
    }

    // Stopwatch controls
    fun toggleStopwatch() {
        _state.update { it.copy(stopwatchRunning = !it.stopwatchRunning) }
    }

    fun resetStopwatch() {
        _state.update { it.copy(stopwatchRunning = false, stopwatchElapsedMs = 0L) }
    }

    // Music controls
    fun toggleMusicPlayPause() {
        _state.update { it.copy(musicPlaying = !it.musicPlaying) }
    }

    fun nextTrack() {
        _state.update {
            it.copy(
                musicTrackIndex = (it.musicTrackIndex + 1) % NowBarUiState.DEMO_TRACKS.size,
                musicPositionSec = 0,
                musicPlaying = true
            )
        }
    }

    fun previousTrack() {
        _state.update {
            val count = NowBarUiState.DEMO_TRACKS.size
            it.copy(
                musicTrackIndex = (it.musicTrackIndex - 1 + count) % count,
                musicPositionSec = 0,
                musicPlaying = true
            )
        }
    }

    // Recorder controls
    fun toggleRecorder() {
        _state.update { it.copy(recorderRunning = !it.recorderRunning) }
    }

    fun resetRecorder() {
        _state.update { it.copy(recorderRunning = false, recorderElapsedSec = 0) }
    }

    // Flashlight controls
    fun toggleFlashlight() {
        val target = !_state.value.flashlightOn
        val result = torchController?.setTorch(target)
        val message = result?.second ?: "Modo simulado"
        _state.update {
            it.copy(
                flashlightOn = target,
                flashlightStatusMessage = message
            )
        }
    }

    // Moment effect simulation
    fun triggerGoalMoment() {
        momentJob?.cancel()
        val nextCount = _state.value.lastGoalCount + 1
        val scenarios = listOf(
            GoalMomentState(true, "COL", "ARG", 2, 1, "89'", "¡GOL de Colombia!"),
            GoalMomentState(true, "COL", "BRA", 3, 2, "90+2'", "¡GOLAZO al ángulo!"),
            GoalMomentState(true, "FCB", "RMA", 2, 2, "84'", "¡Empate de último minuto!")
        )
        val picked = scenarios[(nextCount - 1) % scenarios.size]

        _state.update {
            it.copy(
                momentEffect = picked,
                lastGoalCount = nextCount,
                isExpanded = false
            )
        }
        momentJob = scope.launch {
            delay(4600L)
            _state.update { it.copy(momentEffect = it.momentEffect.copy(active = false)) }
        }
    }

    fun dismissMomentEffect() {
        momentJob?.cancel()
        _state.update { it.copy(momentEffect = it.momentEffect.copy(active = false)) }
    }

    private fun clampIndex(index: Int, size: Int): Int {
        if (size <= 0) return 0
        return index.coerceIn(0, size - 1)
    }
}
