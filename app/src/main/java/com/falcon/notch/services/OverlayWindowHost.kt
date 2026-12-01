package com.falcon.notch.services

import android.annotation.SuppressLint
import android.app.ActivityOptions
import android.app.Dialog
import android.app.KeyguardManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.graphics.PixelFormat
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.hardware.display.DisplayManager
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.util.TypedValue
import android.view.ContextThemeWrapper
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.Toast
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.falcon.notch.R
import com.falcon.notch.data.AppLanguage
import com.falcon.notch.data.CameraPosition
import com.falcon.notch.data.NotchSettings
import com.falcon.notch.data.PocketRepository
import com.falcon.notch.data.VisibilityMode
import com.falcon.notch.overlay.FalconCompactOverlayRoot
import com.falcon.notch.overlay.FalconExpandedOverlayRoot
import com.falcon.notch.state.ExpandedPanel
import com.falcon.notch.state.IslandDisplayState
import com.falcon.notch.state.IslandSnapshot
import com.falcon.notch.state.IslandStateEngine
import com.falcon.notch.state.ReplyActionData
import com.falcon.notch.state.SystemActionBridge
import com.falcon.notch.util.PermissionUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch
import java.util.function.Consumer
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Dual-Window Liquid Glass Overlay Host & SystemActionBridge:
 * - Window 1 (compactContainer / compactDialog): ALWAYS stays at compact pill size (anchored to camera hole).
 * - Window 2 (expandedContainer / expandedDialog): ALWAYS stays at fixed centered card width (View.INVISIBLE when closed).
 * - On Android 12+ (API 31+), hosts both windows inside lightweight translucent floating Dialogs so Android's
 *   official Window.setBackgroundBlurRadius() renders real-time SurfaceFlinger frosted-glass blur strictly clipped
 *   to the rounded pill/card outline, with automatic seamless fallback to WindowManager.addView() on older Android or OEMs.
 */
