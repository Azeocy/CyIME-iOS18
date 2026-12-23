package com.kingzcheung.xime.ui.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.view.HapticFeedbackConstants
import android.view.inputmethod.InputMethodManager
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBackIos
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.SentimentSatisfiedAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.i18n.UiToast
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

enum class ChatPlaygroundMode(val displayName: String, val subtitle: String) {
    ASSISTANT("18小助手", "本地模拟陪聊"),
    FILE_HELPER("文件传输助手", "纯净自言自语"),
}

data class ChatPlaygroundMessage(
    val id: Long,
    val text: String,
    val fromMe: Boolean,
    val timestampMs: Long,
)

/**
 * 纯本地模拟聊天测试引擎（零网络依赖、可完整单测）：
 * - 管理初始欢迎语、时间戳分组规则、本地上下文回复与轻量持久化序列化。
 */
internal object ChatPlaygroundEngine {
    const val TIMESTAMP_GAP_MS = 3 * 60 * 1000L
    const val MAX_SAVED_MESSAGES = 80

    val QuickInsertSamples: List<Triple<String, String, String>> = listOf(
        Triple("长句测试", "测试连续拼音输入", "今天天气真不错，用 18输入法打字手感超级丝滑！"),
        Triple("中英混输", "测试中英切换", "刚刚升级了 iOS 18 风格键盘，Liquid Glass 效果太绝了"),
        Triple("数字符号", "测试 123 面板", "验证码 849206，记得在 18:30 前回复 @18小助手 #测试"),
        Triple("常用表情", "测试表情面板", "太顺手啦 😄🎉✨👍 晚上一起吃饭吗？"),
    )

    fun welcomeMessages(mode: ChatPlaygroundMode, nowMs: Long): List<ChatPlaygroundMessage> = when (mode) {
        ChatPlaygroundMode.ASSISTANT -> listOf(
            ChatPlaygroundMessage(
                id = nowMs,
                text = "你好！这里是 18输入法模拟聊天页，直接打字试试 26 键、九键和回车发送吧 ~",
                fromMe = false,
                timestampMs = nowMs,
            ),
        )
        ChatPlaygroundMode.FILE_HELPER -> listOf(
            ChatPlaygroundMessage(
                id = nowMs,
                text = "已切换到文件传输助手模式，只记录你发送的内容。长按任意气泡可复制或删除。",
                fromMe = false,
                timestampMs = nowMs,
            ),
        )
    }

    fun shouldShowTimestamp(previousMs: Long?, currentMs: Long): Boolean {
        if (previousMs == null) return true
        return currentMs - previousMs >= TIMESTAMP_GAP_MS
    }

    fun computeCharsPerMinute(charCount: Int, elapsedMs: Long): Int? {
        if (charCount < 2 || elapsedMs < 400L || elapsedMs > 120_000L) return null
        val cpm = (charCount * 60_000.0 / elapsedMs).roundToInt()
        return cpm.coerceIn(10, 480)
    }

