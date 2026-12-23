package com.kingzcheung.xime.service

/**
 * CyIME 写进输入框的组合区（拼音编码回显 / 语音临时文本）。Android 不能查询宿主的组合状态，
 * 由写入点登记；拼音会同时记下文字，宿主重启输入后框架把组合区定格成普通文字时用来核对。
 */
internal class InlineCompositionTracker {
    var active = false
        private set
    /** 最近一次写入的拼音编码；语音临时文本不记文字（null）。 */
    var text: String? = null
        private set

    /** Offset in the last composing text. Ordinary setComposingText(..., 1) puts it at the end. */
    var caret = 0
        private set
    /** 最近一次向宿主写入组合文本的单调时钟毫秒数（用于识别快打时的宿主延迟回执）。 */
    var lastShownUptimeMs: Long = 0L
        private set

    fun shown(text: String?, nowUptimeMs: Long = 0L) {
        if (!active) start = anchor
        active = true; this.text = text; caret = text?.length ?: 0
        if (nowUptimeMs > 0L) lastShownUptimeMs = nowUptimeMs
    }
    fun moveCaret(offset: Int) { caret = offset }

    /** 编码在输入框里的起点（宿主报来的组合区起点，或开始打拼音前宿主报来的光标）；不知道是 -1。 */
    var start = -1
        private set
    /** 还没打拼音时宿主最近报来的折叠光标：下一段编码从这里开始写。 */
    private var anchor = -1
    private var hostReportedSpan = false
    /** 宿主报过的组合区起点；只知道开打前的光标、没报过组合区时为 -1。 */
    val reportedStart: Int get() = if (hostReportedSpan) start else -1

    /**
     * onUpdateSelection（和新输入框的初始选区）：记下编码起点。宿主换了整段文字（setText）后光标常被放回开头，
     * 光标处找不到编码，要靠起点找回；上屏、清空后起点作废，等宿主重新报光标。
     */
    fun selectionReported(selStart: Int, selEnd: Int, candidatesStart: Int, candidatesEnd: Int) {
        if (active) {
            val codeLen = text?.length ?: 0
            if (codeLen > 0 && candidatesStart >= 0 && candidatesEnd > candidatesStart) {
                val spanLen = candidatesEnd - candidatesStart
                // 快打时宿主异步回执的 candidatesEnd 可能比主线程刚写入的拼音短 1~2 个字母；
                // 仍应尽早锁定组合区起点 start 并标记 hostReportedSpan，确保后续宿主意外丢 span 时可及时修复。
                if (spanLen == codeLen || start < 0 || candidatesStart == start) {
                    start = candidatesStart
                    hostReportedSpan = true
                }
            }
        } else anchor = if (selStart >= 0 && selStart == selEnd && (candidatesStart < 0 || candidatesStart == candidatesEnd)) selStart else -1
    }
    fun hostCaret(start: Int, end: Int, selection: Int, selectionEnd: Int): Int? {
        val code = text ?: return null
        if (start < 0 || end - start != code.length || selection != selectionEnd || selection !in start..end) return null
        return (selection - start).takeIf { it != caret }
    }
    /** A host can finish composing when a selection handle is touched without restarting input. */
    fun takeLostSpan(selection: Int, end: Int, candidatesStart: Int, candidatesEnd: Int): DetachedComposition? {
        val code = text ?: return null
        if (!hostReportedSpan || candidatesStart != -1 || candidatesEnd != -1) return null
        hostReportedSpan = false
        if (selection != end || selection !in start..(start + code.length)) return null
        return DetachedComposition(start, start + code.length)
    }

    fun ended() { active = false; text = null; start = -1; anchor = -1; hostReportedSpan = false; lastShownUptimeMs = 0L }

    /** 新输入框里找到了宿主带过来的编码（[InlineHandoff]），已重新标成组合区：从 [start] 起接着记。 */
    fun adopted(text: String, start: Int, nowUptimeMs: Long = 0L) {
        active = true; this.text = text; caret = text.length; this.start = start; anchor = -1; hostReportedSpan = false
        if (nowUptimeMs > 0L) lastShownUptimeMs = nowUptimeMs
    }

    /** 新的输入连接开始：旧组合区已不可再用，返回其拼音文字供核对。 */
    fun detach(): String? = text.takeIf { active }.also { ended() }
}

internal data class DetachedComposition(val start: Int, val end: Int)

/**
 * 编码显示在输入框时，长按空格挪编码里的光标，宿主里该放到的位置。先拿宿主文字（[content] 从 [contentStart] 起，
 * 选区 [selStart]..[selEnd] 相对 [content]）核对编码在哪；有的宿主取不到文字、给的是旧文字，或上次放光标没照做，
 * 核对不上就用宿主报过的组合区起点 [reportedStart]（用户 11-18：「拼音显示在输入框的时候无法移动，但是候选词是跟着移动而变化的」）。
 * 两样都没有返回 null，不往编码外面放。
 */
