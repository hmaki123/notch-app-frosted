package com.falcon.notch.data

import java.util.UUID

/**
 * Portable full-design snapshot capturing all visual colors, opacities, rim settings,
 * icon/wave shapes, and inner content transforms for ready-made templates and user saved themes.
 */
data class DesignThemeSpec(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val isBuiltIn: Boolean = false,
    val glassStyle: GlassStyle = GlassStyle.CRYSTAL_FROST,
    val expandedCardStyle: ExpandedCardStyle = ExpandedCardStyle.LIQUID_GLASS,
    val customNotchColor: Long = 0xFF0E1522L,
    val customRimColor: Long = 0L,
    val glassOpacity: Float = 0.52f,
    val frostBlurIntensity: Float = 0.78f,
    val rimGlowIntensity: Float = 0.85f,
    val cornerRadiusPercent: Int = 50,
    val expandedCornerRadius: Int = 24,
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
    val expandedContentOffsetY: Float = 0f
) {
    fun previewDots(): Triple<Long, Long, Long> {
        val bg = customNotchColor
        val rim = if (customRimColor != 0L) customRimColor else if (notifAccentColor != 0L) notifAccentColor else 0xFFBAE6FDL
        val wave = if (musicWaveColor != 0L) musicWaveColor else 0xFFFF3B30L
        return Triple(bg, rim, wave)
    }

    fun applyTo(base: NotchSettings): NotchSettings = base.copy(
        glassStyle = glassStyle,
        expandedCardStyle = expandedCardStyle,
        customNotchColor = customNotchColor,
        customRimColor = customRimColor,
        glassOpacity = glassOpacity,
        frostBlurIntensity = frostBlurIntensity,
        rimGlowIntensity = rimGlowIntensity,
        cornerRadiusPercent = cornerRadiusPercent,
        expandedCornerRadius = expandedCornerRadius,
        idleAccentColor = idleAccentColor,
        idleTextColor = idleTextColor,
        idleOpacity = idleOpacity,
        idleIndicatorStyle = idleIndicatorStyle,
        idleContentScale = idleContentScale,
        idleContentOffsetX = idleContentOffsetX,
        idleContentOffsetY = idleContentOffsetY,
        notifPillBgColor = notifPillBgColor,
        notifRimColor = notifRimColor,
        notifAccentColor = notifAccentColor,
        notifTextColor = notifTextColor,
        notifOpacity = notifOpacity,
        alertIconStyle = alertIconStyle,
        notifIconFrameStyle = notifIconFrameStyle,
        notifContentScale = notifContentScale,
        notifContentOffsetX = notifContentOffsetX,
        notifContentOffsetY = notifContentOffsetY,
        musicPillBgColor = musicPillBgColor,
        musicRimColor = musicRimColor,
        musicAccentColor = musicAccentColor,
        musicWaveColor = musicWaveColor,
        musicWaveOpacity = musicWaveOpacity,
        musicTextColor = musicTextColor,
        musicOpacity = musicOpacity,
        musicWaveStyle = musicWaveStyle,
        musicIconStyle = musicIconStyle,
        musicIconFrameStyle = musicIconFrameStyle,
        musicContentScale = musicContentScale,
        musicContentOffsetX = musicContentOffsetX,
        musicContentOffsetY = musicContentOffsetY,
        expandedCardBgColor = expandedCardBgColor,
        expandedCardRimColor = expandedCardRimColor,
        expandedCardTextColor = expandedCardTextColor,
        expandedCardOpacity = expandedCardOpacity,
        expandedIconFrameStyle = expandedIconFrameStyle,
        expandedContentOffsetX = expandedContentOffsetX,
        expandedContentOffsetY = expandedContentOffsetY
    )

    fun toJsonString(): String = buildString {
        append('{')
        fun str(k: String, v: String) = append('"').append(k).append("\":\"").append(escapeJson(v)).append("\",")
        fun num(k: String, v: Number) = append('"').append(k).append("\":").append(v).append(',')
        str("id", id)
        str("name", nameEn)
        str("glassStyle", glassStyle.name)
        str("expandedCardStyle", expandedCardStyle.name)
        num("customNotchColor", customNotchColor)
        num("customRimColor", customRimColor)
        num("glassOpacity", glassOpacity)
        num("frostBlurIntensity", frostBlurIntensity)
        num("rimGlowIntensity", rimGlowIntensity)
        num("cornerRadiusPercent", cornerRadiusPercent)
        num("expandedCornerRadius", expandedCornerRadius)
        num("idleAccentColor", idleAccentColor)
        num("idleTextColor", idleTextColor)
        num("idleOpacity", idleOpacity)
        str("idleIndicatorStyle", idleIndicatorStyle.name)
        num("idleContentScale", idleContentScale)
        num("idleContentOffsetX", idleContentOffsetX)
        num("idleContentOffsetY", idleContentOffsetY)
        num("notifPillBgColor", notifPillBgColor)
        num("notifRimColor", notifRimColor)
        num("notifAccentColor", notifAccentColor)
        num("notifTextColor", notifTextColor)
        num("notifOpacity", notifOpacity)
        str("alertIconStyle", alertIconStyle.name)
        str("notifIconFrameStyle", notifIconFrameStyle.name)
        num("notifContentScale", notifContentScale)
        num("notifContentOffsetX", notifContentOffsetX)
        num("notifContentOffsetY", notifContentOffsetY)
        num("musicPillBgColor", musicPillBgColor)
        num("musicRimColor", musicRimColor)
        num("musicAccentColor", musicAccentColor)
        num("musicWaveColor", musicWaveColor)
        num("musicWaveOpacity", musicWaveOpacity)
        num("musicTextColor", musicTextColor)
        num("musicOpacity", musicOpacity)
        str("musicWaveStyle", musicWaveStyle.name)
        str("musicIconStyle", musicIconStyle.name)
        str("musicIconFrameStyle", musicIconFrameStyle.name)
        num("musicContentScale", musicContentScale)
        num("musicContentOffsetX", musicContentOffsetX)
        num("musicContentOffsetY", musicContentOffsetY)
        num("expandedCardBgColor", expandedCardBgColor)
        num("expandedCardRimColor", expandedCardRimColor)
        num("expandedCardTextColor", expandedCardTextColor)
        num("expandedCardOpacity", expandedCardOpacity)
        str("expandedIconFrameStyle", expandedIconFrameStyle.name)
        num("expandedContentOffsetX", expandedContentOffsetX)
        append("\"expandedContentOffsetY\":").append(expandedContentOffsetY)
        append('}')
    }

    companion object {
        fun captureFromSettings(
            name: String,
            settings: NotchSettings,
            id: String = UUID.randomUUID().toString()
        ): DesignThemeSpec = DesignThemeSpec(
            id = id,
            nameAr = name,
            nameEn = name,
            isBuiltIn = false,
            glassStyle = settings.glassStyle,
            expandedCardStyle = settings.expandedCardStyle,
            customNotchColor = settings.customNotchColor,
            customRimColor = settings.customRimColor,
            glassOpacity = settings.glassOpacity,
            frostBlurIntensity = settings.frostBlurIntensity,
            rimGlowIntensity = settings.rimGlowIntensity,
            cornerRadiusPercent = settings.cornerRadiusPercent,
            expandedCornerRadius = settings.expandedCornerRadius,
            idleAccentColor = settings.idleAccentColor,
            idleTextColor = settings.idleTextColor,
            idleOpacity = settings.idleOpacity,
            idleIndicatorStyle = settings.idleIndicatorStyle,
            idleContentScale = settings.idleContentScale,
            idleContentOffsetX = settings.idleContentOffsetX,
            idleContentOffsetY = settings.idleContentOffsetY,
            notifPillBgColor = settings.notifPillBgColor,
            notifRimColor = settings.notifRimColor,
            notifAccentColor = settings.notifAccentColor,
            notifTextColor = settings.notifTextColor,
            notifOpacity = settings.notifOpacity,
            alertIconStyle = settings.alertIconStyle,
            notifIconFrameStyle = settings.notifIconFrameStyle,
            notifContentScale = settings.notifContentScale,
            notifContentOffsetX = settings.notifContentOffsetX,
            notifContentOffsetY = settings.notifContentOffsetY,
            musicPillBgColor = settings.musicPillBgColor,
            musicRimColor = settings.musicRimColor,
            musicAccentColor = settings.musicAccentColor,
            musicWaveColor = settings.musicWaveColor,
            musicWaveOpacity = settings.musicWaveOpacity,
            musicTextColor = settings.musicTextColor,
            musicOpacity = settings.musicOpacity,
            musicWaveStyle = settings.musicWaveStyle,
            musicIconStyle = settings.musicIconStyle,
            musicIconFrameStyle = settings.musicIconFrameStyle,
            musicContentScale = settings.musicContentScale,
            musicContentOffsetX = settings.musicContentOffsetX,
            musicContentOffsetY = settings.musicContentOffsetY,
            expandedCardBgColor = settings.expandedCardBgColor,
            expandedCardRimColor = settings.expandedCardRimColor,
            expandedCardTextColor = settings.expandedCardTextColor,
            expandedCardOpacity = settings.expandedCardOpacity,
            expandedIconFrameStyle = settings.expandedIconFrameStyle,
            expandedContentOffsetX = settings.expandedContentOffsetX,
            expandedContentOffsetY = settings.expandedContentOffsetY
        )

        private inline fun <reified E : Enum<E>> enumOrDefault(raw: String?, fallback: E): E =
            raw?.let { runCatching { enumValueOf<E>(it) }.getOrNull() } ?: fallback

        private fun escapeJson(value: String): String = buildString {
            value.forEach { ch ->
                when (ch) {
                    '\\' -> append("\\\\")
                    '"' -> append("\\\"")
                    '\n' -> append("\\n")
                    '\r' -> append("\\r")
                    '\t' -> append("\\t")
                    else -> append(ch)
                }
            }
        }

        private fun splitJsonObjects(raw: String): List<String> {
            val out = mutableListOf<String>()
            var depth = 0
            var inStr = false
            var escaped = false
            var start = -1
            for (i in raw.indices) {
                val c = raw[i]
                if (escaped) {
                    escaped = false
                    continue
                }
                if (c == '\\' && inStr) {
                    escaped = true
                    continue
                }
                if (c == '"') {
                    inStr = !inStr
                    continue
                }
                if (!inStr) {
                    if (c == '{') {
                        if (depth == 0) start = i
                        depth++
                    } else if (c == '}' && depth > 0) {
                        depth--
                        if (depth == 0 && start >= 0) {
                            out += raw.substring(start + 1, i)
                            start = -1
                        }
                    }
                }
            }
            return out
        }

        private fun parseFlatObject(body: String): Map<String, String> {
            val map = linkedMapOf<String, String>()
            var i = 0
            val n = body.length
            fun skipWsAndComma() {
                while (i < n && (body[i].isWhitespace() || body[i] == ',')) i++
            }
            fun readQuoted(): String {
                if (i >= n || body[i] != '"') return ""
                i++
                val sb = StringBuilder()
                while (i < n) {
                    val c = body[i++]
                    if (c == '\\' && i < n) {
                        when (val esc = body[i++]) {
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            else -> sb.append(esc)
                        }
                    } else if (c == '"') {
                        break
                    } else {
                        sb.append(c)
                    }
                }
                return sb.toString()
            }
            while (i < n) {
                skipWsAndComma()
                if (i >= n) break
                val key = readQuoted()
                while (i < n && (body[i].isWhitespace() || body[i] == ':')) i++
                if (key.isEmpty() || i >= n) break
                val valStr = if (body[i] == '"') {
                    readQuoted()
                } else {
                    val start = i
                    while (i < n && body[i] != ',' && body[i] != '}') i++
                    body.substring(start, i).trim()
                }
                map[key] = valStr
            }
            return map
        }

        fun parseThemeListJson(rawJson: String): List<DesignThemeSpec> {
            if (rawJson.isBlank() || rawJson.trim() == "[]") return emptyList()
            return runCatching {
                splitJsonObjects(rawJson).mapIndexed { i, objBody ->
                    val m = parseFlatObject(objBody)
                    fun str(k: String, d: String) = m[k]?.ifBlank { d } ?: d
                    fun lng(k: String, d: Long) = m[k]?.toLongOrNull() ?: d
                    fun flt(k: String, d: Float) = m[k]?.toFloatOrNull() ?: d
                    fun intV(k: String, d: Int) = m[k]?.toIntOrNull() ?: d
                    val name = str("name", "Theme ${i + 1}")
                    DesignThemeSpec(
                        id = str("id", "saved_$i"),
                        nameAr = name,
                        nameEn = name,
                        isBuiltIn = false,
                        glassStyle = enumOrDefault(m["glassStyle"], GlassStyle.CRYSTAL_FROST),
                        expandedCardStyle = enumOrDefault(m["expandedCardStyle"], ExpandedCardStyle.LIQUID_GLASS),
                        customNotchColor = lng("customNotchColor", 0xFF0E1522L),
                        customRimColor = lng("customRimColor", 0L),
                        glassOpacity = flt("glassOpacity", 0.52f),
                        frostBlurIntensity = flt("frostBlurIntensity", 0.78f),
                        rimGlowIntensity = flt("rimGlowIntensity", 0.85f),
                        cornerRadiusPercent = intV("cornerRadiusPercent", 50),
                        expandedCornerRadius = intV("expandedCornerRadius", 24),
                        idleAccentColor = lng("idleAccentColor", 0L),
                        idleTextColor = lng("idleTextColor", 0L),
                        idleOpacity = flt("idleOpacity", -1f),
                        idleIndicatorStyle = enumOrDefault(m["idleIndicatorStyle"], IdleIndicatorStyle.DOT),
                        idleContentScale = flt("idleContentScale", 1.0f),
                        idleContentOffsetX = flt("idleContentOffsetX", 0f),
                        idleContentOffsetY = flt("idleContentOffsetY", 0f),
                        notifPillBgColor = lng("notifPillBgColor", 0L),
                        notifRimColor = lng("notifRimColor", 0L),
                        notifAccentColor = lng("notifAccentColor", 0L),
                        notifTextColor = lng("notifTextColor", 0L),
                        notifOpacity = flt("notifOpacity", -1f),
                        alertIconStyle = enumOrDefault(m["alertIconStyle"], AlertIconStyle.BELL_FILLED),
                        notifIconFrameStyle = enumOrDefault(m["notifIconFrameStyle"], IconFrameStyle.CIRCLE),
                        notifContentScale = flt("notifContentScale", 1.0f),
                        notifContentOffsetX = flt("notifContentOffsetX", 0f),
                        notifContentOffsetY = flt("notifContentOffsetY", 0f),
                        musicPillBgColor = lng("musicPillBgColor", 0L),
                        musicRimColor = lng("musicRimColor", 0L),
                        musicAccentColor = lng("musicAccentColor", 0L),
                        musicWaveColor = lng("musicWaveColor", 0xFFFF3B30L),
                        musicWaveOpacity = flt("musicWaveOpacity", 1.0f),
                        musicTextColor = lng("musicTextColor", 0L),
                        musicOpacity = flt("musicOpacity", -1f),
                        musicWaveStyle = enumOrDefault(m["musicWaveStyle"], MusicWaveStyle.CLASSIC_BARS),
                        musicIconStyle = enumOrDefault(m["musicIconStyle"], MusicIconStyle.NOTE_FILLED),
                        musicIconFrameStyle = enumOrDefault(m["musicIconFrameStyle"], IconFrameStyle.FRAMELESS),
                        musicContentScale = flt("musicContentScale", 1.0f),
                        musicContentOffsetX = flt("musicContentOffsetX", 0f),
                        musicContentOffsetY = flt("musicContentOffsetY", 0f),
                        expandedCardBgColor = lng("expandedCardBgColor", 0L),
                        expandedCardRimColor = lng("expandedCardRimColor", 0L),
                        expandedCardTextColor = lng("expandedCardTextColor", 0L),
                        expandedCardOpacity = flt("expandedCardOpacity", -1f),
                        expandedIconFrameStyle = enumOrDefault(m["expandedIconFrameStyle"], IconFrameStyle.SQUIRCLE),
                        expandedContentOffsetX = flt("expandedContentOffsetX", 0f),
                        expandedContentOffsetY = flt("expandedContentOffsetY", 0f)
                    )
                }
            }.getOrDefault(emptyList())
        }

        fun serializeThemeListJson(themes: List<DesignThemeSpec>): String =
            themes.joinToString(prefix = "[", postfix = "]", separator = ",") { it.toJsonString() }

        val BUILT_IN_TEMPLATES: List<DesignThemeSpec> = listOf(
            DesignThemeSpec(
                id = "tpl_frosted_glass",
                nameAr = "إزاز ملغوش",
                nameEn = "Frosted Glass",
                isBuiltIn = true,
                glassStyle = GlassStyle.CRYSTAL_FROST,
                expandedCardStyle = ExpandedCardStyle.LIQUID_GLASS,
                customNotchColor = 0xFF0E1522L,
                customRimColor = 0L,
                glassOpacity = 0.52f,
                frostBlurIntensity = 0.78f,
                rimGlowIntensity = 0.85f,
                musicWaveColor = 0xFFFF3B30L,
                musicWaveStyle = MusicWaveStyle.CLASSIC_BARS,
                musicIconFrameStyle = IconFrameStyle.FRAMELESS,
                alertIconStyle = AlertIconStyle.BELL_FILLED,
                notifIconFrameStyle = IconFrameStyle.CIRCLE
            ),
            DesignThemeSpec(
                id = "tpl_crystal_day",
                nameAr = "كريستال ثلجي",
                nameEn = "Crystal Frost",
                isBuiltIn = true,
                glassStyle = GlassStyle.CRYSTAL_FROST,
                expandedCardStyle = ExpandedCardStyle.LIQUID_GLASS,
                customNotchColor = 0xFFEFF6FFL,
                customRimColor = 0xFF7DD3FCL,
                glassOpacity = 0.54f,
                frostBlurIntensity = 0.84f,
                rimGlowIntensity = 0.85f,
                idleAccentColor = 0xFF0284C7L,
                notifAccentColor = 0xFF2563EBL,
                musicAccentColor = 0xFF0284C7L,
                musicWaveColor = 0xFFEF4444L,
                musicWaveStyle = MusicWaveStyle.FLOATING_DOTS,
                musicIconFrameStyle = IconFrameStyle.FRAMELESS,
                alertIconStyle = AlertIconStyle.CHAT_BUBBLE,
                notifIconFrameStyle = IconFrameStyle.SQUIRCLE,
                expandedCardBgColor = 0xFFEFF6FFL,
                expandedCardRimColor = 0xFF7DD3FCL
            ),
            DesignThemeSpec(
                id = "tpl_obsidian",
                nameAr = "أوبسيديان كلاسيك",
                nameEn = "Obsidian Pro",
                isBuiltIn = true,
                glassStyle = GlassStyle.OBSIDIAN_DARK,
                expandedCardStyle = ExpandedCardStyle.EDITORIAL_MONO,
                customNotchColor = 0xFF000000L,
                customRimColor = 0x33FFFFFFL,
                glassOpacity = 1.0f,
                frostBlurIntensity = 0.0f,
                rimGlowIntensity = 0.70f,
                musicWaveColor = 0xFFFF3B30L,
                musicWaveStyle = MusicWaveStyle.CLASSIC_BARS,
                musicIconFrameStyle = IconFrameStyle.FRAMELESS,
                alertIconStyle = AlertIconStyle.BELL_FILLED,
                notifIconFrameStyle = IconFrameStyle.CIRCLE
            ),
            DesignThemeSpec(
                id = "tpl_crimson_beat",
                nameAr = "نبض قرمزي",
                nameEn = "Crimson Beat",
                isBuiltIn = true,
                glassStyle = GlassStyle.CRYSTAL_FROST,
                expandedCardStyle = ExpandedCardStyle.LIQUID_GLASS,
                customNotchColor = 0xFF14080FL,
                customRimColor = 0xFFFF3B30L,
                glassOpacity = 0.58f,
                frostBlurIntensity = 0.72f,
                rimGlowIntensity = 0.90f,
                idleAccentColor = 0xFFFF3B30L,
                notifAccentColor = 0xFFFF453AL,
                notifRimColor = 0xFFFF453AL,
                musicAccentColor = 0xFFFF3B30L,
                musicRimColor = 0xFFFF3B30L,
                musicWaveColor = 0xFFFF3B30L,
                musicWaveStyle = MusicWaveStyle.FLUID_WAVE,
                musicIconFrameStyle = IconFrameStyle.FRAMELESS,
                alertIconStyle = AlertIconStyle.SPARK_BOLT,
                notifIconFrameStyle = IconFrameStyle.FRAMELESS,
                expandedIconFrameStyle = IconFrameStyle.FRAMELESS
            ),
            DesignThemeSpec(
                id = "tpl_cyber_sky",
                nameAr = "نيون سماوي",
                nameEn = "Cyber Sky",
                isBuiltIn = true,
                glassStyle = GlassStyle.AURORA_NEON,
                expandedCardStyle = ExpandedCardStyle.NEON_STUDIO,
                customNotchColor = 0xFF0B1120L,
                customRimColor = 0xFF38BDF8L,
                glassOpacity = 0.62f,
                frostBlurIntensity = 0.72f,
                rimGlowIntensity = 0.95f,
                idleAccentColor = 0xFF38BDF8L,
                idleIndicatorStyle = IdleIndicatorStyle.RING_HOLLOW,
                notifAccentColor = 0xFF60A5FAL,
                musicAccentColor = 0xFF818CF8L,
                musicWaveColor = 0xFF38BDF8L,
                musicWaveStyle = MusicWaveStyle.SLENDER_EQ,
                musicIconStyle = MusicIconStyle.HEADPHONES,
                musicIconFrameStyle = IconFrameStyle.OUTLINE_GLOW,
                alertIconStyle = AlertIconStyle.BELL_OUTLINE,
                notifIconFrameStyle = IconFrameStyle.OUTLINE_GLOW,
                expandedIconFrameStyle = IconFrameStyle.SQUIRCLE
            ),
            DesignThemeSpec(
                id = "tpl_stealth_gold",
                nameAr = "ذهبي فخم",
                nameEn = "Noir Gold",
                isBuiltIn = true,
                glassStyle = GlassStyle.OBSIDIAN_DARK,
                expandedCardStyle = ExpandedCardStyle.EDITORIAL_MONO,
                customNotchColor = 0xFF070709L,
                customRimColor = 0xFFFBBF24L,
                glassOpacity = 0.74f,
                frostBlurIntensity = 0.55f,
                rimGlowIntensity = 0.85f,
                idleAccentColor = 0xFFFBBF24L,
                idleIndicatorStyle = IdleIndicatorStyle.STAR_SPARK,
                notifAccentColor = 0xFFFBBF24L,
                musicAccentColor = 0xFFF59E0BL,
                musicWaveColor = 0xFFFBBF24L,
                musicWaveStyle = MusicWaveStyle.RING_PULSE,
                musicIconStyle = MusicIconStyle.VINYL_DISC,
                musicIconFrameStyle = IconFrameStyle.OUTLINE_GLOW,
                alertIconStyle = AlertIconStyle.BELL_OUTLINE,
                notifIconFrameStyle = IconFrameStyle.FRAMELESS,
                expandedCardBgColor = 0xFF09090BL,
                expandedCardRimColor = 0xFFFBBF24L
            )
        )
    }
}
