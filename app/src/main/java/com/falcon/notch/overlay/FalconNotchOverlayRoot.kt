package com.falcon.notch.overlay

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.falcon.notch.data.AnimationSpeedPreset
import com.falcon.notch.data.AppLanguage
import com.falcon.notch.data.CalibrationPreviewMode
import com.falcon.notch.data.CameraPosition
import com.falcon.notch.data.DoubleTapAction
import com.falcon.notch.data.LongPressAction
import com.falcon.notch.data.NotchSettings
import com.falcon.notch.data.PocketRepository
import com.falcon.notch.data.SwipeGestureAction
import com.falcon.notch.data.VisibilityMode
import com.falcon.notch.state.ExpandedPanel
import com.falcon.notch.state.IslandActivity
import com.falcon.notch.state.IslandDisplayState
import com.falcon.notch.state.IslandSnapshot
import com.falcon.notch.state.IslandStateEngine
import com.falcon.notch.state.SystemPopupKind
import com.falcon.notch.ui.i18n.EnglishStrings
import com.falcon.notch.ui.i18n.LocalStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

// Zero-bounce Velvet Fluid curves: explosive camera launch + feather-soft landing!
private val VelvetOpenEasing = CubicBezierEasing(0.16f, 1.0f, 0.30f, 1.0f)
private val BulletBloomEasing = CubicBezierEasing(0.10f, 0.98f, 0.22f, 1.0f)
private val VelvetCloseEasing = CubicBezierEasing(0.32f, 0.0f, 0.16f, 1.0f)

/**
 * Window 1 — Compact Pill & Invisible Camera Touch Zone:
 * Always stays at compact pill size anchored to the physical punch-hole camera.
 * Never resizes to expanded card width, so SurfaceFlinger NEVER triggers a leftward move leash!
 */
