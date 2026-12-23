package com.kingzcheung.xime.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.kingzcheung.xime.settings.KeysConfigHelper

/** Resolved keyboard colors, shared by the keyboard, material samples and preview export. */
@Immutable
data class KeyboardPalette(
    val background: Color, val key: Color, val text: Color, val accent: Color,
    val function: Color, val functionText: Color, val enter: Color,
    val candidateText: Color, val selectedText: Color,
    /**
     * 眼睛看到的键盘底色：纯色主题就是 [background]；渐变取各色的平均。iOS 渐变深色的 [background] 是 #000，
     * 键盘上看到的却是深灰渐变，盖在键盘上的实心面板用这个才和键盘底一致。图片主题没有可取的颜色，仍是 [background]。
     */
    val surface: Color = background,
)

fun resolveKeyboardPalette(themeId: String, dark: Boolean): KeyboardPalette {
    val legacy = KeysConfigHelper.getKeyboardColors()
    fun color(value: Long) = Color(if (value > 0xFFFFFF) value else 0xFF000000 or value)
    val background = KeyboardThemes.getKeyboardBackgroundColor(themeId, dark)
    return KeyboardPalette(
        background = background,
        key = KeyboardThemes.getKeyBgColorOverride(themeId, dark)
            ?: color(if (dark) legacy.keyBgColorDark else legacy.keyBgColor),
        text = KeyboardThemes.getKeyTextColorOverride(themeId, dark)
            ?: color(if (dark) legacy.keyTextColorDark else legacy.keyTextColor),
        accent = KeyboardThemes.getAccentColor(themeId, dark),
        function = resolvedSpecialKeyColor(KeyboardThemes.getRenderingScheme(themeId), dark,
            (if (dark) legacy.specialKeyBgColorDark else legacy.specialKeyBgColor)?.let(::color)),
        functionText = if (dark) Color.White else KeyboardThemes.getSpecialKeyTextColor(themeId, false),
        enter = KeyboardThemes.getEnterKeyColor(themeId, dark),
        candidateText = KeyboardThemes.getCandidateTextColorOverride(themeId, dark)
            ?: color(if (dark) legacy.candidateTextColorDark else legacy.candidateTextColor),
        selectedText = KeyboardThemes.getCandidateSelectedTextColorOverride(themeId, dark)
            ?: KeyboardThemes.getCandidateSelectedTextColor(themeId, dark),
        surface = visibleBackground(KeyboardThemes.getRenderingScheme(themeId).keyboardBackground, dark) ?: background,
    )
}

private fun visibleBackground(config: com.kingzcheung.xime.settings.BackgroundConfig?, dark: Boolean): Color? =
    when (config?.type) {
        "solid" -> resolveSolidColor(config, dark)
        "gradient" -> (if (dark) config.colorsDark ?: config.colors else config.colors)?.takeIf { it.isNotEmpty() }
            ?.map { Color(0xFF000000 or it) }
            ?.let { stops -> Color(stops.map { it.red }.average().toFloat(), stops.map { it.green }.average().toFloat(),
                stops.map { it.blue }.average().toFloat()) }
        else -> null
    }

internal val LocalKeyboardPalette = staticCompositionLocalOf<KeyboardPalette?> { null }

/** 是否启用 iOS 18 原生视觉细节（1dp 键底微阴影、水滴连接气泡、蓝底动作回车键）。 */
internal val LocalIos18Style = staticCompositionLocalOf { false }

/**
 * iOS 18 原生键盘配色：
 * - 浅色：经典 #D1D3D9 浅灰底、纯白字母键、#ACB0B9 功能键、#007AFF 蓝色动作键；
 * - 深色：#1C1C1E 深灰底、#555558 字母键、#3A3A3C 功能键、#0A84FF 蓝色动作键。
 */
object Ios18Theme {
    const val ID = "ios18_native"
    const val ID_GLACIER = "ios18_glacier"
    const val ID_SAKURA = "ios18_sakura"
    const val ID_MATCHA = "ios18_matcha"
    const val ID_OBSIDIAN_GOLD = "ios18_obsidian_gold"
    const val ID_CYBER_NEON = "ios18_cyber_neon"

