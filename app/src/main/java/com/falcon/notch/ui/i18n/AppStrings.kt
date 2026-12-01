package com.falcon.notch.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.falcon.notch.data.AppLanguage

@Immutable
interface FalconStrings {
    val appName: String
    val tagline: String
    // Bottom Nav
    val navHome: String
    val navModules: String
    val navDesign: String
    val navSetup: String

    // Home
    val notchActive: String
    val notchPaused: String
    val masterSwitchTitle: String
    val masterSwitchSub: String
    val quickTestTitle: String
    val testNotif: String
    val testMusic: String
    val testCharge: String
    val testSplit: String
    val testPocket: String
    val statusOverlayReady: String
    val statusOverlayDisconnected: String
    val statusOverlayNeeded: String
    val statusNotifReady: String
    val statusNotifDisconnected: String
    val statusNotifNeeded: String
    val openSetupAction: String
    val demoNeedsMasterToast: String
    val demoNeedsServiceToast: String
    val demoPocketDisabledToast: String

    // Visibility Modes
    val visibilitySection: String
    val modeSmartAutoHide: String
    val modeSmartAutoHideDesc: String
    val modeAlwaysOn: String
    val modeAlwaysOnDesc: String
    val modeActiveOnly: String
    val modeActiveOnlyDesc: String
    val invisibleTouchZone: String
    val invisibleTouchZoneDesc: String
    val autoHideDuration: String
    val secondsSuffix: String
    val hideInLandscape: String
    val hideInLandscapeDesc: String

    // Modules & Sections
    val modulesHeader: String
    val secAlertsMedia: String
    val secSystemPopups: String
    val secTools: String
    val secGesturesPerf: String
    val modNotifications: String
    val modNotificationsDesc: String
    val modQuickReply: String
    val modAutoClearBanner: String
    val modAutoClearBannerDesc: String
    val btnDisableSystemBanners: String
    val modAppFilter: String
    val appFilterHint: String
    val mutedSuffix: String
    val modMusic: String
    val modMusicDesc: String
    val modVisualizer: String
    val modCalls: String
    val modCallsDesc: String
    val modCharging: String
    val modChargingDesc: String
    val modBluetooth: String
    val modBluetoothDesc: String
    val modVolumePopup: String
    val modVolumePopupDesc: String
    val modRingerPopup: String
    val modRingerPopupDesc: String
    val modGestures: String
    val modGesturesDesc: String
    val modPocket: String
    val modPocketDesc: String
    val modTimer: String
    val modTimerDesc: String
    val modDownloads: String
    val modDownloadsDesc: String
    val modMaps: String
    val modMapsDesc: String
    val modNetSpeed: String
    val modNetSpeedDesc: String
    val modGaming: String
    val modGamingDesc: String
    val modGamingApps: String
    val modSplitIsland: String
    val modSplitIslandDesc: String

    // Confirmations & Dialogs
    val confirmClearPocketTitle: String
    val confirmClearPocketBody: String
    val confirmBtn: String
    val cancelBtn: String
    val pocketClearedToast: String
    val calibrationResetToast: String
    val noAppsFound: String

    // Gestures Config
    val gestureSwipe: String
    val gestureLongPress: String
    val gestureDoubleTap: String
    val actVolume: String
    val actBrightness: String
    val actFlashlight: String
    val actScreenshot: String
    val actOpenPocket: String
    val actLockScreen: String
    val actOpenApp: String
    val actNone: String
    val pickFavoriteApp: String

    // Design & Calibration
    val appearanceSection: String
    val languageLabel: String
    val themeModeLabel: String
    val themeDark: String
    val themeLight: String
    val themeSystem: String
    val glassStyleLabel: String
    val styleDynamic: String
    val styleObsidian: String
    val styleCrystal: String
    val styleAurora: String
    val calibrationSection: String
    val calibrationHint: String
    val previewActiveBadge: String
    val previewInactiveBadge: String
    val horizontalOffset: String
    val verticalOffset: String
    val pillWidth: String
    val pillHeight: String
    val cameraGapLabel: String
    val cameraPosLabel: String
    val camPosRight: String
    val camPosCenter: String
    val camPosLeft: String
    val notchColorLabel: String
    val notchFillTab: String
    val rimGlowTab: String
    val pureBlackBtn: String
    val rimColorLabel: String
    val rimColorAuto: String
    val colorHueLabel: String
    val colorSatLabel: String
    val colorLightLabel: String
    val cornerRoundness: String
    val glassTransparency: String
    val frostBlurLabel: String
    val rimGlow: String
    val hapticsToggle: String
    val resetCalibration: String
    val previewModePillRing: String
    val previewModeNotification: String
    val previewModeMusic: String
    val previewModeExpandedCard: String
    val tapModeToEditColors: String
    val modeTitlePill: String
    val modeTitleNotif: String
    val modeTitleMusic: String
    val modeTitleCard: String
    val modeColorBg: String
    val modeColorRim: String
    val modeColorAccent: String
    val modeColorText: String
    val modeColorWave: String
    val modeWaveOpacity: String
    val modeOpacity: String
    val modeFollowBase: String
    val designPresetsLabel: String
    val presetObsidian: String
    val presetCrystal: String
    val presetAurora: String
    val presetNano: String
    val animationSpeedLabel: String
    val speedBullet: String
    val speedFast: String
    val speedSmooth: String
    val cameraTouchWidthLabel: String
    val cameraTouchHeightLabel: String

    // Expanded Card Studio
    val expandedCardSection: String
    val expandedCardStyleLabel: String
    val cardStyleEditorial: String
    val cardStyleLiquid: String
    val cardStyleMinimal: String
    val cardStyleNeon: String
    val expandedWidthLabel: String
    val expandedHeightLabel: String
    val expandedMinHeightLabel: String
    val expandedCornerLabel: String
    val cardPreviewKindMusic: String
    val cardPreviewKindAlert: String
    val cardPreviewKindPocket: String
    val enableQuickReplyLabel: String
    val expandedMusicOnlyNote: String
    val expandedNoCloseWarning: String
    val expandedShowTopBar: String
    val expandedShowQuickActions: String
    val expandedShowArtwork: String
    val expandedShowSeekBar: String
    val expandedShowMediaButtons: String
    val expandedShowBottomHandle: String
    val previewLiveCardBtn: String

    // Setup Screen
    val setupTitleXos: String
    val setupTitleGeneric: String
    val setupSubtitle: String
    val setupTierRequired: String
    val setupTierRecommended: String
    val setupTierSystemShortcuts: String
    val stepOverlayTitle: String
    val stepOverlayDesc: String
    val stepAccessibilityTitle: String
    val stepAccessibilityDesc: String
    val stepNotifTitle: String
    val stepNotifDesc: String
    val stepBatteryTitle: String
    val stepBatteryDesc: String
    val stepBluetoothTitle: String
    val stepBluetoothDesc: String
    val stepWriteSettingsTitle: String
    val stepWriteSettingsDesc: String
    val stepHideTopBannersTitle: String
    val stepHideTopBannersDesc: String
    val stepDisableStockNotchTitle: String
    val stepDisableStockNotchDesc: String
    val stepXosTipsTitle: String
    val stepXosTipsBody: String
    val stepGenericTipsTitle: String
    val stepGenericTipsBody: String
    val btnGrant: String
    val btnGranted: String
    val btnReconnect: String
    val btnOpenSettings: String

    // Bank-Safe Mode (InstaPay auto-pause)
    val bankModeTitle: String
    val bankModeDesc: String
    val stepUsageAccessTitle: String
    val stepUsageAccessDesc: String
    val stepSecureBankTitle: String
    val stepSecureBankDesc: String
    val stepSecureBankCmdToast: String

