package com.falcon.notch.ui.screens

import android.graphics.Color as AndroidColor
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.falcon.notch.data.AlertIconStyle
import com.falcon.notch.data.AnimationSpeedPreset
import com.falcon.notch.data.AppLanguage
import com.falcon.notch.data.CalibrationPreviewMode
import com.falcon.notch.data.CameraPosition
import com.falcon.notch.data.DesignThemeSpec
import com.falcon.notch.data.ExpandedCardStyle
import com.falcon.notch.data.GlassStyle
import com.falcon.notch.data.IconFrameStyle
import com.falcon.notch.data.IdleIndicatorStyle
import com.falcon.notch.data.MusicIconStyle
import com.falcon.notch.data.MusicWaveStyle
import com.falcon.notch.data.NotchSettings
import com.falcon.notch.overlay.AudioVisualizerBars
import com.falcon.notch.overlay.ExpandedCardPreviewContent
import com.falcon.notch.overlay.IdleIndicatorMark
import com.falcon.notch.overlay.LiquidGlassContainer
import com.falcon.notch.overlay.NotchIconContainer
import com.falcon.notch.overlay.resolveAlertIconVector
import com.falcon.notch.overlay.resolveMusicIconVector
import com.falcon.notch.overlay.resolveMusicWaveColor
import com.falcon.notch.state.ExpandedPanel
import com.falcon.notch.state.IslandDisplayState
import com.falcon.notch.state.IslandSnapshot
import com.falcon.notch.state.IslandStateEngine
import com.falcon.notch.ui.i18n.LocalStrings
import com.falcon.notch.ui.theme.EditorialOutlinedButton
import com.falcon.notch.ui.theme.EditorialRowDivider
import com.falcon.notch.ui.theme.EditorialSectionHeader
import com.falcon.notch.ui.theme.EditorialSlider
import com.falcon.notch.ui.theme.LocalFalconPalette
import com.falcon.notch.ui.theme.rememberEditorialBuzz
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun DesignCalibrationScreen(
    listState: LazyListState,
    settings: NotchSettings,
    snapshot: IslandSnapshot,
    canDrawOverlays: Boolean,
    isAccessibilityReady: Boolean,
    engine: IslandStateEngine,
    onUpdateSettings: ((NotchSettings) -> NotchSettings) -> Unit,
    onResetCalibration: () -> Unit
) {
    val strings = LocalStrings.current
    val p = LocalFalconPalette.current
    val context = LocalContext.current
    val buzz = rememberEditorialBuzz()
    val isAr = settings.language == AppLanguage.ARABIC

    val previewActuallyVisible = settings.masterEnabled && (
        snapshot.isOverlayHostConnected ||
            (isAccessibilityReady && snapshot.isAccessibilityConnected) ||
            (canDrawOverlays && snapshot.isNotificationListenerConnected)
        )

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    engine.onScreenWake(isStillLocked = false)
                    engine.setCalibrationPreview(true)
                }
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY -> {
                    if (engine.snapshot.value.displayState == IslandDisplayState.EXPANDED &&
                        engine.snapshot.value.isCalibrationPreview
                    ) {
                        engine.collapse()
                    }
                    engine.setCalibrationPreview(false)
                }
                else -> Unit
            }
        }
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            engine.onScreenWake(isStillLocked = false)
            engine.setCalibrationPreview(true)
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            if (engine.snapshot.value.displayState == IslandDisplayState.EXPANDED &&
                engine.snapshot.value.isCalibrationPreview
            ) {
                engine.collapse()
            }
            engine.setCalibrationPreview(false)
        }
    }

    val savedThemes = remember(settings.savedThemesJson) {
        DesignThemeSpec.parseThemeListJson(settings.savedThemesJson)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        // ── Section 1: Live Studio & Per-Mode Design (Fake samples only; Expanded Card stays open!) ──
        item(key = "sec_live_studio") {
            EditorialSectionHeader(strings.designSecLiveStudio)
        }

        item(key = "live_preview_stage") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                val badgeTint = if (previewActuallyVisible) p.sectionLabel else p.warning
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (previewActuallyVisible) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (previewActuallyVisible) strings.calibrationHint else strings.previewInactiveBadge,
                        color = if (previewActuallyVisible) p.textSecondary else p.warning,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                val isShowingExpanded = snapshot.displayState == IslandDisplayState.EXPANDED
                val triggerExpandedPreview = {
                    if (!settings.masterEnabled) {
                        Toast.makeText(context, strings.demoNeedsMasterToast, Toast.LENGTH_SHORT).show()
                    } else if (!previewActuallyVisible) {
                        Toast.makeText(context, strings.demoNeedsServiceToast, Toast.LENGTH_SHORT).show()
                    } else {
                        engine.onScreenWake(isStillLocked = false)
                        engine.setCalibrationPreview(true, CalibrationPreviewMode.PILL_RING)
                        engine.expand(ExpandedPanel.ACTIVE_CONTENT)
                    }
                }

                var openEditorMode by remember { mutableStateOf<Int?>(0) }

                // Spacious 2x2 Grid so Arabic & English mode labels never get squished
                val modeItems = listOf(
                    Triple(0, strings.previewModePillRing, !isShowingExpanded && snapshot.calibrationPreviewMode == CalibrationPreviewMode.PILL_RING),
                    Triple(1, strings.previewModeNotification, !isShowingExpanded && snapshot.calibrationPreviewMode == CalibrationPreviewMode.NOTIFICATION_PILL),
                    Triple(2, strings.previewModeMusic, !isShowingExpanded && snapshot.calibrationPreviewMode == CalibrationPreviewMode.MUSIC_PILL),
                    Triple(3, strings.modeExpandedCardLabel, isShowingExpanded)
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    modeItems.chunked(2).forEach { rowModes ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowModes.forEach { (modeIdx, label, isSel) ->
                                val isEditingThis = openEditorMode == modeIdx
                                val activeFill = if (isEditingThis || isSel) p.subtleFill else Color.Transparent
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(activeFill)
                                        .border(
                                            width = if (isEditingThis || isSel) 1.5.dp else 1.dp,
                                            color = if (isEditingThis || isSel) p.border else p.borderSubtle,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .clickable {
                                            buzz()
                                            when (modeIdx) {
                                                0 -> {
                                                    engine.collapse()
                                                    engine.setCalibrationPreview(true, CalibrationPreviewMode.PILL_RING)
                                                }
                                                1 -> {
                                                    engine.collapse()
                                                    engine.setCalibrationPreview(true, CalibrationPreviewMode.NOTIFICATION_PILL, cardSampleKind = 1)
                                                }
                                                2 -> {
                                                    engine.collapse()
                                                    engine.setCalibrationPreview(true, CalibrationPreviewMode.MUSIC_PILL, cardSampleKind = 0)
                                                }
                                                else -> triggerExpandedPreview()
                                            }
                                            openEditorMode = if (isSel && openEditorMode == modeIdx) null else modeIdx
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = label,
                                        color = if (isEditingThis || isSel) p.textPrimary else p.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = if (isEditingThis || isSel) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Rounded.Tune,
                                        contentDescription = null,
                                        tint = if (isEditingThis) p.sectionLabel else p.textSecondary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = isShowingExpanded || openEditorMode == 3) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(p.subtleFill)
                            .border(1.dp, p.borderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = strings.expandedKeepOpenHint,
                            color = p.textSecondary,
                            fontSize = 11.sp,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isShowingExpanded) strings.closeBtn else strings.modeExpandedCardLabel,
                            color = p.sectionLabel,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .border(1.dp, p.sectionLabel, RoundedCornerShape(50))
                                .clickable {
                                    buzz()
                                    if (isShowingExpanded) engine.collapse() else triggerExpandedPreview()
                                }
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Pure fake preview sample chooser synced across Compact + Expanded + In-App Stage
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = strings.expandedPreviewSampleLabel,
                        color = p.textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        val samples = listOf(
                            0 to strings.sampleMusicLabel,
                            1 to strings.sampleAlertLabel,
                            2 to strings.sampleCallLabel,
                            3 to strings.sampleTimerLabel,
                            4 to strings.samplePocketLabel
                        )
                        items(samples) { (sampleIdx, sampleTitle) ->
                            val isSampleSel = snapshot.calibrationCardSampleKind == sampleIdx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(if (isSampleSel) p.subtleFill else Color.Transparent)
                                    .border(
                                        width = if (isSampleSel) 1.4.dp else 1.dp,
                                        color = if (isSampleSel) p.border else p.borderSubtle,
                                        shape = RoundedCornerShape(50)
                                    )
                                    .clickable {
                                        buzz()
                                        engine.setCalibrationCardSampleKind(sampleIdx)
                                        if (!isShowingExpanded) {
                                            val linkedMode = when (sampleIdx) {
                                                0 -> CalibrationPreviewMode.MUSIC_PILL
                                                1 -> CalibrationPreviewMode.NOTIFICATION_PILL
                                                else -> CalibrationPreviewMode.PILL_RING
                                            }
                                            engine.setCalibrationPreview(true, linkedMode, sampleIdx)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = sampleTitle,
                                    color = if (isSampleSel) p.textPrimary else p.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSampleSel) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = openEditorMode != null) {
                    openEditorMode?.let { activeMode ->
                        ModeColorStudioPanel(
                            modeIdx = activeMode,
                            settings = settings,
                            onUpdateSettings = onUpdateSettings,
                            onClose = { openEditorMode = null }
                        )
                    }
                }

                // Global Glass Finish (2x2 clean grid inside Section 1)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.glassStyleLabel,
                    color = p.textPrimary,
                    style = MaterialTheme.typography.titleSmall
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStyleSwatch(
                            label = strings.styleObsidian,
                            dotColor = Color(0xFF050505),
                            selected = settings.glassStyle == GlassStyle.OBSIDIAN_DARK,
                            modifier = Modifier.weight(1f)
                        ) {
                            buzz()
                            onUpdateSettings {
                                it.copy(
                                    glassStyle = GlassStyle.OBSIDIAN_DARK,
                                    customRimColor = 0L,
                                    rimGlowIntensity = if (it.rimGlowIntensity < 0.15f) 0.75f else it.rimGlowIntensity
                                )
                            }
                        }
                        GlassStyleSwatch(
                            label = strings.styleDynamic,
                            dotColor = Color(0xFF60A5FA),
                            selected = settings.glassStyle == GlassStyle.DYNAMIC_AUTO,
                            modifier = Modifier.weight(1f)
                        ) {
                            buzz()
                            onUpdateSettings {
                                it.copy(
                                    glassStyle = GlassStyle.DYNAMIC_AUTO,
                                    customRimColor = 0L,
                                    rimGlowIntensity = if (it.rimGlowIntensity < 0.15f) 0.85f else it.rimGlowIntensity
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStyleSwatch(
                            label = strings.styleCrystal,
                            dotColor = Color(0xFFBAE6FD),
                            selected = settings.glassStyle == GlassStyle.CRYSTAL_FROST,
                            modifier = Modifier.weight(1f)
                        ) {
                            buzz()
                            onUpdateSettings {
                                it.copy(
                                    glassStyle = GlassStyle.CRYSTAL_FROST,
                                    customRimColor = 0L,
                                    glassOpacity = if (it.glassOpacity >= 0.85f) 0.52f else it.glassOpacity,
                                    frostBlurIntensity = if (it.frostBlurIntensity < 0.25f) 0.78f else it.frostBlurIntensity,
                                    expandedCardStyle = if (
                                        it.expandedCardStyle == ExpandedCardStyle.EDITORIAL_MONO ||
                                        it.expandedCardStyle == ExpandedCardStyle.MINIMAL_FLAT
                                    ) {
                                        ExpandedCardStyle.LIQUID_GLASS
                                    } else {
                                        it.expandedCardStyle
                                    },
                                    rimGlowIntensity = if (it.rimGlowIntensity < 0.15f) 0.85f else it.rimGlowIntensity
                                )
                            }
                        }
                        GlassStyleSwatch(
                            label = strings.styleAurora,
                            dotColor = Color(0xFFA855F7),
                            selected = settings.glassStyle == GlassStyle.AURORA_NEON,
                            modifier = Modifier.weight(1f)
                        ) {
                            buzz()
                            onUpdateSettings {
                                it.copy(
                                    glassStyle = GlassStyle.AURORA_NEON,
                                    customRimColor = 0L,
                                    rimGlowIntensity = if (it.rimGlowIntensity < 0.15f) 0.85f else it.rimGlowIntensity
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    CalibrationSlider(
                        label = strings.frostBlurLabel,
                        value = settings.frostBlurIntensity,
                        valueText = "${(settings.frostBlurIntensity * 100f).roundToInt()}%",
                        range = 0.0f..1.0f,
                        onChange = { v ->
                            val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.0f, 1.0f)
                            onUpdateSettings { it.copy(frostBlurIntensity = snapped) }
                        }
                    )
                }
            }
        }

        // ── Section 2: Ready Templates & My Saved Themes ──
        item(key = "sec_themes") {
            EditorialSectionHeader(strings.designSecThemes)
        }

        item(key = "themes_and_templates") {
            var themeNameDraft by remember { mutableStateOf("") }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = strings.templatesLabel,
                    color = p.textPrimary,
                    style = MaterialTheme.typography.titleSmall
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(DesignThemeSpec.BUILT_IN_TEMPLATES, key = { it.id }) { tpl ->
                        val (bgHex, rimHex, waveHex) = tpl.previewDots()
                        val isMatch = settings.glassStyle == tpl.glassStyle &&
                            settings.customNotchColor == tpl.customNotchColor &&
                            settings.customRimColor == tpl.customRimColor &&
                            settings.musicWaveStyle == tpl.musicWaveStyle &&
                            settings.notifIconFrameStyle == tpl.notifIconFrameStyle
                        Column(
                            modifier = Modifier
                                .width(142.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (isMatch) p.subtleFill else Color.Transparent)
                                .border(
                                    width = if (isMatch) 1.5.dp else 1.dp,
                                    color = if (isMatch) p.border else p.borderSubtle,
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable {
                                    buzz()
                                    engine.applyDesignTheme(tpl)
                                    Toast.makeText(context, strings.templateAppliedToast, Toast.LENGTH_SHORT).show()
                                }
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(bgHex, rimHex, waveHex).forEach { dotArgb ->
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(dotArgb))
                                            .border(1.dp, p.borderSubtle, CircleShape)
                                    )
                                }
                            }
                            Text(
                                text = if (isAr) tpl.nameAr else tpl.nameEn,
                                color = p.textPrimary,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.applyBtn,
                                color = p.sectionLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                EditorialRowDivider()

                Text(
                    text = strings.savedThemesLabel,
                    color = p.textPrimary,
                    style = MaterialTheme.typography.titleSmall
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, p.borderSubtle, RoundedCornerShape(12.dp))
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (themeNameDraft.isEmpty()) {
                            Text(
                                text = strings.themeNameHint,
                                color = p.textSecondary,
                                fontSize = 12.5.sp
                            )
                        }
                        BasicTextField(
                            value = themeNameDraft,
                            onValueChange = { if (it.length <= 28) themeNameDraft = it },
                            singleLine = true,
                            textStyle = TextStyle(color = p.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(p.sectionLabel),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    EditorialOutlinedButton(
                        text = strings.saveThemeBtn,
                        icon = Icons.Rounded.BookmarkAdd,
                        onClick = {
                            buzz()
                            engine.saveCurrentTheme(themeNameDraft)
                            themeNameDraft = ""
                            Toast.makeText(context, strings.themeSavedToast, Toast.LENGTH_SHORT).show()
                        }
                    )
                }

                if (savedThemes.isEmpty()) {
                    Text(
                        text = strings.emptySavedThemes,
                        color = p.textSecondary,
                        style = MaterialTheme.typography.bodySmall
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        savedThemes.forEach { saved ->
                            val (bgHex, rimHex, waveHex) = saved.previewDots()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, p.borderSubtle, RoundedCornerShape(12.dp))
                                    .clickable {
                                        buzz()
                                        engine.applyDesignTheme(saved)
                                        Toast.makeText(context, strings.templateAppliedToast, Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        listOf(bgHex, rimHex, waveHex).forEach { dotArgb ->
                                            Box(
                                                modifier = Modifier
                                                    .size(12.dp)
                                                    .clip(CircleShape)
                                                    .background(Color(dotArgb))
                                                    .border(0.8.dp, p.borderSubtle, CircleShape)
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (isAr) saved.nameAr else saved.nameEn,
                                        color = p.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = strings.applyBtn,
                                        color = p.sectionLabel,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = p.textSecondary,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable {
                                                buzz()
                                                engine.deleteSavedTheme(saved.id)
                                                Toast.makeText(context, strings.themeDeletedToast, Toast.LENGTH_SHORT).show()
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Section 3: Expanded Notch Card Settings (Live Optical Stage + Sizes & Toggles) ──
        item(key = "sec_expanded_card") {
            EditorialSectionHeader(strings.designSecExpandedCard)
        }

        item(key = "expanded_card_studio") {
            val widthFrac = settings.expandedWidthPercent.coerceIn(68, 100) / 100f
            val cardCorner = settings.expandedCornerRadius.coerceIn(10, 36).dp
            val cardAccent = if (settings.expandedCardStyle == ExpandedCardStyle.EDITORIAL_MONO) {
                com.falcon.notch.overlay.cardForegroundColor(settings.customNotchColor)
            } else {
                Color(0xFF60A5FA)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Scaled Expanded Card Optical Stage synced to snapshot.calibrationCardSampleKind
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.dp, p.borderSubtle, RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    // Ambient multi-tone wallpaper backdrop so frosted glass translucency is clearly visible in-app
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF1E3A5F),
                                    Color(0xFF312E81),
                                    Color(0xFF0F766E)
                                ),
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xAA38BDF8), Color.Transparent),
                                center = Offset(size.width * 0.22f, size.height * 0.30f),
                                radius = size.minDimension * 0.78f
                            ),
                            radius = size.minDimension * 0.78f,
                            center = Offset(size.width * 0.22f, size.height * 0.30f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x99F472B6), Color.Transparent),
                                center = Offset(size.width * 0.78f, size.height * 0.68f),
                                radius = size.minDimension * 0.75f
                            ),
                            radius = size.minDimension * 0.75f,
                            center = Offset(size.width * 0.78f, size.height * 0.68f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0x77FBBF24), Color.Transparent),
                                center = Offset(size.width * 0.55f, size.height * 0.18f),
                                radius = size.minDimension * 0.55f
                            ),
                            radius = size.minDimension * 0.55f,
                            center = Offset(size.width * 0.55f, size.height * 0.18f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp, horizontal = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        LiquidGlassContainer(
                            modifier = Modifier.fillMaxWidth(widthFrac),
                            shape = RoundedCornerShape(cardCorner),
                            accentColor = cardAccent,
                            glassStyle = settings.glassStyle,
                            cardStyle = settings.expandedCardStyle,
                            customNotchColorArgb = com.falcon.notch.overlay.resolveExpandedCardBgColor(settings),
                            customRimColorArgb = com.falcon.notch.overlay.resolveExpandedCardRimColor(settings),
                            glassOpacity = com.falcon.notch.overlay.resolveExpandedCardOpacity(settings),
                            frostBlurIntensity = settings.frostBlurIntensity,
                            rimGlowIntensity = settings.rimGlowIntensity,
                            elevation = 0.dp
                        ) {
                            ExpandedCardPreviewContent(
                                settings = settings,
                                isAr = isAr,
                                previewKind = snapshot.calibrationCardSampleKind
                            )
                        }
                    }
                }

                // 4 Expanded Card Styles (2x2 clean monochrome grid)
                Text(
                    text = strings.expandedCardStyleLabel,
                    color = p.textPrimary,
                    style = MaterialTheme.typography.titleSmall
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStyleSwatch(
                            label = strings.cardStyleEditorial,
                            dotColor = Color(0xFFE8E5DE),
                            selected = settings.expandedCardStyle == ExpandedCardStyle.EDITORIAL_MONO,
                            modifier = Modifier.weight(1f)
                        ) {
                            buzz()
                            onUpdateSettings { it.copy(expandedCardStyle = ExpandedCardStyle.EDITORIAL_MONO) }
                        }
                        GlassStyleSwatch(
                            label = strings.cardStyleLiquid,
                            dotColor = Color(0xFF38BDF8),
                            selected = settings.expandedCardStyle == ExpandedCardStyle.LIQUID_GLASS,
                            modifier = Modifier.weight(1f)
                        ) {
                            buzz()
                            onUpdateSettings { it.copy(expandedCardStyle = ExpandedCardStyle.LIQUID_GLASS) }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        GlassStyleSwatch(
                            label = strings.cardStyleMinimal,
                            dotColor = Color(0xFF64748B),
                            selected = settings.expandedCardStyle == ExpandedCardStyle.MINIMAL_FLAT,
                            modifier = Modifier.weight(1f)
                        ) {
                            buzz()
                            onUpdateSettings { it.copy(expandedCardStyle = ExpandedCardStyle.MINIMAL_FLAT) }
                        }
                        GlassStyleSwatch(
                            label = strings.cardStyleNeon,
                            dotColor = Color(0xFF60A5FA),
                            selected = settings.expandedCardStyle == ExpandedCardStyle.NEON_STUDIO,
                            modifier = Modifier.weight(1f)
                        ) {
                            buzz()
                            onUpdateSettings { it.copy(expandedCardStyle = ExpandedCardStyle.NEON_STUDIO) }
                        }
                    }
                }

                // Size, Height & Corner sliders (all LTR!)
                CalibrationSlider(
                    label = strings.expandedWidthLabel,
                    value = settings.expandedWidthPercent.toFloat(),
                    valueText = "${settings.expandedWidthPercent}%",
                    range = 68f..100f,
                    onChange = { v -> onUpdateSettings { it.copy(expandedWidthPercent = v.roundToInt()) } }
                )

                CalibrationSlider(
                    label = strings.expandedHeightLabel,
                    value = settings.expandedHeightScale,
                    valueText = "${(settings.expandedHeightScale * 100f).roundToInt()}%",
                    range = 0.78f..1.38f,
                    onChange = { v ->
                        val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.78f, 1.38f)
                        onUpdateSettings { it.copy(expandedHeightScale = snapped) }
                    }
                )

                CalibrationSlider(
                    label = strings.expandedCornerLabel,
                    value = settings.expandedCornerRadius.toFloat(),
                    valueText = "${settings.expandedCornerRadius} dp",
                    range = 10f..36f,
                    onChange = { v -> onUpdateSettings { it.copy(expandedCornerRadius = v.roundToInt()) } }
                )

                EditorialRowDivider()

                // Inner Card Element Visibility Switches
                SettingSwitchLine(
                    title = strings.expandedShowTopBar,
                    subtitle = "",
                    checked = settings.expandedShowTopBar,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(expandedShowTopBar = c) } }
                )
                EditorialRowDivider()
                SettingSwitchLine(
                    title = strings.expandedShowQuickActions,
                    subtitle = "",
                    checked = settings.expandedShowQuickActions,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(expandedShowQuickActions = c) } }
                )
                EditorialRowDivider()
                SettingSwitchLine(
                    title = strings.expandedShowArtwork,
                    subtitle = "",
                    checked = settings.expandedShowArtwork,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(expandedShowArtwork = c) } }
                )
                EditorialRowDivider()
                SettingSwitchLine(
                    title = strings.expandedShowSeekBar,
                    subtitle = strings.expandedMusicOnlyNote,
                    checked = settings.expandedShowSeekBar,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(expandedShowSeekBar = c) } }
                )
                EditorialRowDivider()
                SettingSwitchLine(
                    title = strings.expandedShowMediaButtons,
                    subtitle = strings.expandedMusicOnlyNote,
                    checked = settings.expandedShowMediaButtons,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(expandedShowMediaButtons = c) } }
                )
                EditorialRowDivider()
                SettingSwitchLine(
                    title = strings.expandedShowBottomHandle,
                    subtitle = "",
                    checked = settings.expandedShowBottomHandle,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(expandedShowBottomHandle = c) } }
                )
                if (!settings.expandedShowTopBar && !settings.expandedShowQuickActions && !settings.expandedShowBottomHandle) {
                    Text(
                        text = strings.expandedNoCloseWarning,
                        color = p.warning,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        // ── Section 4: Live Position, Size & Glass Calibration (All LTR Sliders!) ──
        item(key = "sec_calibration") {
            EditorialSectionHeader(strings.designSecCalibration)
        }

        item(key = "calibration") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Physical LTR alignment mapping:
                // - CameraPosition.RIGHT keeps the camera inside the pill's right edge -> pill extends LEFT!
                // - CameraPosition.CENTER centers the pill symmetrically around the camera!
                // - CameraPosition.LEFT keeps the camera inside the pill's left edge -> pill extends RIGHT!
                SegmentedChoiceRow(
                    label = strings.cameraPosLabel,
                    items = listOf(
                        CameraPosition.RIGHT to strings.camPosLeft,
                        CameraPosition.CENTER to strings.camPosCenter,
                        CameraPosition.LEFT to strings.camPosRight
                    ),
                    selected = settings.cameraPosition,
                    onSelect = { pos -> onUpdateSettings { it.copy(cameraPosition = pos) } }
                )

                CalibrationSlider(
                    label = strings.horizontalOffset,
                    value = settings.offsetX,
                    valueText = "${settings.offsetX.roundToInt()} dp",
                    range = -140f..140f,
                    onChange = { v -> onUpdateSettings { it.copy(offsetX = v.roundToInt().toFloat()) } }
                )

                CalibrationSlider(
                    label = strings.verticalOffset,
                    value = settings.offsetY,
                    valueText = "${settings.offsetY.roundToInt()} dp",
                    range = -6f..48f,
                    onChange = { v -> onUpdateSettings { it.copy(offsetY = v.roundToInt().toFloat()) } }
                )

                CalibrationSlider(
                    label = strings.pillWidth,
                    value = settings.compactWidth,
                    valueText = "${settings.compactWidth.roundToInt()} dp",
                    range = 74f..220f,
                    onChange = { v -> onUpdateSettings { it.copy(compactWidth = v.roundToInt().toFloat()) } }
                )

                CalibrationSlider(
                    label = strings.pillHeight,
                    value = settings.compactHeight,
                    valueText = "${settings.compactHeight.roundToInt()} dp",
                    range = 22f..48f,
                    onChange = { v -> onUpdateSettings { it.copy(compactHeight = v.roundToInt().toFloat()) } }
                )

                CalibrationSlider(
                    label = strings.cameraGapLabel,
                    value = settings.cameraGapWidth,
                    valueText = "${settings.cameraGapWidth.roundToInt()} dp",
                    range = 20f..56f,
                    onChange = { v -> onUpdateSettings { it.copy(cameraGapWidth = v.roundToInt().toFloat()) } }
                )

                CalibrationSlider(
                    label = strings.cornerRoundness,
                    value = settings.cornerRadiusPercent.toFloat(),
                    valueText = "${settings.cornerRadiusPercent}%",
                    range = 8f..50f,
                    onChange = { v -> onUpdateSettings { it.copy(cornerRadiusPercent = v.roundToInt()) } }
                )

                CalibrationSlider(
                    label = strings.glassTransparency,
                    value = settings.glassOpacity,
                    valueText = "${(settings.glassOpacity * 100).roundToInt()}%",
                    range = 0.15f..1.0f,
                    onChange = { v ->
                        val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.15f, 1.0f)
                        onUpdateSettings { it.copy(glassOpacity = snapped) }
                    }
                )

                CalibrationSlider(
                    label = strings.frostBlurLabel,
                    value = settings.frostBlurIntensity,
                    valueText = "${(settings.frostBlurIntensity * 100).roundToInt()}%",
                    range = 0.0f..1.0f,
                    onChange = { v ->
                        val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.0f, 1.0f)
                        onUpdateSettings { it.copy(frostBlurIntensity = snapped) }
                    }
                )

                CalibrationSlider(
                    label = strings.rimGlow,
                    value = settings.rimGlowIntensity,
                    valueText = "${(settings.rimGlowIntensity * 100).roundToInt()}%",
                    range = 0.0f..1.0f,
                    onChange = { v ->
                        val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(0.0f, 1.0f)
                        onUpdateSettings { it.copy(rimGlowIntensity = snapped) }
                    }
                )

                SegmentedChoiceRow(
                    label = strings.animationSpeedLabel,
                    items = listOf(
                        AnimationSpeedPreset.BULLET to strings.speedBullet,
                        AnimationSpeedPreset.FAST to strings.speedFast,
                        AnimationSpeedPreset.SMOOTH to strings.speedSmooth
                    ),
                    selected = settings.animationSpeedPreset,
                    onSelect = { speed -> onUpdateSettings { it.copy(animationSpeedPreset = speed) } }
                )

                EditorialRowDivider()

                SettingSwitchLine(
                    title = strings.hapticsToggle,
                    subtitle = "",
                    checked = settings.enableHaptics,
                    onCheckedChange = { c -> onUpdateSettings { it.copy(enableHaptics = c) } }
                )

                Spacer(Modifier.height(4.dp))

                EditorialOutlinedButton(
                    text = strings.resetCalibration,
                    icon = Icons.Rounded.Refresh,
                    fullWidth = true,
                    onClick = {
                        onResetCalibration()
                        Toast.makeText(context, strings.calibrationResetToast, Toast.LENGTH_SHORT).show()
                    }
                )

                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