    /** 18输入法全部主题均保持 iOS 18 原生键盘布局、极简候选栏、原生九键与一键删字交互，仅切换视觉配色。 */
    @Suppress("UNUSED_PARAMETER")
    fun isIos18Family(themeId: String): Boolean = true

    fun create() = KeyboardColorScheme(
        id = ID,
        name = "iOS 18 原生",
        specialKeyLight = Color(0xFFACB0B9),
        specialKeyDark = Color(0xFF3A3A3C),
        accentLight = Color(0xFF007AFF),
        accentDark = Color(0xFF0A84FF),
        primaryLight = Color(0xFF007AFF),
        primaryDark = Color(0xFF0A84FF),
        primaryContainerLight = Color(0xFFACB0B9),
        primaryContainerDark = Color(0xFF3A3A3C),
        surfaceLight = Color(0xFFD1D3D9),
        surfaceDark = Color(0xFF1C1C1E),
        keyboardBgLight = Color(0xFFD1D3D9),
        keyboardBgDark = Color(0xFF1C1C1E),
        keyBgLight = Color.White,
        keyBgDark = Color(0xFF555558),
        candidateBarBgLight = Color(0xFFD1D3D9),
        candidateBarBgDark = Color(0xFF1C1C1E),
        keyTextColorLight = Color.Black,
        keyTextColorDark = Color.White,
        candidateTextColorLight = Color(0xFF1C1C1E),
        candidateTextColorDark = Color(0xFFE5E5EA),
        candidateSelectedTextColorLight = Color(0xFF007AFF),
        candidateSelectedTextColorDark = Color(0xFF0A84FF),
        dividerColorLight = Color(0xFFB5B8C0),
        dividerColorDark = Color(0xFF38383A),
        useThemeColors = true,
        enterKeyLight = Color(0xFF007AFF),
        enterKeyDark = Color(0xFF0A84FF),
        specialKeyTextColorLight = Color.Black,
        specialKeyTextColorDark = Color.White,
    )

    /** 冰川液态：清透冰蓝雪白 / 极夜深海霓虹青。 */
    fun createGlacier() = KeyboardColorScheme(
        id = ID_GLACIER,
        name = "冰川液态",
        specialKeyLight = Color(0xFFB7CFE8),
        specialKeyDark = Color(0xFF1A2D45),
        accentLight = Color(0xFF007AFF),
        accentDark = Color(0xFF38BDF8),
        primaryLight = Color(0xFF007AFF),
        primaryDark = Color(0xFF38BDF8),
        primaryContainerLight = Color(0xFFB7CFE8),
        primaryContainerDark = Color(0xFF1A2D45),
        surfaceLight = Color(0xFFDCEAF8),
        surfaceDark = Color(0xFF0B1422),
        keyboardBgLight = Color(0xFFDCEAF8),
        keyboardBgDark = Color(0xFF0B1422),
        keyBgLight = Color(0xFFFAFDFF),
        keyBgDark = Color(0xFF223752),
        candidateBarBgLight = Color(0xFFDCEAF8),
        candidateBarBgDark = Color(0xFF0B1422),
        keyTextColorLight = Color(0xFF0D213A),
        keyTextColorDark = Color(0xFFF0F7FF),
        candidateTextColorLight = Color(0xFF173252),
        candidateTextColorDark = Color(0xFFD8EBFF),
        candidateSelectedTextColorLight = Color(0xFF0066DD),
        candidateSelectedTextColorDark = Color(0xFF38BDF8),
        dividerColorLight = Color(0xFFB9D2EB),
        dividerColorDark = Color(0xFF1D334D),
        useThemeColors = true,
        enterKeyLight = Color(0xFF0A84FF),
        enterKeyDark = Color(0xFF0284C7),
        specialKeyTextColorLight = Color(0xFF132C4A),
        specialKeyTextColorDark = Color(0xFFE0F2FE),
    )