internal fun inlineCaretPosition(
    code: String, trackedCaret: Int, offset: Int,
    content: CharSequence?, contentStart: Int, selStart: Int, selEnd: Int, reportedStart: Int,
): Int? {
    if (offset !in 0..code.length) return null
    if (content != null && contentStart >= 0 && selStart in 0..content.length && selStart == selEnd) {
        val start = selStart - trackedCaret
        if (start >= 0 && start + code.length <= content.length &&
            content.subSequence(start, start + code.length).toString() == code) return contentStart + start + offset
    }
    return if (reportedStart >= 0) reportedStart + offset else null
}

/**
 * 宿主重启输入后，在光标处找回被定格的拼音编码。光标必须是折叠的，且光标前后的文字
 * 恰好能拼回原编码（允许宿主把光标放在编码中间）；拼法不唯一或对不上时返回 null，不碰任何文字。
 */
internal fun locateDetachedComposition(
    text: String?, selStart: Int, selEnd: Int, before: CharSequence?, after: CharSequence?,
): DetachedComposition? {
    if (text.isNullOrEmpty() || selStart < 0 || selStart != selEnd || before == null || after == null) return null
    val split = (0..text.length).filter { k ->
        before.endsWith(text.substring(0, k)) && after.startsWith(text.substring(k))
    }.singleOrNull() ?: return null
    val start = selStart - split
    return if (start < 0) null else DetachedComposition(start, start + text.length)
}

/**
 * 宿主整段换掉文字（setText）后光标常被放回开头，[locateDetachedComposition] 在光标处找不到编码。
 * 这时看编码起点 [start]：那里的文字（[content] 从 [contentStart] 起）正好是原编码才算找到。
 */
internal fun locateFrozenCompositionAt(
    text: String?, start: Int, content: CharSequence?, contentStart: Int,
): DetachedComposition? {
    if (text.isNullOrEmpty() || start < 0 || content == null || contentStart < 0) return null
    val local = start - contentStart
    if (local < 0 || local + text.length > content.length) return null
    return if (content.subSequence(local, local + text.length).toString() == text)
        DetachedComposition(start, start + text.length) else null
}

/**
 * 宿主重启同一个输入框后找回还要接着打的编码。
 * - 先在已知起点 [start] 核对宿主全文（[extracted]）；
 * - 若宿主（如美团商家 MRN / WebView）不返回 extracted 或位置略有漂移，回退到光标前后精确匹配；
 * - 若仍未命中，再尝试兼容宿主剥离拼音分隔符（' / 空格）后的匹配或快打回滚的前缀匹配。
 */
internal fun locateResumableComposition(
    text: String?, selStart: Int, selEnd: Int, before: CharSequence?, after: CharSequence?,
    start: Int, extracted: () -> Pair<CharSequence?, Int>?,
): DetachedComposition? {
    if (text.isNullOrEmpty()) return null
    if (start >= 0) {
        extracted()?.let { (content, contentStart) ->
            locateFrozenCompositionAt(text, start, content, contentStart)?.let { return it }
        }
    }
    locateDetachedComposition(text, selStart, selEnd, before, after)?.let { return it }
    return locateNormalizedOrPrefixComposition(text, selStart, selEnd, before, after)
}

/**
 * 兜底匹配：部分混合容器（React Native / WebView / 受控 EditText）在快打重启输入时，
 * 可能把拼音中的分隔符（' 或空格）去掉，或回滚成刚输入的前缀（少 1~2 个字母）。
 * 仅在折叠光标紧邻末尾（after 为空或不含字母）且光标前明确以该拼音/前缀结尾时才命中。
 */
