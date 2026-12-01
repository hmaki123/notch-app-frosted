package com.falcon.notch.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "falcon_notch_settings")

interface SettingsStorage {
    val settingsFlow: Flow<NotchSettings>
    suspend fun update(transform: (NotchSettings) -> NotchSettings)
}

class SettingsRepository(private val context: Context) : SettingsStorage {

    private object Keys {
        val MASTER_ENABLED = booleanPreferencesKey("master_enabled")
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")

        val VISIBILITY_MODE = stringPreferencesKey("visibility_mode")
        val INVISIBLE_TOUCH_ZONE = booleanPreferencesKey("invisible_touch_zone")
        val AUTO_HIDE_SECONDS = intPreferencesKey("auto_hide_seconds")
        val HIDE_IN_LANDSCAPE = booleanPreferencesKey("hide_in_landscape")

        val OFFSET_X = floatPreferencesKey("offset_x")
        val OFFSET_Y = floatPreferencesKey("offset_y")
        val COMPACT_WIDTH = floatPreferencesKey("compact_width")
        val COMPACT_HEIGHT = floatPreferencesKey("compact_height")
        val CAMERA_GAP_WIDTH = floatPreferencesKey("camera_gap_width")
        val CAMERA_POSITION = stringPreferencesKey("camera_position")
        val CORNER_RADIUS_PERCENT = intPreferencesKey("corner_radius_percent")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val FROST_BLUR_INTENSITY = floatPreferencesKey("frost_blur_intensity")
        val RIM_GLOW_INTENSITY = floatPreferencesKey("rim_glow_intensity")
        val GLASS_STYLE = stringPreferencesKey("glass_style")
        val CUSTOM_NOTCH_COLOR = longPreferencesKey("custom_notch_color")
        val CUSTOM_RIM_COLOR = longPreferencesKey("custom_rim_color")
        val IDLE_ACCENT_COLOR = longPreferencesKey("idle_accent_color")
        val IDLE_TEXT_COLOR = longPreferencesKey("idle_text_color")
        val IDLE_OPACITY = floatPreferencesKey("idle_opacity")
        val IDLE_INDICATOR_STYLE = stringPreferencesKey("idle_indicator_style")
        val IDLE_CONTENT_SCALE = floatPreferencesKey("idle_content_scale")
        val IDLE_CONTENT_OFFSET_X = floatPreferencesKey("idle_content_offset_x")
        val IDLE_CONTENT_OFFSET_Y = floatPreferencesKey("idle_content_offset_y")
        val NOTIF_PILL_BG_COLOR = longPreferencesKey("notif_pill_bg_color")
        val NOTIF_RIM_COLOR = longPreferencesKey("notif_rim_color")
        val NOTIF_ACCENT_COLOR = longPreferencesKey("notif_accent_color")
        val NOTIF_TEXT_COLOR = longPreferencesKey("notif_text_color")
        val NOTIF_OPACITY = floatPreferencesKey("notif_opacity")
        val ALERT_ICON_STYLE = stringPreferencesKey("alert_icon_style")
        val NOTIF_ICON_FRAME_STYLE = stringPreferencesKey("notif_icon_frame_style")
        val NOTIF_CONTENT_SCALE = floatPreferencesKey("notif_content_scale")
        val NOTIF_CONTENT_OFFSET_X = floatPreferencesKey("notif_content_offset_x")
        val NOTIF_CONTENT_OFFSET_Y = floatPreferencesKey("notif_content_offset_y")
        val MUSIC_PILL_BG_COLOR = longPreferencesKey("music_pill_bg_color")
        val MUSIC_RIM_COLOR = longPreferencesKey("music_rim_color")
        val MUSIC_ACCENT_COLOR = longPreferencesKey("music_accent_color")
        val MUSIC_WAVE_COLOR = longPreferencesKey("music_wave_color")
        val MUSIC_WAVE_OPACITY = floatPreferencesKey("music_wave_opacity")
        val MUSIC_TEXT_COLOR = longPreferencesKey("music_text_color")
        val MUSIC_OPACITY = floatPreferencesKey("music_opacity")
        val MUSIC_WAVE_STYLE = stringPreferencesKey("music_wave_style")
        val MUSIC_ICON_STYLE = stringPreferencesKey("music_icon_style")
        val MUSIC_ICON_FRAME_STYLE = stringPreferencesKey("music_icon_frame_style")
        val MUSIC_CONTENT_SCALE = floatPreferencesKey("music_content_scale")
        val MUSIC_CONTENT_OFFSET_X = floatPreferencesKey("music_content_offset_x")
        val MUSIC_CONTENT_OFFSET_Y = floatPreferencesKey("music_content_offset_y")
        val EXPANDED_CARD_BG_COLOR = longPreferencesKey("expanded_card_bg_color")
        val EXPANDED_CARD_RIM_COLOR = longPreferencesKey("expanded_card_rim_color")
        val EXPANDED_CARD_TEXT_COLOR = longPreferencesKey("expanded_card_text_color")
        val EXPANDED_CARD_OPACITY = floatPreferencesKey("expanded_card_opacity")
        val EXPANDED_ICON_FRAME_STYLE = stringPreferencesKey("expanded_icon_frame_style")
        val EXPANDED_CONTENT_OFFSET_X = floatPreferencesKey("expanded_content_offset_x")
        val EXPANDED_CONTENT_OFFSET_Y = floatPreferencesKey("expanded_content_offset_y")
        val SAVED_THEMES_JSON = stringPreferencesKey("saved_themes_json")
        val ENABLE_HAPTICS = booleanPreferencesKey("enable_haptics")
        val ANIMATION_SPEED_PRESET = stringPreferencesKey("animation_speed_preset")
        val CAMERA_TOUCH_WIDTH_DP = floatPreferencesKey("camera_touch_width_dp")
        val CAMERA_TOUCH_HEIGHT_DP = floatPreferencesKey("camera_touch_height_dp")