    // Overlay strings
    val replyHint: String
    val sendBtn: String
    val openAppBtn: String
    val addNoteHint: String
    val saveBtn: String
    val pasteClipboardBtn: String
    val emptyPocket: String
    val copiedToast: String
    val copyBtn: String
    val backBtn: String
    val pocketNoteLabel: String
    val pocketClipLabel: String
    val timerTitle: String
    val focusPomodoro: String
    val timerPreset5m: String
    val timerPreset10m: String
    val timerPreset25m: String
    val timerPreset45m: String
    val pauseBtn: String
    val resumeBtn: String
    val stopBtn: String
    val answerBtn: String
    val declineBtn: String
    val netDownloadLabel: String
    val netUploadLabel: String
    val flashlightBtn: String
    val deleteBtn: String
    val skipPrevBtn: String
    val skipNextBtn: String
    val playPauseBtn: String
    val searchAppsHint: String
    val closeBtn: String
    val clearAllBtn: String
    val tabActivity: String
    val tabAlerts: String
    val allAlertsHeader: String
    val otherMessagesHeader: String
    val copyCodePrefix: String
    val justNowLabel: String
    val minutesAgoSuffix: String
    val dismissBtn: String
    val noRecentAlerts: String
    val tabPocket: String
    val tabTimer: String
    val navFallbackLabel: String

    // Design Studio v2: sections, sub-tabs, shapes, transforms, themes & fake preview samples
    val designSecLiveStudio: String
    val designSecThemes: String
    val designSecExpandedCard: String
    val designSecCalibration: String
    val tabColors: String
    val tabShapes: String
    val tabLayout: String
    val modeExpandedCardLabel: String
    val expandedKeepOpenHint: String
    val expandedPreviewSampleLabel: String
    val sampleMusicLabel: String
    val sampleAlertLabel: String
    val sampleCallLabel: String
    val sampleTimerLabel: String
    val samplePocketLabel: String
    val waveStyleLabel: String
    val waveClassic: String
    val waveSlender: String
    val waveFluid: String
    val waveDots: String
    val wavePulse: String
    val alertIconLabel: String
    val alertBellFilled: String
    val alertBellOutline: String
    val alertChatBubble: String
    val alertSparkBolt: String
    val alertMinimalDot: String
    val iconFrameLabel: String
    val frameFrameless: String
    val frameCircle: String
    val frameSquircle: String
    val frameCapsule: String
    val frameOutline: String
    val musicIconLabel: String
    val musicIconNote: String
    val musicIconNoteOutline: String
    val musicIconDisc: String
    val musicIconHeadphones: String
    val idleIndicatorLabel: String
    val idleIndDot: String
    val idleIndRing: String
    val idleIndLine: String
    val idleIndStar: String
    val innerSizeLabel: String
    val innerOffsetXLabel: String
    val innerOffsetYLabel: String
    val templatesLabel: String
    val savedThemesLabel: String
    val saveThemeBtn: String
    val themeNameHint: String
    val themeSavedToast: String
    val templateAppliedToast: String
    val themeDeletedToast: String
    val emptySavedThemes: String
    val applyBtn: String
}

object ArabicStrings : FalconStrings {
    override val appName: String = "Falcon Notch"
    override val tagline: String = "جزيرة زجاجية تفاعلية ذكية للأندرويد"
    override val navHome: String = "الرئيسية"
    override val navModules: String = "المميزات"
    override val navDesign: String = "الشكل والضبط"
    override val navSetup: String = "الإعداد"

    override val notchActive: String = "Falcon Notch نشط"
    override val notchPaused: String = "النوتش متوقف"
    override val masterSwitchTitle: String = "تفعيل Falcon Notch"
    override val masterSwitchSub: String = "تشغيل أو إيقاف النوتش الزجاجي بالكامل"
    override val quickTestTitle: String = "جرّب النوتش لايف"
    override val testNotif: String = "رسالة"
    override val testMusic: String = "مزيكا"
    override val testCharge: String = "شحن"
    override val testSplit: String = "مزدوجة"
    override val testPocket: String = "الجيب"
    override val statusOverlayReady: String = "النوتش متصل وشغال فوق الشاشة ✓"
    override val statusOverlayDisconnected: String = "صلاحية الظهور مفعّلة — فعّل قراءة الإشعارات لتشغيل النوتش"
    override val statusOverlayNeeded: String = "فعّل «الظهور فوق التطبيقات» لظهور النوتش بدون تعارض مع InstaPay"
    override val statusNotifReady: String = "قراءة الإشعارات والميديا متصلة"
    override val statusNotifDisconnected: String = "صلاحية الإشعارات متوقفة مؤقتاً — أعد تفعيلها"
    override val statusNotifNeeded: String = "فعّل صلاحية الإشعارات للرسائل والمزيكا وتشغيل النوتش الدائم"
    override val openSetupAction: String = "إكمال الإعداد"
    override val demoNeedsMasterToast: String = "فعّل المفتاح الرئيسي للنوتش أولاً"
    override val demoNeedsServiceToast: String = "فعّل «الظهور فوق التطبيقات» و«قراءة الإشعارات» من تبويب الإعداد أولاً"
    override val demoPocketDisabledToast: String = "ميزة الجيب الذكي مقفولة من تبويب المميزات"

    override val visibilitySection: String = "وضع الظهور والاختفاء"
    override val modeSmartAutoHide: String = "الاختفاء الذكي (موصى به)"
    override val modeSmartAutoHideDesc: String = "يختفي تماماً وقت السكون عشان الشريط فوق يفضل فاضي، ويظهر بسلاسة مع الإشعارات والميديا والأحداث"
    override val modeActiveOnly: String = "الأحداث المستمرة فقط"
    override val modeActiveOnlyDesc: String = "يظهر فقط مع المزيكا والمكالمات والتحميل والخرائط بدون إشعارات أو تنبيهات عابرة"
    override val modeAlwaysOn: String = "ظاهر دائماً"
    override val modeAlwaysOnDesc: String = "يفضل ظاهر ككبسولة زجاجية أنيقة حول فتحة الكاميرا مع الساعة المصغّرة طول الوقت"
    override val invisibleTouchZone: String = "منطقة لمس شفافة على الكاميرا"
    override val invisibleTouchZoneDesc: String = "تسمحلك تسحب أو تضغط مكان فتحة الكاميرا فقط لتشغيل الإيماءات حتى والنوتش مختفي (تتعطل تلقائياً في الألعاب)"
    override val autoHideDuration: String = "مدة ظهور الرسائل قبل الاختفاء"
    override val secondsSuffix: String = "ثواني"
    override val hideInLandscape: String = "إخفاء في الوضع الأفقي"
    override val hideInLandscapeDesc: String = "يختفي تلقائياً عند مشاهدة الفيديو أو اللعب بالعرض"