    fun generateLocalReply(
        userText: String,
        charsPerMinute: Int? = null,
        turnCount: Int = 0,
    ): String {
        val trimmed = userText.trim()
        val lower = trimmed.lowercase(Locale.ROOT)
        val speedSuffix = if (charsPerMinute != null && trimmed.length >= 4) {
            "（刚刚输入约 $charsPerMinute 字/分）"
        } else {
            ""
        }

        return when {
            trimmed.any { it in listOf('早', '晚') } && (trimmed.contains("安") || trimmed.contains("上好")) ->
                "收到啦，祝你今天心情愉快！随时都可以来这里试打字 😊"
            lower.contains("你好") || lower.contains("hello") || lower == "hi" || trimmed.contains("在吗") || trimmed.contains("哈喽") ->
                "在的在的！你可以试试直接按右下角回车发送，或者长按地球图标在 26 键和九键间丝滑切换。"
            trimmed.contains("九键") || lower.contains("t9") ->
                "新版 iOS 18 原生九键字重更纤细耐看，打字时右侧还会自动切出「重输」键，顺手吗？"
            trimmed.contains("26") || trimmed.contains("全键") ->
                "26 键配水滴按压弹窗和默认 iOS 18 轻击音效，打长句节奏感特别舒服$speedSuffix"
            trimmed.contains("音效") || trimmed.contains("声音") || trimmed.contains("震动") ->
                "默认已经换成 iOS 18 风格四音组啦，普通键清脆、删除和回车更沉稳，去「按键效果」还能切换试听。"
            trimmed.contains("丝滑") || trimmed.contains("流畅") || trimmed.contains("好看") || trimmed.contains("不错") || trimmed.contains("棒") || trimmed.contains("好用") || trimmed.contains("舒服") ->
                "听到你觉得顺手太开心啦 ✨ 还可以长按任意气泡复制，测试一下剪贴板粘贴！$speedSuffix"
            trimmed.contains("删除") || trimmed.contains("退格") ->
                "现在打错字只需要按一下退格键就能直接删掉，长按退格也能连续快删哦。"
            trimmed.contains("语音") ->
                "点键盘右下角麦克风就能直接离线语音转文字，不需要联网也能识别。"
            trimmed.all { it.isDigit() || it in " +-.,:;!?@#¥%&*()[]{}~/" } && trimmed.any { it.isDigit() } ->
                "数字和符号识别很清晰 👍 123 面板长按删除键也可以连删，试试看！"
            trimmed.all { it.code < 128 } && trimmed.any { it.isLetter() } ->
                "Nice! 英文输入和大小写切换很干净，中英混输也不用频繁切键盘。"
            trimmed.length >= 16 ->
                "好长一段话！连续输入体验怎么样？$speedSuffix"
            trimmed.endsWith("?") || trimmed.endsWith("？") || trimmed.contains("吗") ->
                "当然可以！这里是纯本地模拟聊天环境，所有记录只留在你手机本地，随时放心测试。"
            else -> {
                val fallbacks = listOf(
                    "收到！「$trimmed」上屏很稳$speedSuffix",
                    "嗯嗯，打字手感看着很顺畅，再试一句带标点或表情的看看？😊",
                    "已收到消息，回车直接发送是不是和真微信一样顺手？$speedSuffix",
                    "没问题！点右上角「···」还可以切换成纯净的「文件传输助手」模式。",
                )
                fallbacks[turnCount.mod(fallbacks.size)]
            }
        }
    }

    fun serializeMessages(messages: List<ChatPlaygroundMessage>): String {
        return messages.takeLast(MAX_SAVED_MESSAGES).joinToString("\n") { msg ->
            val escaped = msg.text
                .replace("\\", "\\\\")
                .replace("\n", "\\n")
                .replace("\r", "")
                .replace("\t", "\\t")
            "${msg.id}\t${if (msg.fromMe) 1 else 0}\t${msg.timestampMs}\t$escaped"
        }
    }

    fun deserializeMessages(raw: String): List<ChatPlaygroundMessage> {
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence().mapNotNull { line ->
            val parts = line.split("\t", limit = 4)
            if (parts.size < 4) return@mapNotNull null
            val id = parts[0].toLongOrNull() ?: return@mapNotNull null
            val fromMe = parts[1] == "1"
            val ts = parts[2].toLongOrNull() ?: return@mapNotNull null
            val text = unescape(parts[3])
            ChatPlaygroundMessage(id = id, text = text, fromMe = fromMe, timestampMs = ts)
        }.toList()
    }

    private fun unescape(s: String): String {
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    'n' -> { out.append('\n'); i += 2; continue }
                    't' -> { out.append('\t'); i += 2; continue }
                    '\\' -> { out.append('\\'); i += 2; continue }
                }
            }
            out.append(ch)
            i++
        }
        return out.toString()
    }
}