@Composable
fun FalconCompactOverlayRoot(
    engine: IslandStateEngine,
    isApplicationOverlayMode: Boolean = false,
    isExpandedCovering: Boolean = false,
    isCrossWindowBlurActive: Boolean = false,
    useTightWindowBounds: Boolean = false,
    onWindowBlurSpecChanged: (active: Boolean, cornerRadiusPx: Float, blurRadiusPx: Int) -> Unit = { _, _, _ -> }
) {
    val snapshot by engine.snapshot.collectAsState()
    val settings by engine.settings.collectAsState()
    val scope = rememberCoroutineScope()
    val screenWidthDp = LocalConfiguration.current.screenWidthDp
    val density = LocalDensity.current

    // Honor the user's chosen app language & layout direction seamlessly in the live notch!
    val strings = remember(settings.language) { com.falcon.notch.ui.i18n.stringsFor(settings.language) }
    val layoutDir = if (settings.language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    var isScrubVisible by remember { mutableStateOf(false) }
    var isScrubVolume by remember { mutableStateOf(true) }
    val scrubFraction = remember { mutableFloatStateOf(0.5f) }
    val scrubPercent = remember { mutableIntStateOf(50) }
    var hudHideJob by remember { mutableStateOf<Job?>(null) }
    var lastRenderedActivity by remember { mutableStateOf<IslandActivity?>(null) }

    val onScrubStartOrMove: (Boolean, Float, Int) -> Unit = { isVol, frac, pct ->
        hudHideJob?.cancel()
        isScrubVolume = isVol
        scrubFraction.floatValue = frac
        scrubPercent.intValue = pct
        if (!isScrubVisible) {
            isScrubVisible = true
            engine.setGestureScrubbing(true)
        }
    }

    val onScrubEnd: () -> Unit = {
        hudHideJob?.cancel()
        hudHideJob = scope.launch {
            delay(1000L)
            isScrubVisible = false
            engine.setGestureScrubbing(false)
        }
    }

    // Determine whether a compact capsule should exist independently of displayState == EXPANDED!
    // Otherwise opening the card from HIDDEN would flip EXPANDED != HIDDEN and pop the capsule behind the card!
    val hasVisibleCompactPill = isScrubVisible ||
        snapshot.isCalibrationPreview ||
        snapshot.primaryActivity != null ||
        settings.visibilityMode == VisibilityMode.ALWAYS_ON
    val isHidden = !hasVisibleCompactPill ||
        !settings.masterEnabled ||
        snapshot.isDeviceLocked ||
        (settings.hideInLandscape && snapshot.isLandscape && !snapshot.isCalibrationPreview)
    val isExpanded = snapshot.displayState == IslandDisplayState.EXPANDED && !isScrubVisible
    val isSplit = snapshot.displayState == IslandDisplayState.SPLIT &&
        snapshot.secondaryActivity != null &&
        !isScrubVisible

    var keepVisibleMounted by remember { mutableStateOf(!isHidden) }
    var isCompactRevealSettled by remember { mutableStateOf(!isHidden) }
    val showVisible = !isHidden || keepVisibleMounted

    LaunchedEffect(snapshot.primaryActivity, snapshot.backgroundMusic, showVisible) {
        val current = snapshot.primaryActivity ?: snapshot.backgroundMusic
        if (current != null) {
            lastRenderedActivity = current
        } else if (!showVisible) {
            lastRenderedActivity = null
        }
    }

    val revealAnim = remember { Animatable(if (isHidden) 0f else 1f) }
    val shimmerAnim = remember { Animatable(-0.5f) }

    val compactOpenMs = when (settings.animationSpeedPreset) {
        AnimationSpeedPreset.BULLET -> 80
        AnimationSpeedPreset.FAST -> 105
        AnimationSpeedPreset.SMOOTH -> 145
    }
    val compactShimmerOpenMs = when (settings.animationSpeedPreset) {
        AnimationSpeedPreset.BULLET -> 95
        AnimationSpeedPreset.FAST -> 130
        AnimationSpeedPreset.SMOOTH -> 185
    }
    val compactCloseMs = when (settings.animationSpeedPreset) {
        AnimationSpeedPreset.BULLET -> 115
        AnimationSpeedPreset.FAST -> 145
        AnimationSpeedPreset.SMOOTH -> 190
    }

    LaunchedEffect(isHidden, isExpanded, isExpandedCovering) {
        if (isExpanded || isExpandedCovering) {
            // While expanded window covers the screen, lock compact state silently so zero recoil occurs on return!
            isCompactRevealSettled = false
            if (isHidden) {
                revealAnim.snapTo(0f)
                keepVisibleMounted = false
            } else {
                keepVisibleMounted = true
                revealAnim.snapTo(1f)
            }
        } else if (!isHidden) {
            val emergingFromHidden = !keepVisibleMounted || revealAnim.value < 0.99f
            keepVisibleMounted = true
            if (emergingFromHidden) {
                isCompactRevealSettled = false
                // Start cleanly from the circular camera punch-hole silhouette with ZERO dead delay!
                if (revealAnim.value <= 0.01f) {
                    revealAnim.snapTo(0.08f)
                }
                launch {
                    shimmerAnim.snapTo(-0.35f)
                    shimmerAnim.animateTo(1.45f, tween(compactShimmerOpenMs, easing = FastOutSlowInEasing))
                }
                revealAnim.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(
                        durationMillis = compactOpenMs,
                        easing = BulletBloomEasing
                    )
                )
            }
            isCompactRevealSettled = true
        } else if (keepVisibleMounted) {
            isCompactRevealSettled = false
            launch {
                shimmerAnim.snapTo(1.35f)
                shimmerAnim.animateTo(-0.35f, tween((compactCloseMs * 0.9f).toInt(), easing = FastOutSlowInEasing))
            }
            revealAnim.animateTo(
                targetValue = 0f,
                animationSpec = tween(
                    durationMillis = compactCloseMs,
                    easing = FastOutSlowInEasing
                )
            )
            keepVisibleMounted = false
        } else {
            isCompactRevealSettled = false
        }
    }

    val showBellPendant = snapshot.hasUnseenNotifications &&
        snapshot.recentNotifications.isNotEmpty() &&
        snapshot.primaryActivity !is IslandActivity.IncomingNotification &&
        settings.enableNotifications &&
        settings.masterEnabled &&
        !isExpanded &&
        !isExpandedCovering &&
        !isScrubVisible &&
        !snapshot.isCalibrationPreview &&
        !snapshot.isGamingModeActive

    val activeForDisplay = if (isHidden) {
        lastRenderedActivity
    } else {
        snapshot.primaryActivity ?: snapshot.backgroundMusic
    }
    val compactOpacity = resolveCompactPillOpacity(
        settings = settings,
        activeForDisplay = activeForDisplay,
        isCalibrationPreview = snapshot.isCalibrationPreview,
        calibrationPreviewMode = snapshot.calibrationPreviewMode
    )
    val effectiveCompactOpacity = if (snapshot.isGamingModeActive && !isScrubVisible && !snapshot.isCalibrationPreview) {
        (compactOpacity * 0.76f).coerceAtLeast(0.25f)
    } else {
        compactOpacity
    }
    val compactHeightDp = computeCompactHeightDp(
        settings = settings,
        isGamingModeActive = snapshot.isGamingModeActive,
        isScrubVisible = isScrubVisible,
        isCalibrationPreview = snapshot.isCalibrationPreview
    )
    val compactCornerDp = ((compactHeightDp.value * settings.cornerRadiusPercent) / 100f).dp
    val compactCanBlur = useTightWindowBounds &&
        showVisible &&
        !isHidden &&
        !isExpanded &&
        !isExpandedCovering &&
        !isSplit &&
        !showBellPendant &&
        !snapshot.suppressOverlayForScreenshot &&
        isCompactRevealSettled
    val compactBlurPx = if (compactCanBlur) {
        computeEffectiveBlurRadiusPx(settings.frostBlurIntensity, effectiveCompactOpacity, density.density)
    } else {
        0
    }
    val compactCornerPx = with(density) { compactCornerDp.toPx() }
    LaunchedEffect(compactCanBlur, compactCornerPx, compactBlurPx, isCrossWindowBlurActive) {
        onWindowBlurSpecChanged(compactCanBlur && compactBlurPx > 0, compactCornerPx, compactBlurPx)
    }

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides layoutDir,
        LocalNotchMarqueeEnabled provides (!isHidden && !isExpanded && !isExpandedCovering),
        LocalCrossWindowBlurActive provides (isCrossWindowBlurActive && compactCanBlur && compactBlurPx > 0)
    ) {
        // Precision camera-centered touch zone + optional Hanging Red Bell Pendant when main pill is hidden!
        if (!showVisible) {
            if (!isExpanded && !isExpandedCovering && settings.masterEnabled && !snapshot.isGamingModeActive) {
                val touchActive = settings.invisibleCameraTouchZone || showBellPendant
                if (touchActive) {
                    val touchW = (settings.cameraGapWidth + 12f).coerceIn(44f, 56f).dp
                    val touchH = 26.dp
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier
                                .size(width = touchW, height = touchH)
                                .then(
                                    if (settings.invisibleCameraTouchZone) {
                                        Modifier.unifiedNotchGestures(
                                            settings = settings,
                                            engine = engine,
                                            scope = scope,
                                            isExpanded = false,
                                            onSingleTapImmediate = {
                                                expandSmartFromNotch(engine, snapshot, settings)
                                            },
                                            onScrubMove = onScrubStartOrMove,
                                            onScrubEnd = onScrubEnd
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                        )
                        if (showBellPendant) {
                            CameraBellPendant(
                                unreadCount = snapshot.recentNotifications.size,
                                modifier = Modifier.offset(y = (-2).dp),
                                onClick = { engine.expand(ExpandedPanel.NOTIFICATIONS) }
                            )
                        }
                    }
                }
            }
            return@CompositionLocalProvider
        }

        val accentColor = resolveNotchAccent(
            activeForDisplay = activeForDisplay,
            settings = settings,
            isScrubVisible = isScrubVisible,
            isScrubVolume = isScrubVolume,
            isCalibrationPreview = snapshot.isCalibrationPreview,
            calibrationPreviewMode = snapshot.calibrationPreviewMode,
            glassStyle = settings.glassStyle
        )
        val compactBgArgb = resolveCompactPillBgColor(
            settings = settings,
            activeForDisplay = activeForDisplay,
            isCalibrationPreview = snapshot.isCalibrationPreview,
            calibrationPreviewMode = snapshot.calibrationPreviewMode
        )
        val compactRimArgb = resolveCompactPillRimColor(
            settings = settings,
            activeForDisplay = activeForDisplay,
            isCalibrationPreview = snapshot.isCalibrationPreview,
            calibrationPreviewMode = snapshot.calibrationPreviewMode
        )

        val compactWidthDp = computeCompactWidthDp(
            settings = settings,
            screenWidthDp = screenWidthDp,
            activeForDisplay = activeForDisplay,
            isCalibrationPreview = snapshot.isCalibrationPreview,
            calibrationPreviewMode = snapshot.calibrationPreviewMode,
            isScrubVisible = isScrubVisible,
            isGamingModeActive = snapshot.isGamingModeActive
        )
        // Match the physical punch-hole lens circle so the pill expands/retracts cleanly from both sides into the lens!
        val cameraDropletDp = settings.cameraGapWidth.coerceIn(22f, compactHeightDp.value.coerceAtLeast(26f)).dp

        val splitBubbleBlock: @Composable () -> Unit = {
            AnimatedVisibility(
                visible = isSplit && !isHidden && !snapshot.isCalibrationPreview,
                enter = fadeIn(tween(200)) + scaleIn(
                    initialScale = 0.55f,
                    animationSpec = tween(240, easing = VelvetOpenEasing)
                ),
                exit = fadeOut(tween(150)) + scaleOut(
                    targetScale = 0.55f,
                    animationSpec = tween(180, easing = VelvetCloseEasing)
                )
            ) {
                val sec = snapshot.secondaryActivity
                if (sec != null) {
                    LiquidGlassContainer(
                        modifier = Modifier
                            .size(compactHeightDp)
                            .clickable { engine.swapPrimaryAndSecondary() },
                        shape = CircleShape,
                        accentColor = Color(sec.accentColor),
                        glassStyle = settings.glassStyle,
                        customNotchColorArgb = settings.customNotchColor,
                        customRimColorArgb = compactRimArgb,
                        glassOpacity = settings.glassOpacity,
                        frostBlurIntensity = settings.frostBlurIntensity,
                        rimGlowIntensity = settings.rimGlowIntensity,
                        elevation = 8.dp
                    ) {
                        Box(
                            modifier = Modifier.size(compactHeightDp),
                            contentAlignment = Alignment.Center
                        ) {
                            SplitSecondaryBubbleContent(sec, settings)
                        }
                    }
                }
            }
        }

        // Keep outer Row in physical LTR so RIGHT-anchored pill stays 100% flush with the camera!
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (settings.cameraPosition == CameraPosition.RIGHT) {
                        splitBubbleBlock()
                    }

                val pillShellMod = if (useTightWindowBounds) {
                    Modifier
                        .width(compactWidthDp)
                        .height(compactHeightDp)
                } else {
                    Modifier
                        .width(compactWidthDp + 12.dp)
                        .height(compactHeightDp + 6.dp)
                }

                LiquidMorphContainer(
                    progressProvider = { revealAnim.value },
                    shimmerProvider = { shimmerAnim.value },
                    startWidthDp = cameraDropletDp,
                    startHeightDp = cameraDropletDp.coerceAtMost(compactHeightDp),
                    startCornerDp = cameraDropletDp * 0.5f,
                    endCornerDp = compactCornerDp,
                    anchorTop = false,
                    cameraPosition = settings.cameraPosition,
                    cameraGapWidthDp = settings.cameraGapWidth.dp,
                    accentColor = accentColor,
                    glassStyle = settings.glassStyle,
                    customNotchColorArgb = compactBgArgb,
                    customRimColorArgb = compactRimArgb,
                    glassOpacity = effectiveCompactOpacity,
                    frostBlurIntensity = settings.frostBlurIntensity,
                    rimGlowIntensity = settings.rimGlowIntensity,
                    fadeShellAtZero = true,
                    useTightWindowBounds = useTightWindowBounds,
                    modifier = pillShellMod
                        .unifiedNotchGestures(
                            settings = settings,
                            engine = engine,
                            scope = scope,
                            isExpanded = false,
                            onSingleTapImmediate = {
                                if (snapshot.primaryActivity != null || snapshot.isCalibrationPreview) {
                                    engine.expand(ExpandedPanel.ACTIVE_CONTENT)
                                } else {
                                    expandSmartFromNotch(engine, snapshot, settings)
                                }
                            },
                            onScrubMove = onScrubStartOrMove,
                            onScrubEnd = onScrubEnd
                        )
                ) {
                    val contentPivotX = when (settings.cameraPosition) {
                        CameraPosition.CENTER -> 0.5f
                        CameraPosition.RIGHT -> 0.86f
                        CameraPosition.LEFT -> 0.14f
                    }
                    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                        Box(
                            modifier = Modifier
                                .width(compactWidthDp)
                                .height(compactHeightDp)
                                .graphicsLayer {
                                    val r = revealAnim.value.coerceIn(0f, 1f)
                                    // Pull both left and right wings cleanly into the camera hole when closing,
                                    // and bloom symmetrically outward from the camera hole when opening!
                                    transformOrigin = TransformOrigin(contentPivotX, 0.5f)
                                    alpha = ((r - 0.16f) / 0.56f).coerceIn(0f, 1f)
                                    scaleX = 0.42f + 0.58f * r
                                    scaleY = 0.74f + 0.26f * r
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isScrubVisible) {
                                ZeroLagScrubHudPill(
                                    isVolume = isScrubVolume,
                                    fractionState = scrubFraction,
                                    percentState = scrubPercent,
                                    cameraGap = settings.cameraGapWidth.dp,
                                    cameraPosition = settings.cameraPosition,
                                    fgColor = notchForegroundColor(compactBgArgb)
                                )
                            } else {
                                val touchOverlayAlign = when (settings.cameraPosition) {
                                    CameraPosition.CENTER -> Alignment.Center
                                    CameraPosition.LEFT -> Alignment.CenterStart
                                    CameraPosition.RIGHT -> Alignment.CenterEnd
                                }
                                Box(contentAlignment = Alignment.Center) {
                                    CompactPillContent(
                                        activity = activeForDisplay,
                                        settings = settings,
                                        isGamingMode = snapshot.isGamingModeActive,
                                        isCalibrationPreview = snapshot.isCalibrationPreview,
                                        calibrationPreviewMode = snapshot.calibrationPreviewMode,
                                        unreadNotifCount = snapshot.recentNotifications.size
                                    )
                                    if (snapshot.isCalibrationPreview &&
                                        snapshot.calibrationPreviewMode == CalibrationPreviewMode.PILL_RING &&
                                        settings.invisibleCameraTouchZone
                                    ) {
                                        val touchOutlineW = (settings.cameraGapWidth + 24f).coerceIn(54f, 68f).dp
                                        val touchOutlineH = settings.compactHeight.coerceIn(26f, 44f).dp
                                        val edgePad = if (settings.cameraPosition == CameraPosition.CENTER) 0.dp else 10.dp
                                        Box(
                                            modifier = Modifier
                                                .align(touchOverlayAlign)
                                                .padding(horizontal = edgePad)
                                                .size(width = touchOutlineW, height = touchOutlineH)
                                                .background(
                                                    color = Color(0xFF00E5FF).copy(alpha = 0.11f),
                                                    shape = RoundedCornerShape(999.dp)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                if (settings.cameraPosition != CameraPosition.RIGHT) {
                    splitBubbleBlock()
                }
            }

            if (!isHidden && showBellPendant) {
                val outerPadX = if (useTightWindowBounds) 0f else 6f
                val cameraEdgeCenterPad = (outerPadX + 5f + settings.cameraGapWidth * 0.5f - 27f).coerceAtLeast(0f).dp
                val pendantAlignMod = when (settings.cameraPosition) {
                    CameraPosition.RIGHT -> Modifier
                        .align(Alignment.End)
                        .padding(end = cameraEdgeCenterPad)
                    CameraPosition.LEFT -> Modifier
                        .align(Alignment.Start)
                        .padding(start = cameraEdgeCenterPad)
                    CameraPosition.CENTER -> Modifier.align(Alignment.CenterHorizontally)
                }
                CameraBellPendant(
                    unreadCount = snapshot.recentNotifications.size,
                    modifier = pendantAlignMod.offset(y = (-2).dp),
                    onClick = { engine.expand(ExpandedPanel.NOTIFICATIONS) }
                )
            }
            }
        }
    }
}

/**
 * Sleek crimson pendant hanging below the camera punch-hole when unseen alerts are waiting.
 * Gently swings the bell on a thin metallic/red cord and opens the notifications card on tap.
 */
@Composable
private fun CameraBellPendant(
    unreadCount: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val dropProgress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        dropProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 85, easing = BulletBloomEasing)
        )
    }
    val transition = rememberInfiniteTransition(label = "bellPendant")
    val swingAngle by transition.animateFloat(
        initialValue = -16f,
        targetValue = 16f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellSwing"
    )
    val glowPulse by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 620, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bellGlow"
    )
    val latestOnClick by rememberUpdatedState(onClick)
    val darkBloodEdge = Color(0xFF520005)
    val deepBloodFill = Color(0xFF7A0008)
    val bloodCrimson = Color(0xFFD6000F)
    val brightBloodBell = Color(0xFFFF1722)

    Column(
        modifier = modifier
            .width(54.dp)
            .graphicsLayer {
                val d = dropProgress.value.coerceIn(0f, 1f)
                transformOrigin = TransformOrigin(0.5f, 0f)
                translationY = -(1f - d) * 14.dp.toPx()
                scaleY = 0.45f + 0.55f * d
                alpha = (d * 2.4f).coerceIn(0f, 1f)
            }
            // Launch expanded alerts IMMEDIATELY on finger-down (0ms release wait, matching camera zone speed)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    latestOnClick()
                }
            }
            .padding(bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Slim hanging blood-red cord anchored cleanly below the camera cutout
        Canvas(
            modifier = Modifier
                .width(12.dp)
                .height(13.dp)
        ) {
            val cx = size.width * 0.5f
            drawCircle(
                color = brightBloodBell.copy(alpha = 0.92f * glowPulse),
                radius = 2.5.dp.toPx(),
                center = Offset(cx, 2.2.dp.toPx())
            )
            drawLine(
                brush = Brush.verticalGradient(
                    colors = listOf(darkBloodEdge, bloodCrimson, brightBloodBell)
                ),
                start = Offset(cx, 2.5.dp.toPx()),
                end = Offset(cx, size.height),
                strokeWidth = 2.1.dp.toPx(),
                cap = StrokeCap.Round
            )
        }

        // Swinging Blood-Red Bell Charm pivoted right at the cord attachment!
        Box(
            modifier = Modifier
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.0f)
                    rotationZ = swingAngle
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                deepBloodFill.copy(alpha = 0.96f),
                                Color(0xFF420004).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .border(
                        width = 1.4.dp,
                        color = bloodCrimson.copy(alpha = 0.85f + 0.15f * glowPulse),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.NotificationsActive,
                    contentDescription = null,
                    tint = brightBloodBell,
                    modifier = Modifier.size(15.5.dp)
                )
            }
            if (unreadCount > 1) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 3.dp, y = 2.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(bloodCrimson)
                        .border(0.8.dp, darkBloodEdge, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (unreadCount > 9) "9+" else unreadCount.toString(),
                        color = Color.White,
                        style = TextStyle(fontSize = 6.5.sp, fontWeight = FontWeight.ExtraBold),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

/**
 * Window 2 — Dedicated Fixed-Width Expanded Card:
 * Never shrinks its WindowManager frame horizontally when collapsing back to compact pill.
 * Morphs its GPU RoundRect smoothly down to the exact compact pill rect, then hands off
 * invisibly to Window 1 with ZERO leftward pull and ZERO blink!
 */
@Composable
fun FalconExpandedOverlayRoot(
    engine: IslandStateEngine,
    pocketRepository: PocketRepository,
    isCrossWindowBlurActive: Boolean = false,
    useTightWindowBounds: Boolean = false,
    onWindowBlurSpecChanged: (active: Boolean, cornerRadiusPx: Float, blurRadiusPx: Int) -> Unit = { _, _, _ -> },
    onExpandedOpenVisible: () -> Unit,
    onExpandedCloseStarted: () -> Unit,
    onExpandedCloseFinished: (returningToCompact: Boolean) -> Unit
) {
    val snapshot by engine.snapshot.collectAsState()
    val settings by engine.settings.collectAsState()
    val pocketItems by pocketRepository.itemsFlow.collectAsState(initial = emptyList())
    val localConfig = LocalConfiguration.current
    val screenWidthDp = localConfig.screenWidthDp
    val screenHeightDp = localConfig.screenHeightDp
    val density = LocalDensity.current

    // Honor the user's chosen app language & layout direction seamlessly in the live notch!
    val strings = remember(settings.language) { com.falcon.notch.ui.i18n.stringsFor(settings.language) }
    val layoutDir = if (settings.language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr

    val isExpanded = snapshot.displayState == IslandDisplayState.EXPANDED && !snapshot.isGestureScrubbing
    var keepExpandedMounted by remember { mutableStateOf(isExpanded) }
    var isExpandedRevealSettled by remember { mutableStateOf(isExpanded) }
    var openedFromHidden by remember { mutableStateOf(false) }
    var closingToHidden by remember { mutableStateOf(false) }
    var lastNonExpandedWasHidden by remember { mutableStateOf(snapshot.displayState == IslandDisplayState.HIDDEN) }
    var lastRenderedActivity by remember { mutableStateOf<IslandActivity?>(null) }

    val showExpanded = isExpanded || keepExpandedMounted

    LaunchedEffect(snapshot.displayState, isExpanded, keepExpandedMounted) {
        if (!isExpanded && !keepExpandedMounted) {
            lastNonExpandedWasHidden = snapshot.displayState == IslandDisplayState.HIDDEN
        }
    }

    LaunchedEffect(snapshot.primaryActivity, snapshot.backgroundMusic, showExpanded) {
        val current = snapshot.primaryActivity ?: snapshot.backgroundMusic
        if (current != null) {
            lastRenderedActivity = current
        } else if (!showExpanded) {
            lastRenderedActivity = null
        }
    }

    val expandAnim = remember { Animatable(if (isExpanded) 1f else 0f) }
    val shimmerAnim = remember { Animatable(-0.5f) }

    val compactIsEmptyNow = !snapshot.isCalibrationPreview &&
        snapshot.primaryActivity == null &&
        settings.visibilityMode != VisibilityMode.ALWAYS_ON &&
        !snapshot.isGestureScrubbing

    val currentOpenedFromHidden = lastNonExpandedWasHidden || compactIsEmptyNow
    val rocketStartFrac = when (settings.animationSpeedPreset) {
        AnimationSpeedPreset.BULLET -> if (currentOpenedFromHidden) 0.72f else 0.76f
        AnimationSpeedPreset.FAST -> if (currentOpenedFromHidden) 0.62f else 0.66f
        AnimationSpeedPreset.SMOOTH -> if (currentOpenedFromHidden) 0.44f else 0.50f
    }

    LaunchedEffect(isExpanded) {
        if (isExpanded) {
            val wasAlreadyClosing = keepExpandedMounted && expandAnim.value > 0.02f
            isExpandedRevealSettled = false
            if (!wasAlreadyClosing) {
                openedFromHidden = currentOpenedFromHidden
                closingToHidden = false
                expandAnim.snapTo(rocketStartFrac)
            } else {
                closingToHidden = false
            }
            keepExpandedMounted = true
            onExpandedOpenVisible()
            if (settings.animationSpeedPreset == AnimationSpeedPreset.SMOOTH &&
                settings.expandedCardStyle != com.falcon.notch.data.ExpandedCardStyle.EDITORIAL_MONO &&
                settings.expandedCardStyle != com.falcon.notch.data.ExpandedCardStyle.MINIMAL_FLAT
            ) {
                launch {
                    shimmerAnim.snapTo(-0.35f)
                    shimmerAnim.animateTo(1.45f, tween(80, easing = FastOutSlowInEasing))
                }
            } else {
                shimmerAnim.snapTo(-0.5f)
            }
            val expandOpenMs = when (settings.animationSpeedPreset) {
                AnimationSpeedPreset.BULLET -> 24
                AnimationSpeedPreset.FAST -> 38
                AnimationSpeedPreset.SMOOTH -> 68
            }
            expandAnim.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = expandOpenMs,
                    easing = BulletBloomEasing
                )
            )
            isExpandedRevealSettled = true
        } else if (keepExpandedMounted) {
            isExpandedRevealSettled = false
            val liveSnap = engine.snapshot.value
            val returningToCompact = (liveSnap.displayState != IslandDisplayState.HIDDEN) || liveSnap.isGestureScrubbing
            closingToHidden = !returningToCompact
            onExpandedCloseStarted()
            try {
                if (settings.animationSpeedPreset != AnimationSpeedPreset.BULLET &&
                    settings.expandedCardStyle != com.falcon.notch.data.ExpandedCardStyle.EDITORIAL_MONO &&
                    settings.expandedCardStyle != com.falcon.notch.data.ExpandedCardStyle.MINIMAL_FLAT
                ) {
                    launch {
                        shimmerAnim.snapTo(1.35f)
                        shimmerAnim.animateTo(-0.35f, tween(55, easing = FastOutSlowInEasing))
                    }
                }
                val expandCloseMs = when (settings.animationSpeedPreset) {
                    AnimationSpeedPreset.BULLET -> 40
                    AnimationSpeedPreset.FAST -> 56
                    AnimationSpeedPreset.SMOOTH -> 85
                }
                expandAnim.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(
                        durationMillis = expandCloseMs,
                        easing = VelvetCloseEasing
                    )
                )
                onExpandedCloseFinished(returningToCompact)
            } finally {
                // Guarantee clean handoff reset even if LaunchedEffect cancels mid-animation!
                if (!engine.snapshot.value.let { it.displayState == IslandDisplayState.EXPANDED && !it.isGestureScrubbing }) {
                    val stillReturning = (engine.snapshot.value.displayState != IslandDisplayState.HIDDEN) ||
                        engine.snapshot.value.isGestureScrubbing
                    onExpandedCloseFinished(stillReturning)
                    isExpandedRevealSettled = false
                    keepExpandedMounted = false
                    closingToHidden = false
                }
            }
        } else {
            isExpandedRevealSettled = false
        }
    }

    val widthFrac = settings.expandedWidthPercent.coerceIn(68, 100) / 100f
    // Keep 8dp outer margin on each side + optional LiquidMorphContainer glow padding strictly inside screenWidthDp
    // so ALL 4 rounded borders + glow halo stay 100% visible even at 100% width!
    val expandedWidthDp = ((screenWidthDp - 24) * widthFrac)
        .coerceIn(210f, (screenWidthDp - 24).coerceAtLeast(210).toFloat()).dp
    val heightScale = settings.expandedHeightScale.coerceIn(0.75f, 1.45f)
    val expandedMinH = (114f * heightScale).coerceIn(88f, 220f).dp
    val expandedTopOffsetDp = maxOf(settings.offsetY, snapshot.cutoutBottomDp + 4f)
    val safeMaxCardH = (screenHeightDp - expandedTopOffsetDp - 24f).coerceAtLeast(260f)
    val expandedCornerDp = settings.expandedCornerRadius.coerceIn(10, 36).dp
    val expandedOpacity = resolveExpandedCardOpacity(settings)

    val expandedCanBlur = useTightWindowBounds &&
        isExpanded &&
        !closingToHidden &&
        !snapshot.suppressOverlayForScreenshot &&
        isExpandedRevealSettled
    val expandedBlurPx = if (expandedCanBlur) {
        computeEffectiveBlurRadiusPx(settings.frostBlurIntensity, expandedOpacity, density.density)
    } else {
        0
    }
    val expandedCornerPx = with(density) { expandedCornerDp.toPx() }
    LaunchedEffect(expandedCanBlur, expandedCornerPx, expandedBlurPx, isCrossWindowBlurActive) {
        onWindowBlurSpecChanged(expandedCanBlur && expandedBlurPx > 0, expandedCornerPx, expandedBlurPx)
    }

    CompositionLocalProvider(
        LocalStrings provides strings,
        LocalLayoutDirection provides layoutDir,
        LocalNotchMarqueeEnabled provides isExpanded,
        LocalCrossWindowBlurActive provides (isCrossWindowBlurActive && expandedCanBlur && expandedBlurPx > 0)
    ) {
        // Keep the full active card tree composed, measured, and bitmap-warm even while closed;
        // when unseen alerts bell is waiting, pre-warm NOTIFICATIONS panel & height so tapping bell blooms at 0ms!
        val prewarmForBell = !showExpanded &&
            snapshot.hasUnseenNotifications &&
            snapshot.recentNotifications.isNotEmpty()
        val cardSnapshot = if (prewarmForBell) {
            snapshot.copy(expandedPanel = ExpandedPanel.NOTIFICATIONS)
        } else {
            snapshot
        }
        val activeForDisplay = snapshot.primaryActivity ?: snapshot.backgroundMusic ?: lastRenderedActivity
        val isViewingMessages = cardSnapshot.expandedPanel == ExpandedPanel.NOTIFICATIONS ||
            activeForDisplay is IslandActivity.IncomingNotification ||
            (cardSnapshot.expandedPanel == ExpandedPanel.ACTIVE_CONTENT &&
                !cardSnapshot.isCalibrationPreview &&
                cardSnapshot.primaryActivity == null &&
                (cardSnapshot.backgroundMusic == null || !settings.enableMusic) &&
                cardSnapshot.recentNotifications.isNotEmpty())
        val needsFullCardHeight = isViewingMessages || cardSnapshot.expandedPanel == ExpandedPanel.POCKET
        val expandedMaxH = if (needsFullCardHeight) {
            safeMaxCardH.dp
        } else {
            (380f * heightScale + 12f).coerceIn(260f, safeMaxCardH).dp
        }
        val accentColor = resolveNotchAccent(
            activeForDisplay = activeForDisplay,
            settings = settings,
            isScrubVisible = false,
            isScrubVolume = true,
            isCalibrationPreview = cardSnapshot.isCalibrationPreview,
            calibrationPreviewMode = cardSnapshot.calibrationPreviewMode,
            glassStyle = settings.glassStyle
        )
        val expandedBgArgb = resolveExpandedCardBgColor(settings)
        val expandedRimArgb = resolveExpandedCardRimColor(settings)

        val compactWidthDp = computeCompactWidthDp(
            settings = settings,
            screenWidthDp = screenWidthDp,
            activeForDisplay = activeForDisplay,
            isCalibrationPreview = cardSnapshot.isCalibrationPreview,
            calibrationPreviewMode = cardSnapshot.calibrationPreviewMode,
            isScrubVisible = false,
            isGamingModeActive = cardSnapshot.isGamingModeActive
        )
        val compactHeightDp = computeCompactHeightDp(
            settings = settings,
            isGamingModeActive = cardSnapshot.isGamingModeActive,
            isScrubVisible = false,
            isCalibrationPreview = cardSnapshot.isCalibrationPreview
        )
        val compactCornerDp = ((compactHeightDp.value * settings.cornerRadiusPercent) / 100f).dp
        // Exact punch-hole camera droplet circle so the expanded card blooms organically straight out of the lens!
        val cameraDropletDp = settings.cameraGapWidth.coerceIn(24f, 32f).dp

        val morphFromOrToHidden = if (isExpanded) openedFromHidden else closingToHidden
        val morphStartW = if (morphFromOrToHidden) cameraDropletDp else compactWidthDp
        val morphStartH = if (morphFromOrToHidden) cameraDropletDp else compactHeightDp
        val morphStartCorner = if (morphFromOrToHidden) (cameraDropletDp * 0.5f) else compactCornerDp
        val compactCenterShiftDp = when {
            morphFromOrToHidden -> 0.dp
            settings.cameraPosition == CameraPosition.RIGHT ->
                ((5f + settings.cameraGapWidth * 0.5f) - (compactWidthDp.value * 0.5f)).dp
            settings.cameraPosition == CameraPosition.LEFT ->
                ((compactWidthDp.value * 0.5f) - (5f + settings.cameraGapWidth * 0.5f)).dp
            else -> 0.dp
        }

        val renderExpandProgress = if (isExpanded && !keepExpandedMounted) rocketStartFrac else expandAnim.value
        val expandedContainerWidth = if (useTightWindowBounds) expandedWidthDp else expandedWidthDp + 16.dp
        LiquidMorphContainer(
            progressProvider = { renderExpandProgress },
            shimmerProvider = { shimmerAnim.value },
            startWidthDp = morphStartW,
            startHeightDp = morphStartH,
            startCornerDp = morphStartCorner,
            endCornerDp = expandedCornerDp,
            anchorTop = true,
            cameraPosition = settings.cameraPosition,
            cameraGapWidthDp = settings.cameraGapWidth.dp,
            startOffsetXDp = compactCenterShiftDp,
            accentColor = accentColor,
            glassStyle = settings.glassStyle,
            cardStyle = settings.expandedCardStyle,
            customNotchColorArgb = expandedBgArgb,
            customRimColorArgb = expandedRimArgb,
            glassOpacity = expandedOpacity,
            frostBlurIntensity = settings.frostBlurIntensity,
            rimGlowIntensity = settings.rimGlowIntensity,
            fadeShellAtZero = morphFromOrToHidden,
            useTightWindowBounds = useTightWindowBounds,
            modifier = Modifier
                .width(expandedContainerWidth)
                .wrapContentHeight()
                .heightIn(min = expandedMinH, max = expandedMaxH)
                .expandedSwipeUpToCollapse(engine = engine)
        ) {
            val camCloseW = (settings.cameraGapWidth + 48f).coerceIn(72f, 104f).dp
            val camCloseH = (snapshot.cutoutBottomDp - settings.offsetY + 4f + (heightScale - 1f) * 14f)
                .coerceIn(22f, 44f).dp
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        // Stay strictly inside LiquidMorphContainer's drawn/clipped boundary when outer halo padding is used.
                        .then(if (useTightWindowBounds) Modifier else Modifier.padding(horizontal = 8.dp, vertical = 6.dp))
                        .graphicsLayer {
                            val e = renderExpandProgress.coerceIn(0f, 1f)
                            // Anchor scaling right at the camera punch-hole (top-center) so content pours straight out of the lens!
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            alpha = ((e - 0.14f) / 0.24f).coerceIn(0f, 1f)
                            translationY = (1f - e) * -2f
                            scaleX = 0.96f + 0.04f * e
                            scaleY = 0.94f + 0.06f * e
                        }
                ) {
                    ExpandedCardContent(
                        snapshot = cardSnapshot,
                        settings = settings,
                        pocketItems = pocketItems,
                        engine = engine,
                        pocketRepository = pocketRepository,
                        isCardVisible = showExpanded
                    )
                }

                // Tapping the same camera punch-hole zone while the card is open closes it right away on DOWN!
                if (isExpanded) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .size(width = camCloseW, height = camCloseH)
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    val down = awaitFirstDown(requireUnconsumed = false)
                                    down.consume()
                                    engine.collapse()
                                }
                            }
                    )
                }
            }
        }
    }
}