    override val modulesHeader: String = "تحكم في كل ميزة"
    override val secAlertsMedia: String = "الإشعارات والميديا"
    override val secSystemPopups: String = "تنبيهات النظام"
    override val secTools: String = "أدوات النوتش"
    override val secGesturesPerf: String = "الإيماءات والأداء"
    override val modNotifications: String = "الإشعارات والرسائل"
    override val modNotificationsDesc: String = "عرض رسائل واتساب وتيليجرام والتطبيقات بتصميم زجاجي سلس"
    override val modQuickReply: String = "الرد السريع من النوتش"
    override val modAutoClearBanner: String = "حذف الإشعار من الستارة تلقائياً"
    override val modAutoClearBannerDesc: String = "يزيل الإشعار من شريط النظام بعد عرضه في النوتش (لا يُطبّق على رسائل الرد السريع للحفاظ عليها)"
    override val btnDisableSystemBanners: String = "إيقاف الإشعارات المنبثقة من النظام"
    override val modAppFilter: String = "فلتر التطبيقات"
    override val appFilterHint: String = "التطبيقات المحددة مسموح لها بالظهور في النوتش • اضغط على أي تطبيق لكتمه"
    override val mutedSuffix: String = "مكتوم"
    override val modMusic: String = "المزيكا والميديا"
    override val modMusicDesc: String = "صورة الألبوم، موجة الصوت، شريط التقديم والتحكم الكامل"
    override val modVisualizer: String = "موجات الصوت المتحركة"
    override val modCalls: String = "المكالمات"
    override val modCallsDesc: String = "اسم وصورة المتصل والرد أو الرفض وعداد المكالمة من النوتش"
    override val modCharging: String = "الشحن والبطارية"
    override val modChargingDesc: String = "تنبيه زجاجي عند توصيل/فصل الشاحن أو انخفاض البطارية"
    override val modBluetooth: String = "البلوتوث والسماعات"
    override val modBluetoothDesc: String = "إشعار أنيق باسم السماعة عند توصيل البلوتوث أو السماعة السلكية"
    override val modVolumePopup: String = "مؤشر أزرار الصوت"
    override val modVolumePopupDesc: String = "إظهار نسبة الصوت في النوتش عند الضغط على أزرار الصوت"
    override val modRingerPopup: String = "تنبيه وضع الرنين / الصامت"
    override val modRingerPopupDesc: String = "إشعار فوري عند التحويل بين الرنين والاهتزاز والصامت"
    override val modGestures: String = "الإيماءات السريعة"
    override val modGesturesDesc: String = "السحب للصوت/الإضاءة، والضغط المطوّل والمزدوج لأوامر فورية"
    override val modPocket: String = "الجيب الذكي (Clipboard & Notes)"
    override val modPocketDesc: String = "حفظ آخر النصوص المنسوخة وكتابة ملاحظات سريعة من النوتش"
    override val modTimer: String = "التايمر و Pomodoro"
    override val modTimerDesc: String = "مؤقت دقيق يعمل بالخلفية مع شريط تقدم داخل النوتش"
    override val modDownloads: String = "متابعة التحميلات"
    override val modDownloadsDesc: String = "عرض نسبة تحميل وتثبيت الملفات تلقائياً"
    override val modMaps: String = "اتجاهات الخرائط (Maps & Waze)"
    override val modMapsDesc: String = "عرض السهم والمسافة المتبقية أثناء استخدام تطبيق آخر"
    override val modNetSpeed: String = "عداد سرعة الإنترنت"
    override val modNetSpeedDesc: String = "سرعة التحميل والرفع الحية (يتوقف تلقائياً عند قفل الشاشة لتوفير البطارية)"
    override val modGaming: String = "وضع الألعاب الذكي"
    override val modGamingDesc: String = "يصغّر النوتش لشريط رفيع ويعطّل منطقة اللمس الشفافة أثناء اللعب"
    override val modGamingApps: String = "تحديد الألعاب"
    override val modSplitIsland: String = "الجزيرة المزدوجة (Split)"
    override val modSplitIslandDesc: String = "فقاعة جانبية تفاعلية عند تشغيل حدثين معاً (اضغط عليها للتبديل)"

    override val confirmClearPocketTitle: String = "مسح كل محتويات الجيب الذكي؟"
    override val confirmClearPocketBody: String = "سيتم حذف جميع الملاحظات والنصوص المنسوخة نهائياً ولا يمكن استرجاعها."
    override val confirmBtn: String = "مسح الكل"
    override val cancelBtn: String = "إلغاء"
    override val pocketClearedToast: String = "تم مسح الجيب الذكي ✓"
    override val calibrationResetToast: String = "تمت إعادة المعايرة للوضع الافتراضي ✓"
    override val noAppsFound: String = "لا توجد تطبيقات مطابقة للبحث"

    override val gestureSwipe: String = "السحب يمين / شمال"
    override val gestureLongPress: String = "الضغطة المطولة"
    override val gestureDoubleTap: String = "الضغطتين (Double Tap)"
    override val actVolume: String = "الصوت"
    override val actBrightness: String = "الإضاءة"
    override val actFlashlight: String = "الكشاف"
    override val actScreenshot: String = "سكرين شوت نظيف"
    override val actOpenPocket: String = "الجيب الذكي"
    override val actLockScreen: String = "قفل الشاشة"
    override val actOpenApp: String = "تطبيق مفضل"
    override val actNone: String = "معطّل"
    override val pickFavoriteApp: String = "التطبيق المفضل"

    override val appearanceSection: String = "المظهر واللغة"
    override val languageLabel: String = "لغة التطبيق"
    override val themeModeLabel: String = "الوضع الليلي / النهاري"
    override val themeDark: String = "داكن"
    override val themeLight: String = "فاتح"
    override val themeSystem: String = "تلقائي"
    override val glassStyleLabel: String = "ستايل الزجاج (Liquid Glass)"
    override val styleDynamic: String = "ذكي متلون"
    override val styleObsidian: String = "أسود أوبسيديان"
    override val styleCrystal: String = "زجاج ملغوش"
    override val styleAurora: String = "نيون أورورا"
    override val calibrationSection: String = "معايرة مكان وحجم النوتش"
    override val calibrationHint: String = "حرّك السلايدرز وهتشوف دائرة الكاميرا الزرقاء فوق لايف عشان تظبط النوتش بالملي على موبايلك"
    override val previewActiveBadge: String = "المعاينة الحية نشطة فوق فتحة الكاميرا"
    override val previewInactiveBadge: String = "المعاينة غير ظاهرة — فعّل «الظهور فوق التطبيقات» و«الإشعارات» أولاً"
    override val horizontalOffset: String = "الإزاحة يمين / شمال (X)"
    override val verticalOffset: String = "الإزاحة فوق / تحت (Y)"
    override val pillWidth: String = "عرض الكبسولة"
    override val pillHeight: String = "ارتفاع الكبسولة"
    override val cameraGapLabel: String = "مسافة فتحة الكاميرا"
    override val cameraPosLabel: String = "موقع النوتش حول الكاميرا"
    override val camPosRight: String = "يمين →"
    override val camPosCenter: String = "في النص"
    override val camPosLeft: String = "← يسار"
    override val notchColorLabel: String = "لون النوتش (اختر أي لون بحرية)"
    override val notchFillTab: String = "لون جسم النوتش"
    override val rimGlowTab: String = "لون الإطار المضيء"
    override val pureBlackBtn: String = "أسود زجاجي"
    override val rimColorLabel: String = "لون الإطار المضيء"
    override val rimColorAuto: String = "تلقائي"
    override val colorHueLabel: String = "درجة اللون (Hue)"
    override val colorSatLabel: String = "تشبّع اللون"
    override val colorLightLabel: String = "السطوع (أسود ← فاتح)"
    override val cornerRoundness: String = "استدارة الحواف"
    override val glassTransparency: String = "كثافة الزجاج"
    override val frostBlurLabel: String = "قوة الغبش الزجاجي"
    override val rimGlow: String = "لمعان الحواف الزجاجية"
    override val hapticsToggle: String = "اهتزاز لمس خفيف (Haptics)"
    override val resetCalibration: String = "إعادة الضبط الافتراضي"
    override val previewModePillRing: String = "دائرة الكاميرا"
    override val previewModeNotification: String = "إشعار"
    override val previewModeMusic: String = "مزيكا"
    override val previewModeExpandedCard: String = "الكارت المفتوح"
    override val tapModeToEditColors: String = "اضغط على أي وضع فوق لتجربته وفتح ألوانه وشفافيته هنا"
    override val modeTitlePill: String = "تخصيص ألوان الشكل العادي والنقطة"
    override val modeTitleNotif: String = "تخصيص ألوان إشعار النوتش"
    override val modeTitleMusic: String = "تخصيص ألوان المشغّل والأمواج"
    override val modeTitleCard: String = "تخصيص ألوان وشفافية الكارت المفتوح"
    override val modeColorBg: String = "لون الخلفية"
    override val modeColorRim: String = "لون البرواز والحدود"
    override val modeColorAccent: String = "لون الأيقونة والمشغّل"
    override val modeColorText: String = "لون النص والاسم"
    override val modeColorWave: String = "لون أمواج الموسيقى"
    override val modeWaveOpacity: String = "شفافية أمواج الموسيقى"
    override val modeOpacity: String = "الشفافية"
    override val modeFollowBase: String = "تلقائي"
    override val designPresetsLabel: String = "قوالب تصميم جاهزة (ضغطة واحدة)"
    override val presetObsidian: String = "آيفون أوبسيديان"
    override val presetCrystal: String = "كريستال ثلجي"
    override val presetAurora: String = "نيون أورورا"
    override val presetNano: String = "نانو مخفي"
    override val animationSpeedLabel: String = "سرعة ونعومة الحركة"
    override val speedBullet: String = "صاروخ"
    override val speedFast: String = "سريع"
    override val speedSmooth: String = "ناعم"
    override val cameraTouchWidthLabel: String = "عرض منطقة لمس الكاميرا"
    override val cameraTouchHeightLabel: String = "ارتفاع منطقة لمس الكاميرا"

