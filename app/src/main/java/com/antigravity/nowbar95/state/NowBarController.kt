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

    /**
     * Hides the pill down to the minimal 1-tap camera-cutout wake handle.
     */
    fun hidePill() {
        momentJob?.cancel()
        _state.update {
            it.copy(
                isPillHidden = true,
                isExpanded = false,
                momentEffect = it.momentEffect.copy(active = false)
            )
        }
    }

    /**
     * Wakes the pill and optionally opens (expands) it immediately in one tap.
     */
    fun wakeAndOpenPill(expand: Boolean = true) {
        _state.update {
            it.copy(
                isPillHidden = false,
                isExpanded = if (it.pillStack.isEmpty()) false else expand
            )
        }
    }

    fun setAutoHideWithoutNotifications(enabled: Boolean) {
        _state.update { s ->
            val shouldHide = enabled && s.realNotifications.isEmpty() && !s.momentEffect.active && !s.isExpanded
            s.copy(
                autoHideWithoutNotifications = enabled,
                isPillHidden = if (enabled) shouldHide else false
            )
        }
    }

    fun setNotificationPermissionGranted(granted: Boolean) {
        _state.update { s ->
            if (!granted) {
                val shouldHide = s.autoHideWithoutNotifications && !s.momentEffect.active
                s.copy(
                    realNotificationPermissionGranted = false,
                    realNotifications = emptyList(),
                    currentActivityIndex = clampIndex(s.currentActivityIndex, s.activeList.size),
                    isPillHidden = if (shouldHide) true else s.isPillHidden,
                    isExpanded = if (shouldHide) false else s.isExpanded
                )
            } else {
                s.copy(realNotificationPermissionGranted = true)
            }
        }
    }

    fun setRealNotificationsEnabled(enabled: Boolean) {
        _state.update { s ->
            val newList = if (enabled) s.realNotifications else emptyList()
            val newStackSize = s.activeList.size + (if (enabled) newList.size else 0)
            val shouldHide = s.autoHideWithoutNotifications && newList.isEmpty() && !s.momentEffect.active
            s.copy(
                realNotificationsEnabled = enabled,
                realNotifications = newList,
                currentActivityIndex = clampIndex(s.currentActivityIndex, newStackSize),
                isExpanded = if (newStackSize == 0 || shouldHide) false else s.isExpanded,
                isPillHidden = if (shouldHide) true else s.isPillHidden
            )
        }
    }

    /**
     * Inserts or updates a real notification in memory (RAM only), focuses it on the pill,
     * and wakes the pill automatically if it was hidden.
     */
    fun upsertRealNotification(item: LiveNotificationItem, focusOnWake: Boolean = true) {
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
            val newItemPos = merged.indexOfFirst { it.key == item.key || it.fingerprint == item.fingerprint }
            val targetIdx = if (focusOnWake && newItemPos >= 0) {
                s.activeList.size + newItemPos
            } else {
                clampIndex(s.currentActivityIndex, newStackSize)
            }
            s.copy(
                realNotifications = merged,
                currentActivityIndex = clampIndex(targetIdx, newStackSize),
                isPillHidden = false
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
            val shouldHide = s.autoHideWithoutNotifications && deduped.isEmpty() && !s.momentEffect.active && !s.isExpanded
            s.copy(
                realNotifications = deduped,
                currentActivityIndex = clampIndex(s.currentActivityIndex, newStackSize),
                isPillHidden = when {
                    deduped.isNotEmpty() -> false
                    shouldHide -> true
                    else -> s.isPillHidden
                }
            )
        }
    }

    fun removeRealNotificationByKey(key: String) {
        _state.update { s ->
            val updated = s.realNotifications.filterNot { it.key == key }
            if (updated.size == s.realNotifications.size) return@update s
            val newStackSize = s.activeList.size + (if (s.realNotificationsEnabled) updated.size else 0)
            val shouldHide = s.autoHideWithoutNotifications && updated.isEmpty() && !s.momentEffect.active
            s.copy(
                realNotifications = updated,
                currentActivityIndex = clampIndex(s.currentActivityIndex, newStackSize),
                isExpanded = if (newStackSize == 0 || shouldHide) false else s.isExpanded,
                isPillHidden = if (shouldHide) true else s.isPillHidden
            )
        }
    }

    fun clearRealNotifications() {
        _state.update { s ->
            val shouldHide = s.autoHideWithoutNotifications && !s.momentEffect.active
            s.copy(
                realNotifications = emptyList(),
                currentActivityIndex = clampIndex(s.currentActivityIndex, s.activeList.size),
                isExpanded = if (shouldHide) false else s.isExpanded,
                isPillHidden = if (shouldHide) true else s.isPillHidden
            )
        }
    }

    /**
     * Simulates an incoming notification strictly in memory so the user can test
     * auto-wake from hidden state even before granting Notification Access.
     */
    fun simulateIncomingNotification() {
        val sample = LiveNotificationItem(
            key = "sim_notif_${System.currentTimeMillis()}",
            packageName = "com.antigravity.nowbar95.demo",
            appName = "Mensajes",
            title = "Laura",
            text = "Ya llegué, ¿estás listo para salir?",
            isMedia = false,
            isOngoing = false,
            postedAt = System.currentTimeMillis(),
            contentIntent = null
        )
        _state.update { it.copy(realNotificationsEnabled = true) }
        upsertRealNotification(sample, focusOnWake = true)
    }

    fun toggleExpanded() {
        _state.update {
            when {
                it.isPillHidden -> it.copy(
                    isPillHidden = false,
                    isExpanded = it.pillStack.isNotEmpty()
                )
                it.momentEffect.active -> it.copy(
                    momentEffect = it.momentEffect.copy(active = false),
                    isPillHidden = if (it.autoHideWithoutNotifications && it.realNotifications.isEmpty()) true else it.isPillHidden
                )
                it.pillStack.isEmpty() -> it
                else -> it.copy(isExpanded = !it.isExpanded)
            }
        }
    }

    fun setExpanded(expanded: Boolean) {
        _state.update { s ->
            val shouldHide = !expanded && s.autoHideWithoutNotifications && s.realNotifications.isEmpty() && !s.momentEffect.active
            s.copy(
                isExpanded = expanded,
                isPillHidden = if (shouldHide) true else if (expanded) false else s.isPillHidden
            )
        }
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
            if (idx >= 0) s.copy(currentActivityIndex = idx, isPillHidden = false) else s
        }
    }

    fun selectStackIndex(index: Int) {
        _state.update { s ->
            s.copy(currentActivityIndex = clampIndex(index, s.pillStack.size), isPillHidden = false)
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

    // Moment effect simulation (always wakes the pill cleanly)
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
                isExpanded = false,
                isPillHidden = false
            )
        }
        momentJob = scope.launch {
            delay(4600L)
            _state.update { s ->
                val shouldHide = s.autoHideWithoutNotifications && s.realNotifications.isEmpty() && !s.isExpanded
                s.copy(
                    momentEffect = s.momentEffect.copy(active = false),
                    isPillHidden = if (shouldHide) true else s.isPillHidden
                )
            }
        }
    }

    fun dismissMomentEffect() {
        momentJob?.cancel()
        _state.update { s ->
            val shouldHide = s.autoHideWithoutNotifications && s.realNotifications.isEmpty() && !s.isExpanded
            s.copy(
                momentEffect = s.momentEffect.copy(active = false),
                isPillHidden = if (shouldHide) true else s.isPillHidden
            )
        }
    }

    private fun clampIndex(index: Int, size: Int): Int {
        if (size <= 0) return 0
        return index.coerceIn(0, size - 1)
    }
}