private data class WeChatPalette(
    val dark: Boolean,
    val canvasBg: Color,
    val topBarBg: Color,
    val topBarDivider: Color,
    val bottomBarBg: Color,
    val bottomBarDivider: Color,
    val inputFieldBg: Color,
    val incomingBubbleBg: Color,
    val incomingText: Color,
    val outgoingBubbleBg: Color,
    val outgoingText: Color,
    val sendButtonBg: Color,
    val sendButtonText: Color,
    val titleText: Color,
    val secondaryText: Color,
    val timestampText: Color,
    val iconTint: Color,
    val drawerBg: Color,
    val drawerTileBg: Color,
)

@Composable
private fun rememberWeChatPalette(): WeChatPalette {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return remember(dark) {
        if (dark) {
            WeChatPalette(
                dark = true,
                canvasBg = Color(0xFF111111),
                topBarBg = Color(0xFF111111),
                topBarDivider = Color(0xFF222222),
                bottomBarBg = Color(0xFF1E1E1E),
                bottomBarDivider = Color(0xFF2B2B2B),
                inputFieldBg = Color(0xFF2C2C2C),
                incomingBubbleBg = Color(0xFF2C2C2C),
                incomingText = Color(0xFFEBEBEB),
                outgoingBubbleBg = Color(0xFF3EB575),
                outgoingText = Color(0xFF0A1710),
                sendButtonBg = Color(0xFF07C160),
                sendButtonText = Color(0xFFFFFFFF),
                titleText = Color(0xFFEBEBEB),
                secondaryText = Color(0xFF8C8C8C),
                timestampText = Color(0xFF737373),
                iconTint = Color(0xFFDCDCDC),
                drawerBg = Color(0xFF181818),
                drawerTileBg = Color(0xFF262626),
            )
        } else {
            WeChatPalette(
                dark = false,
                canvasBg = Color(0xFFEDEDED),
                topBarBg = Color(0xFFEDEDED),
                topBarDivider = Color(0xFFDADADA),
                bottomBarBg = Color(0xFFF7F7F7),
                bottomBarDivider = Color(0xFFE2E2E2),
                inputFieldBg = Color(0xFFFFFFFF),
                incomingBubbleBg = Color(0xFFFFFFFF),
                incomingText = Color(0xFF191919),
                outgoingBubbleBg = Color(0xFF95EC69),
                outgoingText = Color(0xFF111111),
                sendButtonBg = Color(0xFF07C160),
                sendButtonText = Color(0xFFFFFFFF),
                titleText = Color(0xFF191919),
                secondaryText = Color(0xFF7F7F7F),
                timestampText = Color(0xFF9B9B9B),
                iconTint = Color(0xFF191919),
                drawerBg = Color(0xFFF4F4F4),
                drawerTileBg = Color(0xFFFFFFFF),
            )
        }
    }
}

private const val CHAT_PREFS_NAME = "ime18_chat_playground"
private const val KEY_CHAT_MODE = "mode"
private const val KEY_SHOW_STATS = "show_stats"
private const val KEY_MESSAGES_PREFIX = "messages_"

private fun loadChatMode(context: Context): ChatPlaygroundMode {
    val prefs = context.getSharedPreferences(CHAT_PREFS_NAME, Context.MODE_PRIVATE)
    return if (prefs.getString(KEY_CHAT_MODE, null) == ChatPlaygroundMode.FILE_HELPER.name) {
        ChatPlaygroundMode.FILE_HELPER
    } else {
        ChatPlaygroundMode.ASSISTANT
    }
}

private fun saveChatMode(context: Context, mode: ChatPlaygroundMode) {
    context.getSharedPreferences(CHAT_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_CHAT_MODE, mode.name)
        .apply()
}

private fun loadShowStats(context: Context): Boolean =
    context.getSharedPreferences(CHAT_PREFS_NAME, Context.MODE_PRIVATE).getBoolean(KEY_SHOW_STATS, false)

private fun saveShowStats(context: Context, show: Boolean) {
    context.getSharedPreferences(CHAT_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_SHOW_STATS, show)
        .apply()
}

