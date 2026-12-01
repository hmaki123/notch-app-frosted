package com.falcon.notch

import com.falcon.notch.data.CalibrationPreviewMode
import com.falcon.notch.data.DesignThemeSpec
import com.falcon.notch.data.ExpandedCardStyle
import com.falcon.notch.data.GlassStyle
import com.falcon.notch.data.NotchSettings
import com.falcon.notch.data.SettingsStorage
import com.falcon.notch.overlay.computeEffectiveBlurRadiusPx
import com.falcon.notch.overlay.resolveCompactPillOpacity
import com.falcon.notch.overlay.resolveExpandedCardOpacity
import com.falcon.notch.state.IslandStateEngine
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FrostedGlassSpecTest {

    private class FakeSettingsStorage(initial: NotchSettings = NotchSettings()) : SettingsStorage {
        private val flow = MutableStateFlow(initial)
        override val settingsFlow: Flow<NotchSettings> = flow
        override suspend fun update(transform: (NotchSettings) -> NotchSettings) {
            flow.value = transform(flow.value)
        }
    }

    @Test
    fun defaultSettingsUseTranslucentFrostedGlass() {
        val defaults = NotchSettings()
        assertEquals(GlassStyle.CRYSTAL_FROST, defaults.glassStyle)
        assertEquals(ExpandedCardStyle.LIQUID_GLASS, defaults.expandedCardStyle)
        assertEquals(0xFF0E1522L, defaults.customNotchColor)
        assertEquals(0.52f, defaults.glassOpacity, 0.001f)
        assertEquals(0.78f, defaults.frostBlurIntensity, 0.001f)
        assertEquals("tpl_frosted_glass", DesignThemeSpec.BUILT_IN_TEMPLATES.first().id)
    }

    @Test
    fun computeEffectiveBlurRadiusRespectsBoundsAndOpaqueCutoff() {
        // Disabled blur -> 0
        assertEquals(0, computeEffectiveBlurRadiusPx(0f, 0.52f, 3.0f))
        assertEquals(0, computeEffectiveBlurRadiusPx(0.01f, 0.52f, 3.0f))
        // Nearly opaque glass -> 0 (nothing behind is visible)
        assertEquals(0, computeEffectiveBlurRadiusPx(0.85f, 0.96f, 3.0f))
        assertEquals(0, computeEffectiveBlurRadiusPx(1.0f, 1.0f, 3.0f))

        // Typical frosted glass stays inside Android's recommended GPU blur budget
        val midBlur = computeEffectiveBlurRadiusPx(0.78f, 0.52f, 2.75f)
        assertTrue("Expected blur radius in 16..112, was $midBlur", midBlur in 16..112)

        // Extreme density still clamps cleanly at 112px max
        val maxBlur = computeEffectiveBlurRadiusPx(1.0f, 0.25f, 6.0f)
        assertEquals(112, maxBlur)

        // Low density minimum clamps cleanly at 16px
        val minBlur = computeEffectiveBlurRadiusPx(0.05f, 0.50f, 1.0f)
        assertEquals(16, minBlur)
    }

    @Test
    fun opacityResolversAllowLowTranslucentFrostedValuesDownTo15Percent() {
        val settings = NotchSettings(
            glassOpacity = 0.20f,
            idleOpacity = 0.15f,
            expandedCardOpacity = 0.18f
        )
        assertEquals(0.18f, resolveExpandedCardOpacity(settings), 0.001f)
        assertEquals(
            0.15f,
            resolveCompactPillOpacity(
                settings = settings,
                activeForDisplay = null,
                isCalibrationPreview = false,
                calibrationPreviewMode = CalibrationPreviewMode.PILL_RING
            ),
            0.001f
        )
        // Below 0.15 clamps to 0.15 so the notch never vanishes completely
        val clamped = NotchSettings(glassOpacity = 0.02f, expandedCardOpacity = 0.05f)
        assertEquals(0.15f, resolveExpandedCardOpacity(clamped), 0.001f)
    }

    @Test
    fun designThemeSerializationAndResetPreserveFrostBlurIntensity() = runTest {
        val engine = IslandStateEngine(
            settingsStorage = FakeSettingsStorage(),
            scope = backgroundScope
        )
        runCurrent()

        engine.updateSettings {
            it.copy(
                glassStyle = GlassStyle.OBSIDIAN_DARK,
                glassOpacity = 0.95f,
                frostBlurIntensity = 0.35f
            )
        }
        runCurrent()

        val saved = engine.saveCurrentTheme("Custom Frost")
        runCurrent()

        val parsed = DesignThemeSpec.parseThemeListJson(engine.settings.value.savedThemesJson)
        assertEquals(1, parsed.size)
        assertEquals(0.35f, parsed[0].frostBlurIntensity, 0.001f)
        assertEquals(0.95f, parsed[0].glassOpacity, 0.001f)

        // Reset restores frosted glass defaults
        engine.resetCalibration()
        runCurrent()
        assertEquals(GlassStyle.CRYSTAL_FROST, engine.settings.value.glassStyle)
        assertEquals(ExpandedCardStyle.LIQUID_GLASS, engine.settings.value.expandedCardStyle)
        assertEquals(0.52f, engine.settings.value.glassOpacity, 0.001f)
        assertEquals(0.78f, engine.settings.value.frostBlurIntensity, 0.001f)

        // Applying saved theme restores custom blur intensity
        engine.applyDesignTheme(saved)
        runCurrent()
        assertEquals(0.35f, engine.settings.value.frostBlurIntensity, 0.001f)
    }
}
