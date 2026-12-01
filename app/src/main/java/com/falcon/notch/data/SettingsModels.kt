package com.falcon.notch.data

enum class AppLanguage {
    ARABIC,
    ENGLISH
}

enum class AppThemeMode {
    DARK,
    LIGHT,
    SYSTEM
}

enum class VisibilityMode {
    SMART_AUTO_HIDE,
    ALWAYS_ON,
    ACTIVE_ONLY
}

enum class GlassStyle {
    DYNAMIC_AUTO,
    OBSIDIAN_DARK,
    CRYSTAL_FROST,
    AURORA_NEON
}

enum class ExpandedCardStyle {
    EDITORIAL_MONO,
    LIQUID_GLASS,
    MINIMAL_FLAT,
    NEON_STUDIO
}

enum class CameraPosition {
    RIGHT,
    CENTER,
    LEFT
}

enum class SwipeGestureAction {
    VOLUME,
    BRIGHTNESS,
    NONE
}

enum class LongPressAction {
    FLASHLIGHT,
    SCREENSHOT,
    OPEN_POCKET,
    NONE
}

enum class DoubleTapAction {
    OPEN_POCKET,
    LOCK_SCREEN,
    OPEN_APP,
    NONE
}

enum class AnimationSpeedPreset {
    BULLET,
    FAST,
    SMOOTH
}

enum class CalibrationPreviewMode {
    PILL_RING,
    NOTIFICATION_PILL,
    MUSIC_PILL
}

enum class MusicWaveStyle {
    CLASSIC_BARS,
    SLENDER_EQ,
    FLUID_WAVE,
    FLOATING_DOTS,
    RING_PULSE
}

enum class AlertIconStyle {
    BELL_FILLED,
    BELL_OUTLINE,
    CHAT_BUBBLE,
    SPARK_BOLT,
    MINIMAL_DOT
}

enum class IconFrameStyle {
    FRAMELESS,
    CIRCLE,
    SQUIRCLE,
    CAPSULE,
    OUTLINE_GLOW
}

enum class MusicIconStyle {
    NOTE_FILLED,
    NOTE_OUTLINE,
    HEADPHONES,
    VINYL_DISC
}

enum class IdleIndicatorStyle {
    DOT,
    RING_HOLLOW,
    SPARK_LINE,
    STAR_SPARK
}