private fun loadChatMessages(context: Context, mode: ChatPlaygroundMode): List<ChatPlaygroundMessage> {
    val prefs = context.getSharedPreferences(CHAT_PREFS_NAME, Context.MODE_PRIVATE)
    val raw = prefs.getString(KEY_MESSAGES_PREFIX + mode.name, null)
    val restored = if (raw.isNullOrBlank()) emptyList() else ChatPlaygroundEngine.deserializeMessages(raw)
    return restored.ifEmpty { ChatPlaygroundEngine.welcomeMessages(mode, System.currentTimeMillis()) }
}

private fun saveChatMessages(context: Context, mode: ChatPlaygroundMode, messages: List<ChatPlaygroundMessage>) {
    context.getSharedPreferences(CHAT_PREFS_NAME, Context.MODE_PRIVATE)
        .edit()
        .putString(KEY_MESSAGES_PREFIX + mode.name, ChatPlaygroundEngine.serializeMessages(messages))
        .apply()
}

@Composable
fun ChatPlaygroundScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val weChat = rememberWeChatPalette()
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val inputFocusRequester = remember { FocusRequester() }
    val listState = rememberLazyListState()

    var mode by remember { mutableStateOf(loadChatMode(context)) }
    var showStats by remember { mutableStateOf(loadShowStats(context)) }
    var draft by remember { mutableStateOf("") }
    var draftStartedAtMs by remember { mutableLongStateOf(0L) }
    var lastCpm by remember { mutableStateOf<Int?>(null) }
    var peerTyping by remember { mutableStateOf(false) }
    var moreMenuExpanded by remember { mutableStateOf(false) }
    var quickDrawerOpen by remember { mutableStateOf(false) }
    var replyTurnCounter by remember { mutableIntStateOf(0) }

    val messages = remember {
        mutableStateListOf<ChatPlaygroundMessage>().apply {
            addAll(loadChatMessages(context, mode))
        }
    }

    val enterSendsMessage = remember { SettingsPreferences.isEnterSendsEnabled(context) }

    fun persistCurrent() {
        saveChatMessages(context, mode, messages.toList())
    }

    fun switchMode(target: ChatPlaygroundMode) {
        if (target == mode) return
        persistCurrent()
        mode = target
        saveChatMode(context, target)
        peerTyping = false
        messages.clear()
        messages.addAll(loadChatMessages(context, target))
    }

    fun clearChat() {
        peerTyping = false
        lastCpm = null
        messages.clear()
        messages.addAll(ChatPlaygroundEngine.welcomeMessages(mode, System.currentTimeMillis()))
        persistCurrent()
    }

    fun sendCurrentDraft() {
        val text = draft.trim()
        if (text.isEmpty()) return
        val now = System.currentTimeMillis()
        val cpm = if (draftStartedAtMs > 0L) {
            ChatPlaygroundEngine.computeCharsPerMinute(text.length, now - draftStartedAtMs)
        } else {
            null
        }
        if (cpm != null) lastCpm = cpm
        draft = ""
        draftStartedAtMs = 0L

        val nextId = (messages.lastOrNull()?.id ?: now).coerceAtLeast(now - 1L) + 1L
        messages.add(ChatPlaygroundMessage(id = nextId, text = text, fromMe = true, timestampMs = now))
        persistCurrent()
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)

        if (mode == ChatPlaygroundMode.ASSISTANT) {
            val activeMode = mode
            val turn = replyTurnCounter++
            scope.launch {
                peerTyping = true
                delay((380L + (text.length.coerceAtMost(20) * 14L)))
                if (mode != activeMode) return@launch
                val replyNow = System.currentTimeMillis()
                val replyId = (messages.lastOrNull()?.id ?: replyNow).coerceAtLeast(replyNow - 1L) + 1L
                val replyText = ChatPlaygroundEngine.generateLocalReply(text, cpm, turn)
                peerTyping = false
                messages.add(ChatPlaygroundMessage(id = replyId, text = replyText, fromMe = false, timestampMs = replyNow))
                persistCurrent()
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    val sentMessages = messages.count { it.fromMe }
    val sentChars = messages.filter { it.fromMe }.sumOf { it.text.length }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(weChat.canvasBg)
            .windowInsetsPadding(WindowInsets.navigationBars.union(WindowInsets.ime)),
    ) {
        // 微信原生顶栏
        WeChatTopBar(
            title = if (peerTyping) "对方正在输入..." else mode.displayName,
            weChat = weChat,
            moreMenuExpanded = moreMenuExpanded,
            onBack = onBack,
            onToggleMore = { moreMenuExpanded = !moreMenuExpanded },
            onDismissMore = { moreMenuExpanded = false },
            mode = mode,
            showStats = showStats,
            onSwitchMode = {
                moreMenuExpanded = false
                val next = if (mode == ChatPlaygroundMode.ASSISTANT) ChatPlaygroundMode.FILE_HELPER else ChatPlaygroundMode.ASSISTANT
                switchMode(next)
            },
            onToggleStats = {
                moreMenuExpanded = false
                showStats = !showStats
                saveShowStats(context, showStats)
            },
            onClearChat = {
                moreMenuExpanded = false
                clearChat()
            },
        )

        // 可选极简打字统计条
        AnimatedVisibility(
            visible = showStats,
            enter = expandVertically(tween(160)) + fadeIn(tween(140)),
            exit = shrinkVertically(tween(140)) + fadeOut(tween(110)),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(weChat.topBarBg)
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "已发 $sentMessages 条 · 共 $sentChars 字",
                    color = weChat.secondaryText,
                    fontSize = 12.sp,
                )
                Text(
                    text = lastCpm?.let { "最近速度 $it 字/分" } ?: "开始输入以统计速度",
                    color = Color(0xFF07C160),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                )
            }
        }

        // 聊天消息列表（点击空白收起键盘与快捷面板）
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) {
                    quickDrawerOpen = false
                    focusManager.clearFocus()
                    keyboardController?.hide()
                },
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            itemsIndexed(
                items = messages,
                key = { _, item -> item.id },
            ) { index, message ->
                val prevTs = messages.getOrNull(index - 1)?.timestampMs
                if (ChatPlaygroundEngine.shouldShowTimestamp(prevTs, message.timestampMs)) {
                    WeChatTimestampChip(
                        timestampMs = message.timestampMs,
                        color = weChat.timestampText,
                    )
                    Spacer(Modifier.height(10.dp))
                }
                WeChatMessageRow(
                    message = message,
                    mode = mode,
                    weChat = weChat,
                    onCopy = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("18输入法聊天", message.text))
                        UiToast.makeText(context, "已复制消息", Toast.LENGTH_SHORT).show()
                    },
                    onEditAgain = {
                        draft = message.text
                        draftStartedAtMs = System.currentTimeMillis()
                        quickDrawerOpen = false
                        runCatching { inputFocusRequester.requestFocus() }
                        keyboardController?.show()
                    },
                    onDelete = {
                        messages.removeAll { it.id == message.id }
                        persistCurrent()
                    },
                )
            }
        }

        // 微信原生底部输入栏
        WeChatInputBar(
            draft = draft,
            weChat = weChat,
            focusRequester = inputFocusRequester,
            quickDrawerOpen = quickDrawerOpen,
            onDraftChange = { next ->
                if (draft.isEmpty() && next.isNotEmpty()) {
                    draftStartedAtMs = System.currentTimeMillis()
                } else if (next.isEmpty()) {
                    draftStartedAtMs = 0L
                }
                // 兼容部分键盘通过换行符触发发送
                if (enterSendsMessage && next.length == draft.length + 1 && next.endsWith("\n")) {
                    sendCurrentDraft()
                } else {
                    draft = next
                }
            },
            onSend = { sendCurrentDraft() },
            onToggleKeyboardOrQuick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                if (quickDrawerOpen) {
                    quickDrawerOpen = false
                    runCatching { inputFocusRequester.requestFocus() }
                    keyboardController?.show()
                } else {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    quickDrawerOpen = true
                }
            },
            onFocusInput = {
                quickDrawerOpen = false
            },
        )

        // 微信风「+」快捷测试功能面板
        AnimatedVisibility(
            visible = quickDrawerOpen,
            enter = expandVertically(tween(180)) + fadeIn(tween(150)),
            exit = shrinkVertically(tween(150)) + fadeOut(tween(120)),
        ) {
            WeChatQuickToolsDrawer(
                mode = mode,
                showStats = showStats,
                weChat = weChat,
                onSwitchMode = {
                    val next = if (mode == ChatPlaygroundMode.ASSISTANT) ChatPlaygroundMode.FILE_HELPER else ChatPlaygroundMode.ASSISTANT
                    switchMode(next)
                },
                onToggleStats = {
                    showStats = !showStats
                    saveShowStats(context, showStats)
                },
                onClearChat = { clearChat() },
                onSwitchIme = {
                    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                    imm.showInputMethodPicker()
                },
                onInsertSample = { sample ->
                    draft = sample
                    draftStartedAtMs = System.currentTimeMillis()
                    quickDrawerOpen = false
                    runCatching { inputFocusRequester.requestFocus() }
                    keyboardController?.show()
                },
            )
        }
    }
}