    /** 樱落粉雾：日系奶油樱粉 / 暮樱柔莓深紫。 */
    fun createSakura() = KeyboardColorScheme(
        id = ID_SAKURA,
        name = "樱落粉雾",
        specialKeyLight = Color(0xFFEAC7D3),
        specialKeyDark = Color(0xFF34202F),
        accentLight = Color(0xFFE8537E),
        accentDark = Color(0xFFF472B6),
        primaryLight = Color(0xFFE8537E),
        primaryDark = Color(0xFFF472B6),
        primaryContainerLight = Color(0xFFEAC7D3),
        primaryContainerDark = Color(0xFF34202F),
        surfaceLight = Color(0xFFF9E6EC),
        surfaceDark = Color(0xFF1D121A),
        keyboardBgLight = Color(0xFFF9E6EC),
        keyboardBgDark = Color(0xFF1D121A),
        keyBgLight = Color(0xFFFFFAFC),
        keyBgDark = Color(0xFF472F41),
        candidateBarBgLight = Color(0xFFF9E6EC),
        candidateBarBgDark = Color(0xFF1D121A),
        keyTextColorLight = Color(0xFF3A1D29),
        keyTextColorDark = Color(0xFFFFF1F6),
        candidateTextColorLight = Color(0xFF4A2535),
        candidateTextColorDark = Color(0xFFFCE7F3),
        candidateSelectedTextColorLight = Color(0xFFD63B69),
        candidateSelectedTextColorDark = Color(0xFFF472B6),
        dividerColorLight = Color(0xFFE8C8D4),
        dividerColorDark = Color(0xFF3E2638),
        useThemeColors = true,
        enterKeyLight = Color(0xFFE8537E),
        enterKeyDark = Color(0xFFDB2777),
        specialKeyTextColorLight = Color(0xFF4A2535),
        specialKeyTextColorDark = Color(0xFFFBCFE8),
    )

    /** 森野抹茶：玉露清茶浅绿 / 幽林松墨深翠。 */
    fun createMatcha() = KeyboardColorScheme(
        id = ID_MATCHA,
        name = "森野抹茶",
        specialKeyLight = Color(0xFFC3DAC8),
        specialKeyDark = Color(0xFF1E3227),
        accentLight = Color(0xFF1E8E5A),
        accentDark = Color(0xFF34D399),
        primaryLight = Color(0xFF1E8E5A),
        primaryDark = Color(0xFF34D399),
        primaryContainerLight = Color(0xFFC3DAC8),
        primaryContainerDark = Color(0xFF1E3227),
        surfaceLight = Color(0xFFE3EFE6),
        surfaceDark = Color(0xFF101B15),
        keyboardBgLight = Color(0xFFE3EFE6),
        keyboardBgDark = Color(0xFF101B15),
        keyBgLight = Color(0xFFFAFDFB),
        keyBgDark = Color(0xFF2A4335),
        candidateBarBgLight = Color(0xFFE3EFE6),
        candidateBarBgDark = Color(0xFF101B15),
        keyTextColorLight = Color(0xFF163022),
        keyTextColorDark = Color(0xFFECFDF5),
        candidateTextColorLight = Color(0xFF1D3D2C),
        candidateTextColorDark = Color(0xFFD1FAE5),
        candidateSelectedTextColorLight = Color(0xFF167B4C),
        candidateSelectedTextColorDark = Color(0xFF34D399),
        dividerColorLight = Color(0xFFC5DAC9),
        dividerColorDark = Color(0xFF233B2E),
        useThemeColors = true,
        enterKeyLight = Color(0xFF1E8E5A),
        enterKeyDark = Color(0xFF059669),
        specialKeyTextColorLight = Color(0xFF1B3A29),
        specialKeyTextColorDark = Color(0xFFA7F3D0),
    )