class OverlayWindowHost(
    private val serviceContext: Context,
    private val windowType: Int,
    private val engine: IslandStateEngine,
    private val pocketRepository: PocketRepository,
    private val scope: CoroutineScope,
    private val onTakeScreenshot: (() -> Unit)? = null,
    private val onLockScreen: (() -> Unit)? = null
) : SystemActionBridge {

    private var uiContext: Context? = null
    private var windowManager: WindowManager? = null
    private var compactDialog: Dialog? = null
    private var expandedDialog: Dialog? = null
    private var compactContainer: FrameLayout? = null
    private var compactParams: WindowManager.LayoutParams? = null
    private var expandedContainer: FrameLayout? = null
    private var expandedParams: WindowManager.LayoutParams? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var systemEventsMonitor: SystemEventsMonitor? = null

    private val usesDialogBlurHost = mutableStateOf(false)
    private val crossWindowBlurEnabled = mutableStateOf(false)
    private var crossWindowBlurListener: Consumer<Boolean>? = null

    private var lastCompactBlurActive = false
    private var lastCompactBlurCornerPx = -1f
    private var lastCompactBlurRadiusPx = -1

    private var lastExpandedBlurActive = false
    private var lastExpandedBlurCornerPx = -1f
    private var lastExpandedBlurRadiusPx = -1

    private val audioManager by lazy { serviceContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }
    private val cameraManager by lazy { serviceContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager }
    private val displayManager by lazy { serviceContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager }
    private val powerManager by lazy { serviceContext.getSystemService(Context.POWER_SERVICE) as? PowerManager }
    private val keyguardManager by lazy { serviceContext.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager }
    private val cachedVibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (serviceContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                serviceContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }
    private val mainHandler = Handler(Looper.getMainLooper())

    private var displayListenerRegistered = false
    private var closeHandoffTimeoutJob: Job? = null

    private val displayListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId != Display.DEFAULT_DISPLAY || !isAttached) return
            val state = runCatching { displayManager?.getDisplay(displayId)?.state }.getOrNull()
            if (state == Display.STATE_OFF || state == Display.STATE_DOZE || state == Display.STATE_DOZE_SUSPEND) {
                return
            }
            if (state == Display.STATE_ON && powerManager?.isInteractive != false) {
                val locked = keyguardManager?.isKeyguardLocked == true
                if (!locked) {
                    if (engine.snapshot.value.isDeviceLocked || !engine.snapshot.value.isScreenInteractive) {
                        engine.onScreenWake(isStillLocked = false)
                    }
                    updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
                }
            }
        }
    }

    private var lastSetVolumeIndex: Int = -1
    private val brightnessWriteChannel = MutableStateFlow<Int?>(null)
    private var deviceMaxBrightness: Int = 255

    @Volatile
    private var flashlightOn = false
    private var torchCameraId: String? = null
    private var torchCallbackRegistered = false

    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (torchCameraId == null || torchCameraId == cameraId) {
                torchCameraId = cameraId
                flashlightOn = enabled
                engine.setFlashlightState(enabled)
            }
        }

        override fun onTorchModeUnavailable(cameraId: String) {
            if (torchCameraId == cameraId) {
                flashlightOn = false
                engine.setFlashlightState(false)
            }
        }
    }

    private var lastCompactVisibility: Int = -1
    private var lastCompactGravity: Int = -1
    private var lastCompactX: Int = Int.MIN_VALUE
    private var lastCompactY: Int = Int.MIN_VALUE

    private var lastExpandedVisibility: Int = -1
    private var lastExpandedState: Boolean = false
    private var lastExpandedFlags: Int = -1
    private var lastExpandedX: Int = Int.MIN_VALUE
    private var lastExpandedY: Int = Int.MIN_VALUE

    private var screenWidthPx: Int = 720
    private var cutoutCenterXPx: Int = 360

    private val isExpandedSurfaceCovering = mutableStateOf(false)
    private var isExpandedAnimatingClose: Boolean = false

    private var wasShowingPill = false
    private var isHoldingRetract = false
    private var delayedRetractJob: Job? = null

    private var pendingClipboardCapture = false
    private var pendingClipboardForce = false
    private var clipboardFocusTimeoutJob: Job? = null

    private var brightnessJob: Job? = null
    private var windowSyncJob: Job? = null

    var isAttached: Boolean = false
        private set

    fun attach(): Boolean {
        if (isAttached) return true
        if (windowType == WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY &&
            !PermissionUtils.canDrawOverlays(serviceContext)
        ) {
            return false
        }

        deviceMaxBrightness = PermissionUtils.getDeviceMaxBrightness(serviceContext)
        engine.setLandscape(serviceContext.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE)

        val visualCtx = createVisualOverlayContext()
        uiContext = visualCtx

        if (!setupOverlayWindows(visualCtx)) {
            teardownOverlayWindows()
            uiContext = null
            return false
        }

        isAttached = true
        engine.systemBridge = this
        engine.setServiceStatus(overlayHostConnected = true)
        registerTorchSync()
        runCatching {
            displayManager?.registerDisplayListener(displayListener, mainHandler)
            displayListenerRegistered = true
        }
        updateCutoutMetrics()

        systemEventsMonitor = SystemEventsMonitor(serviceContext, engine, scope).also { it.start() }

        brightnessJob = scope.launch(Dispatchers.IO) {
            brightnessWriteChannel.filterNotNull().collectLatest { raw ->
                runCatching {
                    Settings.System.putInt(
                        serviceContext.contentResolver,
                        Settings.System.SCREEN_BRIGHTNESS_MODE,
                        Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
                    )
                    Settings.System.putInt(serviceContext.contentResolver, Settings.System.SCREEN_BRIGHTNESS, raw)
                }
                delay(24L)
            }
        }

        windowSyncJob = scope.launch {
            combine(engine.snapshot, engine.settings) { snap, cfg -> snap to cfg }
                .collect { (snap, cfg) ->
                    updateOverlayWindowParams(snap, cfg)
                }
        }
        return true
    }

    fun detach() {
        if (!isAttached && compactContainer == null && expandedContainer == null) return
        isAttached = false
        delayedRetractJob?.cancel()
        delayedRetractJob = null
        clipboardFocusTimeoutJob?.cancel()
        clipboardFocusTimeoutJob = null
        brightnessJob?.cancel()
        brightnessJob = null
        windowSyncJob?.cancel()
        windowSyncJob = null
        closeHandoffTimeoutJob?.cancel()
        closeHandoffTimeoutJob = null

        if (displayListenerRegistered) {
            runCatching { displayManager?.unregisterDisplayListener(displayListener) }
            displayListenerRegistered = false
        }
        unregisterTorchSync()
        systemEventsMonitor?.stop()
        systemEventsMonitor = null

        if (engine.systemBridge === this) {
            engine.systemBridge = null
        }
        engine.setServiceStatus(overlayHostConnected = false)
        teardownOverlayWindows()
        uiContext = null
    }

    fun onConfigurationChanged(newConfig: Configuration) {
        if (!isAttached) return
        engine.setLandscape(newConfig.orientation == Configuration.ORIENTATION_LANDSCAPE)
        updateCutoutMetrics()
        updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
    }

    private fun createVisualOverlayContext(): Context {
        val baseVisual = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            runCatching {
                val dm = serviceContext.getSystemService(Context.DISPLAY_SERVICE) as? DisplayManager
                val display = dm?.getDisplay(Display.DEFAULT_DISPLAY)
                if (display != null) {
                    serviceContext.createDisplayContext(display).createWindowContext(windowType, null)
                } else {
                    serviceContext
                }
            }.getOrDefault(serviceContext)
        } else {
            serviceContext
        }
        return ContextThemeWrapper(baseVisual, R.style.Theme_FalconNotch)
    }

    private fun registerTorchSync() {
        val cm = cameraManager ?: return
        runCatching {
            torchCameraId = findTorchCameraId(cm)
            cm.registerTorchCallback(torchCallback, mainHandler)
            torchCallbackRegistered = true
        }
    }

    private fun unregisterTorchSync() {
        if (torchCallbackRegistered) {
            runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
            torchCallbackRegistered = false
        }
    }

    private fun findTorchCameraId(cm: CameraManager): String? {
        return cm.cameraIdList.firstOrNull { camId ->
            val chars = cm.getCameraCharacteristics(camId)
            chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: cm.cameraIdList.firstOrNull { camId ->
            cm.getCameraCharacteristics(camId).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    }

    private fun updateCutoutMetrics() {
        val wm = windowManager ?: return
        val dm = (uiContext ?: serviceContext).resources.displayMetrics
        val curWidthPx = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                wm.currentWindowMetrics.bounds.width()
            } else {
                dm.widthPixels
            }
        }.getOrDefault(dm.widthPixels).coerceAtLeast(320)
        screenWidthPx = curWidthPx

        var bottomPx = 0
        var centerXPx = curWidthPx / 2
        runCatching {
            val topRect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                wm.currentWindowMetrics.windowInsets.displayCutout?.boundingRectTop
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                compactContainer?.rootWindowInsets?.displayCutout?.boundingRects
                    ?.firstOrNull { !it.isEmpty && it.top <= 4 }
            } else {
                null
            }
            if (topRect != null && !topRect.isEmpty) {
                bottomPx = topRect.bottom
                centerXPx = topRect.centerX()
            }
        }
        cutoutCenterXPx = centerXPx.coerceIn(curWidthPx / 6, curWidthPx - curWidthPx / 6)

        if (bottomPx > 0) {
            val density = dm.density.coerceAtLeast(1f)
            engine.setCutoutBottomDp(bottomPx / density)
        }
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupOverlayWindows(visualCtx: Context): Boolean {
        val wm = visualCtx.getSystemService(Context.WINDOW_SERVICE) as? WindowManager ?: return false
        windowManager = wm

        val owner = OverlayLifecycleOwner().also { it.onCreate() }
        lifecycleOwner = owner

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            crossWindowBlurEnabled.value = runCatching { wm.isCrossWindowBlurEnabled }.getOrDefault(false)
            val listener = Consumer<Boolean> { enabled ->
                mainHandler.post {
                    crossWindowBlurEnabled.value = enabled
                    if (!enabled) {
                        applyWindowBlur(compactDialog?.window, active = false, cornerRadiusPx = 0f, blurRadiusPx = 0, isCompact = true)
                        applyWindowBlur(expandedDialog?.window, active = false, cornerRadiusPx = 0f, blurRadiusPx = 0, isCompact = false)
                    }
                }
            }
            crossWindowBlurListener = listener
            runCatching { wm.addCrossWindowBlurEnabledListener(serviceContext.mainExecutor, listener) }
        } else {
            crossWindowBlurEnabled.value = false
        }

        val isAppOverlay = (windowType == WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY)

        val cContainer = FrameLayout(visualCtx).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
        }
        val cCompose = ComposeView(visualCtx).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                FalconCompactOverlayRoot(
                    engine = engine,
                    isApplicationOverlayMode = isAppOverlay,
                    isExpandedCovering = isExpandedSurfaceCovering.value,
                    isCrossWindowBlurActive = usesDialogBlurHost.value && crossWindowBlurEnabled.value,
                    useTightWindowBounds = usesDialogBlurHost.value,
                    onWindowBlurSpecChanged = { active, cornerPx, blurPx ->
                        applyWindowBlur(
                            window = compactDialog?.window,
                            active = active,
                            cornerRadiusPx = cornerPx,
                            blurRadiusPx = blurPx,
                            isCompact = true
                        )
                    }
                )
            }
        }
        cContainer.addView(
            cCompose,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            )
        )
        val cParams = createBaseWindowParams(
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        )

        val eContainer = object : FrameLayout(visualCtx) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                if (handleExpandedTouchEvent(ev)) return true
                return super.dispatchTouchEvent(ev)
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (handleExpandedOutsideTouch(event)) return true
                return super.onTouchEvent(event)
            }

            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (handleExpandedKeyEvent(event)) return true
                return super.dispatchKeyEvent(event)
            }

            override fun onWindowFocusChanged(hasWindowFocus: Boolean) {
                super.onWindowFocusChanged(hasWindowFocus)
                handleExpandedFocusChanged(hasWindowFocus)
            }
        }.apply {
            visibility = View.INVISIBLE
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
        }
        val eCompose = ComposeView(visualCtx).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnDetachedFromWindow)
            setContent {
                FalconExpandedOverlayRoot(
                    engine = engine,
                    pocketRepository = pocketRepository,
                    isCrossWindowBlurActive = usesDialogBlurHost.value && crossWindowBlurEnabled.value,
                    useTightWindowBounds = usesDialogBlurHost.value,
                    onWindowBlurSpecChanged = { active, cornerPx, blurPx ->
                        applyWindowBlur(
                            window = expandedDialog?.window,
                            active = active,
                            cornerRadiusPx = cornerPx,
                            blurRadiusPx = blurPx,
                            isCompact = false
                        )
                    },
                    onExpandedOpenVisible = {
                        closeHandoffTimeoutJob?.cancel()
                        closeHandoffTimeoutJob = null
                        isExpandedAnimatingClose = false
                        isExpandedSurfaceCovering.value = true
                        setCompactVisibility(View.INVISIBLE)
                    },
                    onExpandedCloseStarted = {
                        isExpandedAnimatingClose = true
                        // Drop window blur on Frame 0 of collapse so zero rectangular blur ghost lingers during morph!
                        applyWindowBlur(expandedDialog?.window, active = false, cornerRadiusPx = 0f, blurRadiusPx = 0, isCompact = false)
                        // Watchdog guarantees dual-window handoff can NEVER deadlock if Compose cancels mid-close!
                        closeHandoffTimeoutJob?.cancel()
                        closeHandoffTimeoutJob = scope.launch {
                            delay(420L)
                            if (isExpandedAnimatingClose ||
                                (isExpandedSurfaceCovering.value && engine.snapshot.value.displayState != IslandDisplayState.EXPANDED)
                            ) {
                                isExpandedAnimatingClose = false
                                isExpandedSurfaceCovering.value = false
                                setExpandedVisibility(View.INVISIBLE)
                                updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
                            }
                        }
                    },
                    onExpandedCloseFinished = { returningToCompact ->
                        closeHandoffTimeoutJob?.cancel()
                        closeHandoffTimeoutJob = null
                        isExpandedAnimatingClose = false
                        isExpandedSurfaceCovering.value = false
                        if (returningToCompact) {
                            setCompactVisibility(View.VISIBLE)
                            compactContainer?.post {
                                if (!isExpandedSurfaceCovering.value && !isExpandedAnimatingClose &&
                                    engine.snapshot.value.displayState != IslandDisplayState.EXPANDED
                                ) {
                                    setExpandedVisibility(View.INVISIBLE)
                                    updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
                                }
                            }
                        } else {
                            setExpandedVisibility(View.INVISIBLE)
                            updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
                        }
                    }
                )
            }
        }
        eContainer.addView(
            eCompose,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.CENTER_HORIZONTAL
            )
        )
        val eParams = createBaseWindowParams(
            flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
        )

        compactContainer = cContainer
        compactParams = cParams
        expandedContainer = eContainer
        expandedParams = eParams

        lastCompactVisibility = -1
        lastCompactGravity = -1
        lastCompactX = Int.MIN_VALUE
        lastCompactY = Int.MIN_VALUE

        lastExpandedVisibility = View.INVISIBLE
        lastExpandedFlags = -1
        lastExpandedX = Int.MIN_VALUE
        lastExpandedY = Int.MIN_VALUE

        lastCompactBlurActive = false
        lastCompactBlurCornerPx = -1f
        lastCompactBlurRadiusPx = -1
        lastExpandedBlurActive = false
        lastExpandedBlurCornerPx = -1f
        lastExpandedBlurRadiusPx = -1

        // On Android 12+ (API 31+), prefer hosting both windows inside lightweight translucent floating Dialogs
        // so Android's official Window.setBackgroundBlurRadius() produces real-time frosted glass behind the notch!
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cDialog = tryAttachGlassDialog(visualCtx, cContainer, cParams, owner, isExpandedHost = false)
            val eDialog = if (cDialog != null) {
                tryAttachGlassDialog(visualCtx, eContainer, eParams, owner, isExpandedHost = true)
            } else {
                null
            }
            if (cDialog != null && eDialog != null) {
                compactDialog = cDialog
                expandedDialog = eDialog
                compactParams = cDialog.window?.attributes ?: cParams
                expandedParams = eDialog.window?.attributes ?: eParams
                usesDialogBlurHost.value = true
                return true
            }
            // Cleanly unwind partial Dialog setup before falling back to WindowManager.addView()
            runCatching { cDialog?.dismiss() }
            runCatching { eDialog?.dismiss() }
            (cContainer.parent as? ViewGroup)?.removeView(cContainer)
            (eContainer.parent as? ViewGroup)?.removeView(eContainer)
        }

        usesDialogBlurHost.value = false
        val addedCompact = runCatching {
            wm.addView(cContainer, cParams)
            true
        }.getOrDefault(false)
        if (!addedCompact) return false

        val addedExpanded = runCatching {
            wm.addView(eContainer, eParams)
            true
        }.getOrDefault(false)
        if (!addedExpanded) {
            runCatching { wm.removeViewImmediate(cContainer) }
            return false
        }
        return true
    }

    private fun handleExpandedTouchEvent(ev: MotionEvent): Boolean {
        val snap = engine.snapshot.value
        if (ev.action == MotionEvent.ACTION_OUTSIDE &&
            snap.displayState == IslandDisplayState.EXPANDED &&
            !snap.isCalibrationPreview
        ) {
            engine.collapse()
            return true
        }
        if (snap.displayState == IslandDisplayState.EXPANDED) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE ->
                    engine.setExpandedInteractionBusy(true)
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL ->
                    engine.setExpandedInteractionBusy(false)
            }
        }
        return false
    }

    private fun handleExpandedOutsideTouch(event: MotionEvent): Boolean {
        val snap = engine.snapshot.value
        if (event.action == MotionEvent.ACTION_OUTSIDE &&
            snap.displayState == IslandDisplayState.EXPANDED &&
            !snap.isCalibrationPreview
        ) {
            engine.collapse()
            return true
        }
        return false
    }

    private fun handleExpandedKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
            if (engine.snapshot.value.displayState == IslandDisplayState.EXPANDED) {
                engine.collapse()
                return true
            }
        }
        return false
    }

    private fun handleExpandedFocusChanged(hasWindowFocus: Boolean) {
        if (hasWindowFocus && pendingClipboardCapture) {
            val force = pendingClipboardForce
            pendingClipboardCapture = false
            pendingClipboardForce = false
            clipboardFocusTimeoutJob?.cancel()
            readClipboardNow(force = force)
            updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
        }
    }

    private fun tryAttachGlassDialog(
        visualCtx: Context,
        container: FrameLayout,
        baseParams: WindowManager.LayoutParams,
        owner: OverlayLifecycleOwner,
        isExpandedHost: Boolean
    ): Dialog? {
        val dialog = object : Dialog(visualCtx, R.style.Theme_FalconNotchGlassOverlay) {
            override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
                if (isExpandedHost && handleExpandedTouchEvent(ev)) return true
                return super.dispatchTouchEvent(ev)
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (isExpandedHost && handleExpandedOutsideTouch(event)) return true
                return super.onTouchEvent(event)
            }

            override fun dispatchKeyEvent(event: KeyEvent): Boolean {
                if (isExpandedHost && handleExpandedKeyEvent(event)) return true
                return super.dispatchKeyEvent(event)
            }

            override fun onWindowFocusChanged(hasFocus: Boolean) {
                super.onWindowFocusChanged(hasFocus)
                if (isExpandedHost) {
                    handleExpandedFocusChanged(hasFocus)
                }
            }
        }
        return runCatching {
            dialog.setCancelable(false)
            dialog.setCanceledOnTouchOutside(false)
            val win = dialog.window ?: return null
            win.requestFeature(Window.FEATURE_NO_TITLE)
            win.setType(windowType)
            win.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
            win.clearFlags(
                WindowManager.LayoutParams.FLAG_DIM_BEHIND or
                    WindowManager.LayoutParams.FLAG_BLUR_BEHIND
            )
            win.setDimAmount(0f)
            androidx.core.view.WindowCompat.setDecorFitsSystemWindows(win, false)
            win.setContentView(
                container,
                ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                )
            )
            win.setLayout(
                ViewGroup.LayoutParams.WRAP_CONTENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            )
            val decor = win.decorView
            decor.setPadding(0, 0, 0, 0)
            decor.elevation = 0f
            win.findViewById<View>(android.R.id.content)?.setPadding(0, 0, 0, 0)
            decor.setViewTreeLifecycleOwner(owner)
            decor.setViewTreeSavedStateRegistryOwner(owner)
            decor.setViewTreeViewModelStoreOwner(owner)

            val lp = win.attributes
            lp.width = WindowManager.LayoutParams.WRAP_CONTENT
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT
            lp.type = windowType
            lp.flags = baseParams.flags
            lp.format = PixelFormat.TRANSLUCENT
            lp.gravity = baseParams.gravity
            lp.x = baseParams.x
            lp.y = baseParams.y
            lp.dimAmount = 0f
            lp.windowAnimations = 0
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                lp.fitInsetsTypes = 0
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                lp.layoutInDisplayCutoutMode = baseParams.layoutInDisplayCutoutMode
            }
            win.attributes = lp
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                win.setBackgroundBlurRadius(0)
            }
            dialog.show()
            if (isExpandedHost) {
                decor.visibility = View.INVISIBLE
                container.visibility = View.INVISIBLE
            }
            dialog
        }.onFailure {
            runCatching { dialog.dismiss() }
            (container.parent as? ViewGroup)?.removeView(container)
        }.getOrNull()
    }

    private fun applyWindowBlur(
        window: Window?,
        active: Boolean,
        cornerRadiusPx: Float,
        blurRadiusPx: Int,
        isCompact: Boolean
    ) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || window == null) return
        val applyBlock = {
            val effectiveActive = active && crossWindowBlurEnabled.value && blurRadiusPx > 0
            val effectiveRadius = if (effectiveActive) blurRadiusPx.coerceIn(0, 112) else 0
            val effectiveCorner = if (effectiveActive) cornerRadiusPx.coerceAtLeast(0f) else 0f

            val unchanged = if (isCompact) {
                effectiveActive == lastCompactBlurActive &&
                    effectiveRadius == lastCompactBlurRadiusPx &&
                    abs(effectiveCorner - lastCompactBlurCornerPx) < 0.5f
            } else {
                effectiveActive == lastExpandedBlurActive &&
                    effectiveRadius == lastExpandedBlurRadiusPx &&
                    abs(effectiveCorner - lastExpandedBlurCornerPx) < 0.5f
            }
            if (!unchanged) {
                if (isCompact) {
                    lastCompactBlurActive = effectiveActive
                    lastCompactBlurRadiusPx = effectiveRadius
                    lastCompactBlurCornerPx = effectiveCorner
                } else {
                    lastExpandedBlurActive = effectiveActive
                    lastExpandedBlurRadiusPx = effectiveRadius
                    lastExpandedBlurCornerPx = effectiveCorner
                }
                runCatching {
                    if (effectiveActive) {
                        val outlineDrawable = GradientDrawable().apply {
                            shape = GradientDrawable.RECTANGLE
                            cornerRadius = effectiveCorner
                            // Minimal non-zero alpha preserves the rounded outline for DecorView.updateBackgroundBlurCorners()
                            // while letting Compose render the translucent frosted glass tint & satin micro-grain cleanly on top.
                            setColor(AndroidColor.argb(2, 255, 255, 255))
                        }
                        window.setBackgroundDrawable(outlineDrawable)
                        window.setBackgroundBlurRadius(effectiveRadius)
                    } else {
                        window.setBackgroundBlurRadius(0)
                        window.setBackgroundDrawable(ColorDrawable(AndroidColor.TRANSPARENT))
                    }
                }
            }
        }
        if (Looper.myLooper() == Looper.getMainLooper()) {
            applyBlock()
        } else {
            mainHandler.post(applyBlock)
        }
    }

    private fun createBaseWindowParams(flags: Int): WindowManager.LayoutParams {
        return WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            windowType,
            flags,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            windowAnimations = 0
            x = 0
            y = dpToPx(6f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
    }

    private fun setCompactVisibility(vis: Int) {
        val targetView = compactDialog?.window?.decorView ?: compactContainer ?: return
        if (lastCompactVisibility != vis) {
            targetView.visibility = vis
            compactContainer?.visibility = if (vis == View.GONE) View.GONE else View.VISIBLE
            if (vis != View.VISIBLE) {
                applyWindowBlur(compactDialog?.window, active = false, cornerRadiusPx = 0f, blurRadiusPx = 0, isCompact = true)
            }
            lastCompactVisibility = vis
            if (vis == View.VISIBLE && (targetView.width == 0 || targetView.height == 0)) {
                targetView.requestLayout()
            }
        }
    }

    private fun setExpandedVisibility(vis: Int) {
        val targetView = expandedDialog?.window?.decorView ?: expandedContainer ?: return
        if (lastExpandedVisibility != vis) {
            targetView.visibility = vis
            expandedContainer?.visibility = if (vis == View.GONE) View.GONE else View.VISIBLE
            if (vis != View.VISIBLE) {
                applyWindowBlur(expandedDialog?.window, active = false, cornerRadiusPx = 0f, blurRadiusPx = 0, isCompact = false)
            }
            lastExpandedVisibility = vis
            if (vis == View.VISIBLE && (targetView.width == 0 || targetView.height == 0)) {
                targetView.requestLayout()
            }
        }
    }

    fun updateOverlayWindowParams(snap: IslandSnapshot, cfg: NotchSettings) {
        val wm = windowManager ?: return
        val cContainer = compactContainer ?: return
        val cParams = compactParams ?: return
        val eContainer = expandedContainer ?: return
        val eParams = expandedParams ?: return
        if (!isAttached) return

        val liveInteractive = powerManager?.isInteractive != false
        val liveLocked = !liveInteractive || (keyguardManager?.isKeyguardLocked == true)
        if (snap.isDeviceLocked && !liveLocked) {
            engine.setDeviceLocked(false)
        }
        val effectivelyLocked = liveLocked && snap.isDeviceLocked

        if (effectivelyLocked || snap.suppressOverlayForScreenshot) {
            delayedRetractJob?.cancel()
            isHoldingRetract = false
            wasShowingPill = false
            isExpandedAnimatingClose = false
            isExpandedSurfaceCovering.value = false
            pendingClipboardCapture = false
            lastExpandedState = false
            setCompactVisibility(View.GONE)
            setExpandedVisibility(View.GONE)
            return
        }

        val isExpanded = snap.displayState == IslandDisplayState.EXPANDED && !snap.isGestureScrubbing
        val isLandscapeHidden = cfg.hideInLandscape && snap.isLandscape && !snap.isCalibrationPreview

        if (!cfg.masterEnabled || isLandscapeHidden) {
            isExpandedAnimatingClose = false
            isExpandedSurfaceCovering.value = false
            lastExpandedState = false
            setCompactVisibility(View.GONE)
            setExpandedVisibility(View.GONE)
            return
        }

        if (isExpanded && !lastExpandedState) {
            runCatching { audioManager?.ringerMode }?.getOrNull()?.let(engine::setRingerMode)
        }
        lastExpandedState = isExpanded

        val targetY = dpToPx(cfg.offsetY)
        // TYPE_APPLICATION_OVERLAY sits below System StatusBar on Android 12+; push expanded card
        // cleanly below the status bar strip so clock/WiFi/battery icons never draw over the card.
        val expandedTargetY = if (windowType == WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY) {
            dpToPx(maxOf(cfg.offsetY, snap.cutoutBottomDp + 4f))
        } else {
            targetY
        }
        val userOffsetXPx = dpToPx(cfg.offsetX)

        val expandedActiveNow = isExpanded || isExpandedAnimatingClose || isExpandedSurfaceCovering.value
        if (isExpanded) {
            setExpandedVisibility(View.VISIBLE)
        } else if (!expandedActiveNow) {
            setExpandedVisibility(View.INVISIBLE)
        }

        val baseExpandedFlags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
            WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED

        val needsFocus = isExpanded && (snap.isKeyboardInputActive || pendingClipboardCapture)
        var targetExpandedFlags = if (needsFocus) {
            baseExpandedFlags
        } else {
            baseExpandedFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
        }
        if (expandedActiveNow) {
            targetExpandedFlags = targetExpandedFlags or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH
        } else {
            targetExpandedFlags = targetExpandedFlags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        }

        val dm = (uiContext ?: serviceContext).resources.displayMetrics
        val density = dm.density.coerceAtLeast(1f)
        val screenWdp = screenWidthPx.toFloat() / density
        val widthFrac = cfg.expandedWidthPercent.coerceIn(68, 100) / 100f
        val expandedOuterPadDp = if (usesDialogBlurHost.value) 0f else 16f
        val expectedOuterWidthPx = dpToPx(((screenWdp - 24f) * widthFrac).coerceIn(210f, (screenWdp - 24f).coerceAtLeast(210f)) + expandedOuterPadDp)
        val maxCenterShiftPx = ((screenWidthPx - expectedOuterWidthPx - dpToPx(8f)) / 2).coerceAtLeast(0)
        val expandedCenterX = ((cutoutCenterXPx - screenWidthPx / 2) + userOffsetXPx)
            .coerceIn(-maxCenterShiftPx, maxCenterShiftPx)
        if (targetExpandedFlags != lastExpandedFlags ||
            expandedCenterX != lastExpandedX ||
            expandedTargetY != lastExpandedY
        ) {
            eParams.flags = targetExpandedFlags
            eParams.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            eParams.x = expandedCenterX
            eParams.y = expandedTargetY
            eParams.dimAmount = 0f
            eParams.windowAnimations = 0
            lastExpandedFlags = targetExpandedFlags
            lastExpandedX = expandedCenterX
            lastExpandedY = expandedTargetY
            val eWin = expandedDialog?.window
            if (eWin != null) {
                runCatching { eWin.attributes = eParams }
            } else {
                runCatching { wm.updateViewLayout(eContainer, eParams) }
            }
        }

        val isShowingCompactNow = (snap.displayState != IslandDisplayState.HIDDEN && !isExpanded) || snap.isGestureScrubbing
        if (isExpanded) {
            // Expanded card handles its own camera-hole morph; never trigger a stale compact retract hold on close!
            delayedRetractJob?.cancel()
            isHoldingRetract = false
            wasShowingPill = false
        } else if (isShowingCompactNow) {
            delayedRetractJob?.cancel()
            isHoldingRetract = false
            wasShowingPill = true
        } else if (wasShowingPill) {
            wasShowingPill = false
            isHoldingRetract = true
            delayedRetractJob?.cancel()
            val retractMs = when (cfg.animationSpeedPreset) {
                com.falcon.notch.data.AnimationSpeedPreset.BULLET -> 140L
                com.falcon.notch.data.AnimationSpeedPreset.FAST -> 170L
                com.falcon.notch.data.AnimationSpeedPreset.SMOOTH -> 215L
            }
            delayedRetractJob = scope.launch {
                delay(retractMs)
                isHoldingRetract = false
                updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
            }
        }

        val hasBellPendant = snap.hasUnseenNotifications &&
            snap.recentNotifications.isNotEmpty() &&
            cfg.enableNotifications &&
            !snap.isCalibrationPreview &&
            !snap.isGamingModeActive

        val touchZoneActive = (cfg.invisibleCameraTouchZone || hasBellPendant) && !snap.isGamingModeActive
        val compactCompletelyHidden =
            (snap.displayState == IslandDisplayState.HIDDEN && !touchZoneActive && !snap.isGestureScrubbing)

        // Synchronously hide compactContainer the exact instant EXPANDED starts so there is zero double-window VSync pass!
        if (isExpanded ||
            isExpandedSurfaceCovering.value ||
            isExpandedAnimatingClose
        ) {
            setCompactVisibility(View.INVISIBLE)
        } else if (compactCompletelyHidden && !isHoldingRetract) {
            setCompactVisibility(View.GONE)
        } else {
            setCompactVisibility(View.VISIBLE)
        }

        // When hidden and hosting ONLY the invisible camera touch zone, center pixel-exact on the physical camera lens!
        val isTouchZoneOnly = !isShowingCompactNow && !isHoldingRetract && touchZoneActive
        val compactOuterPadX = if (usesDialogBlurHost.value) 0f else 6f
        val edgeToCamCenterPx = dpToPx(compactOuterPadX + 5f + cfg.cameraGapWidth * 0.5f)
        val (targetCompactGravity, targetCompactX) = if (isTouchZoneOnly) {
            val xFromCenter = (cutoutCenterXPx - screenWidthPx / 2) + userOffsetXPx
            (Gravity.TOP or Gravity.CENTER_HORIZONTAL) to xFromCenter
        } else {
            when (cfg.cameraPosition) {
                CameraPosition.RIGHT -> {
                    val xFromRight = ((screenWidthPx - cutoutCenterXPx) - edgeToCamCenterPx - userOffsetXPx)
                        .coerceAtLeast(-dpToPx(32f))
                    (Gravity.TOP or Gravity.RIGHT) to xFromRight
                }
                CameraPosition.LEFT -> {
                    val xFromLeft = (cutoutCenterXPx - edgeToCamCenterPx + userOffsetXPx)
                        .coerceAtLeast(-dpToPx(32f))
                    (Gravity.TOP or Gravity.LEFT) to xFromLeft
                }
                CameraPosition.CENTER -> {
                    val xFromCenter = (cutoutCenterXPx - screenWidthPx / 2) + userOffsetXPx
                    (Gravity.TOP or Gravity.CENTER_HORIZONTAL) to xFromCenter
                }
            }
        }

        val targetCompactY = if (isTouchZoneOnly) maxOf(targetY, dpToPx(12f)) else targetY
        if (targetCompactGravity != lastCompactGravity ||
            targetCompactX != lastCompactX ||
            targetCompactY != lastCompactY
        ) {
            cParams.gravity = targetCompactGravity
            cParams.x = targetCompactX
            cParams.y = targetCompactY
            cParams.dimAmount = 0f
            cParams.windowAnimations = 0
            lastCompactGravity = targetCompactGravity
            lastCompactX = targetCompactX
            lastCompactY = targetCompactY
            val cWin = compactDialog?.window
            if (cWin != null) {
                runCatching { cWin.attributes = cParams }
            } else {
                runCatching { wm.updateViewLayout(cContainer, cParams) }
            }
        }
    }

    private fun teardownOverlayWindows() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            crossWindowBlurListener?.let { listener ->
                crossWindowBlurListener = null
                runCatching { windowManager?.removeCrossWindowBlurEnabledListener(listener) }
            }
        }
        val cDlg = compactDialog
        val eDlg = expandedDialog
        compactDialog = null
        expandedDialog = null
        if (cDlg != null) {
            runCatching { cDlg.dismiss() }
        } else {
            compactContainer?.let { c -> runCatching { windowManager?.removeViewImmediate(c) } }
        }
        if (eDlg != null) {
            runCatching { eDlg.dismiss() }
        } else {
            expandedContainer?.let { e -> runCatching { windowManager?.removeViewImmediate(e) } }
        }
        usesDialogBlurHost.value = false
        crossWindowBlurEnabled.value = false
        lastCompactBlurActive = false
        lastCompactBlurCornerPx = -1f
        lastCompactBlurRadiusPx = -1
        lastExpandedBlurActive = false
        lastExpandedBlurCornerPx = -1f
        lastExpandedBlurRadiusPx = -1
        lifecycleOwner?.onDestroy()
        lifecycleOwner = null
        compactContainer = null
        compactParams = null
        expandedContainer = null
        expandedParams = null
        windowManager = null
    }

    private fun dpToPx(dp: Float): Int {
        val dm = (uiContext ?: serviceContext).resources.displayMetrics
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, dm).roundToInt()
    }

    // ---- SystemActionBridge implementations ----

    override fun toggleFlashlight(): Boolean {
        val cm = cameraManager ?: return flashlightOn
        return runCatching {
            val id = torchCameraId ?: findTorchCameraId(cm)
            if (id != null) {
                torchCameraId = id
                val next = !flashlightOn
                cm.setTorchMode(id, next)
                flashlightOn = next
                engine.setFlashlightState(next)
                triggerHaptic(false)
            }
            flashlightOn
        }.getOrDefault(flashlightOn)
    }

    override fun takeScreenshot() {
        val action = onTakeScreenshot
        if (action != null) {
            triggerHaptic(false)
            action()
        } else {
            val msg = if (engine.settings.value.language == AppLanguage.ARABIC) {
                "إيماءة لقطة الشاشة تتطلب تفعيل خدمة الوصول الاختيارية"
            } else {
                "Screenshot gesture requires optional Accessibility Service"
            }
            mainHandler.post { Toast.makeText(serviceContext, msg, Toast.LENGTH_SHORT).show() }
        }
    }

    override fun lockScreen() {
        val action = onLockScreen
        if (action != null) {
            triggerHaptic(false)
            action()
        } else {
            val msg = if (engine.settings.value.language == AppLanguage.ARABIC) {
                "إيماءة قفل الشاشة تتطلب تفعيل خدمة الوصول الاختيارية"
            } else {
                "Lock screen gesture requires optional Accessibility Service"
            }
            mainHandler.post { Toast.makeText(serviceContext, msg, Toast.LENGTH_SHORT).show() }
        }
    }

    override fun launchApp(packageName: String) {
        if (packageName.isBlank()) return
        runCatching {
            val intent = serviceContext.packageManager.getLaunchIntentForPackage(packageName) ?: return
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            serviceContext.startActivity(intent)
        }
    }

    override fun openPendingIntent(pendingIntent: PendingIntent?, fallbackPackage: String?) {
        var launched = false
        if (pendingIntent != null) {
            launched = runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    val opts = ActivityOptions.makeBasic().apply {
                        setPendingIntentBackgroundActivityStartMode(
                            ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                        )
                    }
                    pendingIntent.send(serviceContext, 0, null, null, null, null, opts.toBundle())
                } else {
                    pendingIntent.send()
                }
                true
            }.getOrDefault(false)
        }
        if (!launched && !fallbackPackage.isNullOrBlank()) {
            launchApp(fallbackPackage)
        }
    }

    override fun getCurrentVolumeFraction(): Float {
        val am = audioManager ?: return 0.5f
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
        lastSetVolumeIndex = cur
        return (cur.toFloat() / max.toFloat()).coerceIn(0f, 1f)
    }

    override fun setVolumeFraction(fraction: Float): Int {
        val am = audioManager ?: return 0
        val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val targetIdx = (fraction.coerceIn(0f, 1f) * max).roundToInt().coerceIn(0, max)
        if (targetIdx != lastSetVolumeIndex) {
            lastSetVolumeIndex = targetIdx
            am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIdx, 0)
        }
        return (fraction.coerceIn(0f, 1f) * 100f).roundToInt()
    }

    override fun getCurrentBrightnessFraction(): Float? {
        if (!Settings.System.canWrite(serviceContext)) return null
        deviceMaxBrightness = PermissionUtils.getDeviceMaxBrightness(serviceContext)
        val cur = Settings.System.getInt(
            serviceContext.contentResolver,
            Settings.System.SCREEN_BRIGHTNESS,
            deviceMaxBrightness / 2
        )
        return (cur.toFloat() / deviceMaxBrightness.toFloat()).coerceIn(0.04f, 1f)
    }

    override fun setBrightnessFraction(fraction: Float): Int? {
        if (!Settings.System.canWrite(serviceContext)) return null
        val clamped = fraction.coerceIn(0.04f, 1f)
        val maxVal = deviceMaxBrightness.coerceAtLeast(255)
        val minVal = (maxVal * 0.04f).roundToInt().coerceAtLeast(10)
        val raw = (clamped * maxVal).roundToInt().coerceIn(minVal, maxVal)
        brightnessWriteChannel.value = raw
        return (clamped * 100f).roundToInt()
    }

    override fun copyTextToClipboard(text: String) {
        val cm = serviceContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("Falcon Notch", text))
        scope.launch(Dispatchers.IO) {
            pocketRepository.markClipboardSeen(text)
        }
        triggerHaptic(false)
    }

    override fun requestClipboardCapture(force: Boolean) {
        clipboardFocusTimeoutJob?.cancel()
        if (!force) {
            // Defer auto-clipboard capture until AFTER the card open animation settles so WMS focus
            // switches NEVER hitch Frame 0-5 of the card bloom!
            clipboardFocusTimeoutJob = scope.launch {
                delay(260L)
                val snap = engine.snapshot.value
                if (snap.displayState == IslandDisplayState.EXPANDED &&
                    snap.expandedPanel == ExpandedPanel.POCKET
                ) {
                    executeClipboardCapture(force = false)
                }
            }
            return
        }
        executeClipboardCapture(force = true)
    }

    private fun executeClipboardCapture(force: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            readClipboardNow(force = force)
            return
        }
        scope.launch {
            pendingClipboardCapture = true
            pendingClipboardForce = force
            updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
            clipboardFocusTimeoutJob?.cancel()
            clipboardFocusTimeoutJob = launch {
                delay(280L)
                if (pendingClipboardCapture) {
                    val f = pendingClipboardForce
                    pendingClipboardCapture = false
                    pendingClipboardForce = false
                    readClipboardNow(force = f)
                    updateOverlayWindowParams(engine.snapshot.value, engine.settings.value)
                }
            }
        }
    }

    private fun readClipboardNow(force: Boolean) {
        val cm = serviceContext.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val clip = runCatching { cm.primaryClip }.getOrNull() ?: return
        if (clip.itemCount > 0) {
            val text = clip.getItemAt(0)?.coerceToText(serviceContext)?.toString()?.trim()
            if (!text.isNullOrBlank()) {
                scope.launch(Dispatchers.IO) {
                    if (force) {
                        pocketRepository.addItem(text, isNote = false)
                    } else {
                        pocketRepository.addClipboardIfNew(text)
                    }
                }
            }
        }
    }

    override fun triggerHaptic(strong: Boolean) {
        if (!engine.settings.value.enableHaptics) return
        scope.launch(Dispatchers.Default) {
            runCatching {
                val duration = if (strong) 28L else 11L
                val amplitude = if (strong) 145 else 54
                cachedVibrator?.vibrate(VibrationEffect.createOneShot(duration, amplitude))
            }
        }
    }

    override fun sendQuickReply(replyAction: ReplyActionData, replyText: String): Boolean {
        val trimmed = replyText.trim()
        if (trimmed.isEmpty()) return false
        return runCatching {
            val intent = Intent()
            val bundle = Bundle().apply {
                putCharSequence(replyAction.remoteInput.resultKey, trimmed)
            }
            RemoteInput.addResultsToIntent(arrayOf(replyAction.remoteInput), intent, bundle)
            replyAction.actionIntent.send(serviceContext, 0, intent)
            triggerHaptic(false)
            true
        }.getOrDefault(false)
    }
}