private fun expandSmartFromNotch(
    engine: IslandStateEngine,
    snapshot: IslandSnapshot,
    settings: NotchSettings
) {
    // Always land on Live (ACTIVE_CONTENT) as primary screen; Pocket & Alerts remain dedicated sections.
    engine.expand(ExpandedPanel.ACTIVE_CONTENT)
}

@Composable
private fun resolveNotchAccent(
    activeForDisplay: IslandActivity?,
    settings: NotchSettings,
    isScrubVisible: Boolean,
    isScrubVolume: Boolean,
    isCalibrationPreview: Boolean,
    calibrationPreviewMode: CalibrationPreviewMode,
    glassStyle: com.falcon.notch.data.GlassStyle
): Color {
    return remember(activeForDisplay, settings, isScrubVisible, isScrubVolume, isCalibrationPreview, calibrationPreviewMode, glassStyle) {
        when {
            isScrubVisible && isScrubVolume -> Color(0xFF38BDF8)
            isScrubVisible && !isScrubVolume -> Color(0xFFFBBF24)
            isCalibrationPreview -> when (calibrationPreviewMode) {
                CalibrationPreviewMode.NOTIFICATION_PILL ->
                    if (settings.notifAccentColor != 0L) Color(settings.notifAccentColor) else Color(0xFF60A5FA)
                CalibrationPreviewMode.MUSIC_PILL ->
                    if (settings.musicAccentColor != 0L) Color(settings.musicAccentColor)
                    else Color(if (settings.musicWaveColor != 0L) settings.musicWaveColor else 0xFFFF3B30L)
                CalibrationPreviewMode.PILL_RING ->
                    if (settings.idleAccentColor != 0L) Color(settings.idleAccentColor)
                    else if (glassStyle == com.falcon.notch.data.GlassStyle.DYNAMIC_AUTO) Color(0xFF60A5FA)
                    else Color(0xFF38BDF8)
            }
            activeForDisplay == null ->
                if (settings.idleAccentColor != 0L) Color(settings.idleAccentColor) else Color.White
            activeForDisplay is IslandActivity.MusicSession && settings.musicAccentColor != 0L ->
                Color(settings.musicAccentColor)
            activeForDisplay is IslandActivity.IncomingNotification && settings.notifAccentColor != 0L ->
                Color(settings.notifAccentColor)
            else -> Color(activeForDisplay.accentColor)
        }
    }
}