    override val expandedCardSection: String = "كارت النوتش المفتوح (الشكل والحجم)"
    override val expandedCardStyleLabel: String = "ستايل الكارت المفتوح"
    override val cardStyleEditorial: String = "ستايل التطبيق"
    override val cardStyleLiquid: String = "زجاجي سائل"
    override val cardStyleMinimal: String = "بسيط مسطّح"
    override val cardStyleNeon: String = "استوديو مضيء"
    override val expandedWidthLabel: String = "عرض الكارت"
    override val expandedHeightLabel: String = "ارتفاع وطول الكارت"
    override val expandedMinHeightLabel: String = "أقل ارتفاع للكارت المفتوح"
    override val expandedCornerLabel: String = "استدارة زوايا الكارت"
    override val cardPreviewKindMusic: String = "مزيكا"
    override val cardPreviewKindAlert: String = "إشعار"
    override val cardPreviewKindPocket: String = "الجيب"
    override val enableQuickReplyLabel: String = "تفعيل الرد السريع داخل الكارت"
    override val expandedMusicOnlyNote: String = "(خاص بكارت المزيكا والفيديو فقط)"
    override val expandedNoCloseWarning: String = "كل أزرار الإغلاق مخفية — اسحب لأعلى أو المس خارج الكارت لإغلاقه."
    override val expandedShowTopBar: String = "شريط التبويبات العلوي (الحدث / الجيب)"
    override val expandedShowQuickActions: String = "أزرار الكشاف والإغلاق العلوية"
    override val expandedShowArtwork: String = "صورة الألبوم وأيقونة التطبيق"
    override val expandedShowSeekBar: String = "شريط التقديم والوقت"
    override val expandedShowMediaButtons: String = "أزرار التحكم (سابق / تشغيل / تالي)"
    override val expandedShowBottomHandle: String = "شريط السحب السفلي للإغلاق"
    override val previewLiveCardBtn: String = "تجربة الكارت المفتوح لايف فوق"

    override val setupTitleXos: String = "إعداد النظام و Infinix XOS"
    override val setupTitleGeneric: String = "إعداد الصلاحيات والنظام"
    override val setupSubtitle: String = "فعّل الصلاحيات الأساسية مرة واحدة ليعمل Falcon Notch بثبات عالٍ وبدون توقف"
    override val setupTierRequired: String = "صلاحيات أساسية (مطلوبة)"
    override val setupTierRecommended: String = "صلاحيات إضافية (موصى بها)"
    override val setupTierSystemShortcuts: String = "اختصارات إعدادات النظام (اختياري)"
    override val stepOverlayTitle: String = "1. الظهور فوق التطبيقات (موصى به للبنوك)"
    override val stepOverlayDesc: String = "يرسم النوتش فوق الكاميرا بثبات دائم وبدون الحاجة لخدمة الوصول — متوافق تماماً مع InstaPay وتطبيقات البنوك"
    override val stepAccessibilityTitle: String = "خدمة الوصول (اختياري — أوقفها مع InstaPay)"
    override val stepAccessibilityDesc: String = "اختيارية فقط لإيماءة لقطة الشاشة وقفل الشاشة ووضع الألعاب التلقائي — اتركها مقفولة لو بتستخدم InstaPay"
    override val stepNotifTitle: String = "2. قراءة الإشعارات والميديا (مطلوب للثبات الدائم)"
    override val stepNotifDesc: String = "يعرض الرسائل والرد السريع والمزيكا والمكالمات، ويعمل مع حارس الخلفية الخفيف لمنع توقف النوتش"
    override val stepBatteryTitle: String = "استثناء توفير البطارية"
    override val stepBatteryDesc: String = "يمنع النظام من إغلاق النوتش في الخلفية أو تأخير الإشعارات"
    override val stepBluetoothTitle: String = "أسماء أجهزة البلوتوث"
    override val stepBluetoothDesc: String = "لعرض اسم السماعة الحقيقي بدلاً من «جهاز بلوتوث» (Android 12+)"
    override val stepWriteSettingsTitle: String = "تعديل إضاءة الشاشة بالسحب"
    override val stepWriteSettingsDesc: String = "مطلوبة فقط إذا اخترت السحب لتغيير سطوع الشاشة"
    override val stepHideTopBannersTitle: String = "إيقاف إشعارات البانر المنبثقة فوق"
    override val stepHideTopBannersDesc: String = "افتح إعدادات البانر وأوقف الإشعارات المنبثقة للتطبيقات عشان تظهر في Falcon Notch بس بدون تكرار"
    override val stepDisableStockNotchTitle: String = "إيقاف نوتش النظام الأصلي (Dynamic Bar)"
    override val stepDisableStockNotchDesc: String = "افتح الميزات الخاصة ← Dynamic Bar / Magic Ring وأوقفها ليعمل Falcon Notch وحده بدون تداخل"
    override val stepXosTipsTitle: String = "نصائح الثبات على Infinix / TECNO (XOS)"
    override val stepXosTipsBody: String = "• يمكنك الآن تثبيت التطبيق بقفل (Padlock) في قائمة التطبيقات الحديثة (Recents) لمنع نظام XOS من إغلاقه.\n• افتح Phone Master ← Auto-start Management وفعّل التشغيل التلقائي لـ Falcon Notch.\n• لتفادي التداخل مع Magic Ring / Dynamic Bar: أوقفه من Special Function أو أوقف المكالمات/المزيكا من تبويب المميزات."
    override val stepGenericTipsTitle: String = "نصائح لأفضل ثبات على أندرويد"
    override val stepGenericTipsBody: String = "• يعمل التطبيق بحارس خلفية خفيف ومستمر مع إعادة اتصال تلقائية بعد إعادة التشغيل.\n• تأكد من تفعيل «استثناء توفير البطارية» والسماح بالتشغيل في الخلفية من إعدادات التطبيق."
    override val btnGrant: String = "تفعيل الآن"
    override val btnGranted: String = "مفعّل ✓"
    override val btnReconnect: String = "إعادة التفعيل"
    override val btnOpenSettings: String = "فتح الإعدادات"
    override val bankModeTitle: String = "وضع InstaPay الآمن (إيقاف تلقائي)"
    override val bankModeDesc: String = "أول ما تفتح InstaPay النوتش بيتشال ويقف تماماً، وأول ما تقفله بيرجع يشتغل لوحده — عشان ما يحصلش أي خطأ. محتاج تفعيل «الوصول لبيانات الاستخدام» من تبويب الإعداد"
    override val stepUsageAccessTitle: String = "الوصول لبيانات الاستخدام (للإيقاف التلقائي مع InstaPay)"
    override val stepUsageAccessDesc: String = "يكتشف لحظة فتح وإغلاق InstaPay ليوقف النوتش ويرجّعه تلقائياً"
    override val stepSecureBankTitle: String = "وضع البنك الفوري (ADB Secure)"
    override val stepSecureBankDesc: String = "يسمح بإيقاف وإرجاع خدمة الوصول أوتوماتيك عند فتح وإغلاق InstaPay (يتطلب تفعيل WRITE_SECURE_SETTINGS عبر ADB)"
    override val stepSecureBankCmdToast: String = "نفّذ عبر ADB: pm grant com.falcon.notch android.permission.WRITE_SECURE_SETTINGS"