internal fun locateNormalizedOrPrefixComposition(
    text: String?, selStart: Int, selEnd: Int, before: CharSequence?, after: CharSequence?,
): DetachedComposition? {
    if (text.isNullOrEmpty() || selStart <= 0 || selStart != selEnd || before.isNullOrEmpty()) return null
    val compact = text.filter { it != '\'' && it != ' ' }
    if (compact.isEmpty()) return null
    // 1) 分隔符被宿主剥离（如 wo'de -> wode）
    if (compact != text && before.endsWith(compact)) {
        val start = selStart - compact.length
        if (start >= 0) return DetachedComposition(start, selStart)
    }
    // 2) 快打时宿主回滚了末尾 1~2 个字母（如写了 ni'hao，宿主框里还是 ni'ha 或 niha）
    val maxDrop = minOf(2, text.length - 1)
    for (drop in 1..maxDrop) {
        val rawPrefix = text.dropLast(drop).trimEnd('\'', ' ')
        if (rawPrefix.isNotEmpty() && before.endsWith(rawPrefix)) {
            val start = selStart - rawPrefix.length
            if (start >= 0) return DetachedComposition(start, selStart)
        }
    }
    val maxCompactDrop = minOf(2, compact.length - 1)
    for (drop in 1..maxCompactDrop) {
        val compactPrefix = compact.dropLast(drop)
        if (compactPrefix.isNotEmpty() && before.endsWith(compactPrefix)) {
            val start = selStart - compactPrefix.length
            if (start >= 0) return DetachedComposition(start, selStart)
        }
    }
    return null
}

/**
 * 宿主报来的组合区还在（[candidatesStart] < [candidatesEnd]），选区却整个或部分落在它外面：
 * 用户把光标点到了编码以外。光标在编码两头（紧挨着）仍算在里面。
 */
internal fun inlineCaretOutsideSpan(selStart: Int, selEnd: Int, candidatesStart: Int, candidatesEnd: Int): Boolean {
    if (selStart < 0 || selEnd < 0 || candidatesStart < 0 || candidatesEnd <= candidatesStart) return false
    val from = minOf(selStart, selEnd)
    val to = maxOf(selStart, selEnd)
    return from < candidatesStart || to > candidatesEnd
}

/**
 * 精准判定光标是否真的离开了当前组合区（排除美团商家等 RN/WebView 输入框快打时的延迟回执误判）：
 * - 按键队列仍有未处理按键时绝不误断；
 * - 若已知组合区起点 [trackedStart]，且当前选区仍落在 [trackedStart .. trackedStart + trackedTextLength] 内，
 *   说明只是宿主回传的 candidatesEnd 滞后于刚写入的最新拼音长度；
 * - 若宿主报出的组合区长度与当前拼音长度不一致，且距离最近一次 setComposingText < 240ms，视为快打异步抖动忽略。
 */
internal fun inlineCaretTrulyLeftComposition(
    selStart: Int,
    selEnd: Int,
    candidatesStart: Int,
    candidatesEnd: Int,
    trackedStart: Int,
    trackedTextLength: Int,
    keysQueued: Boolean,
    msSinceLastWrite: Long,
): Boolean {
    if (keysQueued || trackedTextLength <= 0) return false
    if (!inlineCaretOutsideSpan(selStart, selEnd, candidatesStart, candidatesEnd)) return false
    val from = minOf(selStart, selEnd)
    val to = maxOf(selStart, selEnd)
    if (trackedStart >= 0 && from >= trackedStart && to <= trackedStart + trackedTextLength) {
        return false
    }
    val reportedSpanLen = candidatesEnd - candidatesStart
    if (reportedSpanLen != trackedTextLength && msSinceLastWrite in 0L until 240L) {
        return false
    }
    return true
}

/** 宿主重启同一个输入框时，正在打的东西怎么接着用（见 XimeInputMethodService.resumeCompositionAfterRestart）。 */
internal enum class RestartResume {
    /** 照新框重启：拼音、候选和已排队的键都作废。 */
    NONE,
    /** 编码写在输入框里：找回被定格的编码，重新标成组合区。 */
    ADOPT_INLINE,
    /** 框里没有我们写的编码：拼音、候选和已排队的键都不动，接着打。 */
    KEEP,
}

/**
 * 编码显示在候选栏（默认）时框里没有编码，宿主重启（QQ、B 站评论框上屏后重设文字）以前照样清空拼音、作废已按下还在排队的键，
 * 快打时上屏后紧跟的一两个字母就没了（11-25「打字漏字」）。九键同一条队列，一并保住。
 * [composing]：拼音或九键数字还没上屏；[keysQueued]：已按下的键还在排队。
 * [caretContinues]：重启后光标还在原处或在文字末尾；宿主把光标挪走（B 站评论框写满一行时放回开头）就照原来的流程重启，
 * 不把字上屏到别处。
 */
internal fun restartResume(
    inputBox: Boolean, inlineActive: Boolean, inlineText: String?, composing: Boolean, keysQueued: Boolean,
    caretContinues: Boolean = true,
): RestartResume = when {
    inputBox && inlineActive -> if (composing && !inlineText.isNullOrEmpty()) RestartResume.ADOPT_INLINE else RestartResume.NONE
    !caretContinues -> RestartResume.NONE
    composing && !inputBox -> RestartResume.KEEP
    keysQueued -> RestartResume.KEEP
    else -> RestartResume.NONE
}