private fun computeCompactWidthDp(
    settings: NotchSettings,
    screenWidthDp: Int,
    activeForDisplay: IslandActivity?,
    isCalibrationPreview: Boolean,
    calibrationPreviewMode: CalibrationPreviewMode,
    isScrubVisible: Boolean,
    isGamingModeActive: Boolean
): Dp {
    val baseW = settings.compactWidth.coerceIn(74f, 240f)
    val maxCompactW = when (settings.cameraPosition) {
        CameraPosition.CENTER -> (screenWidthDp - 36).coerceAtLeast(220).toFloat()
        CameraPosition.RIGHT, CameraPosition.LEFT ->
            ((screenWidthDp * 0.5f) + 5f + (settings.cameraGapWidth * 0.5f) - 10f)
                .coerceIn(170f, (screenWidthDp - 24).toFloat())
    }
    return when {
        isCalibrationPreview -> when (calibrationPreviewMode) {
            CalibrationPreviewMode.PILL_RING -> baseW.coerceAtMost(maxCompactW)
            CalibrationPreviewMode.NOTIFICATION_PILL ->
                (baseW + 20f).coerceIn(96f, minOf(204f, maxCompactW))
            CalibrationPreviewMode.MUSIC_PILL ->
                (baseW + 14f).coerceIn(92f, minOf(212f, maxCompactW))
        }
        isScrubVisible -> (baseW + 34f).coerceIn(124f, minOf(216f, maxCompactW))
        isGamingModeActive -> (baseW + 18f).coerceIn(96f, minOf(204f, maxCompactW))
        activeForDisplay is IslandActivity.IncomingNotification ->
            (baseW + 20f).coerceIn(96f, minOf(204f, maxCompactW))
        activeForDisplay is IslandActivity.SystemPopup ->
            (baseW + 32f).coerceIn(112f, minOf(220f, maxCompactW))
        activeForDisplay is IslandActivity.ActiveCall ->
            (baseW + 30f).coerceIn(112f, minOf(220f, maxCompactW))
        activeForDisplay is IslandActivity.MusicSession ->
            (baseW + 14f).coerceIn(92f, minOf(212f, maxCompactW))
        activeForDisplay is IslandActivity.TimerActivity ->
            (baseW + 20f).coerceIn(104f, minOf(210f, maxCompactW))
        activeForDisplay is IslandActivity.DownloadActivity ->
            (baseW + 22f).coerceIn(104f, minOf(212f, maxCompactW))
        activeForDisplay is IslandActivity.NavigationActivity ->
            (baseW + 22f).coerceIn(104f, minOf(212f, maxCompactW))
        activeForDisplay is IslandActivity.NetSpeedActivity ->
            (baseW + 20f).coerceIn(100f, minOf(206f, maxCompactW))
        else -> baseW.coerceAtMost(maxCompactW)
    }.dp
}