    override val replyHint: String = "اكتب ردك السريع..."
    override val sendBtn: String = "إرسال"
    override val openAppBtn: String = "فتح"
    override val addNoteHint: String = "اكتب نوتة سريعة..."
    override val saveBtn: String = "حفظ"
    override val pasteClipboardBtn: String = "لصق الحافظة"
    override val emptyPocket: String = "لسه فاضي! اضغط أيقونة اللصق أو اكتب نوتة فوق"
    override val copiedToast: String = "تم النسخ ✓"
    override val copyBtn: String = "نسخ"
    override val backBtn: String = "رجوع"
    override val pocketNoteLabel: String = "ملاحظة محفوظة"
    override val pocketClipLabel: String = "نص محفوظ"
    override val timerTitle: String = "مؤقت سريع"
    override val focusPomodoro: String = "جلسة تركيز"
    override val timerPreset5m: String = "5د"
    override val timerPreset10m: String = "10د"
    override val timerPreset25m: String = "25د"
    override val timerPreset45m: String = "45د"
    override val pauseBtn: String = "إيقاف مؤقت"
    override val resumeBtn: String = "استئناف"
    override val stopBtn: String = "إنهاء"
    override val answerBtn: String = "رد"
    override val declineBtn: String = "رفض"
    override val netDownloadLabel: String = "التحميل"
    override val netUploadLabel: String = "الرفع"
    override val flashlightBtn: String = "الكشاف"
    override val deleteBtn: String = "حذف"
    override val skipPrevBtn: String = "السابق"
    override val skipNextBtn: String = "التالي"
    override val playPauseBtn: String = "تشغيل أو إيقاف"
    override val searchAppsHint: String = "ابحث عن تطبيق..."
    override val closeBtn: String = "إغلاق"
    override val clearAllBtn: String = "مسح الكل"
    override val tabActivity: String = "الحدث"
    override val tabAlerts: String = "إشعارات"
    override val allAlertsHeader: String = "كل الرسائل"
    override val otherMessagesHeader: String = "باقي الرسائل"
    override val copyCodePrefix: String = "نسخ الكود"
    override val justNowLabel: String = "الآن"
    override val minutesAgoSuffix: String = "د"
    override val dismissBtn: String = "حذف"
    override val noRecentAlerts: String = "لا توجد إشعارات غير مقروءة حالياً"
    override val tabPocket: String = "الجيب"
    override val tabTimer: String = "مؤقت"
    override val navFallbackLabel: String = "الملاحة"

    override val designSecLiveStudio: String = "1. الاستوديو المباشر وتخصيص كل وضع"
    override val designSecThemes: String = "2. القوالب الجاهزة وثيماتي المحفوظة"
    override val designSecExpandedCard: String = "3. إعدادات الكارت المفتوح"
    override val designSecCalibration: String = "4. ضبط المكان والمقاسات العامة"
    override val tabColors: String = "الألوان والشفافية"
    override val tabShapes: String = "الأشكال والأيقونات"
    override val tabLayout: String = "الحجم والمكان"
    override val modeExpandedCardLabel: String = "الكارت المفتوح"
    override val expandedKeepOpenHint: String = "الكارت يظل مفتوحاً أثناء التعديل (عينة معاينة فقط دون لمس إشعاراتك)"
    override val expandedPreviewSampleLabel: String = "عينة المعاينة على النوتش والكارت:"
    override val sampleMusicLabel: String = "مزيكا"
    override val sampleAlertLabel: String = "رسالة"
    override val sampleCallLabel: String = "مكالمة"
    override val sampleTimerLabel: String = "مؤقت"
    override val samplePocketLabel: String = "الجيب"
    override val waveStyleLabel: String = "شكل الموجة الصوتية"
    override val waveClassic: String = "أعمدة كلاسيك"
    override val waveSlender: String = "خطوط رفيعة"
    override val waveFluid: String = "موجة سائلة"
    override val waveDots: String = "نقاط نابضة"
    override val wavePulse: String = "دوائر نبض"
    override val alertIconLabel: String = "شكل أيقونة التنبيه / الجرس"
    override val alertBellFilled: String = "جرس ممتلئ"
    override val alertBellOutline: String = "جرس مفرغ"
    override val alertChatBubble: String = "فقاعة محادثة"
    override val alertSparkBolt: String = "وميض سريع"
    override val alertMinimalDot: String = "نقطة بسيطة"
    override val iconFrameLabel: String = "برواز الأيقونات"
    override val frameFrameless: String = "بدون برواز"
    override val frameCircle: String = "دائري"
    override val frameSquircle: String = "مربع ناعم"
    override val frameCapsule: String = "كبسولة"
    override val frameOutline: String = "إطار مضيء"
    override val musicIconLabel: String = "أيقونة المزيكا"
    override val musicIconNote: String = "نوتة ممتلئة"
    override val musicIconNoteOutline: String = "نوتة مفرغة"
    override val musicIconDisc: String = "أسطوانة دوارة"
    override val musicIconHeadphones: String = "سماعة"
    override val idleIndicatorLabel: String = "مؤشر الوضع العادي"
    override val idleIndDot: String = "نقطة حالة"
    override val idleIndRing: String = "حلقة مفرغة"
    override val idleIndLine: String = "خط وميض"
    override val idleIndStar: String = "نجمة صغيرة"
    override val innerSizeLabel: String = "حجم المحتوى الداخلي"
    override val innerOffsetXLabel: String = "تحريك المحتوى (يمين / يسار)"
    override val innerOffsetYLabel: String = "تحريك المحتوى (فوق / تحت)"
    override val templatesLabel: String = "قوالب جاهزة بنقرة واحدة"
    override val savedThemesLabel: String = "ثيماتي المحفوظة"
    override val saveThemeBtn: String = "حفظ الثيم الحالي"
    override val themeNameHint: String = "اكتب اسم الثيم..."
    override val themeSavedToast: String = "تم حفظ الثيم بنجاح"
    override val templateAppliedToast: String = "تم تطبيق القالب على النوتش"
    override val themeDeletedToast: String = "تم حذف الثيم"
    override val emptySavedThemes: String = "لم تحفظ ثيمات بعد — عدّل ألوانك وأشكالك واضغط حفظ."
    override val applyBtn: String = "تطبيق"
}

