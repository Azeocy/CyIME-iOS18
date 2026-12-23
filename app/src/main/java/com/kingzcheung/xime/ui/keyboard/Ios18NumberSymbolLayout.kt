package com.kingzcheung.xime.ui.keyboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.settings.KeysConfigHelper
import com.kingzcheung.xime.ui.theme.Ios18Theme
import com.kingzcheung.xime.ui.theme.LocalKeyboardPalette

/**
 * iOS 18 原生「123」与「#+=」数字符号键盘（1:1 复刻 iOS 18 简体中文 / 英文 26 键符号页）：
 * - 第 1 页（123）：
 *   第 1 排：1 2 3 4 5 6 7 8 9 0
 *   第 2 排：- / ： ； （ ） ¥ @ “ ”（英文：- / : ; ( ) $ & @ "）
 *   第 3 排：#+= | 。 ， 、 ？ ！ . | ⌫（英文：#+= | . , ? ! ' | ⌫）
 *   第 4 排：拼音/ABC | 😀 | 空格 | 搜索/换行/发送
 * - 第 2 页（#+=）：
 *   第 1 排：【 】 { } # % ^ * + =（英文：[ ] { } # % ^ * + =）
 *   第 2 排：_ \ | ~ 《 》 € £ $ ·（英文：_ \ | ~ < > € £ ¥ •）
 *   第 3 排：123 | 。 ， 、 ？ ！ … | ⌫
 *   第 4 排：拼音/ABC | 😀 | 空格 | 搜索/换行/发送
 */
internal object Ios18SymbolPages {
    val ROW1_DIGITS = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", "0")
    val ROW2_ZH = listOf("-", "/", "：", "；", "（", "）", "¥", "@", "“", "”")
    val ROW2_EN = listOf("-", "/", ":", ";", "(", ")", "$", "&", "@", "\"")
    val ROW3_ZH = listOf("。", "，", "、", "？", "！", ".")
    val ROW3_EN = listOf(".", ",", "?", "!", "'")

    val PAGE2_ROW1_ZH = listOf("【", "】", "{", "}", "#", "%", "^", "*", "+", "=")
    val PAGE2_ROW1_EN = listOf("[", "]", "{", "}", "#", "%", "^", "*", "+", "=")
    val PAGE2_ROW2_ZH = listOf("_", "\\", "|", "~", "《", "》", "€", "£", "$", "·")
    val PAGE2_ROW2_EN = listOf("_", "\\", "|", "~", "<", ">", "€", "£", "¥", "•")
    val PAGE2_ROW3_ZH = listOf("。", "，", "、", "？", "！", "…")
    val PAGE2_ROW3_EN = listOf(".", ",", "?", "!", "'")

    /** 键面显示的干净字形（居中清晰），点击上屏对应全/半角标点。 */
    fun displayLabel(symbol: String): String = when (symbol) {
        "：" -> ":"
        "；" -> ";"
        "（" -> "("
        "）" -> ")"
        "，" -> ","
        "？" -> "?"
        "！" -> "!"
        else -> symbol
    }
}