    /** 黑金尊享：象牙暖沙 / 纯黑曜石 24K 香槟金。 */
    fun createObsidianGold() = KeyboardColorScheme(
        id = ID_OBSIDIAN_GOLD,
        name = "黑金尊享",
        specialKeyLight = Color(0xFFD8CEBC),
        specialKeyDark = Color(0xFF201E1A),
        accentLight = Color(0xFFB38014),
        accentDark = Color(0xFFD9A648),
        primaryLight = Color(0xFFB38014),
        primaryDark = Color(0xFFD9A648),
        primaryContainerLight = Color(0xFFD8CEBC),
        primaryContainerDark = Color(0xFF201E1A),
        surfaceLight = Color(0xFFEAE3D5),
        surfaceDark = Color(0xFF0D0D0F),
        keyboardBgLight = Color(0xFFEAE3D5),
        keyboardBgDark = Color(0xFF0D0D0F),
        keyBgLight = Color(0xFFFFFDF8),
        keyBgDark = Color(0xFF2A2722),
        candidateBarBgLight = Color(0xFFEAE3D5),
        candidateBarBgDark = Color(0xFF0D0D0F),
        keyTextColorLight = Color(0xFF261F13),
        keyTextColorDark = Color(0xFFF7EFE0),
        candidateTextColorLight = Color(0xFF382E1C),
        candidateTextColorDark = Color(0xFFEDE2CC),
        candidateSelectedTextColorLight = Color(0xFFA16F08),
        candidateSelectedTextColorDark = Color(0xFFE8B95E),
        dividerColorLight = Color(0xFFD6CCB9),
        dividerColorDark = Color(0xFF2D2922),
        useThemeColors = true,
        enterKeyLight = Color(0xFFB8861B),
        enterKeyDark = Color(0xFFC59333),
        specialKeyTextColorLight = Color(0xFF332917),
        specialKeyTextColorDark = Color(0xFFF3D99C),
    )

    /** 赛博霓虹：冷幻薰衣草 / 午夜电光霓虹紫。 */
    fun createCyberNeon() = KeyboardColorScheme(
        id = ID_CYBER_NEON,
        name = "赛博霓虹",
        specialKeyLight = Color(0xFFCBC9EB),
        specialKeyDark = Color(0xFF211C3B),
        accentLight = Color(0xFF7C3AED),
        accentDark = Color(0xFFA855F7),
        primaryLight = Color(0xFF7C3AED),
        primaryDark = Color(0xFFA855F7),
        primaryContainerLight = Color(0xFFCBC9EB),
        primaryContainerDark = Color(0xFF211C3B),
        surfaceLight = Color(0xFFE6E5F7),
        surfaceDark = Color(0xFF0F0D1D),
        keyboardBgLight = Color(0xFFE6E5F7),
        keyboardBgDark = Color(0xFF0F0D1D),
        keyBgLight = Color(0xFFFBFAFF),
        keyBgDark = Color(0xFF2C264F),
        candidateBarBgLight = Color(0xFFE6E5F7),
        candidateBarBgDark = Color(0xFF0F0D1D),
        keyTextColorLight = Color(0xFF1F1942),
        keyTextColorDark = Color(0xFFF3E8FF),
        candidateTextColorLight = Color(0xFF2A2257),
        candidateTextColorDark = Color(0xFFE9D5FF),
        candidateSelectedTextColorLight = Color(0xFF6D28D9),
        candidateSelectedTextColorDark = Color(0xFFC084FC),
        dividerColorLight = Color(0xFFC8C5EA),
        dividerColorDark = Color(0xFF2B244D),
        useThemeColors = true,
        enterKeyLight = Color(0xFF7C3AED),
        enterKeyDark = Color(0xFF9333EA),
        specialKeyTextColorLight = Color(0xFF2A2257),
        specialKeyTextColorDark = Color(0xFFD8B4FE),
    )

    fun allSignatureThemes(): List<KeyboardColorScheme> = listOf(
        create(),
        createGlacier(),
        createSakura(),
        createMatcha(),
        createObsidianGold(),
        createCyberNeon(),
    )
}

/** 功能键使用带少量主题色的中性容器，避免直接把高饱和主色铺满深色键盘。 */
internal fun softDarkKeyContainer(accent: Color): Color =
    lerp(Color(0xFF30343C), accent, 0.30f)