object EnglishStrings : FalconStrings {
    override val appName: String = "Falcon Notch"
    override val tagline: String = "Liquid Glass Dynamic Island for Android"
    override val navHome: String = "Home"
    override val navModules: String = "Modules"
    override val navDesign: String = "Design"
    override val navSetup: String = "Setup"

    override val notchActive: String = "Falcon Notch Live"
    override val notchPaused: String = "Notch Paused"
    override val masterSwitchTitle: String = "Enable Falcon Notch"
    override val masterSwitchSub: String = "Turn the Liquid Glass Island on or off globally"
    override val quickTestTitle: String = "Live Test Triggers"
    override val testNotif: String = "Message"
    override val testMusic: String = "Music"
    override val testCharge: String = "Charging"
    override val testSplit: String = "Split Pill"
    override val testPocket: String = "Pocket"
    override val statusOverlayReady: String = "Notch Overlay Connected & Live ✓"
    override val statusOverlayDisconnected: String = "Overlay enabled — turn on Notification Access to activate"
    override val statusOverlayNeeded: String = "Enable «Display Over Other Apps» (Banking/InstaPay-safe)"
    override val statusNotifReady: String = "Notification & Media Listener Connected"
    override val statusNotifDisconnected: String = "Notification Listener paused — re-toggle it"
    override val statusNotifNeeded: String = "Enable Notification Access for alerts & permanent live host"
    override val openSetupAction: String = "Complete Setup"
    override val demoNeedsMasterToast: String = "Turn on the master switch first"
    override val demoNeedsServiceToast: String = "Enable «Display Over Other Apps» & «Notification Access» in Setup first"
    override val demoPocketDisabledToast: String = "Smart Pocket is turned off in Modules"

    override val visibilitySection: String = "Visibility & Auto-Hide"
    override val modeSmartAutoHide: String = "Smart Auto-Hide (Recommended)"
    override val modeSmartAutoHideDesc: String = "Completely hidden when idle so your status bar stays clean; smoothly emerges for events"
    override val modeActiveOnly: String = "Ongoing Activities Only"
    override val modeActiveOnlyDesc: String = "Only displays live ongoing activities (Music, Calls, Downloads, Maps) — no transient popups"
    override val modeAlwaysOn: String = "Always Visible Pill"
    override val modeAlwaysOnDesc: String = "Stays visible around the punch-hole camera with a subtle live clock at all times"
    override val invisibleTouchZone: String = "Invisible Camera Touch Zone"
    override val invisibleTouchZoneDesc: String = "Tap or swipe directly on the camera punch-hole while hidden (auto-disabled during games)"
    override val autoHideDuration: String = "Message Auto-Hide Delay"
    override val secondsSuffix: String = "sec"
    override val hideInLandscape: String = "Hide in Landscape"
    override val hideInLandscapeDesc: String = "Automatically hides when watching fullscreen horizontal videos or gaming"

    override val modulesHeader: String = "Customize Every Module"
    override val secAlertsMedia: String = "Alerts & Media"
    override val secSystemPopups: String = "System Popups"
    override val secTools: String = "Notch Tools"
    override val secGesturesPerf: String = "Gestures & Performance"
    override val modNotifications: String = "Smart Notifications"
    override val modNotificationsDesc: String = "Show WhatsApp, Telegram & app alerts in Liquid Glass"
    override val modQuickReply: String = "Direct Quick Reply"
    override val modAutoClearBanner: String = "Auto-Clear Shade Notification"
    override val modAutoClearBannerDesc: String = "Dismisses the system shade entry after showing it in Falcon Notch (skips Quick Reply chats)"
    override val btnDisableSystemBanners: String = "Turn Off System Drop-Down Banners"
    override val modAppFilter: String = "App Filter"
    override val appFilterHint: String = "Checked apps can appear in the notch • Tap any app to mute it"
    override val mutedSuffix: String = "muted"
    override val modMusic: String = "Music & Media"
    override val modMusicDesc: String = "Album art, GPU visualizer, seek bar & full playback controls"
    override val modVisualizer: String = "Animated Audio Visualizer"
    override val modCalls: String = "Incoming & Active Calls"
    override val modCallsDesc: String = "Caller avatar, live call timer, and answer/decline controls"
    override val modCharging: String = "Charging & Battery"
    override val modChargingDesc: String = "Glassy charging indicator & low battery warning"
    override val modBluetooth: String = "Bluetooth & Wired Audio"
    override val modBluetoothDesc: String = "Sleek popup showing connected earbud or headphone name"
    override val modVolumePopup: String = "Hardware Volume Popup"
    override val modVolumePopupDesc: String = "Show live volume percentage in the notch when pressing volume keys"
    override val modRingerPopup: String = "Ringer / Silent Mode Popup"
    override val modRingerPopupDesc: String = "Instant pill alert when toggling Ring, Vibrate, or Silent mode"
    override val modGestures: String = "Smart Gestures"
    override val modGesturesDesc: String = "Horizontal swipe for volume/brightness, long-press & double-tap shortcuts"
    override val modPocket: String = "Smart Pocket (Clipboard & Notes)"
    override val modPocketDesc: String = "Recent copied items & instant quick notes inside the notch"
    override val modTimer: String = "Timer & Pomodoro"
    override val modTimerDesc: String = "Drift-free live countdown & focus timer inside the pill"
    override val modDownloads: String = "Download Progress"
    override val modDownloadsDesc: String = "Live percentage pill automatically synced from downloads"
    override val modMaps: String = "Navigation (Maps & Waze)"
    override val modMapsDesc: String = "Turn-by-turn arrow & remaining distance while using other apps"
    override val modNetSpeed: String = "Live Network Speed"
    override val modNetSpeedDesc: String = "Real-time download & upload indicator (auto-pauses when screen is off)"
    override val modGaming: String = "Smart Gaming Mode"
    override val modGamingDesc: String = "Shrinks to a slim pill and disables the hidden touch zone while gaming"
    override val modGamingApps: String = "Select Games"
    override val modSplitIsland: String = "Split Dual Island"
    override val modSplitIslandDesc: String = "Detaches an interactive bubble when 2 activities run together (tap to swap)"

    override val confirmClearPocketTitle: String = "Clear Smart Pocket?"
    override val confirmClearPocketBody: String = "All saved notes and clipboard items will be permanently removed."
    override val confirmBtn: String = "Clear All"
    override val cancelBtn: String = "Cancel"
    override val pocketClearedToast: String = "Smart Pocket cleared ✓"
    override val calibrationResetToast: String = "Calibration reset to defaults ✓"
    override val noAppsFound: String = "No matching apps found"

    override val gestureSwipe: String = "Swipe Left / Right"
    override val gestureLongPress: String = "Long Press"
    override val gestureDoubleTap: String = "Double Tap"
    override val actVolume: String = "Media Volume"
    override val actBrightness: String = "Brightness"
    override val actFlashlight: String = "Flashlight"
    override val actScreenshot: String = "Clean Screenshot"
    override val actOpenPocket: String = "Smart Pocket"
    override val actLockScreen: String = "Lock Screen"
    override val actOpenApp: String = "Favorite App"
    override val actNone: String = "Disabled"
    override val pickFavoriteApp: String = "Favorite App"