@Composable
private fun WeChatTopBar(
    title: String,
    weChat: WeChatPalette,
    moreMenuExpanded: Boolean,
    onBack: () -> Unit,
    onToggleMore: () -> Unit,
    onDismissMore: () -> Unit,
    mode: ChatPlaygroundMode,
    showStats: Boolean,
    onSwitchMode: () -> Unit,
    onToggleStats: () -> Unit,
    onClearChat: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(weChat.topBarBg)
            .statusBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 6.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBackIos,
                    contentDescription = "返回",
                    tint = weChat.iconTint,
                    modifier = Modifier.size(19.dp).padding(start = 4.dp),
                )
            }

            AnimatedContent(
                targetState = title,
                transitionSpec = { fadeIn(tween(120)) togetherWith fadeOut(tween(90)) },
                modifier = Modifier.align(Alignment.Center),
                label = "wechatTopTitle",
            ) { currentTitle ->
                Text(
                    text = currentTitle,
                    color = weChat.titleText,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(modifier = Modifier.align(Alignment.CenterEnd)) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleMore),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MoreHoriz,
                        contentDescription = "更多选项",
                        tint = weChat.iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }
                DropdownMenu(
                    expanded = moreMenuExpanded,
                    onDismissRequest = onDismissMore,
                ) {
                    DropdownMenuItem(
                        text = {
                            Text(
                                if (mode == ChatPlaygroundMode.ASSISTANT) "切至「文件传输助手」" else "切至「18小助手」陪聊",
                            )
                        },
                        leadingIcon = { Icon(Icons.Rounded.SwapHoriz, contentDescription = null) },
                        onClick = onSwitchMode,
                    )
                    DropdownMenuItem(
                        text = { Text(if (showStats) "隐藏打字统计条" else "显示打字统计条") },
                        leadingIcon = { Icon(Icons.Rounded.Speed, contentDescription = null) },
                        onClick = onToggleStats,
                    )
                    DropdownMenuItem(
                        text = { Text("清空聊天记录") },
                        leadingIcon = { Icon(Icons.Rounded.DeleteOutline, contentDescription = null) },
                        onClick = onClearChat,
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = weChat.topBarDivider)
    }
}