        val EXPANDED_CARD_STYLE = stringPreferencesKey("expanded_card_style")
        val EXPANDED_WIDTH_PERCENT = intPreferencesKey("expanded_width_percent")
        val EXPANDED_HEIGHT_SCALE = floatPreferencesKey("expanded_height_scale")
        val EXPANDED_MIN_HEIGHT_DP = floatPreferencesKey("expanded_min_height_dp")
        val EXPANDED_CORNER_RADIUS = intPreferencesKey("expanded_corner_radius")
        val EXPANDED_SHOW_TOP_BAR = booleanPreferencesKey("expanded_show_top_bar")
        val EXPANDED_SHOW_QUICK_ACTIONS = booleanPreferencesKey("expanded_show_quick_actions")
        val EXPANDED_SHOW_ARTWORK = booleanPreferencesKey("expanded_show_artwork")
        val EXPANDED_SHOW_SEEK_BAR = booleanPreferencesKey("expanded_show_seek_bar")
        val EXPANDED_SHOW_MEDIA_BUTTONS = booleanPreferencesKey("expanded_show_media_buttons")
        val EXPANDED_SHOW_BOTTOM_HANDLE = booleanPreferencesKey("expanded_show_bottom_handle")

        val ENABLE_NOTIFICATIONS = booleanPreferencesKey("enable_notifications")
        val ENABLE_QUICK_REPLY = booleanPreferencesKey("enable_quick_reply")
        val AUTO_CLEAR_BANNER = booleanPreferencesKey("auto_clear_banner")
        val BLOCKED_NOTIF_PKGS = stringSetPreferencesKey("blocked_notif_pkgs")

        val ENABLE_MUSIC = booleanPreferencesKey("enable_music")
        val ENABLE_MUSIC_VISUALIZER = booleanPreferencesKey("enable_music_visualizer")

        val ENABLE_CALLS = booleanPreferencesKey("enable_calls")
        val ENABLE_CHARGING = booleanPreferencesKey("enable_charging")
        val ENABLE_BLUETOOTH = booleanPreferencesKey("enable_bluetooth")
        val ENABLE_VOLUME_POPUP = booleanPreferencesKey("enable_volume_popup")
        val ENABLE_RINGER_POPUP = booleanPreferencesKey("enable_ringer_popup")

        val ENABLE_GESTURES = booleanPreferencesKey("enable_gestures")
        val SWIPE_ACTION = stringPreferencesKey("swipe_action")
        val LONG_PRESS_ACTION = stringPreferencesKey("long_press_action")
        val DOUBLE_TAP_ACTION = stringPreferencesKey("double_tap_action")
        val DOUBLE_TAP_APP_PKG = stringPreferencesKey("double_tap_app_pkg")

        val ENABLE_POCKET = booleanPreferencesKey("enable_pocket")
        val ENABLE_TIMER = booleanPreferencesKey("enable_timer")
        val ENABLE_DOWNLOADS = booleanPreferencesKey("enable_downloads")
        val ENABLE_MAPS_NAV = booleanPreferencesKey("enable_maps_nav")
        val ENABLE_NET_SPEED = booleanPreferencesKey("enable_net_speed")

        val ENABLE_GAMING_MODE = booleanPreferencesKey("enable_gaming_mode")
        val GAMING_PACKAGES = stringSetPreferencesKey("gaming_packages")

        val ENABLE_SPLIT_ISLAND = booleanPreferencesKey("enable_split_island")
        val BANK_SAFE_MODE = booleanPreferencesKey("bank_safe_mode")
        val MIGRATED_CAMERA_MORPH_V2 = booleanPreferencesKey("migrated_camera_morph_v2")
        val MIGRATED_FROSTED_GLASS_V3 = booleanPreferencesKey("migrated_frosted_glass_v3")
    }