    override val appearanceSection: String = "Appearance & Language"
    override val languageLabel: String = "App Language"
    override val themeModeLabel: String = "App Theme Mode"
    override val themeDark: String = "Dark"
    override val themeLight: String = "Light"
    override val themeSystem: String = "System"
    override val glassStyleLabel: String = "Liquid Glass Style"
    override val styleDynamic: String = "Dynamic Auto"
    override val styleObsidian: String = "Obsidian Dark"
    override val styleCrystal: String = "Frosted Glass"
    override val styleAurora: String = "Aurora Neon"
    override val calibrationSection: String = "Live Position & Size Calibration"
    override val calibrationHint: String = "Drag sliders while watching the live cyan camera ring at the top to align pixel-perfect on your screen"
    override val previewActiveBadge: String = "Live Preview Active Over Camera"
    override val previewInactiveBadge: String = "Preview hidden — enable Display Over Apps & Notification Access first"
    override val horizontalOffset: String = "Horizontal Offset (X)"
    override val verticalOffset: String = "Vertical Offset (Y)"
    override val pillWidth: String = "Compact Pill Width"
    override val pillHeight: String = "Compact Pill Height"
    override val cameraGapLabel: String = "Camera Hole Gap"
    override val cameraPosLabel: String = "Notch Alignment Around Camera"
    override val camPosRight: String = "Right →"
    override val camPosCenter: String = "Center"
    override val camPosLeft: String = "← Left"
    override val notchColorLabel: String = "Notch Color (Pick Any Color)"
    override val notchFillTab: String = "Notch Fill"
    override val rimGlowTab: String = "Rim Glow"
    override val pureBlackBtn: String = "Pure Black"
    override val rimColorLabel: String = "Rim Glow Color"
    override val rimColorAuto: String = "Auto"
    override val colorHueLabel: String = "Color Hue"
    override val colorSatLabel: String = "Saturation"
    override val colorLightLabel: String = "Brightness (Black -> Light)"
    override val cornerRoundness: String = "Corner Roundness"
    override val glassTransparency: String = "Glass Opacity"
    override val frostBlurLabel: String = "Frosted Glass Blur"
    override val rimGlow: String = "Liquid Rim Glow"
    override val hapticsToggle: String = "Subtle Haptic Feedback"
    override val resetCalibration: String = "Reset Calibration"
    override val previewModePillRing: String = "Camera Ring"
    override val previewModeNotification: String = "Alert"
    override val previewModeMusic: String = "Music"
    override val previewModeExpandedCard: String = "Expanded Card"
    override val tapModeToEditColors: String = "Tap any mode above to test it & customize its colors and opacity"
    override val modeTitlePill: String = "Customize Idle Pill & Camera Ring"
    override val modeTitleNotif: String = "Customize Notification Pill Colors"
    override val modeTitleMusic: String = "Customize Music Player & Wave Colors"
    override val modeTitleCard: String = "Customize Expanded Card Colors"
    override val modeColorBg: String = "Background Color"
    override val modeColorRim: String = "Rim & Border Color"
    override val modeColorAccent: String = "Player / Accent Color"
    override val modeColorText: String = "Text & Name Color"
    override val modeColorWave: String = "Music Wave Color"
    override val modeWaveOpacity: String = "Music Wave Opacity"
    override val modeOpacity: String = "Opacity"
    override val modeFollowBase: String = "Auto"
    override val designPresetsLabel: String = "1-Tap Design Presets"
    override val presetObsidian: String = "iPhone Obsidian"
    override val presetCrystal: String = "Crystal Ice"
    override val presetAurora: String = "Aurora Neon"
    override val presetNano: String = "Minimal Nano"
    override val animationSpeedLabel: String = "Animation Speed"
    override val speedBullet: String = "Bullet"
    override val speedFast: String = "Fast"
    override val speedSmooth: String = "Smooth"
    override val cameraTouchWidthLabel: String = "Camera Touch Width"
    override val cameraTouchHeightLabel: String = "Camera Touch Height"

    override val expandedCardSection: String = "Expanded Notch Card Studio"
    override val expandedCardStyleLabel: String = "Expanded Card Style"
    override val cardStyleEditorial: String = "App Editorial"
    override val cardStyleLiquid: String = "Liquid Glass"
    override val cardStyleMinimal: String = "Minimal Flat"
    override val cardStyleNeon: String = "Neon Studio"
    override val expandedWidthLabel: String = "Card Width"
    override val expandedHeightLabel: String = "Card Height & Scale"
    override val expandedMinHeightLabel: String = "Card Min Height"
    override val expandedCornerLabel: String = "Card Corner Roundness"
    override val cardPreviewKindMusic: String = "Music"
    override val cardPreviewKindAlert: String = "Alert"
    override val cardPreviewKindPocket: String = "Pocket"
    override val enableQuickReplyLabel: String = "Quick Reply in Card"
    override val expandedMusicOnlyNote: String = "(Applies to media cards only)"
    override val expandedNoCloseWarning: String = "All close buttons hidden — swipe up or tap outside the card to dismiss."
    override val expandedShowTopBar: String = "Top Tabs Bar (Live / Pocket)"
    override val expandedShowQuickActions: String = "Top Flashlight & Close Buttons"
    override val expandedShowArtwork: String = "Album Art & App Icon"
    override val expandedShowSeekBar: String = "Seek Bar & Timestamps"
    override val expandedShowMediaButtons: String = "Playback Controls (Prev / Play / Next)"
    override val expandedShowBottomHandle: String = "Bottom Swipe-Up Handle"
    override val previewLiveCardBtn: String = "Preview Live Card at Top"

    override val setupTitleXos: String = "System & Infinix XOS Setup"
    override val setupTitleGeneric: String = "Permissions & System Setup"
    override val setupSubtitle: String = "Grant the required permissions once so Falcon Notch runs smoothly and stays alive"
    override val setupTierRequired: String = "Required Permissions"
    override val setupTierRecommended: String = "Recommended Permissions"
    override val setupTierSystemShortcuts: String = "System & OEM Shortcuts (Optional)"
    override val stepOverlayTitle: String = "1. Display Over Other Apps (Banking-Safe)"
    override val stepOverlayDesc: String = "Draws the Liquid Glass island over your camera without Accessibility — 100% compatible with InstaPay & banking apps"
    override val stepAccessibilityTitle: String = "Accessibility Service (Optional — keep OFF for InstaPay)"
    override val stepAccessibilityDesc: String = "Only needed for Screenshot, Lock Screen & auto Gaming Mode — leave OFF when using banking apps"
    override val stepNotifTitle: String = "2. Notification Access (Alerts & Media)"
    override val stepNotifDesc: String = "Powers messages, quick reply, media & calls together with the lightweight background keep-alive guardian"
    override val stepBatteryTitle: String = "Ignore Battery Optimization"
    override val stepBatteryDesc: String = "Prevents aggressive OEM power management from stopping the notch"
    override val stepBluetoothTitle: String = "Bluetooth Device Names"
    override val stepBluetoothDesc: String = "Displays your actual earbud name instead of generic «Bluetooth Device» (Android 12+)"
    override val stepWriteSettingsTitle: String = "Modify System Settings"
    override val stepWriteSettingsDesc: String = "Only needed if you assign horizontal swipe to Screen Brightness"
    override val stepHideTopBannersTitle: String = "Stop Top Drop-Down Banners"
    override val stepHideTopBannersDesc: String = "Opens notification banner settings so you can disable duplicate system heads-up alerts"
    override val stepDisableStockNotchTitle: String = "Disable Stock Dynamic Bar / Magic Ring"
    override val stepDisableStockNotchDesc: String = "Opens Special Function settings so only Falcon Notch runs without visual overlap"
    override val stepXosTipsTitle: String = "Stability Tips for Infinix / TECNO (XOS)"
    override val stepXosTipsBody: String = "• You can lock Falcon Notch with the Recents Padlock to prevent XOS RAM Cleaner from killing it.\n• Open Phone Master -> Auto-start Management -> Enable Falcon Notch.\n• To avoid overlap with stock Dynamic Bar / Magic Ring, disable it in Special Function or disable Calls/Music in our Modules tab."
    override val stepGenericTipsTitle: String = "Android Stability Tips"
    override val stepGenericTipsBody: String = "• Runs with a lightweight background guardian and automatic rebind recovery after reboot.\n• Keep Battery Optimization unrestricted in App Info for reliable instant alerts."
    override val btnGrant: String = "Enable Now"
    override val btnGranted: String = "Enabled ✓"
    override val btnReconnect: String = "Re-enable"
    override val btnOpenSettings: String = "Open Settings"
    override val bankModeTitle: String = "InstaPay Safe Mode (Auto-Pause)"
    override val bankModeDesc: String = "The moment InstaPay opens, the notch is removed and fully stops; when you close InstaPay it comes back by itself — so no errors ever. Needs «Usage Access» from the Setup tab"
    override val stepUsageAccessTitle: String = "Usage Access (auto-pause with InstaPay)"
    override val stepUsageAccessDesc: String = "Detects when InstaPay opens and closes so the notch stops and resumes automatically"
    override val stepSecureBankTitle: String = "Instant Bank Mode (ADB Secure)"
    override val stepSecureBankDesc: String = "Allows auto-pausing & auto-resuming Accessibility when InstaPay opens/closes (requires WRITE_SECURE_SETTINGS via ADB)"
    override val stepSecureBankCmdToast: String = "Run via ADB: pm grant com.falcon.notch android.permission.WRITE_SECURE_SETTINGS"