@Composable
private fun WeChatTimestampChip(
    timestampMs: Long,
    color: Color,
) {
    val label = remember(timestampMs) {
        SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(timestampMs))
    }
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Normal,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WeChatMessageRow(
    message: ChatPlaygroundMessage,
    mode: ChatPlaygroundMode,
    weChat: WeChatPalette,
    onCopy: () -> Unit,
    onEditAgain: () -> Unit,
    onDelete: () -> Unit,
) {
    val view = LocalView.current
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (message.fromMe) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top,
    ) {
        if (!message.fromMe) {
            WeChatAvatar(fromMe = false, mode = mode)
            Spacer(Modifier.width(5.dp))
        }

        Box {
            Row(verticalAlignment = Alignment.Top) {
                if (!message.fromMe) {
                    WeChatBubbleTail(
                        color = weChat.incomingBubbleBg,
                        pointsRight = false,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .widthIn(min = 38.dp, max = 264.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (message.fromMe) weChat.outgoingBubbleBg else weChat.incomingBubbleBg)
                        .combinedClickable(
                            onClick = {},
                            onLongClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                menuOpen = true
                            },
                        )
                        .padding(horizontal = 12.dp, vertical = 9.5.dp),
                ) {
                    Text(
                        text = message.text,
                        color = if (message.fromMe) weChat.outgoingText else weChat.incomingText,
                        fontSize = 15.5.sp,
                        lineHeight = 22.sp,
                    )
                }

                if (message.fromMe) {
                    WeChatBubbleTail(
                        color = weChat.outgoingBubbleBg,
                        pointsRight = true,
                        modifier = Modifier.padding(top = 14.dp),
                    )
                }
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
            ) {
                DropdownMenuItem(
                    text = { Text("复制") },
                    onClick = {
                        menuOpen = false
                        onCopy()
                    },
                )
                DropdownMenuItem(
                    text = { Text("重新编辑") },
                    onClick = {
                        menuOpen = false
                        onEditAgain()
                    },
                )
                DropdownMenuItem(
                    text = { Text("删除") },
                    onClick = {
                        menuOpen = false
                        onDelete()
                    },
                )
            }
        }

        if (message.fromMe) {
            Spacer(Modifier.width(5.dp))
            WeChatAvatar(fromMe = true, mode = mode)
        }
    }
}