private fun computeCompactHeightDp(
    settings: NotchSettings,
    isGamingModeActive: Boolean,
    isScrubVisible: Boolean,
    isCalibrationPreview: Boolean
): Dp {
    return if (isGamingModeActive && !isScrubVisible && !isCalibrationPreview) {
        (settings.compactHeight * 0.82f).coerceIn(22f, 34f).dp
    } else {
        settings.compactHeight.coerceIn(22f, 48f).dp
    }
}

@Composable
private fun Modifier.expandedSwipeUpToCollapse(engine: IslandStateEngine): Modifier {
    val collapseThresholdPx = with(LocalDensity.current) { 68.dp.toPx() }
    return this.pointerInput(collapseThresholdPx) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = true)
            var totalY = 0f
            var totalX = 0f
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                if (change.isConsumed) break
                val delta = change.positionChange()
                totalX += delta.x
                totalY += delta.y
                if (totalY < -collapseThresholdPx && abs(totalY) > abs(totalX) * 1.4f) {
                    change.consume()
                    engine.collapse()
                    break
                }
            }
        }
    }
}

@Composable
private fun ZeroLagScrubHudPill(
    isVolume: Boolean,
    fractionState: MutableFloatState,
    percentState: MutableIntState,
    cameraGap: Dp,
    cameraPosition: CameraPosition = CameraPosition.RIGHT,
    fgColor: Color = Color.White
) {
    val accent = if (isVolume) Color(0xFF38BDF8) else Color(0xFFFBBF24)
    CameraSplitRow(
        cameraGapWidth = cameraGap,
        cameraPosition = cameraPosition,
        leftContent = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (isVolume) Icons.AutoMirrored.Rounded.VolumeUp else Icons.Rounded.Brightness6,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(15.dp)
                )
                ScrubPercentText(percentState, fgColor)
            }
        },
        rightContent = {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
            ) {
                val r = CornerRadius(size.height / 2f, size.height / 2f)
                drawRoundRect(
                    color = fgColor.copy(alpha = 0.22f),
                    cornerRadius = r
                )
                val fillW = (size.width * fractionState.floatValue.coerceIn(0f, 1f)).coerceAtLeast(size.height)
                drawRoundRect(
                    color = accent,
                    size = Size(fillW, size.height),
                    cornerRadius = r
                )
            }
        }
    )
}