    override val settingsFlow: Flow<NotchSettings> = context.settingsDataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { prefs -> fromPreferences(prefs) }

    suspend fun applyOneTimeCameraMorphMigrationIfNeeded() {
        context.settingsDataStore.edit { prefs ->
            if (prefs[Keys.MIGRATED_CAMERA_MORPH_V2] != true) {
                prefs[Keys.CAMERA_POSITION] = CameraPosition.CENTER.name
                prefs[Keys.INVISIBLE_TOUCH_ZONE] = true
                prefs[Keys.MIGRATED_CAMERA_MORPH_V2] = true
            }
        }
    }

    suspend fun applyOneTimeFrostedGlassMigrationIfNeeded() {
        context.settingsDataStore.edit { prefs ->
            if (prefs[Keys.MIGRATED_FROSTED_GLASS_V3] != true) {
                prefs[Keys.GLASS_STYLE] = GlassStyle.CRYSTAL_FROST.name
                prefs[Keys.EXPANDED_CARD_STYLE] = ExpandedCardStyle.LIQUID_GLASS.name
                prefs[Keys.GLASS_OPACITY] = 0.52f
                prefs[Keys.FROST_BLUR_INTENSITY] = 0.78f
                prefs[Keys.CUSTOM_NOTCH_COLOR] = 0xFF0E1522L
                prefs[Keys.RIM_GLOW_INTENSITY] = 0.85f
                if ((prefs[Keys.IDLE_OPACITY] ?: -1f) >= 0.90f) prefs[Keys.IDLE_OPACITY] = -1f
                if ((prefs[Keys.NOTIF_OPACITY] ?: -1f) >= 0.90f) prefs[Keys.NOTIF_OPACITY] = -1f
                if ((prefs[Keys.MUSIC_OPACITY] ?: -1f) >= 0.90f) prefs[Keys.MUSIC_OPACITY] = -1f
                if ((prefs[Keys.EXPANDED_CARD_OPACITY] ?: -1f) >= 0.90f) prefs[Keys.EXPANDED_CARD_OPACITY] = -1f
                prefs[Keys.MIGRATED_FROSTED_GLASS_V3] = true
            }
        }
    }