data class NotchSettings(
    val masterEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.ARABIC,
    val themeMode: AppThemeMode = AppThemeMode.DARK,

    // Visibility & Auto-hide
    val visibilityMode: VisibilityMode = VisibilityMode.SMART_AUTO_HIDE,
    val invisibleCameraTouchZone: Boolean = true,
    val autoHideSeconds: Int = 5,
    val hideInLandscape: Boolean = true,

    // Geometry & Liquid Glass
    val offsetX: Float = 0f,
    val offsetY: Float = 6f,
    val compactWidth: Float = 148f,
    val compactHeight: Float = 34f,
    val cameraGapWidth: Float = 34f,
    val cameraPosition: CameraPosition = CameraPosition.CENTER,
    val cornerRadiusPercent: Int = 50,
    val glassOpacity: Float = 0.52f,
    val frostBlurIntensity: Float = 0.78f,
    val rimGlowIntensity: Float = 0.85f,
    val glassStyle: GlassStyle = GlassStyle.CRYSTAL_FROST,
    val customNotchColor: Long = 0xFF0E1522L,
    val customRimColor: Long = 0L,

    // Per-Mode Color, Rim, Shape, Size, Offset & Opacity Overrides (0L / <0f = follow base/auto)
    val idleAccentColor: Long = 0L,
    val idleTextColor: Long = 0L,
    val idleOpacity: Float = -1f,
    val idleIndicatorStyle: IdleIndicatorStyle = IdleIndicatorStyle.DOT,
    val idleContentScale: Float = 1.0f,
    val idleContentOffsetX: Float = 0f,
    val idleContentOffsetY: Float = 0f,

    val notifPillBgColor: Long = 0L,
    val notifRimColor: Long = 0L,
    val notifAccentColor: Long = 0L,
    val notifTextColor: Long = 0L,
    val notifOpacity: Float = -1f,
    val alertIconStyle: AlertIconStyle = AlertIconStyle.BELL_FILLED,
    val notifIconFrameStyle: IconFrameStyle = IconFrameStyle.CIRCLE,
    val notifContentScale: Float = 1.0f,
    val notifContentOffsetX: Float = 0f,
    val notifContentOffsetY: Float = 0f,

    val musicPillBgColor: Long = 0L,
    val musicRimColor: Long = 0L,
    val musicAccentColor: Long = 0L,
    val musicWaveColor: Long = 0xFFFF3B30L,
    val musicWaveOpacity: Float = 1.0f,
    val musicTextColor: Long = 0L,
    val musicOpacity: Float = -1f,
    val musicWaveStyle: MusicWaveStyle = MusicWaveStyle.CLASSIC_BARS,
    val musicIconStyle: MusicIconStyle = MusicIconStyle.NOTE_FILLED,
    val musicIconFrameStyle: IconFrameStyle = IconFrameStyle.FRAMELESS,
    val musicContentScale: Float = 1.0f,
    val musicContentOffsetX: Float = 0f,
    val musicContentOffsetY: Float = 0f,

    val expandedCardBgColor: Long = 0L,
    val expandedCardRimColor: Long = 0L,
    val expandedCardTextColor: Long = 0L,
    val expandedCardOpacity: Float = -1f,
    val expandedIconFrameStyle: IconFrameStyle = IconFrameStyle.SQUIRCLE,
    val expandedContentOffsetX: Float = 0f,
    val expandedContentOffsetY: Float = 0f,

    val savedThemesJson: String = "[]",

    val enableHaptics: Boolean = true,
    val animationSpeedPreset: AnimationSpeedPreset = AnimationSpeedPreset.FAST,
    val cameraTouchWidthDp: Float = 60f,
    val cameraTouchHeightDp: Float = 42f,

    // Expanded Card Customization (Size, Height, Style & Inner Elements)
    val expandedCardStyle: ExpandedCardStyle = ExpandedCardStyle.LIQUID_GLASS,
    val expandedWidthPercent: Int = 92,
    val expandedHeightScale: Float = 1.0f,
    val expandedMinHeightDp: Float = 114f,
    val expandedCornerRadius: Int = 24,
    val expandedShowTopBar: Boolean = true,
    val expandedShowQuickActions: Boolean = true,
    val expandedShowArtwork: Boolean = true,
    val expandedShowSeekBar: Boolean = true,
    val expandedShowMediaButtons: Boolean = true,
    val expandedShowBottomHandle: Boolean = true,

    // Modular Feature Toggles
    val enableNotifications: Boolean = true,
    val enableQuickReply: Boolean = true,
    val autoClearSystemBanner: Boolean = false,
    val blockedNotificationPackages: Set<String> = emptySet(),

    val enableMusic: Boolean = true,
    val enableMusicVisualizer: Boolean = true,

    val enableCalls: Boolean = true,
    val enableChargingPopup: Boolean = false,
    val enableBluetoothPopup: Boolean = true,
    val enableVolumePopup: Boolean = true,
    val enableRingerPopup: Boolean = true,

    val enableGestures: Boolean = true,
    val swipeAction: SwipeGestureAction = SwipeGestureAction.VOLUME,
    val longPressAction: LongPressAction = LongPressAction.FLASHLIGHT,
    val doubleTapAction: DoubleTapAction = DoubleTapAction.NONE,
    val doubleTapAppPackage: String = "",

    val enablePocket: Boolean = true,
    val enableTimer: Boolean = true,
    val enableDownloads: Boolean = true,
    val enableMapsNav: Boolean = true,
    val enableNetSpeed: Boolean = false,

    val enableGamingMode: Boolean = true,
    val gamingPackages: Set<String> = DEFAULT_GAMING_PACKAGES,

    val enableSplitIsland: Boolean = true,

    // Bank-Safe Mode: auto-pause (remove overlays) while InstaPay is open, auto-resume when closed
    val bankSafeModeEnabled: Boolean = true
) {
    companion object {
        val DEFAULT_GAMING_PACKAGES = setOf(
            "com.tencent.ig",
            "com.pubg.imobile",
            "com.dts.freefireth",
            "com.dts.freefiremax",
            "com.activision.callofduty.shooter",
            "jp.konami.pesam",
            "com.ea.gp.fifamobile",
            "com.mobile.legends",
            "com.roblox.client",
            "com.miHoYo.GenshinImpact",
            "com.supercell.brawlstars",
            "com.supercell.clashofclans",
            "com.supercell.clashroyale",
            "com.kiloo.subwaysurf"
        )
    }
}