/** 中性黑白配色：浅色保持浅底深字，深色使用纯黑画布，键帽保留可辨边界。 */
object PureBlackTheme {
    const val ID = "pure_black"

    // 浅色：按键与底色对比 ≥1.2，功能键比字母键更突出；数值见 tools/theme_audit.py。
    // 深色以黑为主（2026-10-22 用户选定）：底纯黑，按键近黑、功能键与回车再浅一档，靠填充看出键边；
    // 玻璃下近黑键帽不提亮（FrostedKeyColors.NEAR_BLACK_KEY_PEAK），面板卡片只描边不铺灰。
    fun create() = SoftBlueTheme.create(ID, "黑白").copy(
        keyboardBgLight = Color(0xFFE8E8EA), keyboardBgDark = Color.Black,
        candidateBarBgLight = Color(0xFFE8E8EA), candidateBarBgDark = Color.Black,
        surfaceLight = Color(0xFFE8E8EA), surfaceDark = Color.Black,
        keyBgLight = Color.White, keyBgDark = Color(0xFF1C1C1E),
        specialKeyLight = Color(0xFFD4D4D8), specialKeyDark = Color(0xFF29292B),
        specialKeyTextColorLight = Color(0xFF202020), specialKeyTextColorDark = Color.White,
        enterKeyLight = Color(0xFFD4D4D8), enterKeyDark = Color(0xFF29292B),
        keyTextColorLight = Color(0xFF202020), keyTextColorDark = Color.White,
        candidateTextColorLight = Color(0xFF454545), candidateTextColorDark = Color(0xFFE0E0E0),
        candidateSelectedTextColorLight = Color.Black, candidateSelectedTextColorDark = Color.White,
        accentLight = Color(0xFF454545), accentDark = Color(0xFFE0E0E0),
        primaryLight = Color(0xFF454545), primaryDark = Color(0xFFE0E0E0),
        primaryContainerLight = Color(0xFFE0E0E0), primaryContainerDark = Color(0xFF353535),
        dividerColorLight = Color(0xFFCDCDCD), dividerColorDark = Color(0xFF353535),
    )
}

/** 固定蓝灰调色板；不读取壁纸，因此手机、平板及不同 Android 版本的色值相同。 */
object SoftBlueTheme {
    const val ID = "soft_blue"

    fun create(id: String = ID, name: String = "柔和蓝") = KeyboardColorScheme(
        id = id,
        name = name,
        specialKeyLight = Color(0xFFDCE6FA),
        specialKeyDark = Color(0xFF495A7D),
        accentLight = Color(0xFF42639C),
        accentDark = Color(0xFFB4CAFA),
        primaryLight = Color(0xFF42639C),
        primaryDark = Color(0xFFB4CAFA),
        primaryContainerLight = Color(0xFFDCE6FA),
        primaryContainerDark = Color(0xFF495A7D),
        surfaceLight = Color(0xFFEAEEF5),
        surfaceDark = Color(0xFF191C22),
        keyboardBgLight = Color(0xFFEAEEF5),
        keyboardBgDark = Color(0xFF191C22),
        keyBgLight = Color.White,
        keyBgDark = Color(0xFF2E323A),
        candidateBarBgLight = Color(0xFFEAEEF5),
        candidateBarBgDark = Color(0xFF191C22),
        keyTextColorLight = Color(0xFF20242C),
        keyTextColorDark = Color(0xFFE9EDF5),
        candidateTextColorLight = Color(0xFF42639C),
        candidateTextColorDark = Color(0xFFB4CAFA),
        candidateSelectedTextColorLight = Color(0xFF2C4D85),
        candidateSelectedTextColorDark = Color(0xFFDCE6FA),
        dividerColorLight = Color(0xFFD4DBE7),
        dividerColorDark = Color(0xFF454C5B),
        useThemeColors = true,
    )
}

