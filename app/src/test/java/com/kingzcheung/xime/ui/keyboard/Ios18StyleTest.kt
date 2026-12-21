package com.kingzcheung.xime.ui.keyboard

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Typeface
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Density
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.settings.liquidDragStretch
import com.kingzcheung.xime.ui.settings.liquidPillIndexForOffset
import com.kingzcheung.xime.ui.theme.Ios18Theme
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import com.kingzcheung.xime.viewmodel.KeyboardShiftState
import com.kingzcheung.xime.viewmodel.ShiftMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@Config(sdk = [34], application = Application::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Ios18StyleTest {
    @Test
    fun ios18ThemeRegisteredAndHasAuthenticPalette() {
        val scheme = KeyboardThemes.getThemeById(Ios18Theme.ID)
        assertEquals(Ios18Theme.ID, scheme.id)
        assertEquals(Color(0xFFD1D3D9), scheme.keyboardBgLight)
        assertEquals(Color.White, scheme.keyBgLight)
        assertEquals(Color(0xFFACB0B9), scheme.specialKeyLight)
        assertEquals(Color(0xFF007AFF), scheme.enterKeyLight)
        assertEquals(Color(0xFF1C1C1E), scheme.keyboardBgDark)
        assertEquals(Color(0xFF555558), scheme.keyBgDark)
        assertEquals(Color(0xFF3A3A3C), scheme.specialKeyDark)
        assertEquals(Color(0xFF0A84FF), scheme.enterKeyDark)
    }

    @Test
    fun ios18PrimaryActionsHighlightBlueWhileNewlineStaysGray() {
        assertTrue(isIos18PrimaryAction("发送"))
        assertTrue(isIos18PrimaryAction("搜索"))
        assertTrue(isIos18PrimaryAction("前往"))
        assertTrue(isIos18PrimaryAction("完成"))
        assertFalse(isIos18PrimaryAction("换行"))
        assertFalse(isIos18PrimaryAction("回车"))
    }

    @Test
    fun ios18NumberSymbolPageMatchesScreenshotLayout() {
        assertEquals(listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0"), Ios18SymbolPages.ROW1_DIGITS)
        assertEquals(10, Ios18SymbolPages.ROW2_ZH.size)
        assertEquals("¥", Ios18SymbolPages.ROW2_ZH[6])
        assertEquals(listOf("。", "，", "、", "？", "！", "."), Ios18SymbolPages.ROW3_ZH)
        assertEquals(10, Ios18SymbolPages.PAGE2_ROW1_ZH.size)
        assertEquals(10, Ios18SymbolPages.PAGE2_ROW2_ZH.size)
    }

    @Test
    fun ios18ShadowUsesDarkBottomLipForBothLightAndDarkKeys() {
        val lightShadow = crispShadowColor(Color.White, ios18 = true)
        val darkShadow = crispShadowColor(Color(0xFF555558), ios18 = true)
        assertEquals(0f, lightShadow.red, 0.001f)
        assertTrue(lightShadow.alpha >= 0.25f)
        assertEquals(0f, darkShadow.red, 0.001f)
        assertTrue(darkShadow.alpha >= 0.40f)
    }

    @Test
    fun ios18TeardropBubbleRendersAcrossEdgeAndMiddleKeys() {
        val canvas = Canvas(Bitmap.createBitmap(1200, 700, Bitmap.Config.ARGB_8888))
        val density = Density(3f)
        val keyboardWidth = 1080f
        val keyWidth = 96f
        val keyHeight = 132f
        val positions = listOf("q" to 9f, "g" to 492f, "p" to 975f)
        for ((letter, left) in positions) {
            val bounds = Rect(left, 360f, left + keyWidth, 360f + keyHeight)
            val data = measureSwipeBubble(
                swipeState = SwipeState(isPressed = true, pressedText = letter),
                keyBounds = bounds,
                keyBackgroundColor = Color.White,
                keyTextColor = Color.Black,
                accentColor = Color(0xFF007AFF),
                keyWidth = keyWidth,
                keyboardWidth = keyboardWidth,
                density = density,
                referenceHeightDp = 56f,
                keyLabelTypeface = Typeface.DEFAULT,
                ios18Teardrop = true,
            )
            assertNotNull(data)
            assertTrue(data!!.ios18Teardrop)
            paintSwipeBubble(canvas, data)
            paintSwipeBubble(canvas, data.copy(alpha = 0.5f))
        }
    }

    @Test
    fun ios18ForkDefaultsEnableInputBoxPreeditAndEnterSends() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = SettingsPreferences.getPrefsPublic(context)
        prefs.edit().clear().commit()

        SettingsPreferences.applyIos18ForkDefaults(context)
        assertEquals(SettingsPreferences.INPUT_TEXT_INPUT_BOX, SettingsPreferences.getInputTextLocation(context))
        assertTrue(SettingsPreferences.isEnterSendsEnabled(context))

        // Respect manual user overrides after migration has run
        SettingsPreferences.setEnterSendsEnabled(context, false)
        SettingsPreferences.setInputTextLocation(context, SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR)
        SettingsPreferences.applyIos18ForkDefaults(context)
        assertFalse(SettingsPreferences.isEnterSendsEnabled(context))
        assertEquals(SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR, SettingsPreferences.getInputTextLocation(context))

        // Upgrading from v1 migrates both defaults once
        prefs.edit().clear().putBoolean("ios18_fork_defaults_v1", true).commit()
        SettingsPreferences.applyIos18ForkDefaults(context)
        assertEquals(SettingsPreferences.INPUT_TEXT_INPUT_BOX, SettingsPreferences.getInputTextLocation(context))
        assertTrue(SettingsPreferences.isEnterSendsEnabled(context))
    }

    @Test
    fun ios18PressedDarkerColorStrictlyDarkensLightDarkAndBlueKeys() {
        val samples = listOf(
            Color.White,
            Color(0xFFACB0B9),
            Color(0xFF007AFF),
            Color(0xFF555558),
            Color(0xFF3A3A3C),
            Color(0xFF0A84FF),
        )
        for (bg in samples) {
            val pressed = ios18PressedDarkerColor(bg)
            assertEquals(bg.alpha, pressed.alpha, 0.001f)
            assertTrue("Expected $pressed to be darker than $bg", pressed.luminance() < bg.luminance())
        }
    }

    @Test
    fun rapidRepeatedSameKeyTapsAlwaysRetriggerBubbleAnimation() {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        try {
            val controller = SwipeBubbleController(scope, showPressBubble = true)
            var notifications = 0
            controller.onPreviewChanged = { _, _ -> notifications++ }
            val bounds = Rect(100f, 300f, 196f, 432f)
            val press = SwipeState(isPressed = true, pressedText = "a")

            // Tap 1 down & up (linger timer pending)
            controller.update(press, bounds)
            assertEquals(1L, controller.pressGeneration)
            assertEquals(1, notifications)
            controller.update(SwipeState(), bounds)

            // Rapid Tap 2 down on exact same key during linger window
            controller.update(press, bounds)
            assertEquals(2L, controller.pressGeneration)
            assertEquals(2, notifications)
            controller.update(SwipeState(), bounds)

            // Rapid Tap 3 down on exact same key during linger window
            controller.update(press, bounds)
            assertEquals(3L, controller.pressGeneration)
            assertEquals(3, notifications)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun pressBubblePopScaleAnimatesWithCrispOvershootAndSettlesAtOne() {
        val (sx0, sy0) = pressBubblePopScale(0f)
        val (sxMid, syMid) = pressBubblePopScale(0.58f)
        val (sx1, sy1) = pressBubblePopScale(1f)
        assertTrue(sx0 < 1f && sy0 < 1f)
        assertTrue(sxMid > 1f && syMid > 1f)
        assertEquals(1f, sx1, 0.0001f)
        assertEquals(1f, sy1, 0.0001f)
    }

    @Test
    fun shiftEndHoldAndApplyTapTransitionsAtomicallyWithoutBounce() {
        val shift = KeyboardShiftState()
        assertEquals(ShiftMode.OFF, shift.mode.value)

        // Tap 1: OFF -> HELD -> SINGLE atomically
        shift.beginHold()
        assertEquals(ShiftMode.HELD, shift.mode.value)
        assertFalse(shift.endHoldAndApplyTap("shift_single"))
        assertEquals(ShiftMode.SINGLE, shift.mode.value)

        // Rapid double tap: SINGLE -> HELD -> CAPS atomically
        shift.beginHold()
        assertFalse(shift.endHoldAndApplyTap("shift_caps"))
        assertEquals(ShiftMode.CAPS, shift.mode.value)

        // Tap 3: CAPS -> HELD -> OFF atomically
        shift.beginHold()
        assertFalse(shift.endHoldAndApplyTap("shift_single"))
        assertEquals(ShiftMode.OFF, shift.mode.value)

        // Hold + type letter suppresses tap
        shift.beginHold()
        shift.onCharacterTyped()
        assertTrue(shift.endHoldAndApplyTap("shift_single"))
        assertEquals(ShiftMode.OFF, shift.mode.value)
    }

    @Test
    fun liquidGlassBottomPillMathTracksTabsAndStretchesSmoothly() {
        assertEquals(0f, liquidPillIndexForOffset(50f, 400f, 4), 0.001f)
        assertEquals(1.5f, liquidPillIndexForOffset(200f, 400f, 4), 0.001f)
        assertEquals(3f, liquidPillIndexForOffset(350f, 400f, 4), 0.001f)
        assertTrue(liquidPillIndexForOffset(-40f, 400f, 4) < 0f)
        assertTrue(liquidPillIndexForOffset(440f, 400f, 4) > 3f)

        val (restX, restY) = liquidDragStretch(0f, dragging = false)
        assertEquals(1f, restX, 0.001f)
        assertEquals(1f, restY, 0.001f)
        val (dragX, dragY) = liquidDragStretch(8f, dragging = true)
        assertTrue(dragX > 1.08f)
        assertTrue(dragY > 0.99f)
    }

    @Test
    fun ios18GlobeLongPressIs300msAndNativeT9UsesBalancedFiveColumnLightWeight() {
        assertEquals(300L, IOS18_GLOBE_LONG_PRESS_MS)
        assertEquals(
            5.0f,
            IOS18_T9_LEFT_COL_WEIGHT + IOS18_T9_MAIN_COL_WEIGHT + IOS18_T9_RIGHT_COL_WEIGHT,
            0.001f,
        )
        assertEquals(IOS18_T9_LEFT_COL_WEIGHT, IOS18_T9_RIGHT_COL_WEIGHT, 0.001f)
        assertEquals(androidx.compose.ui.text.font.FontWeight.Light, IOS18_T9_FONT_WEIGHT)

        val context = RuntimeEnvironment.getApplication()
        val notes = com.kingzcheung.xime.update.ReleaseNotes.load(context)
        assertTrue("Expected bundled 18输入法 release notes", notes.isNotEmpty())
        assertTrue(
            "Bundled release notes must exclude upstream CyIME 1.x versions",
            notes.none { it.version.startsWith("1.") },
        )
        assertEquals("0.0.6", com.kingzcheung.xime.update.AppUpdateCatalog.versionOfApk("18IME-0.0.6-arm64-v8a.apk"))
    }

    @Test
    fun ios18IdleStarterWordsShowInChatAndHideInSearchOrLauncher() {
        assertTrue(IOS18_IDLE_STARTER_WORDS.size >= 10)
        assertEquals(listOf("我", "你", "那", "去", "等", "好"), IOS18_IDLE_STARTER_WORDS.take(6))

        // 常规聊天软件文本框：展示空闲常用词
        assertFalse(
            isIos18SearchOrSpecialField(
                imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEND,
                inputType = android.text.InputType.TYPE_CLASS_TEXT,
                packageName = "com.tencent.mm",
                hintText = "发消息...",
                enterKeyText = "发送",
                isAddressField = false,
                isSecret = false,
            ),
        )
        // 桌面下滑/上滑搜索 APP：自动隐藏
        assertTrue(
            isIos18SearchOrSpecialField(
                imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_DONE,
                inputType = android.text.InputType.TYPE_CLASS_TEXT,
                packageName = "com.bbk.launcher2",
                hintText = "",
                enterKeyText = "完成",
                isAddressField = false,
                isSecret = false,
            ),
        )
        assertTrue(
            isIos18SearchOrSpecialField(
                imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_NONE,
                inputType = android.text.InputType.TYPE_CLASS_TEXT,
                packageName = "com.miui.home",
                hintText = "",
                enterKeyText = "换行",
                isAddressField = false,
                isSecret = false,
            ),
        )
        // 搜索框 / 密码框 / 网址框：自动隐藏
        assertTrue(
            isIos18SearchOrSpecialField(
                imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH,
                inputType = android.text.InputType.TYPE_CLASS_TEXT,
                packageName = "com.ss.android.ugc.aweme",
                hintText = "搜索",
                enterKeyText = "搜索",
                isAddressField = false,
                isSecret = false,
            ),
        )
        assertTrue(
            isIos18SearchOrSpecialField(
                imeOptions = android.view.inputmethod.EditorInfo.IME_ACTION_DONE,
                inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD,
                packageName = "com.example.app",
                hintText = "",
                enterKeyText = "完成",
                isAddressField = false,
                isSecret = true,
            ),
        )
    }

    @Test
    fun ios18ForkDefaultsEnableOneTapBackspaceDeleteAndIos18Sound() {
        val context = RuntimeEnvironment.getApplication()
        SettingsPreferences.applyIos18ForkDefaults(context)
        assertTrue(SettingsPreferences.isDeleteSkipsAssociation(context))
        assertEquals(
            com.kingzcheung.xime.service.FeedbackManager.SOUND_STYLE_IOS18,
            com.kingzcheung.xime.service.FeedbackManager.resolveKeySoundStyle(null, hardware = false),
        )
        assertEquals(
            com.kingzcheung.xime.service.FeedbackManager.SOUND_STYLE_IOS18,
            SettingsPreferences.getPrefsPublic(context).getString(
                com.kingzcheung.xime.service.FeedbackManager.KEY_SOUND_STYLE,
                null,
            ),
        )
    }

    @Test
    fun ios18FastSetupUsesOnlyPinyinAndT9AndManifestMatchesBundledAssets() {
        assertEquals(
            listOf("rime_ice", "t9_pinyin"),
            com.kingzcheung.xime.settings.CyimeInputDefaults.firstDefaults(freshInstall = true),
        )
        assertFalse(com.kingzcheung.xime.settings.CyimeInputDefaults.addsDoublePinyinToBar(freshInstall = true, guideWillAsk = false))

        val context = RuntimeEnvironment.getApplication()
        val manifest = context.assets.open("rime-bundled-manifest.tsv").bufferedReader().use { it.readText() }
        assertTrue(manifest.isNotBlank())
        val lines = manifest.lineSequence().filter { it.isNotBlank() }.toList()
        assertTrue(
            "Manifest must not reference stripped rime_japanese/rime_letters assets",
            lines.none { "\trime_japanese/" in it || "\trime_letters/" in it },
        )
    }
}
