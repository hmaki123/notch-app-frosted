package com.falcon.notch.state

import android.os.SystemClock
import com.falcon.notch.data.AppLanguage
import com.falcon.notch.data.CalibrationPreviewMode
import com.falcon.notch.data.DesignThemeSpec
import com.falcon.notch.data.GlassStyle
import com.falcon.notch.data.NotchSettings
import com.falcon.notch.data.SettingsStorage
import com.falcon.notch.data.VisibilityMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.ceil

interface MediaActionBridge {
    fun togglePlayPause()
    fun skipNext()
    fun skipPrevious()
    fun seekTo(positionMs: Long)
    fun openMediaApp()
}

interface SystemActionBridge {
    fun toggleFlashlight(): Boolean
    fun takeScreenshot()
    fun lockScreen()
    fun launchApp(packageName: String)
    fun openPendingIntent(pendingIntent: android.app.PendingIntent?, fallbackPackage: String? = null)
    fun getCurrentVolumeFraction(): Float
    fun setVolumeFraction(fraction: Float): Int
    fun getCurrentBrightnessFraction(): Float?
    fun setBrightnessFraction(fraction: Float): Int?
    fun copyTextToClipboard(text: String)
    fun requestClipboardCapture(force: Boolean = false)
    fun triggerHaptic(strong: Boolean = false)
    fun sendQuickReply(replyAction: ReplyActionData, replyText: String): Boolean
}