/** 完整主题的功能键与预览同源；兼容旧式自定义主题的全局覆盖。 */
fun resolvedSpecialKeyColor(theme: KeyboardColorScheme, isDark: Boolean, legacyOverride: Color?): Color {
    val themed = if (isDark) theme.specialKeyDark else theme.specialKeyLight
    return if (theme.isDynamic || theme.useThemeColors) themed else legacyOverride ?: themed
}

/** 薰衣草使用不透明的中性紫灰键帽，避免半透明白叠深紫导致泛灰。 */
object SoftLavenderTheme {
    fun create() = KeyboardColorScheme(
        id = "lavender_purple", name = "薰衣草紫",
        specialKeyLight = Color(0xFFE8DEF8), specialKeyDark = softDarkKeyContainer(Color(0xFFD0BCFF)),
        accentLight = Color(0xFF8F73E2), accentDark = Color(0xFFD0BCFF),
        surfaceLight = Color(0xFFEEE8F4), surfaceDark = Color(0xFF211E28),
        keyboardBgLight = Color(0xFFEEE8F4), keyboardBgDark = Color(0xFF211E28),
        candidateBarBgLight = Color(0xFFEEE8F4), candidateBarBgDark = Color(0xFF211E28),
        keyBgLight = Color(0xFFFFFBFF), keyBgDark = Color(0xFF38333F),
        keyTextColorLight = Color(0xFF25212C), keyTextColorDark = Color(0xFFF0EAF5),
        candidateTextColorLight = Color(0xFF685191), candidateTextColorDark = Color(0xFFD0BCFF),
        candidateSelectedTextColorLight = Color(0xFF59417F), candidateSelectedTextColorDark = Color(0xFFE9DDFF),
        useThemeColors = true,
    )
}

/** 固定 iOS 风格三色渐变；透明度与模糊独立于主题设置。保留原 ID 以沿用用户覆盖。 */
object TransparentGlassTheme {
    const val ID = "transparent_glass"
    private val originalGradient = listOf(0x9CACCCL, 0xD6BCC9L, 0x85BFBFL)
    // The original renderer used a 20% white / 80% black wash. Bake the
    // old appearance into this fixed theme, separately from live opacity.
    private fun fixedBackground(dark: Boolean) = originalGradient.map { hex ->
        fun channel(shift: Int): Long {
            val value = (hex shr shift) and 255L
            return if (dark) (value * 2 + 5) / 10 else (value * 8 + 255 * 2 + 5) / 10
        }
        (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }
    // 不透明的深色渐变底上，字母键要亮出来、功能键压暗（与 iOS 深色键盘相同的层次）。
    private val keyDark = Color(0xFF55555A)
    private val functionDark = Color(0xFF3A3A3C)

    /**
     * 玻璃下沿用 10-09 改色前的近黑键（#1C1C1C / #353535）：提亮后字母键是一层淡灰、功能键更亮，
     * 后面的页面透得出来。用上面的灰键会被提成近白的一层，像实心灰块（2026-10-30 用户反馈）。
     */
    internal fun glassKeyBase(color: Color): Color = when (color) {
        keyDark -> Color(0xFF1C1C1C)
        functionDark -> Color(0xFF353535)
        else -> color
    }

    /** 早期玻璃的功能键与字母键同样不透明，靠更亮的键色分开，不再减半。 */
    internal fun isGlassFunctionKey(color: Color): Boolean = color == functionDark

    private val background by lazy { create().keyboardBackground }

    /** 这张背景就是「iOS 渐变」自带的三色渐变（用户改过颜色的不算）。 */
    fun isItsBackground(config: com.kingzcheung.xime.settings.BackgroundConfig?): Boolean =
        config != null && config.type == "gradient" && config == background

    fun create() = PureBlackTheme.create().copy(
        id = ID, name = "iOS 渐变",
        keyBgDark = keyDark,
        specialKeyDark = functionDark, enterKeyDark = functionDark,
        keyboardBackground = com.kingzcheung.xime.settings.BackgroundConfig(
            type = "gradient", angle = 135, colors = fixedBackground(false), colorsDark = fixedBackground(true)),
    )
}