private data class ColorFieldSpec(
    val key: String,
    val label: String,
    val currentArgb: Long,
    val fallbackPreviewArgb: Long,
    val resetArgb: Long,
    val onChange: (Long) -> Unit
)

private data class OpacityFieldSpec(
    val label: String,
    val currentOpacity: Float,
    val globalFallback: Float,
    val hasAutoReset: Boolean,
    val resetValue: Float,
    val minValue: Float,
    val onChange: (Float) -> Unit
)

@Composable
private fun ModeColorStudioPanel(
    modeIdx: Int,
    settings: NotchSettings,
    onUpdateSettings: ((NotchSettings) -> NotchSettings) -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalStrings.current
    val p = LocalFalconPalette.current
    val buzz = rememberEditorialBuzz()
    var studioTab by remember(modeIdx) { mutableIntStateOf(0) }

    val (panelTitle, colorSpecs, opacitySpecs) = when (modeIdx) {
        0 -> Triple(
            strings.modeTitlePill,
            listOf(
                ColorFieldSpec("pill_bg", strings.modeColorBg, settings.customNotchColor, 0xFF0E1522L, 0xFF0E1522L) { c ->
                    onUpdateSettings { it.copy(customNotchColor = c) }
                },
                ColorFieldSpec("pill_rim", strings.modeColorRim, settings.customRimColor, 0xFF38BDF8L, 0L) { c ->
                    onUpdateSettings {
                        it.copy(
                            customRimColor = c,
                            rimGlowIntensity = if (c != 0L && it.rimGlowIntensity < 0.25f) 0.85f else it.rimGlowIntensity
                        )
                    }
                },
                ColorFieldSpec("idle_accent", strings.modeColorAccent, settings.idleAccentColor, 0xFF38BDF8L, 0L) { c ->
                    onUpdateSettings { it.copy(idleAccentColor = c) }
                },
                ColorFieldSpec("idle_text", strings.modeColorText, settings.idleTextColor, 0xFFFFFFFFL, 0L) { c ->
                    onUpdateSettings { it.copy(idleTextColor = c) }
                }
            ),
            listOf(
                OpacityFieldSpec(strings.modeOpacity, settings.idleOpacity, settings.glassOpacity, true, -1f, 0.15f) { v ->
                    onUpdateSettings { it.copy(idleOpacity = v) }
                }
            )
        )
        1 -> Triple(
            strings.modeTitleNotif,
            listOf(
                ColorFieldSpec("notif_bg", strings.modeColorBg, settings.notifPillBgColor, settings.customNotchColor, 0L) { c ->
                    onUpdateSettings { it.copy(notifPillBgColor = c) }
                },
                ColorFieldSpec("notif_rim", strings.modeColorRim, settings.notifRimColor, settings.customRimColor.takeIf { it != 0L } ?: 0xFF60A5FAL, 0L) { c ->
                    onUpdateSettings {
                        it.copy(
                            notifRimColor = c,
                            rimGlowIntensity = if (c != 0L && it.rimGlowIntensity < 0.25f) 0.85f else it.rimGlowIntensity
                        )
                    }
                },
                ColorFieldSpec("notif_accent", strings.modeColorAccent, settings.notifAccentColor, 0xFF60A5FAL, 0L) { c ->
                    onUpdateSettings { it.copy(notifAccentColor = c) }
                },
                ColorFieldSpec("notif_text", strings.modeColorText, settings.notifTextColor, 0xFFFFFFFFL, 0L) { c ->
                    onUpdateSettings { it.copy(notifTextColor = c) }
                }
            ),
            listOf(
                OpacityFieldSpec(strings.modeOpacity, settings.notifOpacity, settings.glassOpacity, true, -1f, 0.15f) { v ->
                    onUpdateSettings { it.copy(notifOpacity = v) }
                }
            )
        )
        2 -> Triple(
            strings.modeTitleMusic,
            listOf(
                ColorFieldSpec("music_bg", strings.modeColorBg, settings.musicPillBgColor, settings.customNotchColor, 0L) { c ->
                    onUpdateSettings { it.copy(musicPillBgColor = c) }
                },
                ColorFieldSpec("music_rim", strings.modeColorRim, settings.musicRimColor, settings.customRimColor.takeIf { it != 0L } ?: 0xFFFF3B30L, 0L) { c ->
                    onUpdateSettings {
                        it.copy(
                            musicRimColor = c,
                            rimGlowIntensity = if (c != 0L && it.rimGlowIntensity < 0.25f) 0.85f else it.rimGlowIntensity
                        )
                    }
                },
                ColorFieldSpec("music_accent", strings.modeColorAccent, settings.musicAccentColor, 0xFF818CF8L, 0L) { c ->
                    onUpdateSettings { it.copy(musicAccentColor = c) }
                },
                ColorFieldSpec("music_wave", strings.modeColorWave, settings.musicWaveColor, 0xFFFF3B30L, 0xFFFF3B30L) { c ->
                    onUpdateSettings { it.copy(musicWaveColor = c) }
                },
                ColorFieldSpec("music_text", strings.modeColorText, settings.musicTextColor, 0xFFFFFFFFL, 0L) { c ->
                    onUpdateSettings { it.copy(musicTextColor = c) }
                }
            ),
            listOf(
                OpacityFieldSpec(strings.modeWaveOpacity, settings.musicWaveOpacity, 1.0f, false, 1.0f, 0.20f) { v ->
                    onUpdateSettings { it.copy(musicWaveOpacity = v) }
                },
                OpacityFieldSpec(strings.modeOpacity, settings.musicOpacity, settings.glassOpacity, true, -1f, 0.15f) { v ->
                    onUpdateSettings { it.copy(musicOpacity = v) }
                }
            )
        )
        else -> Triple(
            strings.modeTitleCard,
            listOf(
                ColorFieldSpec("card_bg", strings.modeColorBg, settings.expandedCardBgColor, settings.customNotchColor, 0L) { c ->
                    onUpdateSettings { it.copy(expandedCardBgColor = c) }
                },
                ColorFieldSpec("card_rim", strings.modeColorRim, settings.expandedCardRimColor, settings.customRimColor.takeIf { it != 0L } ?: 0xFF60A5FAL, 0L) { c ->
                    onUpdateSettings {
                        it.copy(
                            expandedCardRimColor = c,
                            rimGlowIntensity = if (c != 0L && it.rimGlowIntensity < 0.25f) 0.85f else it.rimGlowIntensity
                        )
                    }
                },
                ColorFieldSpec("card_text", strings.modeColorText, settings.expandedCardTextColor, 0xFFF5F3EEL, 0L) { c ->
                    onUpdateSettings { it.copy(expandedCardTextColor = c) }
                }
            ),
            listOf(
                OpacityFieldSpec(strings.modeOpacity, settings.expandedCardOpacity, settings.glassOpacity, true, -1f, 0.15f) { v ->
                    onUpdateSettings { it.copy(expandedCardOpacity = v) }
                }
            )
        )
    }

    var selectedFieldKey by remember(modeIdx) { mutableStateOf(colorSpecs.firstOrNull()?.key) }
    val activeField = colorSpecs.firstOrNull { it.key == selectedFieldKey } ?: colorSpecs.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, p.border, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Drawer Title + Close
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = panelTitle,
                color = p.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .border(1.dp, p.borderSubtle, CircleShape)
                    .clickable {
                        buzz()
                        onClose()
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = strings.closeBtn,
                    tint = p.textSecondary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }

        // Studio Sub-Tabs: Colors & Opacity | Shapes & Icons | Size & Position
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(
                0 to strings.tabColors,
                1 to strings.tabShapes,
                2 to strings.tabLayout
            ).forEach { (tabIdx, tabTitle) ->
                val isSel = studioTab == tabIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) p.subtleFill else Color.Transparent)
                        .border(
                            width = if (isSel) 1.4.dp else 1.dp,
                            color = if (isSel) p.border else p.borderSubtle,
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable {
                            buzz()
                            studioTab = tabIdx
                        }
                        .padding(horizontal = 6.dp, vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tabTitle,
                        color = if (isSel) p.textPrimary else p.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        when (studioTab) {
            // ── TAB 0: Colors & Opacity (Spacious 2-Column Chips so ZERO text gets clipped!) ──
            0 -> {
                Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    colorSpecs.chunked(2).forEach { pairSpecs ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pairSpecs.forEach { spec ->
                                val isSel = activeField.key == spec.key
                                val isAuto = spec.currentArgb == 0L
                                val dotColor = Color(if (isAuto) spec.fallbackPreviewArgb else spec.currentArgb)
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSel) p.subtleFill else Color.Transparent)
                                        .border(
                                            width = if (isSel) 1.5.dp else 1.dp,
                                            color = if (isSel) p.border else p.borderSubtle,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable {
                                            buzz()
                                            selectedFieldKey = spec.key
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(dotColor)
                                            .border(1.dp, p.borderSubtle, CircleShape)
                                    )
                                    Text(
                                        text = spec.label,
                                        color = if (isSel) p.textPrimary else p.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                            if (pairSpecs.size == 1) {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                val activeDisplayArgb = if (activeField.currentArgb == 0L) activeField.fallbackPreviewArgb else activeField.currentArgb
                val isActiveDefault = activeField.currentArgb == activeField.resetArgb
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(activeDisplayArgb))
                                .border(1.2.dp, p.border, CircleShape)
                        )
                        Text(
                            text = if (activeField.currentArgb == 0L) {
                                "${activeField.label}: ${strings.modeFollowBase}"
                            } else {
                                "${activeField.label}: " + String.format(Locale.US, "#%06X", (activeField.currentArgb and 0xFFFFFFL).toInt())
                            },
                            color = p.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    EditorialOutlinedButton(
                        text = strings.modeFollowBase,
                        muted = isActiveDefault,
                        onClick = {
                            buzz()
                            activeField.onChange(activeField.resetArgb)
                        }
                    )
                }

                HsvSpectrumAndSwatches(
                    pickerKey = "${modeIdx}_${activeField.key}",
                    activeColorArgb = activeDisplayArgb,
                    compactHeight = true,
                    selectedExactArgb = activeField.currentArgb,
                    onColorSelected = activeField.onChange
                )

                opacitySpecs.forEach { opSpec ->
                    val isAutoOp = opSpec.hasAutoReset && opSpec.currentOpacity < 0f
                    val effOpacity = if (opSpec.currentOpacity < 0f) opSpec.globalFallback else opSpec.currentOpacity
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = opSpec.label,
                                color = p.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isAutoOp) "${strings.modeFollowBase} (${(effOpacity * 100).roundToInt()}%)"
                                    else "${(effOpacity * 100).roundToInt()}%",
                                    color = p.sectionLabel,
                                    style = TextStyle(fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
                                )
                                if (opSpec.hasAutoReset && !isAutoOp) {
                                    Text(
                                        text = strings.modeFollowBase,
                                        color = p.sectionLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .border(0.9.dp, p.borderSubtle, RoundedCornerShape(50))
                                            .clickable {
                                                buzz()
                                                opSpec.onChange(opSpec.resetValue)
                                            }
                                            .padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        EditorialSlider(
                            value = effOpacity.coerceIn(opSpec.minValue, 1.0f),
                            onValueChange = { v ->
                                val snapped = ((v * 20f).roundToInt() / 20f).coerceIn(opSpec.minValue, 1.0f)
                                opSpec.onChange(snapped)
                            },
                            valueRange = opSpec.minValue..1.0f
                        )
                    }
                }
            }

            // ── TAB 1: Shapes, Waves, Bells & Frameless Icon Pickers ──
            1 -> {
                val frameOptions = listOf(
                    IconFrameStyle.FRAMELESS to strings.frameFrameless,
                    IconFrameStyle.CIRCLE to strings.frameCircle,
                    IconFrameStyle.SQUIRCLE to strings.frameSquircle,
                    IconFrameStyle.CAPSULE to strings.frameCapsule,
                    IconFrameStyle.OUTLINE_GLOW to strings.frameOutline
                )
                val alertOptions = listOf(
                    AlertIconStyle.BELL_FILLED to strings.alertBellFilled,
                    AlertIconStyle.BELL_OUTLINE to strings.alertBellOutline,
                    AlertIconStyle.CHAT_BUBBLE to strings.alertChatBubble,
                    AlertIconStyle.SPARK_BOLT to strings.alertSparkBolt,
                    AlertIconStyle.MINIMAL_DOT to strings.alertMinimalDot
                )
                val waveOptions = listOf(
                    MusicWaveStyle.CLASSIC_BARS to strings.waveClassic,
                    MusicWaveStyle.SLENDER_EQ to strings.waveSlender,
                    MusicWaveStyle.FLUID_WAVE to strings.waveFluid,
                    MusicWaveStyle.FLOATING_DOTS to strings.waveDots,
                    MusicWaveStyle.RING_PULSE to strings.wavePulse
                )
                val musicIconOptions = listOf(
                    MusicIconStyle.NOTE_FILLED to strings.musicIconNote,
                    MusicIconStyle.NOTE_OUTLINE to strings.musicIconNoteOutline,
                    MusicIconStyle.HEADPHONES to strings.musicIconHeadphones,
                    MusicIconStyle.VINYL_DISC to strings.musicIconDisc
                )
                val idleIndOptions = listOf(
                    IdleIndicatorStyle.DOT to strings.idleIndDot,
                    IdleIndicatorStyle.RING_HOLLOW to strings.idleIndRing,
                    IdleIndicatorStyle.SPARK_LINE to strings.idleIndLine,
                    IdleIndicatorStyle.STAR_SPARK to strings.idleIndStar
                )

                when (modeIdx) {
                    0 -> {
                        ShapeOptionGrid(
                            title = strings.idleIndicatorLabel,
                            items = idleIndOptions,
                            selected = settings.idleIndicatorStyle,
                            onSelect = { ind -> onUpdateSettings { it.copy(idleIndicatorStyle = ind) } },
                            previewContent = { ind ->
                                IdleIndicatorMark(
                                    style = ind,
                                    color = if (settings.idleAccentColor != 0L) Color(settings.idleAccentColor) else p.sectionLabel,
                                    sizeDp = 12.dp
                                )
                            }
                        )
                    }
                    1 -> {
                        ShapeOptionGrid(
                            title = strings.alertIconLabel,
                            items = alertOptions,
                            selected = settings.alertIconStyle,
                            onSelect = { st -> onUpdateSettings { it.copy(alertIconStyle = st) } },
                            previewContent = { st ->
                                Icon(
                                    imageVector = resolveAlertIconVector(st),
                                    contentDescription = null,
                                    tint = p.sectionLabel,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        )
                        ShapeOptionGrid(
                            title = strings.iconFrameLabel,
                            items = frameOptions,
                            selected = settings.notifIconFrameStyle,
                            onSelect = { fr -> onUpdateSettings { it.copy(notifIconFrameStyle = fr) } },
                            previewContent = { fr ->
                                NotchIconContainer(
                                    frameStyle = fr,
                                    size = 20.dp,
                                    accentColor = p.sectionLabel
                                ) {
                                    Icon(
                                        imageVector = resolveAlertIconVector(settings.alertIconStyle),
                                        contentDescription = null,
                                        tint = p.sectionLabel,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        )
                    }
                    2 -> {
                        val previewWaveTint = resolveMusicWaveColor(settings)
                        ShapeOptionGrid(
                            title = strings.waveStyleLabel,
                            items = waveOptions,
                            selected = settings.musicWaveStyle,
                            onSelect = { wv -> onUpdateSettings { it.copy(musicWaveStyle = wv) } },
                            previewContent = { wv ->
                                AudioVisualizerBars(
                                    isPlaying = false,
                                    color = previewWaveTint,
                                    barHeightMax = 14.dp,
                                    waveStyle = wv
                                )
                            }
                        )
                        ShapeOptionGrid(
                            title = strings.musicIconLabel,
                            items = musicIconOptions,
                            selected = settings.musicIconStyle,
                            onSelect = { mc -> onUpdateSettings { it.copy(musicIconStyle = mc) } },
                            previewContent = { mc ->
                                Icon(
                                    imageVector = resolveMusicIconVector(mc),
                                    contentDescription = null,
                                    tint = p.sectionLabel,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        )
                        ShapeOptionGrid(
                            title = strings.iconFrameLabel,
                            items = frameOptions,
                            selected = settings.musicIconFrameStyle,
                            onSelect = { fr -> onUpdateSettings { it.copy(musicIconFrameStyle = fr) } },
                            previewContent = { fr ->
                                NotchIconContainer(
                                    frameStyle = fr,
                                    size = 20.dp,
                                    accentColor = p.sectionLabel
                                ) {
                                    Icon(
                                        imageVector = resolveMusicIconVector(settings.musicIconStyle),
                                        contentDescription = null,
                                        tint = p.sectionLabel,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        )
                    }
                    else -> {
                        ShapeOptionGrid(
                            title = strings.iconFrameLabel,
                            items = frameOptions,
                            selected = settings.expandedIconFrameStyle,
                            onSelect = { fr -> onUpdateSettings { it.copy(expandedIconFrameStyle = fr) } },
                            previewContent = { fr ->
                                NotchIconContainer(
                                    frameStyle = fr,
                                    size = 20.dp,
                                    accentColor = p.sectionLabel
                                ) {
                                    Icon(
                                        imageVector = resolveAlertIconVector(settings.alertIconStyle),
                                        contentDescription = null,
                                        tint = p.sectionLabel,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        )
                        ShapeOptionGrid(
                            title = strings.waveStyleLabel,
                            items = waveOptions,
                            selected = settings.musicWaveStyle,
                            onSelect = { wv -> onUpdateSettings { it.copy(musicWaveStyle = wv) } },
                            previewContent = { wv ->
                                AudioVisualizerBars(
                                    isPlaying = false,
                                    color = resolveMusicWaveColor(settings),
                                    barHeightMax = 14.dp,
                                    waveStyle = wv
                                )
                            }
                        )
                    }
                }
            }

            // ── TAB 2: Inner Content Size + Left/Right & Up/Down Position ──
            else -> {
                when (modeIdx) {
                    0 -> {
                        CalibrationSlider(
                            label = strings.innerSizeLabel,
                            value = settings.idleContentScale,
                            valueText = "${(settings.idleContentScale * 100).roundToInt()}%",
                            range = 0.70f..1.35f,
                            onChange = { v -> onUpdateSettings { it.copy(idleContentScale = ((v * 20f).roundToInt() / 20f).coerceIn(0.70f, 1.35f)) } }
                        )
                        CalibrationSlider(
                            label = strings.innerOffsetXLabel,
                            value = settings.idleContentOffsetX,
                            valueText = "${settings.idleContentOffsetX.roundToInt()} dp",
                            range = -28f..28f,
                            onChange = { v -> onUpdateSettings { it.copy(idleContentOffsetX = v.roundToInt().toFloat()) } }
                        )
                        CalibrationSlider(
                            label = strings.innerOffsetYLabel,
                            value = settings.idleContentOffsetY,
                            valueText = "${settings.idleContentOffsetY.roundToInt()} dp",
                            range = -12f..12f,
                            onChange = { v -> onUpdateSettings { it.copy(idleContentOffsetY = v.roundToInt().toFloat()) } }
                        )
                    }
                    1 -> {
                        CalibrationSlider(
                            label = strings.innerSizeLabel,
                            value = settings.notifContentScale,
                            valueText = "${(settings.notifContentScale * 100).roundToInt()}%",
                            range = 0.70f..1.35f,
                            onChange = { v -> onUpdateSettings { it.copy(notifContentScale = ((v * 20f).roundToInt() / 20f).coerceIn(0.70f, 1.35f)) } }
                        )
                        CalibrationSlider(
                            label = strings.innerOffsetXLabel,
                            value = settings.notifContentOffsetX,
                            valueText = "${settings.notifContentOffsetX.roundToInt()} dp",
                            range = -28f..28f,
                            onChange = { v -> onUpdateSettings { it.copy(notifContentOffsetX = v.roundToInt().toFloat()) } }
                        )
                        CalibrationSlider(
                            label = strings.innerOffsetYLabel,
                            value = settings.notifContentOffsetY,
                            valueText = "${settings.notifContentOffsetY.roundToInt()} dp",
                            range = -12f..12f,
                            onChange = { v -> onUpdateSettings { it.copy(notifContentOffsetY = v.roundToInt().toFloat()) } }
                        )
                    }
                    2 -> {
                        CalibrationSlider(
                            label = strings.innerSizeLabel,
                            value = settings.musicContentScale,
                            valueText = "${(settings.musicContentScale * 100).roundToInt()}%",
                            range = 0.70f..1.35f,
                            onChange = { v -> onUpdateSettings { it.copy(musicContentScale = ((v * 20f).roundToInt() / 20f).coerceIn(0.70f, 1.35f)) } }
                        )
                        CalibrationSlider(
                            label = strings.innerOffsetXLabel,
                            value = settings.musicContentOffsetX,
                            valueText = "${settings.musicContentOffsetX.roundToInt()} dp",
                            range = -28f..28f,
                            onChange = { v -> onUpdateSettings { it.copy(musicContentOffsetX = v.roundToInt().toFloat()) } }
                        )
                        CalibrationSlider(
                            label = strings.innerOffsetYLabel,
                            value = settings.musicContentOffsetY,
                            valueText = "${settings.musicContentOffsetY.roundToInt()} dp",
                            range = -12f..12f,
                            onChange = { v -> onUpdateSettings { it.copy(musicContentOffsetY = v.roundToInt().toFloat()) } }
                        )
                    }
                    else -> {
                        CalibrationSlider(
                            label = strings.innerSizeLabel,
                            value = settings.expandedHeightScale,
                            valueText = "${(settings.expandedHeightScale * 100).roundToInt()}%",
                            range = 0.75f..1.45f,
                            onChange = { v -> onUpdateSettings { it.copy(expandedHeightScale = ((v * 20f).roundToInt() / 20f).coerceIn(0.75f, 1.45f)) } }
                        )
                        CalibrationSlider(
                            label = strings.innerOffsetXLabel,
                            value = settings.expandedContentOffsetX,
                            valueText = "${settings.expandedContentOffsetX.roundToInt()} dp",
                            range = -28f..28f,
                            onChange = { v -> onUpdateSettings { it.copy(expandedContentOffsetX = v.roundToInt().toFloat()) } }
                        )
                        CalibrationSlider(
                            label = strings.innerOffsetYLabel,
                            value = settings.expandedContentOffsetY,
                            valueText = "${settings.expandedContentOffsetY.roundToInt()} dp",
                            range = -16f..16f,
                            onChange = { v -> onUpdateSettings { it.copy(expandedContentOffsetY = v.roundToInt().toFloat()) } }
                        )
                    }
                }
                EditorialOutlinedButton(
                    text = strings.modeFollowBase,
                    icon = Icons.Rounded.Refresh,
                    fullWidth = true,
                    onClick = {
                        buzz()
                        onUpdateSettings {
                            when (modeIdx) {
                                0 -> it.copy(idleContentScale = 1.0f, idleContentOffsetX = 0f, idleContentOffsetY = 0f)
                                1 -> it.copy(notifContentScale = 1.0f, notifContentOffsetX = 0f, notifContentOffsetY = 0f)
                                2 -> it.copy(musicContentScale = 1.0f, musicContentOffsetX = 0f, musicContentOffsetY = 0f)
                                else -> it.copy(expandedHeightScale = 1.0f, expandedContentOffsetX = 0f, expandedContentOffsetY = 0f)
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun <T> ShapeOptionGrid(
    title: String,
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit,
    previewContent: @Composable (T) -> Unit
) {
    val p = LocalFalconPalette.current
    val buzz = rememberEditorialBuzz()
    Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Text(
            text = title,
            color = p.textPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        items.chunked(2).forEach { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                pair.forEach { (value, label) ->
                    val isSel = value == selected
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) p.subtleFill else Color.Transparent)
                            .border(
                                width = if (isSel) 1.5.dp else 1.dp,
                                color = if (isSel) p.border else p.borderSubtle,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable {
                                buzz()
                                onSelect(value)
                            }
                            .padding(horizontal = 9.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        previewContent(value)
                        Text(
                            text = label,
                            color = if (isSel) p.textPrimary else p.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

/**
 * Shared 2D Saturation×Brightness Spectrum Canvas + Rainbow Hue Bar + Curated Swatches
 * reused by both the global Notch Palette and the per-mode inline studio drawers.
 */
@Composable
private fun HsvSpectrumAndSwatches(
    pickerKey: Any,
    activeColorArgb: Long,
    compactHeight: Boolean,
    selectedExactArgb: Long,
    onColorSelected: (Long) -> Unit
) {
    val p = LocalFalconPalette.current
    val buzz = rememberEditorialBuzz()
    val latestOnColor by rememberUpdatedState(onColorSelected)

    var hue by remember { mutableFloatStateOf(215f) }
    var sat by remember { mutableFloatStateOf(0f) }
    var value by remember { mutableFloatStateOf(0f) }
    var lastEmittedArgb by remember { mutableLongStateOf(Long.MIN_VALUE) }
    var lastSyncedKey by remember { mutableStateOf<Any?>(null) }

    LaunchedEffect(pickerKey, activeColorArgb) {
        if (pickerKey == lastSyncedKey && activeColorArgb == lastEmittedArgb) {
            return@LaunchedEffect
        }
        lastSyncedKey = pickerKey
        lastEmittedArgb = Long.MIN_VALUE
        val arr = FloatArray(3)
        AndroidColor.colorToHSV(activeColorArgb.toInt(), arr)
        if (arr[1] > 0.02f && arr[2] > 0.02f) {
            hue = arr[0]
        }
        sat = arr[1]
        value = arr[2]
    }

    fun emitHsv(newH: Float, newS: Float, newV: Float) {
        hue = newH.coerceIn(0f, 360f)
        sat = newS.coerceIn(0f, 1f)
        value = newV.coerceIn(0f, 1f)
        val rgb = AndroidColor.HSVToColor(floatArrayOf(hue, sat, value))
        val argb = (rgb.toLong() and 0xFFFFFFFFL) or 0xFF000000L
        lastEmittedArgb = argb
        lastSyncedKey = pickerKey
        latestOnColor(argb)
    }

    val swatchRows = remember {
        listOf(
            listOf(
                0xFF000000L, // Pure Black Glass
                0xFF0F172AL, // Midnight Obsidian
                0xFF1E293BL, // Charcoal Slate
                0xFF0B1F3AL, // Deep Navy
                0xFF1E1B4BL, // Deep Indigo
                0xFF2E1065L, // Royal Purple
                0xFF4C0519L  // Crimson Wine
            ),
            listOf(
                0xFFFFFFFFL, // Pure White
                0xFFCBD5E1L, // Silver Mist
                0xFF38BDF8L, // Sky Blue
                0xFF2563EBL, // Electric Blue
                0xFF818CF8L, // Periwinkle
                0xFFA855F7L, // Neon Violet
                0xFFEF4444L  // Vivid Red
            )
        )
    }

    Column(verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 12.dp)) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(verticalArrangement = Arrangement.spacedBy(if (compactHeight) 10.dp else 12.dp)) {
                val pureHueColor = remember(hue) { Color(AndroidColor.HSVToColor(floatArrayOf(hue, 1f, 1f))) }
                val spectrumHeight = if (compactHeight) 142.dp else 216.dp
                val hueHeight = if (compactHeight) 30.dp else 38.dp

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(spectrumHeight)
                        .clip(RoundedCornerShape(14.dp))
                        .border(1.2.dp, p.borderSubtle, RoundedCornerShape(14.dp))
                        .pointerInput(pickerKey) {
                            detectTapGestures { pos ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                emitHsv(hue, pos.x / w, 1f - (pos.y / h))
                            }
                        }
                        .pointerInput(pickerKey) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var claimed2D = false
                                val slopChange = awaitTouchSlopOrCancellation(down.id) { change, over ->
                                    if (kotlin.math.abs(over.x) >= kotlin.math.abs(over.y) * 0.65f) {
                                        claimed2D = true
                                        change.consume()
                                    }
                                }
                                if (claimed2D && slopChange != null) {
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val h = size.height.toFloat().coerceAtLeast(1f)
                                    emitHsv(hue, slopChange.position.x / w, 1f - (slopChange.position.y / h))
                                    drag(slopChange.id) { change ->
                                        change.consume()
                                        emitHsv(hue, change.position.x / w, 1f - (change.position.y / h))
                                    }
                                }
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(brush = Brush.horizontalGradient(colors = listOf(Color.White, pureHueColor)))
                        drawRect(brush = Brush.verticalGradient(colors = listOf(Color.Transparent, Color.Black)))

                        val cx = (sat * size.width).coerceIn(0f, size.width)
                        val cy = ((1f - value) * size.height).coerceIn(0f, size.height)
                        val pickedColor = Color(AndroidColor.HSVToColor(floatArrayOf(hue, sat, value)))
                        drawCircle(Color.Black.copy(alpha = 0.65f), 11.dp.toPx(), Offset(cx, cy), style = Stroke(3.dp.toPx()))
                        drawCircle(Color.White, 9.dp.toPx(), Offset(cx, cy), style = Stroke(2.dp.toPx()))
                        drawCircle(pickedColor, 7.dp.toPx(), Offset(cx, cy))
                    }
                }

                val trueRainbowStops = remember {
                    (0..360 step 30).map { hDeg ->
                        Color(AndroidColor.HSVToColor(floatArrayOf(hDeg.toFloat(), 1f, 1f)))
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(hueHeight)
                        .clip(RoundedCornerShape(999.dp))
                        .border(1.dp, p.borderSubtle, RoundedCornerShape(999.dp))
                        .pointerInput(pickerKey) {
                            detectTapGestures { pos ->
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val newH = (pos.x / w).coerceIn(0f, 1f) * 360f
                                val effS = if (sat < 0.05f) 0.80f else sat
                                val effV = if (value < 0.08f) 0.72f else value
                                emitHsv(newH, effS, effV)
                            }
                        }
                        .pointerInput(pickerKey) {
                            detectHorizontalDragGestures(
                                onDragStart = { start ->
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val newH = (start.x / w).coerceIn(0f, 1f) * 360f
                                    val effS = if (sat < 0.05f) 0.80f else sat
                                    val effV = if (value < 0.08f) 0.72f else value
                                    emitHsv(newH, effS, effV)
                                },
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val w = size.width.toFloat().coerceAtLeast(1f)
                                    val hDrag = (change.position.x / w).coerceIn(0f, 1f) * 360f
                                    emitHsv(hDrag, sat, value)
                                }
                            )
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(colors = trueRainbowStops),
                            cornerRadius = CornerRadius(size.height * 0.5f, size.height * 0.5f)
                        )
                        val thumbR = size.height * 0.44f
                        val cx = ((hue / 360f) * (size.width - thumbR * 2f) + thumbR)
                            .coerceIn(thumbR, size.width - thumbR)
                        drawCircle(Color.Black.copy(alpha = 0.55f), thumbR + 1.5.dp.toPx(), Offset(cx, size.height * 0.5f), style = Stroke(2.5.dp.toPx()))
                        drawCircle(Color.White, thumbR, Offset(cx, size.height * 0.5f), style = Stroke(2.2.dp.toPx()))
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(if (compactHeight) 8.dp else 10.dp)) {
            val swatchSize = if (compactHeight) 30.dp else 36.dp
            swatchRows.forEach { rowColors ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    rowColors.forEach { argb ->
                        val isSelected = selectedExactArgb == argb
                        Box(
                            modifier = Modifier
                                .size(swatchSize)
                                .clip(CircleShape)
                                .background(Color(argb))
                                .border(
                                    width = if (isSelected) 2.4.dp else 1.dp,
                                    color = if (isSelected) p.border else p.borderSubtle,
                                    shape = CircleShape
                                )
                                .clickable {
                                    buzz()
                                    lastEmittedArgb = Long.MIN_VALUE
                                    latestOnColor(argb)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = com.falcon.notch.overlay.notchForegroundColor(argb),
                                    modifier = Modifier.size(if (compactHeight) 14.dp else 16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> SegmentedChoiceRow(
    label: String,
    items: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    val p = LocalFalconPalette.current
    val buzz = rememberEditorialBuzz()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label, color = p.textPrimary, style = MaterialTheme.typography.titleSmall)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items.forEach { (value, title) ->
                    val isSel = value == selected
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color.Transparent)
                            .border(
                                width = if (isSel) 1.4.dp else 1.dp,
                                color = if (isSel) p.border else p.borderSubtle,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable {
                                buzz()
                                onSelect(value)
                            }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = title,
                            color = if (isSel) p.textPrimary else p.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GlassStyleSwatch(
    label: String,
    dotColor: Color,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val p = LocalFalconPalette.current
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Transparent)
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) p.border else p.borderSubtle,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(15.dp)
                .clip(CircleShape)
                .background(dotColor)
                .border(1.dp, p.borderSubtle, CircleShape)
        )
        Text(
            text = label,
            color = if (selected) p.textPrimary else p.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CalibrationSlider(
    label: String,
    value: Float,
    valueText: String,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    val p = LocalFalconPalette.current
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, color = p.textPrimary, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                text = valueText,
                color = p.sectionLabel,
                style = TextStyle(fontSize = 12.5.sp, fontWeight = FontWeight.Bold, fontFeatureSettings = "tnum")
            )
        }
        EditorialSlider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range
        )
    }
}