class IslandStateEngine(
    private val settingsStorage: SettingsStorage,
    private val scope: CoroutineScope,
    private val elapsedRealtimeProvider: () -> Long = { SystemClock.elapsedRealtime() },
    private val currentTimeProvider: () -> Long = { System.currentTimeMillis() }
) {
    private val _settings = MutableStateFlow(NotchSettings())
    val settings: StateFlow<NotchSettings> = _settings.asStateFlow()

    private val _snapshot = MutableStateFlow(IslandSnapshot())
    val snapshot: StateFlow<IslandSnapshot> = _snapshot.asStateFlow()

    private val _overlayPermissionTick = MutableStateFlow(0)
    val overlayPermissionTick: StateFlow<Int> = _overlayPermissionTick.asStateFlow()

    fun notifyOverlayPermissionChanged() {
        _overlayPermissionTick.update { it + 1 }
    }

    private val lock = Any()
    private val activeMap = linkedMapOf<String, IslandActivity>()
    private val recentNotifs = mutableListOf<IslandActivity.IncomingNotification>()
    private val transientDismissJobs = mutableMapOf<String, Job>()
    private val suppressedOngoingIds = mutableSetOf<String>()
    private var pinnedPrimaryId: String? = null

    private var pausedMusicHideJob: Job? = null
    private var postCollapseHoldJob: Job? = null
    private var expandedAutoCloseJob: Job? = null
    private var timerTickJob: Job? = null
    private var persistSettingsJob: Job? = null
    private var screenshotJob: Job? = null

    @Volatile
    private var isExpandedInteractionBusy: Boolean = false

    private data class SentQuickReplyRecord(
        val notificationKey: String,
        val packageName: String,
        val normalizedText: String,
        val expiresAtMs: Long
    )
    private val recentQuickReplies = mutableListOf<SentQuickReplyRecord>()

    private val settingsWriteGen = AtomicLong(0L)
    private var demoTrackIndex = 0

    @Volatile
    private var isScreenInteractive: Boolean = true

    @Volatile
    private var lastScreenWakeMs: Long = 0L

    @Volatile
    private var isHoldingPostCollapse: Boolean = false

    @Volatile
    var mediaBridge: MediaActionBridge? = null

    @Volatile
    var systemBridge: SystemActionBridge? = null

    @Volatile
    var notificationCancelBridge: ((String) -> Unit)? = null

    private val demoTracks = listOf(
        Triple("Midnight Glass", "Falcon Beats", 0xFF818CF8.toInt()),
        Triple("Aurora Pulse", "Liquid Synth", 0xFF38BDF8.toInt()),
        Triple("Velvet Horizon", "Night Drive", 0xFFA78BFA.toInt())
    )

    init {
        scope.launch {
            settingsStorage.settingsFlow.collectLatest { loaded ->
                val activeGen = settingsWriteGen.get()
                if (persistSettingsJob?.isActive != true && activeGen == settingsWriteGen.get()) {
                    if (_settings.value != loaded) {
                        _settings.value = loaded
                        pruneDisabledActivities(loaded)
                        recomputeState()
                    }
                }
            }
        }
    }

    fun updateSettings(transform: (NotchSettings) -> NotchSettings) {
        val curSettings = _settings.value
        val next = synchronized(lock) {
            val updated = transform(curSettings)
            if (updated == curSettings) return
            _settings.value = updated
            updated
        }
        pruneDisabledActivities(next)
        recomputeState()
        if (curSettings.autoHideSeconds != next.autoHideSeconds) {
            scheduleExpandedAutoCloseIfEligible()
        }

        val gen = settingsWriteGen.incrementAndGet()
        persistSettingsJob?.cancel()
        persistSettingsJob = scope.launch {
            delay(260L)
            if (gen == settingsWriteGen.get()) {
                settingsStorage.update { next }
            }
        }
    }

    fun resetCalibration() {
        val d = NotchSettings()
        updateSettings {
            it.copy(
                offsetX = d.offsetX,
                offsetY = d.offsetY,
                compactWidth = d.compactWidth,
                compactHeight = d.compactHeight,
                cameraGapWidth = d.cameraGapWidth,
                cameraPosition = d.cameraPosition,
                cornerRadiusPercent = d.cornerRadiusPercent,
                glassOpacity = d.glassOpacity,
                frostBlurIntensity = d.frostBlurIntensity,
                rimGlowIntensity = d.rimGlowIntensity,
                glassStyle = d.glassStyle,
                customNotchColor = d.customNotchColor,
                customRimColor = d.customRimColor,
                idleAccentColor = d.idleAccentColor,
                idleTextColor = d.idleTextColor,
                idleOpacity = d.idleOpacity,
                idleIndicatorStyle = d.idleIndicatorStyle,
                idleContentScale = d.idleContentScale,
                idleContentOffsetX = d.idleContentOffsetX,
                idleContentOffsetY = d.idleContentOffsetY,
                notifPillBgColor = d.notifPillBgColor,
                notifRimColor = d.notifRimColor,
                notifAccentColor = d.notifAccentColor,
                notifTextColor = d.notifTextColor,
                notifOpacity = d.notifOpacity,
                alertIconStyle = d.alertIconStyle,
                notifIconFrameStyle = d.notifIconFrameStyle,
                notifContentScale = d.notifContentScale,
                notifContentOffsetX = d.notifContentOffsetX,
                notifContentOffsetY = d.notifContentOffsetY,
                musicPillBgColor = d.musicPillBgColor,
                musicRimColor = d.musicRimColor,
                musicAccentColor = d.musicAccentColor,
                musicWaveColor = d.musicWaveColor,
                musicWaveOpacity = d.musicWaveOpacity,
                musicTextColor = d.musicTextColor,
                musicOpacity = d.musicOpacity,
                musicWaveStyle = d.musicWaveStyle,
                musicIconStyle = d.musicIconStyle,
                musicIconFrameStyle = d.musicIconFrameStyle,
                musicContentScale = d.musicContentScale,
                musicContentOffsetX = d.musicContentOffsetX,
                musicContentOffsetY = d.musicContentOffsetY,
                expandedCardBgColor = d.expandedCardBgColor,
                expandedCardRimColor = d.expandedCardRimColor,
                expandedCardTextColor = d.expandedCardTextColor,
                expandedCardOpacity = d.expandedCardOpacity,
                expandedIconFrameStyle = d.expandedIconFrameStyle,
                expandedContentOffsetX = d.expandedContentOffsetX,
                expandedContentOffsetY = d.expandedContentOffsetY,
                enableHaptics = d.enableHaptics,
                animationSpeedPreset = d.animationSpeedPreset,
                cameraTouchWidthDp = d.cameraTouchWidthDp,
                cameraTouchHeightDp = d.cameraTouchHeightDp,
                expandedCardStyle = d.expandedCardStyle,
                expandedWidthPercent = d.expandedWidthPercent,
                expandedHeightScale = d.expandedHeightScale,
                expandedMinHeightDp = d.expandedMinHeightDp,
                expandedCornerRadius = d.expandedCornerRadius,
                expandedShowTopBar = d.expandedShowTopBar,
                expandedShowQuickActions = d.expandedShowQuickActions,
                expandedShowArtwork = d.expandedShowArtwork,
                expandedShowSeekBar = d.expandedShowSeekBar,
                expandedShowMediaButtons = d.expandedShowMediaButtons,
                expandedShowBottomHandle = d.expandedShowBottomHandle
            )
        }
    }

    fun setServiceStatus(
        accessibilityConnected: Boolean? = null,
        notifConnected: Boolean? = null,
        overlayHostConnected: Boolean? = null
    ) {
        _snapshot.update { current ->
            current.copy(
                isAccessibilityConnected = accessibilityConnected ?: current.isAccessibilityConnected,
                isNotificationListenerConnected = notifConnected ?: current.isNotificationListenerConnected,
                isOverlayHostConnected = overlayHostConnected ?: current.isOverlayHostConnected
            )
        }
    }

    fun setCutoutBottomDp(bottomDp: Float) {
        val clamped = bottomDp.coerceIn(18f, 56f)
        _snapshot.update { cur ->
            if (cur.cutoutBottomDp == clamped) cur else cur.copy(cutoutBottomDp = clamped)
        }
    }

    fun setLandscape(landscape: Boolean) {
        var changed = false
        _snapshot.update { cur ->
            if (cur.isLandscape == landscape) cur
            else {
                changed = true
                cur.copy(isLandscape = landscape)
            }
        }
        if (changed) recomputeState()
    }

    fun setForegroundPackage(packageName: String) {
        val cfg = _settings.value
        val inGame = cfg.enableGamingMode && cfg.gamingPackages.contains(packageName)
        var shouldCollapse = false
        var changed = false
        _snapshot.update { cur ->
            if (cur.isGamingModeActive == inGame) cur
            else {
                changed = true
                shouldCollapse = inGame && cur.displayState == IslandDisplayState.EXPANDED
                cur.copy(isGamingModeActive = inGame)
            }
        }
        if (shouldCollapse) {
            collapse()
        } else if (changed) {
            recomputeState()
        }
    }

    fun setCalibrationPreview(
        enabled: Boolean,
        mode: CalibrationPreviewMode? = null,
        cardSampleKind: Int? = null
    ) {
        _snapshot.update {
            it.copy(
                isCalibrationPreview = enabled,
                calibrationPreviewMode = mode ?: it.calibrationPreviewMode,
                calibrationCardSampleKind = cardSampleKind?.coerceIn(0, 4) ?: it.calibrationCardSampleKind
            )
        }
        recomputeState()
        scheduleExpandedAutoCloseIfEligible()
    }

    fun setCalibrationPreviewMode(mode: CalibrationPreviewMode) {
        _snapshot.update {
            it.copy(
                isCalibrationPreview = true,
                calibrationPreviewMode = mode
            )
        }
        recomputeState()
    }

    fun setCalibrationCardSampleKind(kind: Int) {
        _snapshot.update {
            it.copy(
                isCalibrationPreview = true,
                calibrationCardSampleKind = kind.coerceIn(0, 4)
            )
        }
        recomputeState()
    }

    /** Saves current visual design settings into [NotchSettings.savedThemesJson]. */
    fun saveCurrentTheme(rawName: String): DesignThemeSpec {
        val current = _settings.value
        val existing = DesignThemeSpec.parseThemeListJson(current.savedThemesJson)
        val cleanName = rawName.trim().ifBlank {
            if (current.language == AppLanguage.ARABIC) "ثيمي #${existing.size + 1}" else "Theme #${existing.size + 1}"
        }
        val spec = DesignThemeSpec.captureFromSettings(cleanName, current)
        val nextList = (listOf(spec) + existing).take(24)
        val serialized = DesignThemeSpec.serializeThemeListJson(nextList)
        updateSettings { it.copy(savedThemesJson = serialized) }
        return spec
    }

    /** Applies a built-in template or user-saved theme to current NotchSettings. */
    fun applyDesignTheme(spec: DesignThemeSpec) {
        updateSettings { spec.applyTo(it) }
    }

    /** Removes a user-saved theme by id while preserving other saved themes. */
    fun deleteSavedTheme(themeId: String) {
        val current = _settings.value
        val nextList = DesignThemeSpec.parseThemeListJson(current.savedThemesJson)
            .filterNot { it.id == themeId }
        val serialized = DesignThemeSpec.serializeThemeListJson(nextList)
        updateSettings { it.copy(savedThemesJson = serialized) }
    }

    fun setKeyboardInputActive(active: Boolean) {
        _snapshot.update { cur ->
            if (cur.isKeyboardInputActive == active) cur else cur.copy(isKeyboardInputActive = active)
        }
        scheduleExpandedAutoCloseIfEligible()
    }

    fun setExpandedInteractionBusy(busy: Boolean) {
        isExpandedInteractionBusy = busy
        if (busy) {
            expandedAutoCloseJob?.cancel()
            expandedAutoCloseJob = null
        } else {
            scheduleExpandedAutoCloseIfEligible()
        }
    }

    fun noteExpandedCardInteraction() {
        scheduleExpandedAutoCloseIfEligible()
    }

    private fun scheduleExpandedAutoCloseIfEligible() {
        expandedAutoCloseJob?.cancel()
        expandedAutoCloseJob = null
        val snap = _snapshot.value
        if (snap.displayState != IslandDisplayState.EXPANDED ||
            snap.isCalibrationPreview ||
            snap.isKeyboardInputActive ||
            isExpandedInteractionBusy
        ) {
            return
        }
        val delayMs = _settings.value.autoHideSeconds.coerceIn(2, 15) * 1000L
        expandedAutoCloseJob = scope.launch {
            delay(delayMs)
            val cur = _snapshot.value
            if (cur.displayState == IslandDisplayState.EXPANDED &&
                !cur.isCalibrationPreview &&
                !cur.isKeyboardInputActive &&
                !isExpandedInteractionBusy
            ) {
                collapse()
            }
        }
    }

    fun recordQuickReplySent(notificationKey: String, packageName: String, replyText: String) {
        val cleanText = replyText.trim()
        if (cleanText.isBlank()) return
        val now = currentTimeProvider()
        synchronized(lock) {
            recentQuickReplies.removeAll { it.expiresAtMs <= now }
            recentQuickReplies.add(
                SentQuickReplyRecord(
                    notificationKey = notificationKey,
                    packageName = packageName,
                    normalizedText = cleanText,
                    expiresAtMs = now + 18_000L
                )
            )
        }
    }

    fun isQuickReplyEcho(
        notificationKey: String,
        packageName: String,
        body: String,
        lastMessageText: String
    ): Boolean {
        val now = currentTimeProvider()
        val normBody = body.trim()
        val normLast = lastMessageText.trim()
        return synchronized(lock) {
            recentQuickReplies.removeAll { it.expiresAtMs <= now }
            recentQuickReplies.any { rec ->
                rec.packageName == packageName && (
                    (notificationKey.isNotBlank() && rec.notificationKey == notificationKey &&
                        (normLast.contains(rec.normalizedText) || normBody.contains(rec.normalizedText))) ||
                        normLast.equals(rec.normalizedText, ignoreCase = true) ||
                        normBody.equals(rec.normalizedText, ignoreCase = true) ||
                        normBody.endsWith(": ${rec.normalizedText}") ||
                        normBody.endsWith("\n${rec.normalizedText}")
                    )
            }
        }
    }

    fun setGestureScrubbing(active: Boolean) {
        _snapshot.update { cur ->
            if (cur.isGestureScrubbing == active) cur else cur.copy(isGestureScrubbing = active)
        }
    }

    fun updateActivityAccent(id: String, accentColor: Int) {
        val updated = synchronized(lock) {
            val idx = recentNotifs.indexOfFirst { it.id == id }
            if (idx >= 0) {
                recentNotifs[idx] = recentNotifs[idx].copy(accentColor = accentColor)
            }
            val existing = activeMap[id] ?: return@synchronized (idx >= 0)
            val replaced = when (existing) {
                is IslandActivity.IncomingNotification -> existing.copy(accentColor = accentColor)
                is IslandActivity.MusicSession -> existing.copy(accentColor = accentColor)
                else -> return@synchronized (idx >= 0)
            }
            activeMap[id] = replaced
            true
        }
        if (id == "music") {
            _snapshot.update { cur ->
                val bg = cur.backgroundMusic
                if (bg != null) cur.copy(backgroundMusic = bg.copy(accentColor = accentColor)) else cur
            }
        }
        if (updated) recomputeState()
    }

    fun setFlashlightState(isOn: Boolean) {
        _snapshot.update { cur ->
            if (cur.isFlashlightOn == isOn) cur else cur.copy(isFlashlightOn = isOn)
        }
    }

    fun setRingerMode(mode: Int) {
        _snapshot.update { cur ->
            if (cur.ringerMode == mode) cur else cur.copy(ringerMode = mode)
        }
    }

    fun postActivity(
        activity: IslandActivity,
        autoDismissMs: Long? = null,
        bypassVisibilityFilter: Boolean = false
    ) {
        val cfg = _settings.value
        if (!cfg.masterEnabled) return
        if (!isActivityAllowedBySettings(activity, cfg, bypassVisibilityFilter)) return

        // Never pop paused/stale media while screen is off or right after wake
        if (activity is IslandActivity.MusicSession && !activity.isPlaying) {
            val sinceWake = currentTimeProvider() - lastScreenWakeMs
            if (!isScreenInteractive || sinceWake < 3500L) {
                updateBackgroundMusicOnly(activity)
                return
            }
        }

        var effectiveActivity: IslandActivity = activity
        synchronized(lock) {
            // Merge consecutive alerts from the same sender + app into a single conversation card!
            if (activity is IslandActivity.IncomingNotification) {
                val normalizedTitle = activity.title.trim()
                val existingThread = recentNotifs.firstOrNull { existing ->
                    existing.notificationKey == activity.notificationKey ||
                        existing.id == activity.id ||
                        (activity.id != "demo_notif" &&
                            existing.id != "demo_notif" &&
                            existing.packageName == activity.packageName &&
                            normalizedTitle.isNotEmpty() &&
                            existing.title.trim().equals(normalizedTitle, ignoreCase = true))
                }
                val mergedActivity = if (existingThread != null) {
                    val mergedText = mergeNotificationThreadMessages(existingThread.message, activity.message)
                    activity.copy(
                        message = mergedText,
                        icon = activity.icon ?: existingThread.icon,
                        appIcon = activity.appIcon ?: existingThread.appIcon,
                        hasContactAvatar = activity.hasContactAvatar || existingThread.hasContactAvatar,
                        contentIntent = activity.contentIntent ?: existingThread.contentIntent,
                        replyAction = activity.replyAction ?: existingThread.replyAction
                    )
                } else {
                    activity
                }
                if (existingThread != null && existingThread.id != mergedActivity.id) {
                    activeMap.remove(existingThread.id)
                    transientDismissJobs.remove(existingThread.id)?.cancel()
                    suppressedOngoingIds.remove(existingThread.id)
                    if (pinnedPrimaryId == existingThread.id) pinnedPrimaryId = mergedActivity.id
                }
                effectiveActivity = mergedActivity
            }

            val prev = activeMap[effectiveActivity.id]
            activeMap[effectiveActivity.id] = effectiveActivity

            // Keep incoming notifications in recentNotifs inbox so opening the notch even after
            // compact auto-hide (e.g. while listening to music) STILL lets you read & Quick-Reply!
            if (effectiveActivity is IslandActivity.IncomingNotification) {
                val normalizedTitle = effectiveActivity.title.trim()
                recentNotifs.removeAll { existing ->
                    existing.notificationKey == effectiveActivity.notificationKey ||
                        existing.id == effectiveActivity.id ||
                        (effectiveActivity.id != "demo_notif" &&
                            existing.id != "demo_notif" &&
                            existing.packageName == effectiveActivity.packageName &&
                            normalizedTitle.isNotEmpty() &&
                            existing.title.trim().equals(normalizedTitle, ignoreCase = true))
                }
                recentNotifs.add(0, effectiveActivity)
                if (recentNotifs.size > 15) {
                    recentNotifs.subList(15, recentNotifs.size).clear()
                }
            }

            // Un-suppress ongoing activity if it meaningfully changed (e.g. new song, resumed play, new call)
            if (effectiveActivity.id in suppressedOngoingIds && shouldUnsuppress(prev, effectiveActivity)) {
                suppressedOngoingIds.remove(effectiveActivity.id)
            }

            // High-priority incoming call or notification overrides a previous manual split-swap pin
            if (!effectiveActivity.isOngoing || effectiveActivity is IslandActivity.ActiveCall) {
                if (pinnedPrimaryId != null && pinnedPrimaryId != effectiveActivity.id) {
                    val pinnedPriority = activeMap[pinnedPrimaryId]?.priority ?: 0
                    if (effectiveActivity.priority > pinnedPriority) {
                        pinnedPrimaryId = null
                    }
                }
            }
        }

        val dismissDelay = autoDismissMs ?: when (effectiveActivity) {
            is IslandActivity.IncomingNotification -> {
                if (_snapshot.value.isGamingModeActive) 2800L
                else (cfg.autoHideSeconds.coerceIn(2, 15) * 1000L)
            }
            is IslandActivity.SystemPopup -> 2800L
            is IslandActivity.DownloadActivity -> {
                val pct = if (effectiveActivity.max > 0) {
                    ((effectiveActivity.progress * 100L) / effectiveActivity.max).toInt()
                } else {
                    0
                }
                // Guard against uploads (e.g. WhatsApp video sending) freezing at 98-99% or stalling silently
                if (pct >= 98) 7500L else 35_000L
            }
            else -> null
        }

        if (effectiveActivity is IslandActivity.MusicSession) {
            _snapshot.update { it.copy(backgroundMusic = effectiveActivity) }
            if (effectiveActivity.isPlaying) {
                pausedMusicHideJob?.cancel()
            } else {
                schedulePausedMusicDismiss(2500L)
            }
        }

        if (effectiveActivity is IslandActivity.IncomingNotification &&
            effectiveActivity.id != "demo_notif"
        ) {
            val viewingAlertsAlready = _snapshot.value.let {
                it.displayState == IslandDisplayState.EXPANDED &&
                    (it.expandedPanel == ExpandedPanel.NOTIFICATIONS ||
                        it.primaryActivity is IslandActivity.IncomingNotification)
            }
            if (!viewingAlertsAlready) {
                _snapshot.update { it.copy(hasUnseenNotifications = true) }
            }
        }

        if (dismissDelay != null) {
            scheduleTransientDismiss(effectiveActivity.id, dismissDelay)
        }
        recomputeState()
    }

    internal fun mergeNotificationThreadMessages(existing: String, incoming: String): String {
        val oldLines = existing.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        val newLines = incoming.lines().map { it.trimEnd() }.filter { it.isNotBlank() }
        if (newLines.isEmpty()) return existing
        if (oldLines.isEmpty()) return newLines.takeLast(30).joinToString("\n")
        if (oldLines == newLines) return oldLines.takeLast(30).joinToString("\n")

        // Avoid duplicate trailing line when Android re-delivers a single latest message
        if (newLines.size == 1 && oldLines.lastOrNull() == newLines.first()) {
            return oldLines.takeLast(30).joinToString("\n")
        }

        // Overlap merge: if MessagingStyle resends [m2, m3, m4] after [m1, m2, m3], keep [m1, m2, m3, m4]
        val maxOverlap = minOf(oldLines.size, newLines.size)
        for (k in maxOverlap downTo 1) {
            if (oldLines.takeLast(k) == newLines.take(k)) {
                return (oldLines + newLines.drop(k)).takeLast(30).joinToString("\n")
            }
        }

        // Otherwise append consecutive messages from the same sender cleanly into one thread
        return (oldLines + newLines).takeLast(30).joinToString("\n")
    }

    private fun shouldUnsuppress(prev: IslandActivity?, next: IslandActivity): Boolean {
        if (prev == null) return true
        return when {
            prev is IslandActivity.MusicSession && next is IslandActivity.MusicSession ->
                prev.title != next.title || prev.packageName != next.packageName || (!prev.isPlaying && next.isPlaying)
            prev is IslandActivity.ActiveCall && next is IslandActivity.ActiveCall ->
                prev.notificationKey != next.notificationKey || (!prev.isIncoming && next.isIncoming)
            prev is IslandActivity.TimerActivity && next is IslandActivity.TimerActivity ->
                prev.totalSeconds != next.totalSeconds || prev.label != next.label
            prev is IslandActivity.NavigationActivity && next is IslandActivity.NavigationActivity ->
                prev.instruction != next.instruction && prev.direction != next.direction
            else -> false
        }
    }

    /** Silently keeps paused media metadata available when user taps the camera hole, without popping the pill. */
    fun updateBackgroundMusicOnly(session: IslandActivity.MusicSession?) {
        if (!_settings.value.enableMusic) {
            _snapshot.update { it.copy(backgroundMusic = null) }
            return
        }
        _snapshot.update { it.copy(backgroundMusic = session) }
    }

    /** Called when the music app is completely closed from Recents / session destroyed. */
    fun clearMusicCompletely() {
        pausedMusicHideJob?.cancel()
        _snapshot.update { it.copy(backgroundMusic = null) }
        removeActivity("music")
    }

    /** Clears listener-sourced activities when NotificationListener disconnects so no ghosts remain. */
    fun clearNotificationListenerActivities() {
        pausedMusicHideJob?.cancel()
        val removedAny = synchronized(lock) {
            val toRemove = activeMap.values.filter {
                it is IslandActivity.IncomingNotification ||
                    it is IslandActivity.ActiveCall ||
                    it is IslandActivity.DownloadActivity ||
                    it is IslandActivity.NavigationActivity ||
                    (it is IslandActivity.MusicSession && !it.isDemo)
            }.map { it.id }
            toRemove.forEach { id ->
                activeMap.remove(id)
                transientDismissJobs.remove(id)?.cancel()
                suppressedOngoingIds.remove(id)
                if (pinnedPrimaryId == id) pinnedPrimaryId = null
            }
            val removedRecent = recentNotifs.removeAll { it.id != "demo_notif" }
            toRemove.isNotEmpty() || removedRecent
        }
        _snapshot.update { cur ->
            val keepBg = cur.backgroundMusic?.takeIf { it.isDemo }
            cur.copy(backgroundMusic = keepBg)
        }
        if (removedAny) recomputeState()
    }

    fun setDeviceLocked(locked: Boolean) {
        var changed = false
        _snapshot.update { cur ->
            if (cur.isDeviceLocked == locked) cur
            else {
                changed = true
                cur.copy(
                    isDeviceLocked = locked,
                    isKeyboardInputActive = if (locked) false else cur.isKeyboardInputActive,
                    isGestureScrubbing = if (locked) false else cur.isGestureScrubbing
                )
            }
        }
        if (changed) recomputeState(forceNotExpanded = locked)
    }

    /** Called when screen turns OFF so AOD/LockScreen shows nothing and timers pause UI updates. */
    fun onScreenOff() {
        isScreenInteractive = false
        pausedMusicHideJob?.cancel()
        postCollapseHoldJob?.cancel()
        isHoldingPostCollapse = false
        synchronized(lock) {
            transientDismissJobs.values.forEach { it.cancel() }
            transientDismissJobs.clear()
            val toDrop = activeMap.values.filter {
                !it.isOngoing || (it is IslandActivity.MusicSession && !it.isPlaying)
            }.map { it.id }
            toDrop.forEach { id ->
                activeMap.remove(id)
                suppressedOngoingIds.remove(id)
                if (pinnedPrimaryId == id) pinnedPrimaryId = null
            }
        }
        _snapshot.update {
            it.copy(
                isScreenInteractive = false,
                isDeviceLocked = true,
                isKeyboardInputActive = false,
                isGestureScrubbing = false,
                expandedPanel = ExpandedPanel.ACTIVE_CONTENT
            )
        }
        recomputeState(forceNotExpanded = true)
    }

    /** Called on SCREEN_ON or USER_PRESENT (unlock); resyncs running timer immediately. */
    fun onScreenWake(isStillLocked: Boolean) {
        isScreenInteractive = true
        lastScreenWakeMs = currentTimeProvider()
        synchronized(lock) {
            val m = activeMap["music"] as? IslandActivity.MusicSession
            if (m != null && !m.isPlaying) {
                activeMap.remove("music")
            }
        }
        _snapshot.update {
            it.copy(
                isScreenInteractive = true,
                isDeviceLocked = isStillLocked
            )
        }
        syncTimerOnWake()
        recomputeState(forceNotExpanded = isStillLocked)
    }

    private fun schedulePausedMusicDismiss(delayMs: Long) {
        pausedMusicHideJob?.cancel()
        pausedMusicHideJob = scope.launch {
            delay(delayMs)
            val snap = _snapshot.value
            val currentMusic = synchronized(lock) { activeMap["music"] as? IslandActivity.MusicSession }
            if (currentMusic != null && !currentMusic.isPlaying && snap.displayState != IslandDisplayState.EXPANDED) {
                removeActivity("music")
            }
        }
    }

    // ---- Media Controls (safely isolated between Demo and real MediaController) ----

    fun toggleDemoOrRealPlayPause() {
        val currentMusic = synchronized(lock) { activeMap["music"] as? IslandActivity.MusicSession }
            ?: _snapshot.value.backgroundMusic
        if (currentMusic != null && currentMusic.isDemo) {
            val now = currentTimeProvider()
            val currentPos = if (currentMusic.isPlaying) {
                (currentMusic.positionMs + (now - currentMusic.lastPositionUpdateMs)).coerceAtMost(currentMusic.durationMs)
            } else {
                currentMusic.positionMs
            }
            postActivity(
                currentMusic.copy(
                    isPlaying = !currentMusic.isPlaying,
                    positionMs = currentPos,
                    lastPositionUpdateMs = now
                ),
                bypassVisibilityFilter = true
            )
        } else {
            mediaBridge?.togglePlayPause()
        }
    }

    fun skipNextMedia() {
        val currentMusic = synchronized(lock) { activeMap["music"] as? IslandActivity.MusicSession }
            ?: _snapshot.value.backgroundMusic
        if (currentMusic != null && currentMusic.isDemo) {
            demoTrackIndex = (demoTrackIndex + 1) % demoTracks.size
            val (t, a, c) = demoTracks[demoTrackIndex]
            postActivity(
                currentMusic.copy(
                    title = "$t (Demo)",
                    artist = a,
                    accentColor = c,
                    positionMs = 0L,
                    lastPositionUpdateMs = currentTimeProvider()
                ),
                bypassVisibilityFilter = true
            )
        } else {
            mediaBridge?.skipNext()
        }
    }

    fun skipPreviousMedia() {
        val currentMusic = synchronized(lock) { activeMap["music"] as? IslandActivity.MusicSession }
            ?: _snapshot.value.backgroundMusic
        if (currentMusic != null && currentMusic.isDemo) {
            demoTrackIndex = (demoTrackIndex - 1 + demoTracks.size) % demoTracks.size
            val (t, a, c) = demoTracks[demoTrackIndex]
            postActivity(
                currentMusic.copy(
                    title = "$t (Demo)",
                    artist = a,
                    accentColor = c,
                    positionMs = 0L,
                    lastPositionUpdateMs = currentTimeProvider()
                ),
                bypassVisibilityFilter = true
            )
        } else {
            mediaBridge?.skipPrevious()
        }
    }

    fun seekMediaTo(positionMs: Long) {
        val currentMusic = synchronized(lock) { activeMap["music"] as? IslandActivity.MusicSession }
            ?: _snapshot.value.backgroundMusic
        if (currentMusic != null && currentMusic.isDemo) {
            postActivity(
                currentMusic.copy(
                    positionMs = positionMs.coerceIn(0L, currentMusic.durationMs),
                    lastPositionUpdateMs = currentTimeProvider()
                ),
                bypassVisibilityFilter = true
            )
        } else {
            mediaBridge?.seekTo(positionMs)
        }
    }

    fun openMediaApp() {
        val currentMusic = synchronized(lock) { activeMap["music"] as? IslandActivity.MusicSession }
            ?: _snapshot.value.backgroundMusic
        if (currentMusic != null && currentMusic.isDemo) {
            collapse()
        } else {
            mediaBridge?.openMediaApp()
            collapse()
        }
    }

    fun requestCleanScreenshot() {
        screenshotJob?.cancel()
        screenshotJob = scope.launch {
            collapse()
            _snapshot.update { it.copy(suppressOverlayForScreenshot = true) }
            delay(150L)
            systemBridge?.takeScreenshot()
            delay(420L)
            _snapshot.update { it.copy(suppressOverlayForScreenshot = false) }
        }
    }

    fun hasActivity(id: String): Boolean = synchronized(lock) {
        activeMap.containsKey(id)
    }

    fun hasAnyDownload(): Boolean = synchronized(lock) {
        activeMap.values.any { it is IslandActivity.DownloadActivity }
    }

    fun pruneDownloadsMissingFromKeys(activeKeys: Set<String>) {
        val staleIds = synchronized(lock) {
            activeMap.values
                .filterIsInstance<IslandActivity.DownloadActivity>()
                .filter { it.notificationKey.isNotBlank() && it.notificationKey !in activeKeys }
                .map { it.id }
        }
        staleIds.forEach { removeActivity(it) }
    }

    fun removeActivity(id: String) {
        val snapBefore = _snapshot.value
        val removed = synchronized(lock) {
            transientDismissJobs.remove(id)?.cancel()
            suppressedOngoingIds.remove(id)
            if (pinnedPrimaryId == id) pinnedPrimaryId = null
            activeMap.remove(id) != null
        }
        if (removed) {
            val shouldCollapseCompletedDownload = snapBefore.displayState == IslandDisplayState.EXPANDED &&
                snapBefore.primaryActivity is IslandActivity.DownloadActivity &&
                snapBefore.primaryActivity.id == id &&
                !snapBefore.isCalibrationPreview &&
                synchronized(lock) { activeMap.isEmpty() }
            if (shouldCollapseCompletedDownload) {
                collapse()
            } else {
                recomputeState()
            }
        }
    }

    fun dismissRecentNotification(id: String) {
        val keysToCancel = mutableListOf<String>()
        val changed = synchronized(lock) {
            recentNotifs.filter { it.id == id }.forEach { keysToCancel.add(it.notificationKey) }
            (activeMap[id] as? IslandActivity.IncomingNotification)?.let { keysToCancel.add(it.notificationKey) }
            val r1 = recentNotifs.removeAll { it.id == id }
            transientDismissJobs.remove(id)?.cancel()
            suppressedOngoingIds.remove(id)
            if (pinnedPrimaryId == id) pinnedPrimaryId = null
            val r2 = activeMap.remove(id) != null
            r1 || r2
        }
        keysToCancel.distinct().forEach { key ->
            if (key.isNotBlank() && key != "demo_notif") {
                notificationCancelBridge?.invoke(key)
            }
        }
        if (changed) {
            val isEmptyNow = synchronized(lock) { recentNotifs.isEmpty() }
            val snap = _snapshot.value
            val recoverFromEmptyAlerts = isEmptyNow &&
                snap.displayState == IslandDisplayState.EXPANDED &&
                snap.expandedPanel == ExpandedPanel.NOTIFICATIONS
            if (recoverFromEmptyAlerts) {
                val hasActive = synchronized(lock) { activeMap.values.any { it.id !in suppressedOngoingIds } } ||
                    snap.backgroundMusic != null ||
                    _settings.value.enablePocket ||
                    snap.isCalibrationPreview
                if (hasActive) {
                    _snapshot.update { it.copy(expandedPanel = ExpandedPanel.ACTIVE_CONTENT) }
                    recomputeState(forceNotExpanded = false)
                } else {
                    collapse()
                }
            } else {
                recomputeState()
            }
        }
    }

    fun clearAllRecentNotifications() {
        val keysToCancel = mutableListOf<String>()
        val changed = synchronized(lock) {
            val hadRecent = recentNotifs.isNotEmpty()
            recentNotifs.forEach { keysToCancel.add(it.notificationKey) }
            recentNotifs.clear()
            val notifActivities = activeMap.values.filterIsInstance<IslandActivity.IncomingNotification>()
            notifActivities.forEach { act ->
                keysToCancel.add(act.notificationKey)
                activeMap.remove(act.id)
                transientDismissJobs.remove(act.id)?.cancel()
                if (pinnedPrimaryId == act.id) pinnedPrimaryId = null
            }
            hadRecent || notifActivities.isNotEmpty()
        }
        keysToCancel.distinct().forEach { key ->
            if (key.isNotBlank() && key != "demo_notif") {
                notificationCancelBridge?.invoke(key)
            }
        }
        if (changed) {
            val snap = _snapshot.value
            val inAlertsTab = snap.displayState == IslandDisplayState.EXPANDED &&
                snap.expandedPanel == ExpandedPanel.NOTIFICATIONS
            if (inAlertsTab) {
                val hasFallback = synchronized(lock) { activeMap.values.any { it.id !in suppressedOngoingIds } } ||
                    snap.backgroundMusic != null ||
                    snap.isCalibrationPreview
                if (hasFallback) {
                    _snapshot.update { it.copy(expandedPanel = ExpandedPanel.ACTIVE_CONTENT) }
                    recomputeState(forceNotExpanded = false)
                } else {
                    collapse()
                }
            } else {
                recomputeState()
            }
        }
    }

    fun removeByNotificationKey(notificationKey: String) {
        val changed = synchronized(lock) {
            val removedRecent = recentNotifs.removeAll { it.notificationKey == notificationKey }
            val keysToRemove = activeMap.values.filter {
                (it is IslandActivity.IncomingNotification && it.notificationKey == notificationKey) ||
                    (it is IslandActivity.ActiveCall && it.notificationKey == notificationKey) ||
                    (it is IslandActivity.DownloadActivity && it.notificationKey == notificationKey) ||
                    (it is IslandActivity.NavigationActivity && it.notificationKey == notificationKey)
            }.map { it.id }
            keysToRemove.forEach { id ->
                activeMap.remove(id)
                transientDismissJobs.remove(id)?.cancel()
                suppressedOngoingIds.remove(id)
                if (pinnedPrimaryId == id) pinnedPrimaryId = null
            }
            keysToRemove.isNotEmpty() || removedRecent
        }
        if (changed) recomputeState()
    }

    fun expand(panel: ExpandedPanel = ExpandedPanel.ACTIVE_CONTENT) {
        val cfg = _settings.value
        if (!cfg.masterEnabled) return
        val resolvedPanel = when {
            panel == ExpandedPanel.POCKET && !cfg.enablePocket -> ExpandedPanel.ACTIVE_CONTENT
            panel == ExpandedPanel.TIMER_LAUNCHER -> ExpandedPanel.ACTIVE_CONTENT
            else -> panel
        }
        if (cfg.enableHaptics) systemBridge?.triggerHaptic(false)
        postCollapseHoldJob?.cancel()
        isHoldingPostCollapse = false

        // Tapping the notch un-suppresses dismissed ongoing items so user can always reach them again
        val topVisible = synchronized(lock) {
            suppressedOngoingIds.clear()
            activeMap.values.filter { it.id !in suppressedOngoingIds }.maxByOrNull { it.priority }
        }
        val clearUnseenNow = resolvedPanel == ExpandedPanel.NOTIFICATIONS ||
            (resolvedPanel == ExpandedPanel.ACTIVE_CONTENT && topVisible is IslandActivity.IncomingNotification)

        _snapshot.update {
            it.copy(
                displayState = IslandDisplayState.EXPANDED,
                expandedPanel = resolvedPanel,
                hasUnseenNotifications = if (clearUnseenNow) false else it.hasUnseenNotifications
            )
        }
        recomputeState(forceNotExpanded = false)
        scheduleExpandedAutoCloseIfEligible()
        if (resolvedPanel == ExpandedPanel.POCKET) {
            systemBridge?.requestClipboardCapture()
        }
    }

    fun switchExpandedPanel(panel: ExpandedPanel) {
        val cfg = _settings.value
        if (panel == ExpandedPanel.POCKET && !cfg.enablePocket) return
        if (panel == ExpandedPanel.TIMER_LAUNCHER) return
        _snapshot.update {
            it.copy(
                displayState = IslandDisplayState.EXPANDED,
                expandedPanel = panel,
                isKeyboardInputActive = false,
                hasUnseenNotifications = if (panel == ExpandedPanel.NOTIFICATIONS) false else it.hasUnseenNotifications
            )
        }
        scheduleExpandedAutoCloseIfEligible()
        if (panel == ExpandedPanel.POCKET) {
            systemBridge?.requestClipboardCapture()
        }
    }

    fun collapse() {
        expandedAutoCloseJob?.cancel()
        expandedAutoCloseJob = null
        isExpandedInteractionBusy = false
        val wasExpanded = _snapshot.value.displayState == IslandDisplayState.EXPANDED
        _snapshot.update {
            it.copy(
                isKeyboardInputActive = false,
                expandedPanel = ExpandedPanel.ACTIVE_CONTENT
            )
        }

        val (currentMusic, hasVisiblePrimary) = synchronized(lock) {
            val m = activeMap["music"] as? IslandActivity.MusicSession
            val visible = activeMap.values.any { it.id !in suppressedOngoingIds }
            m to visible
        }

        if (wasExpanded && !hasVisiblePrimary) {
            postCollapseHoldJob?.cancel()
            isHoldingPostCollapse = false
            recomputeState(forceNotExpanded = true)
            return
        }

        recomputeState(forceNotExpanded = true)
        val primary = _snapshot.value.primaryActivity
        if (primary != null && !primary.isOngoing) {
            scheduleTransientDismiss(primary.id, 3000L)
        }
        if (currentMusic != null && !currentMusic.isPlaying) {
            schedulePausedMusicDismiss(3000L)
        }
    }

    fun dismissCurrentOrCollapse() {
        val snap = _snapshot.value
        if (snap.displayState == IslandDisplayState.EXPANDED) {
            collapse()
            return
        }
        val primary = snap.primaryActivity
        when {
            primary == null -> {
                isHoldingPostCollapse = false
                postCollapseHoldJob?.cancel()
                recomputeState(forceNotExpanded = true)
            }
            primary is IslandActivity.IncomingNotification -> {
                // Tuck compact banner into the camera punch-hole while preserving unread bell pendant in recentNotifs.
                removeActivity(primary.id)
            }
            !primary.isOngoing -> {
                removeActivity(primary.id)
            }
            primary is IslandActivity.MusicSession && !primary.isPlaying -> {
                removeActivity(primary.id)
            }
            else -> {
                // Suppress ongoing activity cleanly so periodic ticks do NOT pop it back!
                synchronized(lock) {
                    suppressedOngoingIds.add(primary.id)
                    if (pinnedPrimaryId == primary.id) pinnedPrimaryId = null
                }
                recomputeState(forceNotExpanded = true)
            }
        }
    }

    fun swapPrimaryAndSecondary() {
        val snap = _snapshot.value
        val sec = snap.secondaryActivity ?: return
        if (snap.primaryActivity == null) return
        if (_settings.value.enableHaptics) systemBridge?.triggerHaptic(false)
        synchronized(lock) {
            pinnedPrimaryId = sec.id
        }
        recomputeState()
    }

    // ---- Drift-Free Built-in Pomodoro & Countdown Timer ----

    fun startTimer(seconds: Int, label: String, isPomodoro: Boolean = false, isDemo: Boolean = false) {
        if ((!_settings.value.enableTimer && !isDemo) || seconds <= 0) return
        timerTickJob?.cancel()
        val endMs = elapsedRealtimeProvider() + (seconds * 1000L)
        val initial = IslandActivity.TimerActivity(
            label = label,
            totalSeconds = seconds,
            remainingSeconds = seconds,
            isRunning = true,
            isPomodoro = isPomodoro,
            endElapsedRealtimeMs = endMs,
            isDemo = isDemo
        )
        postActivity(initial, bypassVisibilityFilter = isDemo)
        runTimerLoop()
    }

    fun toggleTimerPause() {
        val current = synchronized(lock) { activeMap["timer"] as? IslandActivity.TimerActivity } ?: return
        val nowElapsed = elapsedRealtimeProvider()
        val updated = if (current.isRunning) {
            val remaining = ceil((current.endElapsedRealtimeMs - nowElapsed) / 1000.0).toInt().coerceAtLeast(1)
            current.copy(isRunning = false, remainingSeconds = remaining)
        } else {
            current.copy(
                isRunning = true,
                endElapsedRealtimeMs = nowElapsed + (current.remainingSeconds * 1000L)
            )
        }
        synchronized(lock) { activeMap["timer"] = updated }
        if (updated.isRunning) {
            runTimerLoop()
        } else {
            timerTickJob?.cancel()
        }
        recomputeState()
    }

    fun stopTimer() {
        timerTickJob?.cancel()
        removeActivity("timer")
    }

    private fun syncTimerOnWake() {
        val current = synchronized(lock) { activeMap["timer"] as? IslandActivity.TimerActivity } ?: return
        if (!current.isRunning) return
        val remaining = ceil((current.endElapsedRealtimeMs - elapsedRealtimeProvider()) / 1000.0).toInt()
        if (remaining <= 0) {
            onTimerCompleted(current.label)
        } else {
            synchronized(lock) {
                activeMap["timer"] = current.copy(remainingSeconds = remaining)
            }
            if (timerTickJob?.isActive != true) {
                runTimerLoop()
            }
        }
    }

    private fun runTimerLoop() {
        timerTickJob?.cancel()
        timerTickJob = scope.launch {
            while (true) {
                val current = synchronized(lock) { activeMap["timer"] as? IslandActivity.TimerActivity }
                    ?: break
                if (!current.isRunning) break

                val msLeft = current.endElapsedRealtimeMs - elapsedRealtimeProvider()
                if (msLeft <= 0L) {
                    onTimerCompleted(current.label)
                    break
                }

                // When screen is off, sleep until timer end (or 15s cap) instead of waking every 1s
                if (!isScreenInteractive) {
                    delay(msLeft.coerceAtMost(15_000L))
                    continue
                }

                val nextSec = ceil(msLeft / 1000.0).toInt().coerceAtLeast(1)
                if (nextSec != current.remainingSeconds) {
                    synchronized(lock) {
                        activeMap["timer"] = current.copy(remainingSeconds = nextSec)
                    }
                    recomputeState()
                }
                delay(minOf(1000L, (msLeft % 1000L).let { if (it < 50L) 1000L else it }))
            }
        }
    }

    private fun onTimerCompleted(label: String) {
        timerTickJob?.cancel()
        removeActivity("timer")
        systemBridge?.triggerHaptic(true)
        postActivity(
            IslandActivity.SystemPopup(
                id = "timer_finished",
                kind = SystemPopupKind.INFO,
                title = "Timer Finished!",
                subtitle = label,
                accentColor = 0xFFF59E0B.toInt()
            ),
            autoDismissMs = 4500L,
            bypassVisibilityFilter = true
        )
    }

    // ---- Demo / Test Triggers for Settings Dashboard ----

    fun clearAllDemoActivities(collapseIfShowingDemo: Boolean = true) {
        var hadDemo = false
        var shouldCollapse = false
        synchronized(lock) {
            val demoTimer = (activeMap["timer"] as? IslandActivity.TimerActivity)?.isDemo == true
            if (demoTimer) {
                timerTickJob?.cancel()
                activeMap.remove("timer")
                suppressedOngoingIds.remove("timer")
                if (pinnedPrimaryId == "timer") pinnedPrimaryId = null
                hadDemo = true
            }
            val demoMusic = (activeMap["music"] as? IslandActivity.MusicSession)?.isDemo == true
            if (demoMusic) {
                pausedMusicHideJob?.cancel()
                activeMap.remove("music")
                suppressedOngoingIds.remove("music")
                if (pinnedPrimaryId == "music") pinnedPrimaryId = null
                hadDemo = true
            }
            if (activeMap.remove("demo_notif") != null) {
                transientDismissJobs.remove("demo_notif")?.cancel()
                suppressedOngoingIds.remove("demo_notif")
                if (pinnedPrimaryId == "demo_notif") pinnedPrimaryId = null
                hadDemo = true
            }
            if (recentNotifs.removeAll { it.id == "demo_notif" }) {
                hadDemo = true
            }
            if (activeMap.remove("demo_charging") != null) {
                transientDismissJobs.remove("demo_charging")?.cancel()
                suppressedOngoingIds.remove("demo_charging")
                if (pinnedPrimaryId == "demo_charging") pinnedPrimaryId = null
                hadDemo = true
            }
        }
        val bgIsDemo = _snapshot.value.backgroundMusic?.isDemo == true
        if (bgIsDemo) {
            hadDemo = true
            _snapshot.update { it.copy(backgroundMusic = null) }
        }
        if (collapseIfShowingDemo && _snapshot.value.displayState == IslandDisplayState.EXPANDED) {
            val p = _snapshot.value.primaryActivity
            val showingDemo = p == null ||
                p.id == "demo_notif" ||
                p.id == "demo_charging" ||
                (p is IslandActivity.MusicSession && p.isDemo) ||
                (p is IslandActivity.TimerActivity && p.isDemo)
            if (showingDemo) {
                shouldCollapse = true
            }
        }
        if (hadDemo || shouldCollapse) {
            recomputeState(forceNotExpanded = shouldCollapse)
        }
    }

    fun isDemoMusicActive(): Boolean = synchronized(lock) {
        (activeMap["music"] as? IslandActivity.MusicSession)?.isDemo == true
    }

    fun isDemoSplitActive(): Boolean = synchronized(lock) {
        (activeMap["music"] as? IslandActivity.MusicSession)?.isDemo == true &&
            (activeMap["timer"] as? IslandActivity.TimerActivity)?.isDemo == true
    }

    fun triggerDemoNotification() {
        onScreenWake(isStillLocked = false)
        val alreadyShowing = synchronized(lock) { activeMap["demo_notif"] != null }
        clearAllDemoActivities(collapseIfShowingDemo = true)
        if (alreadyShowing) return
        postActivity(
            IslandActivity.IncomingNotification(
                id = "demo_notif",
                notificationKey = "demo_notif",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                title = "Ahmed",
                message = "Falcon Liquid Glass notch looks insane! 🔥",
                accentColor = 0xFF60A5FA.toInt()
            ),
            autoDismissMs = (_settings.value.autoHideSeconds.coerceIn(3, 12) * 1000L),
            bypassVisibilityFilter = true
        )
    }

    fun triggerDemoMusic() {
        onScreenWake(isStillLocked = false)
        val wasOnlyDemoMusic = isDemoMusicActive() && !isDemoSplitActive()
        clearAllDemoActivities(collapseIfShowingDemo = true)
        if (wasOnlyDemoMusic) return
        postActivity(
            IslandActivity.MusicSession(
                packageName = "demo.music",
                title = "Midnight Glass (Demo)",
                artist = "Falcon Beats",
                isPlaying = true,
                durationMs = 214_000L,
                positionMs = 68_000L,
                lastPositionUpdateMs = currentTimeProvider(),
                isDemo = true,
                accentColor = 0xFF818CF8.toInt()
            ),
            autoDismissMs = 15_000L,
            bypassVisibilityFilter = true
        )
    }

    fun triggerDemoCharging() {
        onScreenWake(isStillLocked = false)
        val alreadyShowing = synchronized(lock) { activeMap["demo_charging"] != null }
        clearAllDemoActivities(collapseIfShowingDemo = true)
        if (alreadyShowing) return
        postActivity(
            IslandActivity.SystemPopup(
                id = "demo_charging",
                kind = SystemPopupKind.CHARGING,
                title = "Fast Charging",
                subtitle = "84%",
                progress = 0.84f,
                accentColor = 0xFF60A5FA.toInt()
            ),
            autoDismissMs = 4500L,
            bypassVisibilityFilter = true
        )
    }

    fun triggerDemoSplit() {
        onScreenWake(isStillLocked = false)
        val wasSplit = isDemoSplitActive()
        clearAllDemoActivities(collapseIfShowingDemo = true)
        if (wasSplit) return
        val isAr = _settings.value.language == AppLanguage.ARABIC
        postActivity(
            IslandActivity.MusicSession(
                packageName = "demo.music",
                title = "Synthwave Pulse (Demo)",
                artist = "Falcon Audio",
                isPlaying = true,
                durationMs = 180_000L,
                positionMs = 45_000L,
                lastPositionUpdateMs = currentTimeProvider(),
                isDemo = true,
                accentColor = 0xFF38BDF8.toInt()
            ),
            autoDismissMs = 18_000L,
            bypassVisibilityFilter = true
        )
        startTimer(
            seconds = 25 * 60,
            label = if (isAr) "جلسة تركيز" else "Focus Pomodoro",
            isPomodoro = true,
            isDemo = true
        )
        scheduleTransientDismiss("timer", 18_000L)
    }

    private fun scheduleTransientDismiss(id: String, delayMs: Long) {
        val job = scope.launch {
            delay(delayMs)
            val snap = _snapshot.value
            val isDownload = synchronized(lock) { activeMap[id] is IslandActivity.DownloadActivity }
            if (!isDownload && snap.displayState == IslandDisplayState.EXPANDED && snap.primaryActivity?.id == id) {
                return@launch
            }
            removeActivity(id)
        }
        synchronized(lock) {
            transientDismissJobs.put(id, job)?.cancel()
        }
    }

    private fun isActivityAllowedBySettings(
        activity: IslandActivity,
        cfg: NotchSettings,
        bypassVisibilityFilter: Boolean = false
    ): Boolean {
        // Explicit Live Test Triggers / direct demo previews must ALWAYS appear when tapped!
        if (bypassVisibilityFilter) return true

        // ACTIVE_ONLY mode shows only ongoing activities + direct user gesture/timer feedback
        if (cfg.visibilityMode == VisibilityMode.ACTIVE_ONLY &&
            !activity.isOngoing
        ) {
            val isUserFeedback = activity is IslandActivity.SystemPopup && (
                activity.kind == SystemPopupKind.VOLUME ||
                    activity.kind == SystemPopupKind.BRIGHTNESS ||
                    activity.kind == SystemPopupKind.FLASHLIGHT ||
                    activity.kind == SystemPopupKind.INFO
                )
            if (!isUserFeedback) return false
        }

        return when (activity) {
            is IslandActivity.IncomingNotification ->
                cfg.enableNotifications && !cfg.blockedNotificationPackages.contains(activity.packageName)
            is IslandActivity.MusicSession -> cfg.enableMusic
            is IslandActivity.ActiveCall -> cfg.enableCalls
            is IslandActivity.DownloadActivity -> cfg.enableDownloads
            is IslandActivity.NavigationActivity -> cfg.enableMapsNav
            is IslandActivity.TimerActivity -> cfg.enableTimer
            is IslandActivity.NetSpeedActivity -> cfg.enableNetSpeed
            is IslandActivity.SystemPopup -> when (activity.kind) {
                SystemPopupKind.CHARGING, SystemPopupKind.LOW_BATTERY -> cfg.enableChargingPopup
                SystemPopupKind.BLUETOOTH, SystemPopupKind.HEADSET -> cfg.enableBluetoothPopup
                SystemPopupKind.RINGER_MODE -> cfg.enableRingerPopup
                SystemPopupKind.VOLUME -> cfg.enableVolumePopup
                SystemPopupKind.BRIGHTNESS, SystemPopupKind.FLASHLIGHT -> cfg.enableGestures
                SystemPopupKind.INFO -> true
            }
        }
    }

    private fun pruneDisabledActivities(cfg: NotchSettings) {
        synchronized(lock) {
            if (!cfg.masterEnabled) {
                transientDismissJobs.values.forEach { it.cancel() }
                transientDismissJobs.clear()
                activeMap.clear()
                recentNotifs.clear()
                suppressedOngoingIds.clear()
                pinnedPrimaryId = null
                return
            }
            if (!cfg.enableNotifications) {
                recentNotifs.clear()
            } else {
                recentNotifs.removeAll { cfg.blockedNotificationPackages.contains(it.packageName) }
            }
            val toRemove = activeMap.values
                .filterNot { isActivityAllowedBySettings(it, cfg) }
                .map { it.id }
            toRemove.forEach { id ->
                activeMap.remove(id)
                transientDismissJobs.remove(id)?.cancel()
                suppressedOngoingIds.remove(id)
                if (pinnedPrimaryId == id) pinnedPrimaryId = null
            }
        }
        if (!cfg.enableMusic || !cfg.masterEnabled) {
            _snapshot.update { it.copy(backgroundMusic = null) }
        }
    }

    private fun recomputeState(forceNotExpanded: Boolean = false) {
        val cfg = _settings.value
        val cur = _snapshot.value

        if (!cfg.masterEnabled ||
            cur.isDeviceLocked ||
            (cfg.hideInLandscape && cur.isLandscape && !cur.isCalibrationPreview)
        ) {
            _snapshot.update {
                it.copy(
                    displayState = IslandDisplayState.HIDDEN,
                    primaryActivity = null,
                    secondaryActivity = null,
                    isKeyboardInputActive = false
                )
            }
            return
        }

        val (sorted, recentCopy) = synchronized(lock) {
            val visible = activeMap.values
                .filter { it.id !in suppressedOngoingIds }
                .sortedByDescending { it.priority }
                .toMutableList()
            val pin = pinnedPrimaryId
            if (pin != null) {
                val idx = visible.indexOfFirst { it.id == pin }
                if (idx > 0) {
                    val pinned = visible.removeAt(idx)
                    visible.add(0, pinned)
                } else if (idx == -1) {
                    pinnedPrimaryId = null
                }
            }
            visible to recentNotifs.toList()
        }

        val primary = sorted.firstOrNull()
        val secondary = if (cfg.enableSplitIsland && sorted.size >= 2 && !cur.isGamingModeActive) {
            sorted[1]
        } else {
            null
        }

        _snapshot.update { latest ->
            val nextUnseen = if (recentCopy.isEmpty()) false else latest.hasUnseenNotifications
            if (!forceNotExpanded && latest.displayState == IslandDisplayState.EXPANDED) {
                return@update latest.copy(
                    primaryActivity = primary,
                    secondaryActivity = secondary,
                    recentNotifications = recentCopy,
                    hasUnseenNotifications = nextUnseen
                )
            }

            val nextState = when {
                latest.isCalibrationPreview -> IslandDisplayState.COMPACT
                primary != null && secondary != null -> IslandDisplayState.SPLIT
                primary != null -> IslandDisplayState.COMPACT
                isHoldingPostCollapse -> IslandDisplayState.COMPACT
                cfg.visibilityMode == VisibilityMode.ALWAYS_ON -> IslandDisplayState.COMPACT
                else -> IslandDisplayState.HIDDEN
            }

            latest.copy(
                displayState = nextState,
                primaryActivity = primary,
                secondaryActivity = secondary,
                recentNotifications = recentCopy,
                hasUnseenNotifications = nextUnseen,
                expandedPanel = if (nextState != IslandDisplayState.EXPANDED) ExpandedPanel.ACTIVE_CONTENT else latest.expandedPanel
            )
        }
    }
}