    override val replyHint: String = "Type quick reply..."
    override val sendBtn: String = "Send"
    override val openAppBtn: String = "Open"
    override val addNoteHint: String = "Write a quick note..."
    override val saveBtn: String = "Save"
    override val pasteClipboardBtn: String = "Paste clipboard"
    override val emptyPocket: String = "Empty! Tap Paste or write a quick note above"
    override val copiedToast: String = "Copied ✓"
    override val copyBtn: String = "Copy"
    override val backBtn: String = "Back"
    override val pocketNoteLabel: String = "Saved Note"
    override val pocketClipLabel: String = "Saved Clip"
    override val timerTitle: String = "Quick Timer"
    override val focusPomodoro: String = "Focus Session"
    override val timerPreset5m: String = "5m"
    override val timerPreset10m: String = "10m"
    override val timerPreset25m: String = "25m"
    override val timerPreset45m: String = "45m"
    override val pauseBtn: String = "Pause"
    override val resumeBtn: String = "Resume"
    override val stopBtn: String = "Stop"
    override val answerBtn: String = "Answer"
    override val declineBtn: String = "Decline"
    override val netDownloadLabel: String = "Download"
    override val netUploadLabel: String = "Upload"
    override val flashlightBtn: String = "Flashlight"
    override val deleteBtn: String = "Delete"
    override val skipPrevBtn: String = "Previous"
    override val skipNextBtn: String = "Next"
    override val playPauseBtn: String = "Play or pause"
    override val searchAppsHint: String = "Search apps..."
    override val closeBtn: String = "Close"
    override val clearAllBtn: String = "Clear All"
    override val tabActivity: String = "Live"
    override val tabAlerts: String = "Alerts"
    override val allAlertsHeader: String = "All Messages"
    override val otherMessagesHeader: String = "Other Messages"
    override val copyCodePrefix: String = "Copy"
    override val justNowLabel: String = "Now"
    override val minutesAgoSuffix: String = "m"
    override val dismissBtn: String = "Dismiss"
    override val noRecentAlerts: String = "No unread notifications right now"
    override val tabPocket: String = "Pocket"
    override val tabTimer: String = "Timer"
    override val navFallbackLabel: String = "Navigation"

    override val designSecLiveStudio: String = "1. Live Studio & Per-Mode Design"
    override val designSecThemes: String = "2. Ready Templates & Saved Themes"
    override val designSecExpandedCard: String = "3. Expanded Card Settings"
    override val designSecCalibration: String = "4. Position & Global Dimensions"
    override val tabColors: String = "Colors & Opacity"
    override val tabShapes: String = "Shapes & Icons"
    override val tabLayout: String = "Size & Position"
    override val modeExpandedCardLabel: String = "Expanded Card"
    override val expandedKeepOpenHint: String = "Card stays open while editing (preview samples only, real alerts untouched)"
    override val expandedPreviewSampleLabel: String = "Preview sample on Notch & Card:"
    override val sampleMusicLabel: String = "Music"
    override val sampleAlertLabel: String = "Message"
    override val sampleCallLabel: String = "Call"
    override val sampleTimerLabel: String = "Timer"
    override val samplePocketLabel: String = "Pocket"
    override val waveStyleLabel: String = "Sound Wave Shape"
    override val waveClassic: String = "Classic Bars"
    override val waveSlender: String = "Slender EQ"
    override val waveFluid: String = "Fluid Wave"
    override val waveDots: String = "Bouncing Dots"
    override val wavePulse: String = "Ring Pulse"
    override val alertIconLabel: String = "Alert / Bell Icon"
    override val alertBellFilled: String = "Filled Bell"
    override val alertBellOutline: String = "Outline Bell"
    override val alertChatBubble: String = "Chat Bubble"
    override val alertSparkBolt: String = "Quick Bolt"
    override val alertMinimalDot: String = "Minimal Dot"
    override val iconFrameLabel: String = "Icon Frame"
    override val frameFrameless: String = "Frameless"
    override val frameCircle: String = "Circle"
    override val frameSquircle: String = "Soft Square"
    override val frameCapsule: String = "Capsule"
    override val frameOutline: String = "Glow Ring"
    override val musicIconLabel: String = "Music Icon"
    override val musicIconNote: String = "Filled Note"
    override val musicIconNoteOutline: String = "Outline Note"
    override val musicIconDisc: String = "Spinning Disc"
    override val musicIconHeadphones: String = "Headphones"
    override val idleIndicatorLabel: String = "Idle Indicator"
    override val idleIndDot: String = "Status Dot"
    override val idleIndRing: String = "Hollow Ring"
    override val idleIndLine: String = "Spark Line"
    override val idleIndStar: String = "Tiny Spark"
    override val innerSizeLabel: String = "Inner Content Size"
    override val innerOffsetXLabel: String = "Inner Position (Left / Right)"
    override val innerOffsetYLabel: String = "Inner Position (Up / Down)"
    override val templatesLabel: String = "One-Tap Ready Templates"
    override val savedThemesLabel: String = "My Saved Themes"
    override val saveThemeBtn: String = "Save Current Theme"
    override val themeNameHint: String = "Theme name..."
    override val themeSavedToast: String = "Theme saved"
    override val templateAppliedToast: String = "Template applied"
    override val themeDeletedToast: String = "Theme deleted"
    override val emptySavedThemes: String = "No saved themes yet — customize colors & shapes then tap Save."
    override val applyBtn: String = "Apply"
}

fun stringsFor(language: AppLanguage): FalconStrings =
    if (language == AppLanguage.ARABIC) ArabicStrings else EnglishStrings

val LocalStrings = compositionLocalOf<FalconStrings> { ArabicStrings }