@Composable
internal fun Ios18NumberSymbolLayout(
    onKeyPress: (String) -> Unit,
    onCommitSymbol: (String) -> Unit,
    isAsciiMode: Boolean,
    keyBackgroundColor: Color,
    keyTextColor: Color,
    specialKeyBackgroundColor: Color,
    specialKeyTextColor: Color,
    shadowEnabled: Boolean,
    shadowElevation: Dp,
    shadowShapeRadius: Dp,
    keyCornerRadius: Dp,
    keySpacingX: Dp?,
    keySpacingY: Dp?,
    isFloatingMode: Boolean,
    enterKeyText: String,
    onKeyPressDown: ((String) -> Unit)?,
    onLongPressEnter: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    var secondaryPage by remember { mutableStateOf(false) }
    val swipeBubble = rememberSwipeBubbleController()
    var keyboardBounds by remember { mutableStateOf(Rect(0f, 0f, 0f, 0f)) }
    val liveKeyboardBounds = remember { LiveBounds() }
    val qwertySpacing = KeysConfigHelper.getKeyboardKeyConfig().spacingFor("qwerty")
    val resolvedSpacingX = qwertySpacing.first?.dp ?: keySpacingX
    val resolvedSpacingY = qwertySpacing.second?.dp ?: keySpacingY

    val row1 = when {
        !secondaryPage -> Ios18SymbolPages.ROW1_DIGITS
        isAsciiMode -> Ios18SymbolPages.PAGE2_ROW1_EN
        else -> Ios18SymbolPages.PAGE2_ROW1_ZH
    }
    val row2 = when {
        !secondaryPage && isAsciiMode -> Ios18SymbolPages.ROW2_EN
        !secondaryPage -> Ios18SymbolPages.ROW2_ZH
        isAsciiMode -> Ios18SymbolPages.PAGE2_ROW2_EN
        else -> Ios18SymbolPages.PAGE2_ROW2_ZH
    }
    val row3 = when {
        !secondaryPage && isAsciiMode -> Ios18SymbolPages.ROW3_EN
        !secondaryPage -> Ios18SymbolPages.ROW3_ZH
        isAsciiMode -> Ios18SymbolPages.PAGE2_ROW3_EN
        else -> Ios18SymbolPages.PAGE2_ROW3_ZH
    }

    KeyboardKeySpacingScope(
        modifier = modifier,
        columns = 10f,
        rows = 4f,
        policy = KeyVisualPolicy.Qwerty,
        allowShrink = isFloatingMode,
        applyGutter = true,
        growthSpacing = resolvedSpacingX?.value to resolvedSpacingY?.value,
        widenKeys = LocalKeyboardInputPreferences.current.wideKeys,
    ) { bodyModifier ->
        CompositionLocalProvider(
            LocalKeyCornerRadius provides keyCornerRadius,
            LocalKeyboardPunctuation provides null,
            LocalIos18PressDarken provides true,
            LocalKeyVisualPadding provides PaddingValues(
                horizontal = resolvedSpacingX ?: 2.dp,
                vertical = resolvedSpacingY ?: 2.dp,
            ),
        ) {
            Box(
                modifier = bodyModifier
                    .fillMaxSize()
                    .onGloballyPositioned { coordinates ->
                        keyboardBounds = coordinates.boundsInRoot()
                        liveKeyboardBounds.coordinates = coordinates
                    }
                    .padding(bottom = KeyboardGridBottomMargin),
            ) {
                KeyboardSwipeBubbleOverlay(
                    controller = swipeBubble,
                    background = keyBackgroundColor,
                    text = keyTextColor,
                    accent = LocalKeyboardPalette.current?.accent ?: Ios18Theme.create().accentLight,
                    keyboardWidth = keyboardBounds.width,
                )

                fun reportPress(state: SwipeState, bounds: Rect) {
                    val origin = liveKeyboardBounds.current(keyboardBounds, "keyboard")
                    swipeBubble.update(
                        state,
                        Rect(
                            left = bounds.left - origin.left,
                            top = bounds.top - origin.top,
                            right = bounds.right - origin.left,
                            bottom = bounds.bottom - origin.top,
                        ),
                    )
                }

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    // 第 1 排：10 个等宽键（数字/符号为全高字形，略微收敛字号以匹配 26 键小写字母视觉体量）
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        row1.forEach { sym ->
                            val label = Ios18SymbolPages.displayLabel(sym)
                            SwipeableKeyButton(
                                text = label,
                                onClick = { onCommitSymbol(sym) },
                                backgroundColor = keyBackgroundColor,
                                textColor = keyTextColor,
                                modifier = Modifier.weight(1f).testTag("ios18-sym:$sym"),
                                fontSize = if (secondaryPage) 15.5.sp else 16.5.sp,
                                onPress = { onKeyPressDown?.invoke(sym) },
                                onSwipeStateChange = ::reportPress,
                                shadowEnabled = shadowEnabled,
                                shadowElevation = shadowElevation,
                                shadowShapeRadius = shadowShapeRadius,
                            )
                        }
                    }

                    // 第 2 排：10 个等宽符号键
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        row2.forEach { sym ->
                            val label = Ios18SymbolPages.displayLabel(sym)
                            SwipeableKeyButton(
                                text = label,
                                onClick = { onCommitSymbol(sym) },
                                backgroundColor = keyBackgroundColor,
                                textColor = keyTextColor,
                                modifier = Modifier.weight(1f).testTag("ios18-sym:$sym"),
                                fontSize = 15.5.sp,
                                onPress = { onKeyPressDown?.invoke(sym) },
                                onSwipeStateChange = ::reportPress,
                                shadowEnabled = shadowEnabled,
                                shadowElevation = shadowElevation,
                                shadowShapeRadius = shadowShapeRadius,
                            )
                        }
                    }

                    // 第 3 排：#+= (或 123) | 6 个常用标点（英文 5 个） | 退格（与 26 键 Shift/退格同宽对齐）
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        KeyButton(
                            text = if (secondaryPage) "123" else "#+=",
                            onClick = { secondaryPage = !secondaryPage },
                            backgroundColor = specialKeyBackgroundColor,
                            textColor = specialKeyTextColor,
                            fontSize = 14.5.sp,
                            modifier = Modifier.weight(1.5f).testTag("ios18-sym-page-toggle"),
                            onPress = { onKeyPressDown?.invoke("mode_change") },
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                        )
                        Row(modifier = Modifier.weight(7.0f).fillMaxHeight()) {
                            row3.forEach { sym ->
                                val label = Ios18SymbolPages.displayLabel(sym)
                                SwipeableKeyButton(
                                    text = label,
                                    onClick = { onCommitSymbol(sym) },
                                    backgroundColor = keyBackgroundColor,
                                    textColor = keyTextColor,
                                    modifier = Modifier.weight(1f).testTag("ios18-sym:$sym"),
                                    fontSize = 16.5.sp,
                                    onPress = { onKeyPressDown?.invoke(sym) },
                                    onSwipeStateChange = ::reportPress,
                                    shadowEnabled = shadowEnabled,
                                    shadowElevation = shadowElevation,
                                    shadowShapeRadius = shadowShapeRadius,
                                )
                            }
                        }
                        SwipeableIconKeyButton(
                            icon = rememberVectorPainter(Icons.AutoMirrored.Filled.Backspace),
                            onClick = { onKeyPress("delete") },
                            onLongClick = { onKeyPress("delete") },
                            backgroundColor = specialKeyBackgroundColor,
                            iconColor = specialKeyTextColor,
                            modifier = Modifier.weight(1.5f).testTag("ios18-sym-delete")
                                .semantics { contentDescription = "删除" },
                            swipeText = null,
                            onSwipe = { onKeyPress("clear_composition") },
                            onPress = { onKeyPressDown?.invoke("delete") },
                            followSymbolSwipeDirection = true,
                            upFeedback = KeyFlickFeedback.DELETE,
                            swipeUpLabel = "上滑清空",
                            downFeedback = KeyFlickFeedback.UNDO,
                            swipeDownLabel = "下滑撤回",
                            onSwipeUp = { onKeyPress("clear_all") },
                            onSwipeDown = { onKeyPress("undo_clear") },
                            distanceDelete = true,
                            onSwipeStateChange = ::reportPress,
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                        )
                    }

                    // 第 4 排：拼音/ABC | 表情 | 空格 | 搜索/换行/发送
                    Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                        KeyButton(
                            text = if (isAsciiMode) "ABC" else "拼音",
                            onClick = { onKeyPress("abc") },
                            backgroundColor = specialKeyBackgroundColor,
                            textColor = specialKeyTextColor,
                            fontSize = 14.5.sp,
                            modifier = Modifier.weight(1.25f).testTag("ios18-sym-return")
                                .semantics { contentDescription = "返回键盘" },
                            onPress = { onKeyPressDown?.invoke("abc") },
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                        )
                        IconKeyButton(
                            icon = rememberVectorPainter(Icons.Default.EmojiEmotions),
                            onClick = { onKeyPress("emoji") },
                            backgroundColor = specialKeyBackgroundColor,
                            iconColor = specialKeyTextColor,
                            contentDescription = "表情",
                            modifier = Modifier.weight(1.25f).testTag("ios18-sym-emoji"),
                            onPress = { onKeyPressDown?.invoke("emoji") },
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                        )
                        SpaceKeyButton(
                            onClick = { onKeyPress("space") },
                            backgroundColor = keyBackgroundColor,
                            textColor = keyTextColor,
                            modifier = Modifier.weight(5.0f),
                            onPress = { onKeyPressDown?.invoke("space") },
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                        )
                        ActionKeyButton(
                            text = enterKeyText,
                            onClick = { onKeyPress("enter") },
                            onLongClick = enterLongPressNewline(enterKeyText, onLongPressEnter),
                            backgroundColor = specialKeyBackgroundColor,
                            textColor = specialKeyTextColor,
                            modifier = Modifier.weight(2.5f).testTag("ios18-sym-enter"),
                            onPress = { onKeyPressDown?.invoke("enter") },
                            shadowEnabled = shadowEnabled,
                            shadowElevation = shadowElevation,
                            shadowShapeRadius = shadowShapeRadius,
                        )
                    }
                }
            }
        }
    }
}