@Composable
private fun ScrubPercentText(percentState: MutableIntState, fgColor: Color = Color.White) {
    Text(
        text = "${percentState.intValue}%",
        color = fgColor,
        style = TextStyle(
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFeatureSettings = "tnum"
        ),
        maxLines = 1
    )
}

@Composable
private fun Modifier.unifiedNotchGestures(
    settings: NotchSettings,
    engine: IslandStateEngine,
    scope: CoroutineScope,
    isExpanded: Boolean,
    onSingleTapImmediate: () -> Unit,
    onScrubMove: (isVolume: Boolean, fraction: Float, percent: Int) -> Unit,
    onScrubEnd: () -> Unit
): Modifier {
    val latestSettings by rememberUpdatedState(settings)
    val latestExpanded by rememberUpdatedState(isExpanded)
    val latestTap by rememberUpdatedState(onSingleTapImmediate)
    val latestScrubMove by rememberUpdatedState(onScrubMove)
    val latestScrubEnd by rememberUpdatedState(onScrubEnd)

    val density = LocalDensity.current
    val scrubSpanPx = with(density) { 120.dp.toPx() }
    val dismissThresholdPx = with(density) { 26.dp.toPx() }

    var lastTapMs by remember { mutableLongStateOf(0L) }
    var pendingSingleTapJob by remember { mutableStateOf<Job?>(null) }

    return this.pointerInput(scrubSpanPx, dismissThresholdPx) {
        val tapMaxSlopPx = with(density) { 12.dp.toPx() }
        val downCancelPx = with(density) { 8.dp.toPx() }
        val dragThreshold = viewConfiguration.touchSlop.coerceAtLeast(with(density) { 14.dp.toPx() })
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (latestExpanded) return@awaitEachGesture

            val cfgAtDown = latestSettings
            var totalX = 0f
            var totalY = 0f
            // 0 = undecided/stationary tap, 1 = horizontal scrub, 2 = swipe up dismiss, 3 = cancelled (pull-down / off-tap drag)
            var axisLocked = 0
            var longPressed = false
            var scrubFraction = 0.5f

            val longPressJob = if (cfgAtDown.enableGestures && cfgAtDown.longPressAction != LongPressAction.NONE) {
                scope.launch {
                    delay(420L)
                    val cfg = latestSettings
                    if (cfg.enableGestures && cfg.longPressAction != LongPressAction.NONE && axisLocked == 0) {
                        longPressed = true
                        triggerLongPressAction(cfg, engine)
                    }
                }
            } else null

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    longPressJob?.cancel()
                    if (axisLocked == 1) {
                        latestScrubEnd()
                    } else if (
                        axisLocked == 0 &&
                        !longPressed &&
                        abs(totalX) <= tapMaxSlopPx &&
                        abs(totalY) <= tapMaxSlopPx &&
                        totalY <= downCancelPx
                    ) {
                        change.consume()
                        val cfg = latestSettings
                        val hasDoubleTap = cfg.enableGestures && cfg.doubleTapAction != DoubleTapAction.NONE
                        if (!hasDoubleTap) {
                            latestTap()
                        } else {
                            val now = System.currentTimeMillis()
                            if (now - lastTapMs <= 90L) {
                                pendingSingleTapJob?.cancel()
                                lastTapMs = 0L
                                triggerDoubleTapAction(cfg, engine, latestTap)
                            } else {
                                lastTapMs = now
                                pendingSingleTapJob?.cancel()
                                pendingSingleTapJob = scope.launch {
                                    delay(90L)
                                    latestTap()
                                }
                            }
                        }
                    }
                    break
                }

                val delta = change.positionChange()
                totalX += delta.x
                totalY += delta.y

                if (axisLocked == 0 && !longPressed) {
                    if (totalY > downCancelPx) {
                        // User is pulling DOWN (e.g. system notification shade from the top): never trigger tap or side swipe!
                        longPressJob?.cancel()
                        axisLocked = 3
                    } else if (abs(totalX) > dragThreshold || abs(totalY) > dragThreshold) {
                        longPressJob?.cancel()
                        val cfg = latestSettings
                        if (abs(totalX) > abs(totalY) * 1.45f && cfg.enableGestures && cfg.swipeAction != SwipeGestureAction.NONE) {
                            axisLocked = 1
                            change.consume()
                            val isVol = cfg.swipeAction == SwipeGestureAction.VOLUME
                            scrubFraction = if (isVol) {
                                engine.systemBridge?.getCurrentVolumeFraction() ?: 0.5f
                            } else {
                                engine.systemBridge?.getCurrentBrightnessFraction() ?: 0.5f
                            }
                            latestScrubMove(isVol, scrubFraction, (scrubFraction * 100).toInt())
                        } else if (totalY < -dragThreshold && abs(totalY) > abs(totalX) * 1.3f) {
                            axisLocked = 2
                        } else {
                            axisLocked = 3
                        }
                    }
                }

                if (axisLocked == 1) {
                    change.consume()
                    val cfg = latestSettings
                    val isVol = cfg.swipeAction == SwipeGestureAction.VOLUME
                    scrubFraction = (scrubFraction + (delta.x / scrubSpanPx)).coerceIn(0f, 1f)
                    val pct = if (isVol) {
                        engine.systemBridge?.setVolumeFraction(scrubFraction) ?: (scrubFraction * 100).toInt()
                    } else {
                        engine.systemBridge?.setBrightnessFraction(scrubFraction) ?: (scrubFraction * 100).toInt()
                    }
                    latestScrubMove(isVol, scrubFraction, pct)
                } else if (axisLocked == 2 && totalY < -dismissThresholdPx) {
                    change.consume()
                    engine.dismissCurrentOrCollapse()
                    break
                }
            }
        }
    }
}