    override suspend fun update(transform: (NotchSettings) -> NotchSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = fromPreferences(prefs)
            val updated = transform(current)
            if (updated == current) return@edit
            writeDiff(prefs, current, updated)
        }
    }

    private inline fun <reified E : Enum<E>> enumPref(
        prefs: Preferences,
        key: Preferences.Key<String>,
        fallback: E
    ): E = prefs[key]?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: fallback

    private fun fromPreferences(prefs: Preferences): NotchSettings {
        val d = NotchSettings()
        return NotchSettings(
            masterEnabled = prefs[Keys.MASTER_ENABLED] ?: d.masterEnabled,
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() } ?: d.language,
            themeMode = prefs[Keys.THEME_MODE]?.let { runCatching { AppThemeMode.valueOf(it) }.getOrNull() } ?: d.themeMode,

            visibilityMode = prefs[Keys.VISIBILITY_MODE]?.let { runCatching { VisibilityMode.valueOf(it) }.getOrNull() } ?: d.visibilityMode,
            invisibleCameraTouchZone = prefs[Keys.INVISIBLE_TOUCH_ZONE] ?: d.invisibleCameraTouchZone,
            autoHideSeconds = prefs[Keys.AUTO_HIDE_SECONDS] ?: d.autoHideSeconds,
            hideInLandscape = prefs[Keys.HIDE_IN_LANDSCAPE] ?: d.hideInLandscape,

            offsetX = prefs[Keys.OFFSET_X] ?: d.offsetX,
            offsetY = prefs[Keys.OFFSET_Y] ?: d.offsetY,
            compactWidth = prefs[Keys.COMPACT_WIDTH] ?: d.compactWidth,
            compactHeight = prefs[Keys.COMPACT_HEIGHT] ?: d.compactHeight,
            cameraGapWidth = prefs[Keys.CAMERA_GAP_WIDTH] ?: d.cameraGapWidth,
            cameraPosition = prefs[Keys.CAMERA_POSITION]?.let { runCatching { CameraPosition.valueOf(it) }.getOrNull() } ?: d.cameraPosition,
            cornerRadiusPercent = prefs[Keys.CORNER_RADIUS_PERCENT] ?: d.cornerRadiusPercent,
            glassOpacity = prefs[Keys.GLASS_OPACITY] ?: d.glassOpacity,
            frostBlurIntensity = prefs[Keys.FROST_BLUR_INTENSITY] ?: d.frostBlurIntensity,
            rimGlowIntensity = prefs[Keys.RIM_GLOW_INTENSITY] ?: d.rimGlowIntensity,
            glassStyle = prefs[Keys.GLASS_STYLE]?.let { runCatching { GlassStyle.valueOf(it) }.getOrNull() } ?: d.glassStyle,
            customNotchColor = prefs[Keys.CUSTOM_NOTCH_COLOR] ?: d.customNotchColor,
            customRimColor = prefs[Keys.CUSTOM_RIM_COLOR] ?: d.customRimColor,
            idleAccentColor = prefs[Keys.IDLE_ACCENT_COLOR] ?: d.idleAccentColor,
            idleTextColor = prefs[Keys.IDLE_TEXT_COLOR] ?: d.idleTextColor,
            idleOpacity = prefs[Keys.IDLE_OPACITY] ?: d.idleOpacity,
            idleIndicatorStyle = enumPref(prefs, Keys.IDLE_INDICATOR_STYLE, d.idleIndicatorStyle),
            idleContentScale = prefs[Keys.IDLE_CONTENT_SCALE] ?: d.idleContentScale,
            idleContentOffsetX = prefs[Keys.IDLE_CONTENT_OFFSET_X] ?: d.idleContentOffsetX,
            idleContentOffsetY = prefs[Keys.IDLE_CONTENT_OFFSET_Y] ?: d.idleContentOffsetY,
            notifPillBgColor = prefs[Keys.NOTIF_PILL_BG_COLOR] ?: d.notifPillBgColor,
            notifRimColor = prefs[Keys.NOTIF_RIM_COLOR] ?: d.notifRimColor,
            notifAccentColor = prefs[Keys.NOTIF_ACCENT_COLOR] ?: d.notifAccentColor,
            notifTextColor = prefs[Keys.NOTIF_TEXT_COLOR] ?: d.notifTextColor,
            notifOpacity = prefs[Keys.NOTIF_OPACITY] ?: d.notifOpacity,
            alertIconStyle = enumPref(prefs, Keys.ALERT_ICON_STYLE, d.alertIconStyle),
            notifIconFrameStyle = enumPref(prefs, Keys.NOTIF_ICON_FRAME_STYLE, d.notifIconFrameStyle),
            notifContentScale = prefs[Keys.NOTIF_CONTENT_SCALE] ?: d.notifContentScale,
            notifContentOffsetX = prefs[Keys.NOTIF_CONTENT_OFFSET_X] ?: d.notifContentOffsetX,
            notifContentOffsetY = prefs[Keys.NOTIF_CONTENT_OFFSET_Y] ?: d.notifContentOffsetY,
            musicPillBgColor = prefs[Keys.MUSIC_PILL_BG_COLOR] ?: d.musicPillBgColor,
            musicRimColor = prefs[Keys.MUSIC_RIM_COLOR] ?: d.musicRimColor,
            musicAccentColor = prefs[Keys.MUSIC_ACCENT_COLOR] ?: d.musicAccentColor,
            musicWaveColor = prefs[Keys.MUSIC_WAVE_COLOR] ?: d.musicWaveColor,
            musicWaveOpacity = prefs[Keys.MUSIC_WAVE_OPACITY] ?: d.musicWaveOpacity,
            musicTextColor = prefs[Keys.MUSIC_TEXT_COLOR] ?: d.musicTextColor,
            musicOpacity = prefs[Keys.MUSIC_OPACITY] ?: d.musicOpacity,
            musicWaveStyle = enumPref(prefs, Keys.MUSIC_WAVE_STYLE, d.musicWaveStyle),
            musicIconStyle = enumPref(prefs, Keys.MUSIC_ICON_STYLE, d.musicIconStyle),
            musicIconFrameStyle = enumPref(prefs, Keys.MUSIC_ICON_FRAME_STYLE, d.musicIconFrameStyle),
            musicContentScale = prefs[Keys.MUSIC_CONTENT_SCALE] ?: d.musicContentScale,
            musicContentOffsetX = prefs[Keys.MUSIC_CONTENT_OFFSET_X] ?: d.musicContentOffsetX,
            musicContentOffsetY = prefs[Keys.MUSIC_CONTENT_OFFSET_Y] ?: d.musicContentOffsetY,
            expandedCardBgColor = prefs[Keys.EXPANDED_CARD_BG_COLOR] ?: d.expandedCardBgColor,
            expandedCardRimColor = prefs[Keys.EXPANDED_CARD_RIM_COLOR] ?: d.expandedCardRimColor,
            expandedCardTextColor = prefs[Keys.EXPANDED_CARD_TEXT_COLOR] ?: d.expandedCardTextColor,
            expandedCardOpacity = prefs[Keys.EXPANDED_CARD_OPACITY] ?: d.expandedCardOpacity,
            expandedIconFrameStyle = enumPref(prefs, Keys.EXPANDED_ICON_FRAME_STYLE, d.expandedIconFrameStyle),
            expandedContentOffsetX = prefs[Keys.EXPANDED_CONTENT_OFFSET_X] ?: d.expandedContentOffsetX,
            expandedContentOffsetY = prefs[Keys.EXPANDED_CONTENT_OFFSET_Y] ?: d.expandedContentOffsetY,
            savedThemesJson = prefs[Keys.SAVED_THEMES_JSON] ?: d.savedThemesJson,
            enableHaptics = prefs[Keys.ENABLE_HAPTICS] ?: d.enableHaptics,
            animationSpeedPreset = prefs[Keys.ANIMATION_SPEED_PRESET]?.let { runCatching { AnimationSpeedPreset.valueOf(it) }.getOrNull() } ?: d.animationSpeedPreset,
            cameraTouchWidthDp = prefs[Keys.CAMERA_TOUCH_WIDTH_DP] ?: d.cameraTouchWidthDp,
            cameraTouchHeightDp = prefs[Keys.CAMERA_TOUCH_HEIGHT_DP] ?: d.cameraTouchHeightDp,

            expandedCardStyle = prefs[Keys.EXPANDED_CARD_STYLE]?.let { runCatching { ExpandedCardStyle.valueOf(it) }.getOrNull() } ?: d.expandedCardStyle,
            expandedWidthPercent = prefs[Keys.EXPANDED_WIDTH_PERCENT] ?: d.expandedWidthPercent,
            expandedHeightScale = prefs[Keys.EXPANDED_HEIGHT_SCALE] ?: d.expandedHeightScale,
            expandedMinHeightDp = prefs[Keys.EXPANDED_MIN_HEIGHT_DP] ?: d.expandedMinHeightDp,
            expandedCornerRadius = prefs[Keys.EXPANDED_CORNER_RADIUS] ?: d.expandedCornerRadius,
            expandedShowTopBar = prefs[Keys.EXPANDED_SHOW_TOP_BAR] ?: d.expandedShowTopBar,
            expandedShowQuickActions = prefs[Keys.EXPANDED_SHOW_QUICK_ACTIONS] ?: d.expandedShowQuickActions,
            expandedShowArtwork = prefs[Keys.EXPANDED_SHOW_ARTWORK] ?: d.expandedShowArtwork,
            expandedShowSeekBar = prefs[Keys.EXPANDED_SHOW_SEEK_BAR] ?: d.expandedShowSeekBar,
            expandedShowMediaButtons = prefs[Keys.EXPANDED_SHOW_MEDIA_BUTTONS] ?: d.expandedShowMediaButtons,
            expandedShowBottomHandle = prefs[Keys.EXPANDED_SHOW_BOTTOM_HANDLE] ?: d.expandedShowBottomHandle,

            enableNotifications = prefs[Keys.ENABLE_NOTIFICATIONS] ?: d.enableNotifications,
            enableQuickReply = prefs[Keys.ENABLE_QUICK_REPLY] ?: d.enableQuickReply,
            autoClearSystemBanner = prefs[Keys.AUTO_CLEAR_BANNER] ?: d.autoClearSystemBanner,
            blockedNotificationPackages = prefs[Keys.BLOCKED_NOTIF_PKGS] ?: d.blockedNotificationPackages,

            enableMusic = prefs[Keys.ENABLE_MUSIC] ?: d.enableMusic,
            enableMusicVisualizer = prefs[Keys.ENABLE_MUSIC_VISUALIZER] ?: d.enableMusicVisualizer,

            enableCalls = prefs[Keys.ENABLE_CALLS] ?: d.enableCalls,
            enableChargingPopup = prefs[Keys.ENABLE_CHARGING] ?: d.enableChargingPopup,
            enableBluetoothPopup = prefs[Keys.ENABLE_BLUETOOTH] ?: d.enableBluetoothPopup,
            enableVolumePopup = prefs[Keys.ENABLE_VOLUME_POPUP] ?: d.enableVolumePopup,
            enableRingerPopup = prefs[Keys.ENABLE_RINGER_POPUP] ?: d.enableRingerPopup,

            enableGestures = prefs[Keys.ENABLE_GESTURES] ?: d.enableGestures,
            swipeAction = prefs[Keys.SWIPE_ACTION]?.let { runCatching { SwipeGestureAction.valueOf(it) }.getOrNull() } ?: d.swipeAction,
            longPressAction = prefs[Keys.LONG_PRESS_ACTION]?.let { runCatching { LongPressAction.valueOf(it) }.getOrNull() } ?: d.longPressAction,
            doubleTapAction = prefs[Keys.DOUBLE_TAP_ACTION]?.let { runCatching { DoubleTapAction.valueOf(it) }.getOrNull() } ?: d.doubleTapAction,
            doubleTapAppPackage = prefs[Keys.DOUBLE_TAP_APP_PKG] ?: d.doubleTapAppPackage,

            enablePocket = prefs[Keys.ENABLE_POCKET] ?: d.enablePocket,
            enableTimer = prefs[Keys.ENABLE_TIMER] ?: d.enableTimer,
            enableDownloads = prefs[Keys.ENABLE_DOWNLOADS] ?: d.enableDownloads,
            enableMapsNav = prefs[Keys.ENABLE_MAPS_NAV] ?: d.enableMapsNav,
            enableNetSpeed = prefs[Keys.ENABLE_NET_SPEED] ?: d.enableNetSpeed,

            enableGamingMode = prefs[Keys.ENABLE_GAMING_MODE] ?: d.enableGamingMode,
            gamingPackages = prefs[Keys.GAMING_PACKAGES] ?: d.gamingPackages,

            enableSplitIsland = prefs[Keys.ENABLE_SPLIT_ISLAND] ?: d.enableSplitIsland,
            bankSafeModeEnabled = prefs[Keys.BANK_SAFE_MODE] ?: d.bankSafeModeEnabled
        )
    }

    private fun writeDiff(prefs: MutablePreferences, old: NotchSettings, next: NotchSettings) {
        fun <T> putIfChanged(key: Preferences.Key<T>, oldVal: T, newVal: T) {
            if (oldVal != newVal || prefs[key] == null) {
                prefs[key] = newVal
            }
        }
        putIfChanged(Keys.MASTER_ENABLED, old.masterEnabled, next.masterEnabled)
        putIfChanged(Keys.LANGUAGE, old.language.name, next.language.name)
        putIfChanged(Keys.THEME_MODE, old.themeMode.name, next.themeMode.name)
        putIfChanged(Keys.VISIBILITY_MODE, old.visibilityMode.name, next.visibilityMode.name)
        putIfChanged(Keys.INVISIBLE_TOUCH_ZONE, old.invisibleCameraTouchZone, next.invisibleCameraTouchZone)
        putIfChanged(Keys.AUTO_HIDE_SECONDS, old.autoHideSeconds, next.autoHideSeconds)
        putIfChanged(Keys.HIDE_IN_LANDSCAPE, old.hideInLandscape, next.hideInLandscape)
        putIfChanged(Keys.OFFSET_X, old.offsetX, next.offsetX)
        putIfChanged(Keys.OFFSET_Y, old.offsetY, next.offsetY)
        putIfChanged(Keys.COMPACT_WIDTH, old.compactWidth, next.compactWidth)
        putIfChanged(Keys.COMPACT_HEIGHT, old.compactHeight, next.compactHeight)
        putIfChanged(Keys.CAMERA_GAP_WIDTH, old.cameraGapWidth, next.cameraGapWidth)
        putIfChanged(Keys.CAMERA_POSITION, old.cameraPosition.name, next.cameraPosition.name)
        putIfChanged(Keys.CORNER_RADIUS_PERCENT, old.cornerRadiusPercent, next.cornerRadiusPercent)
        putIfChanged(Keys.GLASS_OPACITY, old.glassOpacity, next.glassOpacity)
        putIfChanged(Keys.FROST_BLUR_INTENSITY, old.frostBlurIntensity, next.frostBlurIntensity)
        putIfChanged(Keys.RIM_GLOW_INTENSITY, old.rimGlowIntensity, next.rimGlowIntensity)
        putIfChanged(Keys.GLASS_STYLE, old.glassStyle.name, next.glassStyle.name)
        putIfChanged(Keys.CUSTOM_NOTCH_COLOR, old.customNotchColor, next.customNotchColor)
        putIfChanged(Keys.CUSTOM_RIM_COLOR, old.customRimColor, next.customRimColor)
        putIfChanged(Keys.IDLE_ACCENT_COLOR, old.idleAccentColor, next.idleAccentColor)
        putIfChanged(Keys.IDLE_TEXT_COLOR, old.idleTextColor, next.idleTextColor)
        putIfChanged(Keys.IDLE_OPACITY, old.idleOpacity, next.idleOpacity)
        putIfChanged(Keys.IDLE_INDICATOR_STYLE, old.idleIndicatorStyle.name, next.idleIndicatorStyle.name)
        putIfChanged(Keys.IDLE_CONTENT_SCALE, old.idleContentScale, next.idleContentScale)
        putIfChanged(Keys.IDLE_CONTENT_OFFSET_X, old.idleContentOffsetX, next.idleContentOffsetX)
        putIfChanged(Keys.IDLE_CONTENT_OFFSET_Y, old.idleContentOffsetY, next.idleContentOffsetY)
        putIfChanged(Keys.NOTIF_PILL_BG_COLOR, old.notifPillBgColor, next.notifPillBgColor)
        putIfChanged(Keys.NOTIF_RIM_COLOR, old.notifRimColor, next.notifRimColor)
        putIfChanged(Keys.NOTIF_ACCENT_COLOR, old.notifAccentColor, next.notifAccentColor)
        putIfChanged(Keys.NOTIF_TEXT_COLOR, old.notifTextColor, next.notifTextColor)
        putIfChanged(Keys.NOTIF_OPACITY, old.notifOpacity, next.notifOpacity)
        putIfChanged(Keys.ALERT_ICON_STYLE, old.alertIconStyle.name, next.alertIconStyle.name)
        putIfChanged(Keys.NOTIF_ICON_FRAME_STYLE, old.notifIconFrameStyle.name, next.notifIconFrameStyle.name)
        putIfChanged(Keys.NOTIF_CONTENT_SCALE, old.notifContentScale, next.notifContentScale)
        putIfChanged(Keys.NOTIF_CONTENT_OFFSET_X, old.notifContentOffsetX, next.notifContentOffsetX)
        putIfChanged(Keys.NOTIF_CONTENT_OFFSET_Y, old.notifContentOffsetY, next.notifContentOffsetY)
        putIfChanged(Keys.MUSIC_PILL_BG_COLOR, old.musicPillBgColor, next.musicPillBgColor)
        putIfChanged(Keys.MUSIC_RIM_COLOR, old.musicRimColor, next.musicRimColor)
        putIfChanged(Keys.MUSIC_ACCENT_COLOR, old.musicAccentColor, next.musicAccentColor)
        putIfChanged(Keys.MUSIC_WAVE_COLOR, old.musicWaveColor, next.musicWaveColor)
        putIfChanged(Keys.MUSIC_WAVE_OPACITY, old.musicWaveOpacity, next.musicWaveOpacity)
        putIfChanged(Keys.MUSIC_TEXT_COLOR, old.musicTextColor, next.musicTextColor)
        putIfChanged(Keys.MUSIC_OPACITY, old.musicOpacity, next.musicOpacity)
        putIfChanged(Keys.MUSIC_WAVE_STYLE, old.musicWaveStyle.name, next.musicWaveStyle.name)
        putIfChanged(Keys.MUSIC_ICON_STYLE, old.musicIconStyle.name, next.musicIconStyle.name)
        putIfChanged(Keys.MUSIC_ICON_FRAME_STYLE, old.musicIconFrameStyle.name, next.musicIconFrameStyle.name)
        putIfChanged(Keys.MUSIC_CONTENT_SCALE, old.musicContentScale, next.musicContentScale)
        putIfChanged(Keys.MUSIC_CONTENT_OFFSET_X, old.musicContentOffsetX, next.musicContentOffsetX)
        putIfChanged(Keys.MUSIC_CONTENT_OFFSET_Y, old.musicContentOffsetY, next.musicContentOffsetY)
        putIfChanged(Keys.EXPANDED_CARD_BG_COLOR, old.expandedCardBgColor, next.expandedCardBgColor)
        putIfChanged(Keys.EXPANDED_CARD_RIM_COLOR, old.expandedCardRimColor, next.expandedCardRimColor)
        putIfChanged(Keys.EXPANDED_CARD_TEXT_COLOR, old.expandedCardTextColor, next.expandedCardTextColor)
        putIfChanged(Keys.EXPANDED_CARD_OPACITY, old.expandedCardOpacity, next.expandedCardOpacity)
        putIfChanged(Keys.EXPANDED_ICON_FRAME_STYLE, old.expandedIconFrameStyle.name, next.expandedIconFrameStyle.name)
        putIfChanged(Keys.EXPANDED_CONTENT_OFFSET_X, old.expandedContentOffsetX, next.expandedContentOffsetX)
        putIfChanged(Keys.EXPANDED_CONTENT_OFFSET_Y, old.expandedContentOffsetY, next.expandedContentOffsetY)
        putIfChanged(Keys.SAVED_THEMES_JSON, old.savedThemesJson, next.savedThemesJson)
        putIfChanged(Keys.ENABLE_HAPTICS, old.enableHaptics, next.enableHaptics)
        putIfChanged(Keys.ANIMATION_SPEED_PRESET, old.animationSpeedPreset.name, next.animationSpeedPreset.name)
        putIfChanged(Keys.CAMERA_TOUCH_WIDTH_DP, old.cameraTouchWidthDp, next.cameraTouchWidthDp)
        putIfChanged(Keys.CAMERA_TOUCH_HEIGHT_DP, old.cameraTouchHeightDp, next.cameraTouchHeightDp)
        putIfChanged(Keys.EXPANDED_CARD_STYLE, old.expandedCardStyle.name, next.expandedCardStyle.name)
        putIfChanged(Keys.EXPANDED_WIDTH_PERCENT, old.expandedWidthPercent, next.expandedWidthPercent)
        putIfChanged(Keys.EXPANDED_HEIGHT_SCALE, old.expandedHeightScale, next.expandedHeightScale)
        putIfChanged(Keys.EXPANDED_MIN_HEIGHT_DP, old.expandedMinHeightDp, next.expandedMinHeightDp)
        putIfChanged(Keys.EXPANDED_CORNER_RADIUS, old.expandedCornerRadius, next.expandedCornerRadius)
        putIfChanged(Keys.EXPANDED_SHOW_TOP_BAR, old.expandedShowTopBar, next.expandedShowTopBar)
        putIfChanged(Keys.EXPANDED_SHOW_QUICK_ACTIONS, old.expandedShowQuickActions, next.expandedShowQuickActions)
        putIfChanged(Keys.EXPANDED_SHOW_ARTWORK, old.expandedShowArtwork, next.expandedShowArtwork)
        putIfChanged(Keys.EXPANDED_SHOW_SEEK_BAR, old.expandedShowSeekBar, next.expandedShowSeekBar)
        putIfChanged(Keys.EXPANDED_SHOW_MEDIA_BUTTONS, old.expandedShowMediaButtons, next.expandedShowMediaButtons)
        putIfChanged(Keys.EXPANDED_SHOW_BOTTOM_HANDLE, old.expandedShowBottomHandle, next.expandedShowBottomHandle)
        putIfChanged(Keys.ENABLE_NOTIFICATIONS, old.enableNotifications, next.enableNotifications)
        putIfChanged(Keys.ENABLE_QUICK_REPLY, old.enableQuickReply, next.enableQuickReply)
        putIfChanged(Keys.AUTO_CLEAR_BANNER, old.autoClearSystemBanner, next.autoClearSystemBanner)
        putIfChanged(Keys.BLOCKED_NOTIF_PKGS, old.blockedNotificationPackages, next.blockedNotificationPackages)
        putIfChanged(Keys.ENABLE_MUSIC, old.enableMusic, next.enableMusic)
        putIfChanged(Keys.ENABLE_MUSIC_VISUALIZER, old.enableMusicVisualizer, next.enableMusicVisualizer)
        putIfChanged(Keys.ENABLE_CALLS, old.enableCalls, next.enableCalls)
        putIfChanged(Keys.ENABLE_CHARGING, old.enableChargingPopup, next.enableChargingPopup)
        putIfChanged(Keys.ENABLE_BLUETOOTH, old.enableBluetoothPopup, next.enableBluetoothPopup)
        putIfChanged(Keys.ENABLE_VOLUME_POPUP, old.enableVolumePopup, next.enableVolumePopup)
        putIfChanged(Keys.ENABLE_RINGER_POPUP, old.enableRingerPopup, next.enableRingerPopup)
        putIfChanged(Keys.ENABLE_GESTURES, old.enableGestures, next.enableGestures)
        putIfChanged(Keys.SWIPE_ACTION, old.swipeAction.name, next.swipeAction.name)
        putIfChanged(Keys.LONG_PRESS_ACTION, old.longPressAction.name, next.longPressAction.name)
        putIfChanged(Keys.DOUBLE_TAP_ACTION, old.doubleTapAction.name, next.doubleTapAction.name)
        putIfChanged(Keys.DOUBLE_TAP_APP_PKG, old.doubleTapAppPackage, next.doubleTapAppPackage)
        putIfChanged(Keys.ENABLE_POCKET, old.enablePocket, next.enablePocket)
        putIfChanged(Keys.ENABLE_TIMER, old.enableTimer, next.enableTimer)
        putIfChanged(Keys.ENABLE_DOWNLOADS, old.enableDownloads, next.enableDownloads)
        putIfChanged(Keys.ENABLE_MAPS_NAV, old.enableMapsNav, next.enableMapsNav)
        putIfChanged(Keys.ENABLE_NET_SPEED, old.enableNetSpeed, next.enableNetSpeed)
        putIfChanged(Keys.ENABLE_GAMING_MODE, old.enableGamingMode, next.enableGamingMode)
        putIfChanged(Keys.GAMING_PACKAGES, old.gamingPackages, next.gamingPackages)
        putIfChanged(Keys.ENABLE_SPLIT_ISLAND, old.enableSplitIsland, next.enableSplitIsland)
        putIfChanged(Keys.BANK_SAFE_MODE, old.bankSafeModeEnabled, next.bankSafeModeEnabled)
    }
}