@Composable
private fun WeChatBubbleTail(
    color: Color,
    pointsRight: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(width = 6.dp, height = 11.dp)) {
        val path = Path().apply {
            if (pointsRight) {
                moveTo(0f, 0f)
                lineTo(size.width, size.height * 0.5f)
                lineTo(0f, size.height)
            } else {
                moveTo(size.width, 0f)
                lineTo(0f, size.height * 0.5f)
                lineTo(size.width, size.height)
            }
            close()
        }
        drawPath(path = path, color = color)
    }
}

@Composable
private fun WeChatAvatar(
    fromMe: Boolean,
    mode: ChatPlaygroundMode,
) {
    val shape = RoundedCornerShape(7.dp)
    when {
        fromMe -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color(0xFF4D94FF), Color(0xFF2874F0)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = "我",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
            }
        }
        mode == ChatPlaygroundMode.FILE_HELPER -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color(0xFF1CC66E), Color(0xFF07A853)))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Rounded.FolderShared,
                    contentDescription = "文件传输助手",
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        else -> {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(shape)
                    .background(Brush.linearGradient(listOf(Color(0xFF3385FF), Color(0xFF1760E5)))),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "18",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun WeChatInputBar(
    draft: String,
    weChat: WeChatPalette,
    focusRequester: FocusRequester,
    quickDrawerOpen: Boolean,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onToggleKeyboardOrQuick: () -> Unit,
    onFocusInput: () -> Unit,
) {
    val hasText = draft.isNotBlank()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(weChat.bottomBarBg),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = weChat.bottomBarDivider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // 左侧微信风圆形图标（切换快捷测试语 / 呼出键盘）
            Box(
                modifier = Modifier
                    .padding(bottom = 4.dp)
                    .size(30.dp)
                    .clip(CircleShape)
                    .border(1.4.dp, weChat.iconTint.copy(alpha = 0.78f), CircleShape)
                    .clickable(onClick = onToggleKeyboardOrQuick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (quickDrawerOpen) Icons.Rounded.Keyboard else Icons.Rounded.AutoAwesome,
                    contentDescription = if (quickDrawerOpen) "切回键盘" else "快捷测试",
                    tint = weChat.iconTint.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp),
                )
            }

            // 中间圆角输入框（配置 ImeAction.Send，直接响应 18输入法回车发送键）
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp, max = 108.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(weChat.inputFieldBg)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        onFocusInput()
                        runCatching { focusRequester.requestFocus() }
                    }
                    .padding(horizontal = 11.dp, vertical = 9.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (draft.isEmpty()) {
                    Text(
                        text = "发消息测试输入法...",
                        color = weChat.secondaryText.copy(alpha = 0.75f),
                        fontSize = 15.sp,
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = {
                        onFocusInput()
                        onDraftChange(it)
                    },
                    textStyle = TextStyle(
                        color = weChat.titleText,
                        fontSize = 15.5.sp,
                        lineHeight = 21.sp,
                    ),
                    cursorBrush = SolidColor(Color(0xFF07C160)),
                    maxLines = 4,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Send,
                    ),
                    keyboardActions = KeyboardActions(
                        onSend = { onSend() },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .onFocusChanged { if (it.isFocused) onFocusInput() },
                )
            }

            // 右侧：有文字时丝滑切出微信绿色「发送」按钮，无文字时显示「+」图标
            AnimatedContent(
                targetState = hasText,
                transitionSpec = {
                    (fadeIn(tween(120)) + scaleIn(tween(140), initialScale = 0.88f)) togetherWith
                        (fadeOut(tween(90)) + scaleOut(tween(110), targetScale = 0.88f))
                },
                label = "wechatSendOrPlus",
            ) { showSend ->
                if (showSend) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 2.dp)
                            .height(34.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(weChat.sendButtonBg)
                            .clickable(onClick = onSend)
                            .padding(horizontal = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "发送",
                            color = weChat.sendButtonText,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 4.dp)
                            .size(30.dp)
                            .clip(CircleShape)
                            .border(1.4.dp, weChat.iconTint.copy(alpha = 0.78f), CircleShape)
                            .clickable(onClick = onToggleKeyboardOrQuick),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "快捷功能",
                            tint = weChat.iconTint.copy(alpha = 0.85f),
                            modifier = Modifier.size(19.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WeChatQuickToolsDrawer(
    mode: ChatPlaygroundMode,
    showStats: Boolean,
    weChat: WeChatPalette,
    onSwitchMode: () -> Unit,
    onToggleStats: () -> Unit,
    onClearChat: () -> Unit,
    onSwitchIme: () -> Unit,
    onInsertSample: (String) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(weChat.drawerBg)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HorizontalDivider(thickness = 0.5.dp, color = weChat.bottomBarDivider)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            WeChatDrawerTile(
                icon = Icons.Rounded.SwapHoriz,
                label = if (mode == ChatPlaygroundMode.ASSISTANT) "文件助手" else "18小助手",
                weChat = weChat,
                onClick = onSwitchMode,
            )
            WeChatDrawerTile(
                icon = Icons.Rounded.Speed,
                label = if (showStats) "隐藏统计" else "打字统计",
                weChat = weChat,
                onClick = onToggleStats,
            )
            WeChatDrawerTile(
                icon = Icons.Rounded.Keyboard,
                label = "切换键盘",
                weChat = weChat,
                onClick = onSwitchIme,
            )
            WeChatDrawerTile(
                icon = Icons.Rounded.DeleteOutline,
                label = "清空记录",
                weChat = weChat,
                onClick = onClearChat,
            )
        }

        val sampleIcons = listOf(
            Icons.Rounded.TextFields,
            Icons.Rounded.Translate,
            Icons.Rounded.Tag,
            Icons.Rounded.SentimentSatisfiedAlt,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            ChatPlaygroundEngine.QuickInsertSamples.forEachIndexed { idx, (label, _, content) ->
                WeChatDrawerTile(
                    icon = sampleIcons[idx],
                    label = label,
                    weChat = weChat,
                    onClick = { onInsertSample(content) },
                )
            }
        }
    }
}

@Composable
private fun WeChatDrawerTile(
    icon: ImageVector,
    label: String,
    weChat: WeChatPalette,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(72.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(weChat.drawerTileBg),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = weChat.iconTint.copy(alpha = 0.85f),
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            color = weChat.secondaryText,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