private fun triggerLongPressAction(cfg: NotchSettings, engine: IslandStateEngine) {
    when (cfg.longPressAction) {
        LongPressAction.FLASHLIGHT -> {
            val isOn = engine.systemBridge?.toggleFlashlight() == true
            engine.postActivity(
                IslandActivity.SystemPopup(
                    id = "sys_flashlight",
                    kind = SystemPopupKind.FLASHLIGHT,
                    title = if (isOn) "Flashlight On" else "Flashlight Off",
                    accentColor = if (isOn) 0xFFF59E0B.toInt() else 0xFF94A3B8.toInt()
                ),
                autoDismissMs = 1800L
            )
        }
        LongPressAction.SCREENSHOT -> engine.requestCleanScreenshot()
        LongPressAction.OPEN_POCKET -> engine.expand(ExpandedPanel.POCKET)
        LongPressAction.NONE -> Unit
    }
}

private fun triggerDoubleTapAction(
    cfg: NotchSettings,
    engine: IslandStateEngine,
    fallbackTap: () -> Unit
) {
    when (cfg.doubleTapAction) {
        DoubleTapAction.LOCK_SCREEN -> engine.systemBridge?.lockScreen()
        DoubleTapAction.OPEN_POCKET -> engine.expand(ExpandedPanel.POCKET)
        DoubleTapAction.OPEN_APP -> {
            if (cfg.doubleTapAppPackage.isNotBlank()) {
                engine.systemBridge?.launchApp(cfg.doubleTapAppPackage)
            } else {
                fallbackTap()
            }
        }
        DoubleTapAction.NONE -> fallbackTap()
    }
}
