package com.kingzcheung.xime.ui.settings

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import com.kingzcheung.xime.ui.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * 设置搜索的一条索引：[title] 是页面上的原名，[path] 是去那里的路径，[target] 是导航路由，
 * [keywords] 放说明里的词和用户可能用的说法（如“长按”找到九键拂动）。新增设置时在这里补一条。
 * 点开后目标页上标着 [anchor] 的那一项滚到可见处并渐变高亮一次；那一项此刻不显示时（如按键音关着时的音量）
 * 退而高亮 [section] 那一组。[anchor] 为 null 的是整页，只打开页面。
 */
internal data class SettingsSearchEntry(
    val title: String,
    val path: String,
    val target: String,
    val keywords: String = "",
    val anchor: String? = title,
    val section: String? = null,
)

/** 字幕插件的那一页（字幕的设置都在这里）。 */
internal val CAPTION_PLUGIN_TARGET = "${SettingsRoutes.PluginSettings}/${com.kingzcheung.xime.ui.caption.CaptionPlugin.ID}"

/**
 * 字幕插件没装（或停用）时，字幕的几项设置不列出来（点进去是空页），换成一条「字幕」去插件市场装；装着就照常（11-05）。
 */
internal fun withCaptionPluginState(results: List<SettingsSearchEntry>, captionActive: Boolean): List<SettingsSearchEntry> {
    if (captionActive) return results
    val at = results.indexOfFirst { it.target == CAPTION_PLUGIN_TARGET }
    if (at < 0) return results
    val rest = results.filter { it.target != CAPTION_PLUGIN_TARGET }.toMutableList()
    rest.add(at.coerceAtMost(rest.size), SettingsSearchEntry("字幕", "系统 › 扩展 › 插件市场", SettingsRoutes.MarketPlugins,
        "字幕 插件", anchor = null))
    return rest
}

/** 只对日语有用的设置项：没开日语时页面上不显示，搜索也不列（用户 11-22）。 */
internal val JAPANESE_ONLY_SEARCH_TITLES = setOf(
    "长音键", "假名方向提示", "拂动与假名提示",
    "日语输入", "假名输入直出", "假名直出默认片假名",
    "日语手写笔顺容错识别", "日语手写单字查字模式", "日语手写显示汉字读音",
    "日语候选显示读音", "日语词典查词",
)

internal fun withJapaneseState(results: List<SettingsSearchEntry>, japaneseOn: Boolean): List<SettingsSearchEntry> =
    if (japaneseOn) results else results.filterNot { it.title in JAPANESE_ONLY_SEARCH_TITLES }

/** 布局编辑器是独立的 Activity，不在设置的导航图里。 */
internal const val SEARCH_TARGET_CUSTOM_LAYOUT = "activity:custom_layout"
/** 「自定义按键」页（原「按键符号」，在布局编辑那个 Activity 里）；12-04 角标的输入方式和显示也搬进这一页。 */
internal const val SEARCH_TARGET_KEY_EDITOR = "activity:key_editor"
internal const val SEARCH_TARGET_KEY_EDITOR_T9 = "${SEARCH_TARGET_KEY_EDITOR_PREFIX}t9"

private fun layoutPage(page: String) = "${SettingsRoutes.LayoutDisplay}?page=$page"

internal val SettingsSearchIndex: List<SettingsSearchEntry> = run {
    val input = "输入"
    val look = "外观"
    val smart = "智能"
    val system = "系统"
    val languages = "$input › 语言与方案"
    val chinesePath = "$languages › 中文输入"
    val englishPath = "$languages › 英文输入"
    val chinese = SettingsRoutes.ChineseInput
    val english = SettingsRoutes.EnglishInput
    val layouts = "$input › 键盘布局"
    val qwertyPath = "$layouts › 26 键"
    val ninePath = "$layouts › 九键"
    val gestures = "$input › 按键与手势"
    val theme = "$look › 主题与外观"
    val candidates = "$look › 候选词"
    val effect = "$look › 按键效果"
    val dictionary = "$smart › 词库"
    val prediction = "$smart › 智能联想"
    val speech = "$smart › 语音转文本"
    val clipboard = "$system › 剪贴板"
    val other = "$system › 其他设置"
    val backup = "$other › 备份与恢复"
    val performance = "$other › 性能与省电"
    val about = "$system › 关于 18输入法"
    val qwerty = LayoutInputCategory.Qwerty.route
    val nine = LayoutInputCategory.Nine.route
    val layoutIndex = SettingsRoutes.LayoutDisplay
    val gesturePage = layoutPage("gestures")
    val candidatePage = layoutPage("candidates")
    fun page(title: String, path: String, target: String, keywords: String) =
        SettingsSearchEntry(title, path, target, keywords, anchor = null)
    listOf(
        // 首页入口（整页）
        page("语言与方案", input, "languages", "语言 输入方案 键盘布局 切换方式 九键 26键 语言管理 中文 英文 拼音"),
        page("键盘布局", input, layoutIndex, "布局 26键 九键 布局与显示 回车发送 键盘尺寸"),
        page("按键与手势", input, gesturePage, "手势 角标 光标 空格 长按 上滑 下滑 滑动 删除键"),
        page("按键技巧", gestures, layoutPage("key_tips"), "技巧 说明 教程 帮助 Shift Ctrl 大写 锁定 快捷键 复制 粘贴"),
        page("主题与外观", look, SettingsRoutes.Theme, "主题 皮肤 颜色 配色 深色 浅色 夜间 玻璃 背景 外观 视觉样式 定制"),
        page("候选词", look, candidatePage, "候选 候选栏 字号 候选注释 每页候选数"),
        page("按键效果", look, SettingsRoutes.KeyEffect, "按键音 声音 音效 振动 震动 反馈 发光 动画 炫光"),
        page("词库", smart, SettingsRoutes.Dictionary, "我的短语 导入的词库 分类词库 删掉的候选 查词 个人词库 用户词 自定义短语 词典 词库管理 导入词库"),
        page("智能联想", smart, SettingsRoutes.SmartPrediction, "中文联想 英文联想 中英文联想 分开 预测 个人学习 下一个词"),
        page("语音转文本", smart, SettingsRoutes.SpeechToText, "语音 识别 麦克风 说话 听写 在线 本地 语音输入 开关 离线语音"),
        page("剪贴板", system, SettingsRoutes.ClipboardPanel, "剪贴板 剪贴板面板 设置 面板 验证码 短信 复制"),
        page("其他设置", system, SettingsRoutes.Other, "其他 更多 备份 性能 省电 界面语言 显示语言 Language"),
        SettingsSearchEntry("界面语言", other, SettingsRoutes.Other, "界面语言 显示语言 语言 中文 英文 English Language 设置语言 菜单语言"),
        page("备份与恢复", other, SettingsRoutes.Backup, "备份 恢复 导出 导入 本地备份 换机 迁移"),
        page("WebDAV 同步与备份", backup, SettingsRoutes.WebDav, "WebDAV 坚果云 网盘 云端 云备份 云同步 上传备份 Nextcloud 群晖"),
        SettingsSearchEntry("云端备份包含剪贴板历史", "$backup › WebDAV 同步与备份", SettingsRoutes.WebDav, "包含剪贴板历史 剪贴板 历史 云端备份 WebDAV 没固定 记录", anchor = "包含剪贴板历史", section = "云端备份"),
        page("性能与省电", other, SettingsRoutes.Performance, "性能 省电 内存 卡顿 高配 中配 低配 自动 动效 炫光 语音常驻 释放 SenseVoice Paraformer"),
        page("关于 18输入法", system, SettingsRoutes.About, "版本 开发者 联系 许可 检查更新 最新版本 源代码 更新内容 18输入法"),
        // 输入 › 语言与方案
        SettingsSearchEntry("语言键切换方式", languages, "languages", "语言键 切换语言 中英切换 循环切换 指定语言 英文 地球键 点按语言键"),
        SettingsSearchEntry("繁体输出", chinesePath, chinese, "繁体 繁體 正体 简繁 简繁切换 简体 台湾 转换 注音简体 注音繁体 注音转简体 大千 ㄅㄆㄇ"),
        SettingsSearchEntry("全拼长句备选", chinesePath, chinese, "长句 整句 句子 备选 多一个 第二个整句 全拼 候选", section = "中文输出"),
        SettingsSearchEntry("生僻字", chinesePath, chinese, "生僻字 罕用字 缺字 打不出 大字表 扩展字 字库 冷僻字"),
        SettingsSearchEntry("日文汉字", chinesePath, chinese, "日文汉字 日语汉字 日本汉字 日本字 新字体 和制汉字 国字 日本人名 日本地名 打不出 字库"),
        SettingsSearchEntry("韩文汉字", chinesePath, chinese, "韩文汉字 韩语汉字 韩国汉字 韩国字 朝鲜汉字 国字 打不出 字库"),
        SettingsSearchEntry("粤语字", chinesePath, chinese, "粤语字 粤语 广东话 白话 香港字 佢 嘅 咗 打不出 字库"),
        SettingsSearchEntry("时间日期候选", chinesePath, chinese, "时间 日期 星期 今天 几点 当前时间 当前日期 年月日 联想 候选 ts 时间戳 unix"),
        SettingsSearchEntry("网址、邮箱框自动切英文", englishPath, english, "网址 邮箱 链接 地址栏 url email 自动英文 自动切英文 切成英文 变英文 中文 换软件 输入框"),
        SettingsSearchEntry("选词后自动加空格", englishPath, english, "英文 英语 空格 自动空格 自动加空格 补全 标点 iOS 苹果 西班牙语"),
        SettingsSearchEntry("打开键盘时退出英文", englishPath, english, "英文 中文 切回中文 回到中文 默认中文 固定中文 打开键盘 弹出键盘 换应用 回到应用 换输入框 中英 每次"),
        SettingsSearchEntry("拼错时给正确的词", englishPath, english, "英文 英语 法语 德语 西班牙语 意大利语 俄语 越南语 马来语 拼错 拼写 纠错 纠正 错别字 打错 按偏 键距 连写 拆词 自动纠错 typo spell 补全"),
        SettingsSearchEntry("英文下一词", englishPath, english, "英文 英语 联想 下一个词 下一词 预测 联想词 next word 候选 Gboard"),
        SettingsSearchEntry("标点后自动加空格", englishPath, english, "英文 英语 空格 自动空格 自动加空格 标点 逗号 句号 问号 英文标点 标点空格 西班牙语"),
        SettingsSearchEntry("单独的 i 改成 I", englishPath, english, "英文 英语 大写 i I 小写 我 自动大写 代词"),
        SettingsSearchEntry("打 @ 时给邮箱后缀", englishPath, english, "邮箱 邮件 电子邮件 email 后缀 @ 艾特 qq.com 163 gmail 补全 联想 域名"),
        SettingsSearchEntry("候选里显示表情", chinesePath, chinese, "表情 emoji 联想表情 候选表情 开心 爱心 笑脸 肤色 表情太多 表情靠前"),
        SettingsSearchEntry("打符号名出符号", chinesePath, chinese, "符号 符号名 加号 减号 等号 问号 括号 引号 百分号 标点 打字出符号 数学符号 带圈数字 圆圈数字 ① ②"),
        SettingsSearchEntry("化学式", chinesePath, chinese, "化学式 化学 分子式 硫酸亚铁 硫酸铁 硫酸铜 高锰酸钾 氢氧化钙 碱式碳酸铜 二氧化碳 FeSO4 H2O CO2"),
        SettingsSearchEntry("希腊字母", chinesePath, chinese, "希腊 希腊字母 西塔 派 圆周率 阿尔法 贝塔 伽马 德尔塔 兰姆达 西格玛 欧米伽 xita pi alpha theta 数学符号 物理符号"),
        page("中文输入", languages, chinese, "中文 拼音 繁体 生僻字 日文汉字 韩文汉字 粤语字 时间日期 表情 符号名 化学式 希腊字母 纠错 模糊音 候选"),
        page("英文输入", languages, english, "英文 英语 网址 邮箱 自动空格 空格 邮箱后缀 拼错 纠错 大写"),
        // 输入 › 键盘布局
        page("26 键", layouts, qwerty, "26键 全键盘 全拼 qwerty 中英混输"),
        page("九键", layouts, nine, "九键 9键 拂动 触发距离"),
        SettingsSearchEntry("标点上屏首选", layouts, layoutIndex, "标点 逗号 句号 问号 首选 第一个候选 上屏 候选上屏 打逗号 选词 搜狗"),
        SettingsSearchEntry("输入成对符号", layouts, layoutIndex, "成对 配对 括号 引号 书名号 自动补全 闭合 光标中间"),
        SettingsSearchEntry("数字后标点自动半角", layouts, layoutIndex, "数字 标点 句号 逗号 冒号 顿号 小数点 千分位 半角 全角 自动半角 退格"),
        SettingsSearchEntry("选完 Emoji 自动返回", layouts, layoutIndex, "表情 表情页 表情面板 自动返回 表情锁定 锁定表情 非锁定 解锁 回到打字 输入界面"),
        SettingsSearchEntry("回车发送", layouts, layoutIndex, "回车 发送 换行 enter 回车键发送消息 微信 QQ 直接发送"),
        SettingsSearchEntry("数字框自动数字键盘", layouts, layoutIndex, "数字 验证码 号码 电话 数字键盘 自动弹出"),
        SettingsSearchEntry("记住上次停在的数字/符号页", layouts, layoutIndex, "记住 上次 停留 数字键盘 数字页 符号页 符号面板 收起 再打开 恢复 保持 回到字母"),
        page("键盘尺寸与位置", layouts, SettingsRoutes.KeyboardResize, "尺寸 大小 高度 宽度 调整尺寸 键盘调节 悬浮 浮动 透明度 底部留白 单手 单手模式 位置 旋转"),
        page("锁定悬浮键盘位置和大小", layouts, SettingsRoutes.KeyboardResize, "固定悬浮键盘 防误拖 锁住 解锁 底部短横条 底部小锁 长按 宽高 四角"),
        SettingsSearchEntry("底部诊断", layouts, layoutPage("bottom_gap"), "诊断 机型 导航方式 反馈 底部 被挡 有缝 复制"),
        SettingsSearchEntry("底部位置", layouts, layoutPage("bottom_gap"), "手势导航时键盘贴底 贴到最底 留出导航按钮 切换输入法按钮 收起键盘按钮 键盘底部留白 下边距 底部空白 贴到底 手势导航栏 边衬区 insets 全面屏手势 底部高度"),
        page("底部留白校准", layouts, layoutPage("bottom_gap"), "底部空白 多一行 全面屏手势 导航栏 挡住 按键重叠 底边拖不动 调低 抬高 恢复系统建议"),
        SettingsSearchEntry("邻键纠错", chinesePath, chinese, "纠错 打错 误触 全拼 按错 相邻 26键", section = "拼音纠错"),
        SettingsSearchEntry("邻键纠错强度", chinesePath, chinese, "纠错强度 邻键 强度 保守 标准 积极 抢第一 26键 全拼", section = "拼音纠错"),
        SettingsSearchEntry("顺序纠错", chinesePath, chinese, "纠错 顺序 打反 颠倒 换位 调换 字母顺序 交换 ain ian", section = "拼音纠错"),
        SettingsSearchEntry("多键纠错", chinesePath, chinese, "纠错 多键 多打 多按 重复按 多一个字母", section = "拼音纠错"),
        SettingsSearchEntry("漏键纠错", chinesePath, chinese, "纠错 漏键 漏打 少打 少一个字母 缺字母", section = "拼音纠错"),
        SettingsSearchEntry("九键打字时纠错", chinesePath, chinese, "九键 纠错 打错 按错 误触 旁边的键 多按 九宫格 打字纠错 慢", section = "拼音纠错"),
        SettingsSearchEntry("九键纠错强度", chinesePath, chinese, "纠错强度 九键 强度 保守 标准 积极 九宫格 停顿纠错", section = "拼音纠错"),
        SettingsSearchEntry("中英混输", qwertyPath, qwerty, "中英混打 混输 混打 夹英文 拼音里打英文 中文里打英文 nihaohello 全拼 整句 联想英文 不出英文 常用英文"),
        SettingsSearchEntry("九键按数字也模糊", chinesePath, chinese, "九键模糊音 九宫格模糊音 九键 模糊音 数字 直接模糊 平翘舌 前后鼻音 性能 卡顿", section = "模糊音"),
        SettingsSearchEntry("模糊音", chinesePath, chinese, "模糊音 模糊 平翘舌 前后鼻音 z zh c ch s sh n l f h r an ang en eng in ing 分不清 口音 方言 九键模糊音 九宫格"),
        SettingsSearchEntry("三行字母错位", qwertyPath, qwerty, "错位 排布 实体键盘 对齐 手机排布 字母行 偏移"),
        SettingsSearchEntry("中排显示分号键", qwertyPath, qwerty, "分号 分号键 独立分号键 中排 L右边 10键 对齐"),
        SettingsSearchEntry("首字母大写", qwertyPath, qwerty, "英文句首自动大写 英文键盘 首句大写 句首大写 自动大写 大小写"),
        SettingsSearchEntry("Shift 键分词", qwertyPath, qwerty, "分词 分词键 隔音符 分隔符 Shift 大小写 大写键 音节 西安 xian 撇号 单引号 英文 缩写 what's"),
        SettingsSearchEntry("单击 Shift 锁定大写", qwertyPath, qwerty, "Shift 大写锁定 锁定大写 一直大写 全大写 大写键 Caps Lock 大小写 单次大写 连点两下"),
        SettingsSearchEntry("拂动选字母", ninePath, nine, "九键 拂动 滑动 长按 数字 字母 字母菜单 上下左右"),
        SettingsSearchEntry("拂动时显示方向圆盘", ninePath, nine, "圆盘 方向 箭头 拂动 提示"),
        SettingsSearchEntry("拂动提示", ninePath, nine, "拂动 提示 圆盘 方向 九键 滑动 字母"),
        // 输入 › 按键与手势
        // 角标怎么输入、键上显示 12-14 放回原菜单（用户：不改键的人在「自定义按键」里找不到），搜索直达原菜单；「自定义按键」里同一组件照留，搜「怎么输入」去那边。
        SettingsSearchEntry("角标输入方式", gestures, gesturePage, "角标 按键角标的符号和数字 角标输入方式 滑动输入 滑动＋气泡 滑动＋长按 仅长按 长按输入 长按弹出字母气泡 字母气泡 大写 小写 音调 符号 数字 上滑 下滑 输入方式 触发方式 每个键盘 临时"),
        SettingsSearchEntry("长按时长", gestures, gesturePage, "长按时间 长按时长 长按触发 触发时间 长按快慢 长按速度 长按多久 长按列表 长按气泡 九键数字 长按输入角标", section = "所有键盘共用"),
        // 12-14 英文长按弹出哪些分类（他：上下角标、数字、各种西欧字母，分类选）。
        SettingsSearchEntry("英文长按弹出", gestures, gesturePage, "英文 长按 弹出 气泡 字母 数字 上标 下标 上下标 角标 平方 西欧 法语 德语 西班牙语 变音 重音 带音调 é ñ ç ß ü ø œ 拼音 声调 四声 ā 拉丁 分类 英文键盘长按"),
        SettingsSearchEntry("角标滑动方向", gestures, gesturePage, "反转上下滑方向 反转 方向 同向 反向 上滑 下滑 上拉 下拉 上角标 下角标", section = "所有键盘共用"),
        SettingsSearchEntry("左右滑动删除", gestures, gesturePage, "删除键 左滑 右滑 滑动删除 按距离 向后删 Delete 光标后 连删 长按 误触 撤回 恢复", section = "删除键"),
        SettingsSearchEntry("长按删除速度", gestures, gesturePage, "删除键 长按 按住 连删 连续删除 速度 快慢 振动 震动 退格 回删", section = "删除键"),
        SettingsSearchEntry("删除键单独反向", gestures, gesturePage, "删除键 反向 反转 对调 上滑 下滑 清空 撤回 撤销 方向", section = "删除键"),
        SettingsSearchEntry("清空滑动距离", gestures, gesturePage, "删除键 清空 撤回 撤销 上滑 下滑 距离 灵敏度 滑不到 屏幕边缘", section = "删除键"),
        SettingsSearchEntry("打字中清空整个输入框", gestures, gesturePage, "清空 删除键 上滑 拼音 候选 输入框 全部 一次 跳过候选", section = "删除键"),
        SettingsSearchEntry("只清空光标前的内容", gestures, gesturePage, "清空 删除键 上滑 下滑 光标前 光标后 保留 部分 一半", section = "删除键"),
        // 12-07：「长按语言键切换输入法」「长按语言键弹出列表」合成一行。
        SettingsSearchEntry("长按语言键", gestures, gesturePage, "语言键 地球键 长按 切换输入法 选择输入法 其他输入法 系统输入法 KeePassDX 密码键盘 长按语言键切换输入法 长按语言键弹出列表 切换语言 时长 语言列表 秒", section = "时长与距离"),
        SettingsSearchEntry("符号键变 Ctrl 的时长", gestures, gesturePage, "符号键 !@# Ctrl 控制键 快捷键 复制 粘贴 剪切 撤销 全选 长按 时长 时限 过期 秒", section = "时长与距离"),
        SettingsSearchEntry("左右滑移动光标", gestures, gesturePage, "键盘面板滑动光标 光标 移动 滑动 整个键盘 键盘滑动 滑动移动光标 横扫 左右滑 关闭 空格滑动 空格横滑 选择 选中 扩选 Shift", section = "光标与空格"),
        SettingsSearchEntry("底部留白滑动移动光标", gestures, gesturePage, "光标 移动 滑动 底部 留白 抬高 键盘下面 空白 选择 选中 扩选 Shift", section = "光标与空格"),
        SettingsSearchEntry("贴边按键不触发返回手势", gestures, gesturePage, "边缘 侧滑 返回 手势 防误触 误触 丢字 吞字 侧边栏 分屏 荣耀 华为 贴边 a键", section = "屏幕边缘"),
        SettingsSearchEntry("长按空格多久开始", gestures, gesturePage, "长按空格 时长 秒 延迟 移动光标 连续输入空格 开关语音 说话", section = "时长与距离"),
        SettingsSearchEntry("从中间滑到边缘走几行", gestures, gesturePage, "光标 一行 行数 灵敏 灵敏度 速度 平板 大屏 滑到边缘", section = "时长与距离"),
        SettingsSearchEntry("光标每移动一字所需距离", gestures, gesturePage, "光标 距离 灵敏 灵敏度 速度 dp 毫米", section = "时长与距离"),
        SettingsSearchEntry("移动光标时振动", gestures, gesturePage, "光标 振动 震动 触感", section = "光标与空格"),
        SettingsSearchEntry("移动光标时播放按键音", gestures, gesturePage, "光标 声音 按键音", section = "光标与空格"),
        SettingsSearchEntry("长按空格", gestures, gesturePage, "空格 长按 移动光标 连续空格 语音 语音开关 按住说话 麦克风 上滑取消 松手取消 取消语音", section = "光标与空格"),
        // 只在长按空格选了语音时显示；不显示时亮「光标与空格」那一组。
        SettingsSearchEntry("上滑取消", gestures, gesturePage, "空格 按住说话 语音 上滑 松手取消 取消语音 不上屏", section = "光标与空格"),
        // 外观 › 主题与外观
        SettingsSearchEntry("显示模式", theme, SettingsRoutes.Theme, "深色 浅色 跟随系统 夜间 暗色 黑色 白色 明暗 日间 深色模式 浅色模式 暗黑模式 夜间模式 dark mode light mode"),
        // 12-07：「液态玻璃」开关并进「玻璃效果」三选一（不透明 / 玻璃 / 液态玻璃）。
        SettingsSearchEntry("玻璃效果", theme, SettingsRoutes.Theme, "玻璃 毛玻璃 透明 材质 磨砂 不透明 液态玻璃 液态 液体 高光 亮边 反光 iOS 苹果 Liquid Glass", section = "材质效果"),
        SettingsSearchEntry("透明度与模糊", theme, SettingsRoutes.Theme, "透明度 模糊 模糊强度 背景不透明度 按键不透明度 玻璃", section = "材质效果"),
        SettingsSearchEntry("液态玻璃强度", theme, SettingsRoutes.Theme, "液态 液体 玻璃 强度 加强 最强 标准 更强 更明显 折射 厚度 高光 亮边 色散 透镜 彩虹", section = "材质效果"),
        SettingsSearchEntry("浅色遮罩", theme, SettingsRoutes.Theme, "遮罩 变暗 暗度 压暗 变淡 发白 图片太暗 图片太淡 图片看不清 背景亮度 背景暗度 白天", section = "背景图片"),
        SettingsSearchEntry("深色遮罩", theme, SettingsRoutes.Theme, "遮罩 变暗 暗度 压暗 变淡 图片太暗 图片太淡 图片看不清 背景亮度 背景暗度 黑夜 夜间", section = "背景图片"),
        SettingsSearchEntry("配色方案", theme, SettingsRoutes.Theme, "配色 颜色 主题色 皮肤 预览"),
        SettingsSearchEntry("用自己的图片", theme, SettingsRoutes.Theme, "背景图 背景图片 自定义背景 图片 照片 GIF 动图 动态壁纸 相册 壁纸 我的图片 换背景 换一张 调整图片 调整位置 裁剪 缩放 对齐 留白 删除图片 使用背景图片 关掉图片", section = "背景图片"),
        SettingsSearchEntry("动态背景", theme, SettingsRoutes.Theme, "动图 动态壁纸 背景动 会动 缓动 放大 缩小 推远 拉近 平移 左右移动 轮换 组合 速度 ken burns 背景动画", section = "背景图片"),
        SettingsSearchEntry("动态效果", theme, SettingsRoutes.Theme, "动态背景 动效 缓动 推远 拉近 平移 轮换 背景动画 效果", section = "动态背景"),
        SettingsSearchEntry("轮播图片", theme, SettingsRoutes.Theme, "轮播 多张图片 多图 幻灯片 图片切换 换图 相册 背景图 加图片 清空轮播 删除轮播 删掉一张", section = "背景图片"),
        SettingsSearchEntry("视觉样式", theme, SettingsRoutes.Theme, "样式 圆角 扁平 立体 材质"),
        SettingsSearchEntry("按键形状", theme, SettingsRoutes.Theme, "形状 圆角 方形 方角 直角 方块 键帽 按键外形 iOS"),
        SettingsSearchEntry("按键字号", theme, SettingsRoutes.Theme, "字号 字体 文字大小 按键文字 字体大小"),
        SettingsSearchEntry("盲打模式", theme, SettingsRoutes.Theme, "盲打 空白键帽 隐藏字母 数字 角标 按键文字 无字键盘"),
        SettingsSearchEntry("键帽字母大小写", theme, SettingsRoutes.Theme, "大写 小写 大小写 字母 键帽 按键文字 显示 干净 简洁 中英 中文 英文 分辨 区分 搜狗 盲打 大写QWER 字母键显示大写 中文键盘字母显示大写"),
        SettingsSearchEntry("键盘上显示的字", theme, SettingsRoutes.Theme, "按键文字 键帽文字 字母 显示 键上 字"),
        SettingsSearchEntry("选键盘", gestures, gesturePage, "选键盘 26键 中文26键 14键 17键 18键 合并键 九键 英文 其他语言 键盘 按键与手势"),
        SettingsSearchEntry("键上手势", gestures, gesturePage, "键上滑动 键盘滑动 键上手势 输入角标 角标 左右滑移动光标 移动光标 打拼音时划笔画 笔画 键上手写 键盘手写 滑行输入 滑行 左右滑选字母 拂动选字母 选字母 拂动 冲突 同时开"),
        SettingsSearchEntry("输入角标", gestures, gesturePage, "输入角标 角标 上下滑输入符号 关闭角标 不要角标 上角标 下角标 符号 数字 滑到哪个键 三星", anchor = "键上手势", section = "键上手势"),
        SettingsSearchEntry("试一下", gestures, gesturePage, "试一下 试用 示例键 模拟 按一下 上滑 下滑 长按 出什么"),
        SettingsSearchEntry("角标与动作滑动距离", gestures, gesturePage, "上下滑输入符号的距离 上滑 下滑 符号 角标 动作 九键滑动距离 26键滑动距离 误触 灵敏 灵敏度 距离 滑动距离 打拼音 不小心", section = "所有键盘共用"),
        SettingsSearchEntry("选字母与拂动距离", gestures, gesturePage, "滑动触发距离 双字母键 14键 合并键 九键拂动 假名 选字母 左右滑 距离 灵敏度 误触 拂动 滑动 dp", section = "所有键盘共用"),
        SettingsSearchEntry("键上显示的角标", theme, SettingsRoutes.Theme, "角标 提示 符号 显示 上方 下方 上方角标提示 下方角标提示 干净 干净模式 简洁 隐藏", section = "角标与气泡"),
        SettingsSearchEntry("角标不透明度", theme, SettingsRoutes.Theme, "角标 透明度 不透明度 淡 变淡 减淡 颜色 灰 玻璃 层次 突出 主字", section = "角标与气泡"),
        SettingsSearchEntry("功能键不显示提示字", theme, SettingsRoutes.Theme, "隐藏 不显示 删除键 清空 重输 移动光标 提示 小字 功能键 干净"),
        SettingsSearchEntry("空格上的布局名换布局后淡出", theme, SettingsRoutes.Theme, "空格 布局名 方案名 方案名称 中文26键 中文14键 九键 英文 淡出 消失 隐藏 自动隐藏 一直显示 多余 切换布局 换布局 当前布局 空格键 文字"),
        SettingsSearchEntry("点按弹出气泡", theme, SettingsRoutes.Theme, "气泡 预览 弹出 按键放大"),
        SettingsSearchEntry("键盘顶部样式", theme, SettingsRoutes.Theme, "圆角 顶部 顶部圆角 上圆角 直角 方角 关圆角 关闭圆角 柔化 柔化顶部边缘 羽化 渐变 边缘 上沿 割裂 衔接 玻璃 毛玻璃"),
        SettingsSearchEntry("键盘底部圆角", theme, SettingsRoutes.Theme, "底部圆角与透明导航栏 圆角 导航栏 底部 直角 键盘底部样式"),
        SettingsSearchEntry("图标设置", theme, SettingsRoutes.Theme, "桌面图标 应用图标 底板 图标样式 图标联动 跟随主题色 跟随视觉样式 自己选 同步图标 恢复原有图标"),
        // 外观 › 候选词
        SettingsSearchEntry("候选字大小", candidates, candidatePage, "候选 字号 字体大小 文字大小"),
        SettingsSearchEntry("突出显示选中词", candidates, candidatePage, "首选词 首选字 候选字 选中 高亮 字重 加粗 太黑 太粗 粗细 浓度"),
        SettingsSearchEntry("候选词间距加宽", candidates, candidatePage, "候选 间距 间隔 太挤 密度 单字 宽松 分隔线 竖线"),
        // 11-09 反馈：有人按「取消候选按钮」「关闭候选按钮」找，记不住「候选栏」在前。
        // 11-24 照效果图改名「显示 ‹ 取消键」「关联想用 ⊗」，原来的名字留作关键词；两个开关各管各的。
        SettingsSearchEntry("显示 ‹ 取消键", candidates, candidatePage, "候选栏取消按钮 取消键 显示取消键 取消 左箭头 取消输入 取消候选 关闭候选 取消候选按钮 关闭候选按钮 候选时取消按钮 关闭按钮 返回按钮 返回键 退出输入 取消联想 关闭联想"),
        SettingsSearchEntry("关联想用 ⊗", candidates, candidatePage, "联想关闭键用叉号 关联想用叉号 联想 关闭联想 取消联想 关闭键 关闭按钮 叉 叉号 圆叉 左箭头"),
        // 11-24 他定名：两张卡「默认」「经典」（没有小标题），开关「左右滑展开候选」；以前的名字留作关键词。
        // 「经典」这一条也是「左右滑展开候选」锁定说明里「经典」的跳转目标。
        SettingsSearchEntry("经典", candidates, candidatePage, "候选栏右边的键 默认 右边 展开 关闭 关闭键 关闭键位置 叉 叉号 箭头 展开箭头 收起键盘 全面屏手势 关闭联想 右边一处关",
            anchor = "候选栏右边的键"),
        // 11-24 第三张卡「收键盘」（= 1.15.103）：右边一直收起键盘。
        SettingsSearchEntry("右侧收起", candidates, candidatePage, "候选栏右边的键 收键盘 103 右边 收起键盘 关闭键盘 隐藏键盘 下箭头 左右滑 取消",
            anchor = "候选栏右边的键"),
        SettingsSearchEntry("左右滑展开候选", candidates, candidatePage, "候选 滑动展开 左滑 右滑 拉 回弹 弹回 滑到头 候选滑到头回弹展开 展开候选 收起候选 收回候选 手势展开"),
        SettingsSearchEntry("左右滑展开距离", candidates, candidatePage, "左右滑 灵敏 灵敏度 距离 阈值 滑动距离 拉开距离 展开候选 滑动展开 调短 误触"),
        // 11-24 他：局部修改默认关，只给长句。
        SettingsSearchEntry("拖选长句片段重新选词", candidates, candidatePage, "局部修改 改局部 拖选 拖动选择 改一段 重选 长按首选 长句 句子编辑"),
        SettingsSearchEntry("候选注释", candidates, candidatePage, "注释 显示 自动 隐藏 候选显示"),
        SettingsSearchEntry("候选注释内容", candidates, candidatePage, "注释 拼音 释义 辅助码 形码 编码提示 双拼辅助码 自然码 小鹤形码 helpcode hint 翻译 编码 中英 英文意思 词典 英文 单词 英文单词 选英文 出英文 上屏英文 打英文 中译英 下一项 长按下一项 shift"),
        SettingsSearchEntry("英文补全建议", englishPath, english, "英语 英文补全单词 字母前缀 单词补全 联想 字词建议 prefix completion Gboard"),
        SettingsSearchEntry("显示纠错标记", candidates, candidatePage, "纠错 拼音 标注 红字 隐藏", section = "拼音显示"),
        SettingsSearchEntry("编码显示", candidates, candidatePage, "预编辑 输入框 候选栏 编码位置 拼音显示 拼音框 拼音浮框 拼音气泡"),
        SettingsSearchEntry("双拼编码显示全拼", candidates, candidatePage, "编码 显示 双拼键 原始按键 按键 字母 全拼 拼音 ul pb 小鹤 九键", section = "拼音显示"),
        SettingsSearchEntry("显示拼音编辑栏", candidates, candidatePage, "关闭 隐藏 顶部 拼音浮条 编码"),
        SettingsSearchEntry("拼音位置", candidates, candidatePage, "拼音放在键盘内 候选上方 紧贴 小签 小标签 标签 气泡 浮在上方 贴边 方块 顶上一行 整行 微信 拼音 编辑 遮挡 挡住 输入框 底栏 抢戏"),
        SettingsSearchEntry("拼音靠哪边", candidates, candidatePage, "拼音 小签 气泡 方块 靠左 居中 靠右 左边 中间 右边 位置 光标"),
        SettingsSearchEntry("拼音显示声调", candidates, candidatePage, "声调 标调 调号 读音 四声 注音 拼音"),
        SettingsSearchEntry("拼音显示改正后的读音", candidates, candidatePage, "纠错 纠正 标红 红字 原始 打的字母 小标签 方块 整行 拼音"),
        SettingsSearchEntry("拼音气泡不透明度", candidates, candidatePage, "拼音 气泡 透明度 不透明度 透明 看不清 实底 浮条"),
        SettingsSearchEntry("每页候选词数", candidates, candidatePage, "候选数量 分页 每页 个数"),
        // 外观 › 按键效果
        SettingsSearchEntry("启用按键音", effect, SettingsRoutes.KeyEffect, "按键音 声音 音效 静音 打字声"),
        SettingsSearchEntry("按键音色", effect, SettingsRoutes.KeyEffect, "音色 iOS 18 原生 苹果音效 Rain75 紫薇轴 线性轴 机械键盘 按键声音 音效", section = "按键音效"),
        SettingsSearchEntry("音量大小", effect, SettingsRoutes.KeyEffect, "音量 声音大小 按键音", section = "按键音效"),
        SettingsSearchEntry("录屏时包含按键音", effect, SettingsRoutes.KeyEffect, "录屏 录制 屏幕录制 按键音 媒体音量 声音", section = "按键音效"),
        SettingsSearchEntry("触觉反馈模式", effect, SettingsRoutes.KeyEffect, "振动 震动 触感 触觉 跟随系统 关闭振动 马达"),
        SettingsSearchEntry("按键抬起振动", effect, SettingsRoutes.KeyEffect, "抬起 松手 振动 震动", section = "振动反馈"),
        // 12-07：时长、振幅四条滑条合成两条强度滑条，旧名字照样搜得到。
        SettingsSearchEntry("点按振动", effect, SettingsRoutes.KeyEffect,
            "振动 震动 强度 力度 马达 按键振动时长 按键振动振幅 时长 振幅", section = "振动反馈"),
        SettingsSearchEntry("长按振动", effect, SettingsRoutes.KeyEffect,
            "长按 振动 震动 强度 长按振动时长 长按振动振幅 时长 振幅 连删", section = "振动反馈"),
        SettingsSearchEntry("键面光效", effect, SettingsRoutes.KeyEffect, "按键反馈 按下亮起 按键高亮 仅亮灭 熄灭 按键变色 关闭 键内炫光 发光 光效 渐变 彩虹"),
        SettingsSearchEntry("键帽回弹", effect, SettingsRoutes.KeyEffect, "按键动效 动画 缩放 回弹 键帽"),
        SettingsSearchEntry("键缝动效", effect, SettingsRoutes.KeyEffect, "键缝 动效 动画 光线 线路 流光 扩散 特效"),
        SettingsSearchEntry("候选出现动效", effect, SettingsRoutes.KeyEffect, "候选 晃动 抖动 跳动 弹出 动画 动效 滑上来 淡入 候选栏 候选条 实体键盘"),
        // 智能 › 词库
        page("导入的词库", dictionary, SettingsRoutes.CellDictionaries, "分类词库 细胞词库 搜狗 scel txt json 导入词库 下载词库 本地导入 删除词库 自动更新词库 词库更新 在线词库 新词 导出词库 导出 QQ 百度 Gboard 微软拼音 dctx 电脑版"),
        SettingsSearchEntry("自动更新词库", "$dictionary › 导入的词库", SettingsRoutes.CellDictionaries, "词库 自动更新 新词 每天 下载 热词 更新词库"),
        SettingsSearchEntry("分类词库英文候选", "$dictionary › 导入的词库", SettingsRoutes.CellDictionaries, "词库 英文 英文词 中文键盘 分类词库 细胞词库 英文候选"),
        SettingsSearchEntry("我的短语", dictionary, SettingsRoutes.Dictionary, "自定义短语 短语 快捷短语 常用语 编码", anchor = null),
        SettingsSearchEntry("查词", dictionary, SettingsRoutes.Dictionary, "方案词库 词库 词条 编码 查找 固定在第一 删除列表 已删除", anchor = null),
        SettingsSearchEntry("删掉的候选", dictionary, SettingsRoutes.Dictionary, "删除列表 已删除 已删除的字词 删除的字 删除的词 删掉的字 屏蔽的候选 屏蔽 恢复 放回 查词删除 候选 九键 删词 忘记", anchor = null),
        SettingsSearchEntry("贡献词库", dictionary, SettingsRoutes.DictContribute, "贡献 分享 上传 词库 常用词 改进词库 用户词库 导出", anchor = null),
        SettingsSearchEntry("错词反馈", dictionary, SettingsRoutes.TypoReport, "错词 反馈错词 纠错记录 打错了 打错的句子 打错 报错 错句 打不出来 首选不对 删了重打 上传 反馈 改进 自动记下", anchor = null),
        SettingsSearchEntry("自动记录错词", "$dictionary › 错词反馈", SettingsRoutes.TypoReport, "自动记录输入错误 打错 记录 自动记录 错句 反馈 上传 关闭记录"),
        // 智能 › 智能联想
        SettingsSearchEntry("中文上屏联想", prediction, SettingsRoutes.SmartPrediction, "启用智能联想 联想 开关 预测 基础联想 中文接续 下一词"),
        SettingsSearchEntry("空格上屏联想候选", prediction, SettingsRoutes.SmartPrediction, "空格 联想 上屏", section = "功能开关"),
        SettingsSearchEntry("退格直接删字", gestures, gesturePage, "退格 删除 删除键 删字 联想 收起联想 按两下 清空 正文 上滑 下滑 滑动清空时跳过联想 跳过联想", section = "删除键"),
        SettingsSearchEntry("删字后给同音字", gestures, gesturePage, "退格 删除 删除键 删错 恢复 撤销 同音字 纠错", section = "删除键"),
        SettingsSearchEntry("联想方式", prediction, SettingsRoutes.SmartPrediction, "连续联想 单次联想 连续 单次 联想 推理 停止",
            anchor = "连续联想", section = "功能开关"),
        SettingsSearchEntry("无痕模式", prediction, SettingsRoutes.SmartPrediction, "无痕 隐私 不学习 不记录 剪贴板 私密 密码"),
        SettingsSearchEntry("删掉刚打的词不学习", prediction, SettingsRoutes.SmartPrediction, "自学习 学习 误触 怪词 删除 退格 删掉 不记 词库 调频", section = "无痕"),
        SettingsSearchEntry("锁定词序", prediction, SettingsRoutes.SmartPrediction, "锁定词权 词权 词频 调频 固定 顺序 盲打 专业 不学习 候选顺序", section = "无痕"),
        SettingsSearchEntry("学习标记", prediction, SettingsRoutes.SmartPrediction, "自造词 角标 标记 圆点 小圆点 点 铅笔 笔 图标 样式 学到的词 学过的词 用户词 隐藏 关闭 显示自造词角标", section = "无痕"),
        SettingsSearchEntry("用户学习数据", prediction, SettingsRoutes.SmartPrediction, "学习 记忆 个人语料 导出 导入 保存 统计 学习文件"),
        // 智能 › 语音转文本
        SettingsSearchEntry("屏蔽外放音", speech, SettingsRoutes.SpeechToText, "屏蔽 外放 压低音量 暂停播放 不屏蔽 静音 音乐 视频 媒体 声音 其他声音 音频焦点 录音 语音", section = "语音输入"),
        SettingsSearchEntry("连续语音", speech, SettingsRoutes.SpeechToText, "连续语音 驾驶 免手 连续 自动 接着听 悬浮条 浮窗 发送 语音", section = "语音输入"),
        SettingsSearchEntry("用蓝牙耳机的麦克风", speech, SettingsRoutes.SpeechToText, "蓝牙 耳机 麦克风 收音 话筒 airpods 通话音质 音乐变差", section = "语音输入"),
        SettingsSearchEntry("保存语音调优录音", speech, SettingsRoutes.SpeechToText, "录音 保存 调优 回放 分析", section = "本地识别"),
        SettingsSearchEntry("语音包", speech, SettingsRoutes.SpeechToText, "语音包 语音模型 下载 准确 错字 自动 说话时 主模型 边说边出字 整句 定稿 校正 本地识别 本地 离线 无需网络 Paraformer SenseVoice Zipformer", anchor = null, section = "中文语音"),
        SettingsSearchEntry("自动加标点", speech, SettingsRoutes.SpeechToText, "标点 逗号 句号 问号 感叹号 顿号 分号 自动标点 去掉标点 不加标点 部分标点 只要逗号 不要句号 末尾标点 句末标点 最后不带标点 空格 在线接口 语音", section = "语音标点"),
        SettingsSearchEntry("停顿处加空格", speech, SettingsRoutes.SpeechToText, "空格 不加空格 去掉空格 没有空格 不要空格 停顿 断句 中文空格 语音", section = "语音标点"),
        SettingsSearchEntry("数字转阿拉伯数字", speech, SettingsRoutes.SpeechToText, "数字 阿拉伯数字 中文数字 大写数字 小写数字 ITN 金额 年份 电话 百分比 小数 时间 语音", section = "数字"),
        SettingsSearchEntry("语音纠错", speech, SettingsRoutes.SpeechToText, "纠错 错词 正词 替换 同音字 识别错 认错 改词 映射 纠错词库 语音", section = "纠错"),
        SettingsSearchEntry("本地识别后在线校正", speech, SettingsRoutes.SpeechToText, "在线校正 混合语音 AI 校正 大模型 LLM 同音字 语病 定稿 文本校正 不传录音 隐私 openai deepseek groq 语音", section = "在线文本校正"),
        SettingsSearchEntry("校正等待上限", speech, SettingsRoutes.SpeechToText, "在线校正 超时 等待 延迟 毫秒 200 600 1秒 语音", section = "在线文本校正"),
        SettingsSearchEntry("在线语音", speech, SettingsRoutes.SpeechToText, "在线 api 密钥 接口 联网 openai whisper 在线语音接口", section = "在线语音"),
        SettingsSearchEntry("优先使用在线语音", speech, SettingsRoutes.SpeechToText, "在线 本地 优先 识别 失败 改用本地 联网", section = "在线语音"),
        // 系统 › 剪贴板
        SettingsSearchEntry("新短信验证码自动复制", clipboard, SettingsRoutes.ClipboardPanel, "验证码 短信 自动复制 code"),
        SettingsSearchEntry("验证码发到其他设备", clipboard, SettingsRoutes.ClipboardPanel, "验证码 短信 电脑 平板 同步 发送 code"),
        SettingsSearchEntry("记录密码等敏感内容", clipboard, SettingsRoutes.ClipboardPanel, "密码 敏感 银行卡 密码管理器 剪贴板 password"),
        SettingsSearchEntry("上屏后自动关闭剪贴板", clipboard, SettingsRoutes.ClipboardPanel, "剪贴板 关闭 粘贴 连续贴"),
        SettingsSearchEntry("粘贴后移到最前", clipboard, SettingsRoutes.ClipboardPanel, "剪贴板 粘贴 排序 最前 置顶 顺序 常用", section = "粘贴"),
        // 12-13 他：像微信输入法那样，剪贴板每条下面拆出小块，点一下只上屏那一段。
        SettingsSearchEntry("记录下显示可点的片段", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 片段 小块 拆分 拆开 分词 一小段 只粘贴一部分 网址 链接 号码 邮箱 歌名 英文 词组 微信输入法",
            section = "粘贴"),
        SettingsSearchEntry("退格不删建议条", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 退格 删除 建议条 候选栏 粘贴建议 收起 不删 同音字 验证码", section = "粘贴"),
        SettingsSearchEntry("候选栏显示刚复制的内容", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 候选栏 最新复制 刚复制 最近复制 自动显示 弹出 不显示 隐私 关掉"),
        // 12-07 重做：行数、图片高度、几张图片改成自动，旧叫法都指到「外观」那组的预览上，搜得到、看得见现在的样子。
        SettingsSearchEntry("剪贴板排列", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 平铺 列表 一条一行 瀑布流 几列 卡片显示行数 行数 几行 折叠 最多显示 卡片最多显示 图片高度 太矮 长图 显示几张图片 全是图片",
            anchor = "排列", section = "剪贴板外观"),
        SettingsSearchEntry("列表文字预览", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 列表 多行 预览 行数 一行 两行 四行 自动 首行 空白 空行",
            anchor = "排列", section = "剪贴板外观"),
        SettingsSearchEntry("剪贴板文字大小", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 卡片文字大小 字号 字体大小 字太小 看不清 老人 放大", anchor = "文字大小", section = "剪贴板外观"),
        SettingsSearchEntry("最近图片", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 最近截图 截图 截屏 相册 照片 也显示相册照片 不只截图 图片", section = "剪贴板外观"),
        SettingsSearchEntry("剪贴板数量上限", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 条数 数量 最多 上限 保存 历史记录 不限 存文档", anchor = "数量上限", section = "历史记录"),
        SettingsSearchEntry("剪贴板图片占用上限", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 图片 截图 空间 大小 占用 缓存 MB 上限", anchor = "图片占用上限", section = "历史记录"),
        SettingsSearchEntry("剪贴板保留时间", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 定期清理 自动清理 自动删除 过期 天数 保留 历史记录", anchor = "保留时间", section = "历史记录"),
        // 12-13 群友：「电话」下面的没法单独删。设置页这一行和键盘剪贴板 ⋯ 菜单的「清空「电话」」是同一件事。
        SettingsSearchEntry("按类型清空", clipboard, SettingsRoutes.ClipboardPanel,
            "剪贴板 清空 删除 一类 分类 类型 单独删除 电话 号码 手机号 邮箱 链接 网址 地址 只删",
            anchor = "按类型清空", section = "历史记录"),
        SettingsSearchEntry("导出剪贴板", clipboard, SettingsRoutes.ClipboardPanel, "导出 剪贴板 记录 固定内容 备份"),
        SettingsSearchEntry("导入剪贴板", clipboard, SettingsRoutes.ClipboardPanel, "导入 剪贴板 记录 固定内容 分组 恢复 换机"),
        SettingsSearchEntry("剪贴板分组", clipboard, SettingsRoutes.ClipboardGroups,
            "分组 常用语 自定义分组 新建分组 分类 地址 图片 链接 电话 邮箱 话术 固定内容", anchor = null),
        SettingsSearchEntry("新建分组", "$clipboard › 剪贴板分组", SettingsRoutes.ClipboardGroups, "分组 新建 添加分组 常用语 工作 家人 分类"),
        // 系统 › 备份与恢复
        SettingsSearchEntry("包含词库和学习记录", backup, SettingsRoutes.Backup, "包含个人词库与学习数据 个人词库 学习数据 自造词 调频 隐私"),
        SettingsSearchEntry("导出备份", backup, SettingsRoutes.Backup, "导出 备份 zip 换机 打字统计 统计备份 重装 回退", anchor = "手机备份（ZIP）"),
        SettingsSearchEntry("从备份恢复", backup, SettingsRoutes.Backup, "恢复 导入 还原 备份文件 打字统计 统计恢复 重装 回退", anchor = "手机备份（ZIP）"),
        SettingsSearchEntry("包含剪贴板历史", backup, SettingsRoutes.Backup, "剪贴板 历史 备份 没固定 记录 一起备份", section = "备份内容"),
        SettingsSearchEntry("自定义按键备份", backup, SettingsRoutes.Backup, "自定义按键 按键备份 导出按键 导入按键 上下滑 角标 符号 滑动动作 侧栏 符号预设 保存符号预设 载入符号预设 cyime-keys"),
        SettingsSearchEntry("管理符号预设", backup, SettingsRoutes.Backup, "符号预设 保存符号预设 载入符号预设 存为版本 载入版本 命名版本 自定义按键 26键符号", section = "自定义按键备份"),
        SettingsSearchEntry("跨端备份（JSON）", backup, SettingsRoutes.Backup, "跨端 同步 数据共享 迁移 词库 短语 选词记忆 外观 偏好 Windows Linux iOS 鸿蒙 JSON"),
        SettingsSearchEntry("WebDAV 云端备份", backup, SettingsRoutes.Backup, "WebDAV 坚果云 网盘 云端 云备份 上传"),
        // 系统 › 性能与省电
        SettingsSearchEntry("性能档位", performance, SettingsRoutes.Performance, "档位 自动 推荐 高配 中配 低配 自定义 省电 配置高低 分数 当前位置 刻度", anchor = "档位"),
        SettingsSearchEntry("CPU 实测", performance, SettingsRoutes.Performance, "cpu 处理器 跑分 测速 重测 实测 档位 性能", section = "档位"),
        SettingsSearchEntry("防止被系统清理", performance, SettingsRoutes.Performance, "后台 清理 杀后台 被杀 保活 电池优化 白名单 自启动 掉线", section = "后台"),
        SettingsSearchEntry("语音二次校正空闲后释放", performance, SettingsRoutes.Performance, "SenseVoice X-ASR 释放 空闲 内存 语音"),
        SettingsSearchEntry("语音模型空闲后全部释放", performance, SettingsRoutes.Performance, "Paraformer 释放 常驻 空闲 内存 语音 永不"),
        // 系统 › 关于 18输入法
        SettingsSearchEntry("开源仓库", about, SettingsRoutes.About, "源码 源代码 github 仓库 开源 repository 18输入法", section = "项目与开源"),
        SettingsSearchEntry("GitHub Issues", "$about › 问题反馈", SettingsRoutes.Feedback, "github issue issues 缺陷 bug 公开追踪 反馈 提单", section = "公开问题追踪"),
        SettingsSearchEntry("开发者主页", about, SettingsRoutes.About, "作者 开发者 Azeocy github 主页", section = "项目与开源"),
        SettingsSearchEntry("使用文档", about, SettingsRoutes.About, "说明 帮助 文档 教程 用法", section = "更新与诊断"),
        SettingsSearchEntry("检查更新", about, SettingsRoutes.About, "更新 升级 新版本 最新版本 下载 安装 版本号"),
        SettingsSearchEntry("自动检查更新", about, SettingsRoutes.About, "自动 更新 升级 新版本 提醒"),
        SettingsSearchEntry("更新后提示更新内容", "$about › 更新内容", SettingsRoutes.ReleaseNotes, "更新内容 更新日志 新功能 改了什么 公告 提示 首页", section = "提示设置"),
        SettingsSearchEntry("启用开屏广告", about, SettingsRoutes.About, "广告 开屏 启动 全屏", section = "许可与声明"),
        page("更新内容", about, SettingsRoutes.ReleaseNotes, "更新内容 更新日志 更新说明 发布说明 新功能 改了什么 公告 changelog"),
        page("隐私策略", about, SettingsRoutes.Privacy, "隐私 数据 联网 收集"),
        page("鸣谢", about, SettingsRoutes.Credits, "致谢 感谢 鸣谢 上游 Xime 雾凇 参考 来源 作者 credits"),
        page("开源许可证", about, SettingsRoutes.Licenses, "许可 开源 license 第三方"),
        page("问题反馈", about, SettingsRoutes.Feedback, "反馈 问题 bug 报错 日志 录日志 记录日志 复现 闪退 卡死 卡顿 上传 发给作者 一直记着 github issue"),
        page("日志查看器", about, SettingsRoutes.LogViewer, "日志 log 崩溃 错误"),
        page("存储空间", about, SettingsRoutes.StorageSpace, "存储 空间 本地存储 占用 清理 缓存 容量 内存 运行内存 RAM 释放 安装包 体积 录音 样本 手写模型"),
        // 入口在首页「智能」组最后一行（带开关，关了统计也在），标题栏右边的小字只在开着时显示。
        page("打字统计", smart, SettingsRoutes.TypingStats, "统计 字数 打字速度 码长 纠错 按错 首选率 称号 输入统计 统计备份 统计恢复 统计丢了"),
        SettingsSearchEntry("记录打字统计", "$smart › 打字统计", SettingsRoutes.TypingStats, "统计 记录 关闭统计 停止计数 字数 隐私"),
    ).filter {
        // Developer-only tools (handwriting training, speech tuning recordings, raw Rime file manager)
        // are hidden in public, elder and friend packages.
        (it.target !in setOf(SettingsRoutes.HandwritingTraining, SettingsRoutes.RimeFileBrowser) &&
            it.title != "保存语音调优录音") || com.kingzcheung.xime.BuildConfig.DEV_TOOLS || com.kingzcheung.xime.BuildConfig.DEBUG
    }.filter {
        it.target != SettingsRoutes.HandwritingContribute ||
            !(com.kingzcheung.xime.BuildConfig.DEV_TOOLS || com.kingzcheung.xime.BuildConfig.DEBUG)
    }.filter {
        // The elder package and F-Droid installs have no update entry (AppUpdater.supported).
        com.kingzcheung.xime.update.AppUpdater.supported || it.title !in setOf("检查更新", "自动检查更新", "更新后提示更新内容")
    }
}

/**
 * 同一个意思的不同说法，以及语音输入常写错的同音词（拳角＝全角、扶窗＝浮窗）：查询里出现其中一个，
 * 也按组里其他说法去找。只放意思真的相同或几乎相同的词，免得什么都搜得到。
 */
private val SearchSynonyms: List<List<String>> = listOf(
    listOf("振动", "震动", "震感", "触感", "触觉"),
    listOf("按键音", "按键声", "键盘音", "键盘声", "打字声", "打字音"),
    listOf("声音", "音效"),
    listOf("字号", "字体大小", "文字大小", "字大小"),
    listOf("主题", "皮肤"),
    listOf("配色", "颜色"),
    listOf("深色", "暗色", "夜间", "暗黑", "黑暗"),
    listOf("浅色", "亮色", "日间"),
    listOf("玻璃", "毛玻璃", "磨砂"),
    listOf("透明", "半透明"),
    listOf("剪贴板", "剪切板", "粘贴板", "剪帖板"),
    listOf("候选", "备选", "选词"),
    listOf("九键", "9键", "t9"),
    listOf("26键", "全键盘", "qwerty"),
    listOf("14键", "十四键"),
    listOf("全角", "拳角", "全脚"),
    listOf("半角", "板角", "半脚"),
    listOf("浮窗", "浮创", "扶窗", "悬浮窗", "浮条"),
    listOf("语音", "说话", "麦克风", "话筒"),
    listOf("光标", "游标"),
    listOf("长按", "按住"),
    listOf("拂动", "滑动", "划动"),
    listOf("词库", "词典", "字典"),
    listOf("学习", "记忆", "调频"),
    listOf("省电", "耗电", "电量", "续航"),
    listOf("卡顿", "掉帧", "不流畅", "性能"),
    listOf("电脑", "windows", "pc"),
    listOf("物理键盘", "实体键盘", "外接键盘", "蓝牙键盘", "硬键盘"),
    listOf("恢复", "还原"),
    listOf("图标", "icon"),
    listOf("分词", "隔音符", "分隔符", "撇号"),
    listOf("滑行", "划词", "swype", "glide"),
    listOf("模糊音", "模糊拼音", "近音"),
    // B站评论里的说法（11-01）：「双排」是双拼的口误。
    listOf("双拼", "双排"),
    listOf("角标", "小字", "上下角标"),
    listOf("繁体", "正体"),
    listOf("生僻字", "罕用字", "冷僻字"),
    listOf("联想", "预测"),
    listOf("拍照识别", "拍照识字", "ocr", "文字识别", "扫描"),
    listOf("插件", "扩展", "plugin"),
    listOf("商店", "市场", "store"),
    listOf("表情", "emoji", "颜文字"),
    // 语音输入常见的同音错字
    listOf("按键", "案件"),
    listOf("注音", "初音"),
).map { group -> group.map(::normalizeSearchText) }

/**
 * 繁体字转简体，只收设置页文字里用到的字（由设置页源码的汉字逐字转繁体后生成）：
 * 开了「繁体输出」或习惯繁体的用户搜“繁體”“鍵盤”也能找到简体写的设置。
 */
private const val SEARCH_TRADITIONAL = "萬與東兩個臨為義習書產僅從倉價優會傳體側儲兒兌關內冊寫沖決況凈準減湊幾擊劃則剛創刪別務動勢區協單歷壓雙發變疊臺號嗎聽啟響圍國圖圓場壞塊聲處備復夠頭夾學實審寬對尋導將爾層屬帶幀幫廣庫應廢開棄張彈強歸當錄徑憶態總懸懶戶執擴掃擾搶護報擬撥擇掛擋擠換據攜數斷無舊時顯暫機權條來構標棧欄樣檔檢橫氣漢沒潔淺測瀏濃漸灣潰滾滿濾燈靈點熱爺狀獨環現電畫暢監蓋盤著碼礎確礙離種積稱窩豎筆簽簡類粵緊糾紅約級純縱紙紋線練組細終經綁結給絡統繼緒續維綠緩編緣縫縮網翹聯膚腦腳節蘋薦獲藍虛雖補裝見觀規視覽覺觸計認讓訓議記許設訪證識訴詞譯試話詢該詳語誤說請諾讀誰調謹負責敗賬質貼費資賴車軌轉輪軟軸輕載較輔輯輸邊達遷過運還這進遠連遲跡適選遞鄰釋針鐘鑰鈕鋪鏈銷鎖錯鍵鏤長門閉問閑間際陸險隨隱霧靜韓韻頁頂項順須頓預領頻題顏風飾饋馬驅駐驗鶴麥齊後裡裏麼於隻製鬆範髮乾幹遊檯颱衝週佈鍾誌瞭"
private const val SEARCH_SIMPLIFIED = "万与东两个临为义习书产仅从仓价优会传体侧储儿兑关内册写冲决况净准减凑几击划则刚创删别务动势区协单历压双发变叠台号吗听启响围国图圆场坏块声处备复够头夹学实审宽对寻导将尔层属带帧帮广库应废开弃张弹强归当录径忆态总悬懒户执扩扫扰抢护报拟拨择挂挡挤换据携数断无旧时显暂机权条来构标栈栏样档检横气汉没洁浅测浏浓渐湾溃滚满滤灯灵点热爷状独环现电画畅监盖盘着码础确碍离种积称窝竖笔签简类粤紧纠红约级纯纵纸纹线练组细终经绑结给络统继绪续维绿缓编缘缝缩网翘联肤脑脚节苹荐获蓝虚虽补装见观规视览觉触计认让训议记许设访证识诉词译试话询该详语误说请诺读谁调谨负责败账质贴费资赖车轨转轮软轴轻载较辅辑输边达迁过运还这进远连迟迹适选递邻释针钟钥钮铺链销锁错键镂长门闭问闲间际陆险随隐雾静韩韵页顶项顺须顿预领频题颜风饰馈马驱驻验鹤麦齐后里里么于只制松范发干干游台台冲周布钟志了"

/** 小写、全角转半角、繁体转简体，去掉空格和标点：查询和索引都先这样处理。 */
internal fun normalizeSearchText(s: String): String = buildString {
    for (raw in s.lowercase()) {
        val t = SEARCH_TRADITIONAL.indexOf(raw)
        val c = if (t >= 0) SEARCH_SIMPLIFIED[t] else if (raw in '！'..'～') (raw.code - 0xFEE0).toChar() else raw
        if (c.isWhitespace() || c in "，。、·›：:；;（）()「」“”\"'+-_/．.,") continue
        append(c)
    }
}

/** 一个查询词连同同义说法：词里含组里某个说法，就把它换成同组其他说法各算一个变体（第一个是原词）。 */
private fun searchVariants(term: String): List<String> {
    val out = linkedSetOf(term)
    for (group in SearchSynonyms) for (word in group) {
        if (word.isEmpty() || word !in term) continue
        for (alt in group) if (alt != word) out += term.replace(word, alt)
    }
    return out.toList()
}

private const val FUZZY_MIN_COVERAGE = 0.6

/**
 * 一个查询词对一条索引的得分，0 表示不匹配：标题里有 > 说法里有 > 路径里有；同义说法打九折。
 * 都没有时按相邻两字逐段找，覆盖六成以上算弱匹配（“按键声音大小”能找到“音量大小”，“候选字号”找到“候选字大小”）。
 */
private fun termScore(term: String, title: String, keywords: String, path: String): Int {
    val variants = searchVariants(term)
    var best = 0
    variants.forEachIndexed { i, v ->
        val s = when {
            title == v -> 130
            title.startsWith(v) -> 115
            v in title -> 100
            v in keywords -> 60
            v in path -> 40
            else -> 0
        }
        best = maxOf(best, if (i == 0) s else s * 9 / 10)
    }
    if (best > 0) return best
    val all = "$title\u0000$keywords\u0000$path"
    var coverage = 0.0
    for (v in variants) {
        if (v.length < 3) continue
        val pieces = v.windowed(2)
        val hit = pieces.count { it in all }
        if (hit >= 2) coverage = maxOf(coverage, hit.toDouble() / pieces.size)
    }
    return if (coverage >= FUZZY_MIN_COVERAGE) (30 * coverage).toInt() else 0
}

/** 英文界面时按英文标题、路径的得分：只认整段包含，不做逐字模糊（英文两字母一段太容易乱配）。 */
private fun englishTermScore(term: String, title: String, path: String): Int = when {
    title == term -> 130
    title.startsWith(term) -> 115
    term in title -> 100
    term in path -> 40
    else -> 0
}

/**
 * 按空格分词，每个词都要匹配上；得分高的在前，同分保持索引顺序（整页在前，页内按页面顺序）。
 * [english] 不为 null（英文界面）时英文标题、路径也算，界面上看到的英文名能搜到；中文照样能搜。
 */
internal fun searchSettings(
    query: String,
    index: List<SettingsSearchEntry> = SettingsSearchIndex,
    english: com.kingzcheung.xime.ui.i18n.UiTranslations? = null,
): List<SettingsSearchEntry> {
    val terms = query.trim().split(Regex("\\s+")).map(::normalizeSearchText).filter { it.isNotEmpty() }
    if (terms.isEmpty()) return emptyList()
    return index.mapNotNull { entry ->
        val title = normalizeSearchText(entry.title)
        val keywords = normalizeSearchText(entry.keywords)
        val path = normalizeSearchText(entry.path)
        val enTitle = english?.let { normalizeSearchText(it.translate(entry.title)) }
        val enPath = english?.let { normalizeSearchText(it.translate(entry.path)) }
        var total = 0
        for (term in terms) {
            var s = termScore(term, title, keywords, path)
            if (enTitle != null && enPath != null) s = maxOf(s, englishTermScore(term, enTitle, enPath))
            if (s == 0) return@mapNotNull null
            total += s
        }
        entry to total
    }.sortedByDescending { it.second }.map { it.first }
}

/**
 * 输入框里没上屏的部分（composing）。输入法「编码显示在输入框」时，没选字的拼音（如 wu'hen）就在这里，
 * 拿它去搜会在选字前先闪一句「没有找到「wu'hen」相关的设置」。
 */
internal fun committedSearchText(text: String, composition: TextRange?): String {
    if (composition == null || composition.collapsed) return text
    val start = composition.min.coerceIn(0, text.length)
    val end = composition.max.coerceIn(start, text.length)
    return text.removeRange(start, end)
}

/**
 * 实际拿去搜的词：整段文字能搜到就用整段（别的输入法边拼英文单词边搜照旧），
 * 搜不到而且有没上屏的部分，就只用已上屏的字，不为拼音报「没有找到」。
 */
internal fun searchTextFor(
    text: String,
    composition: TextRange?,
    english: com.kingzcheung.xime.ui.i18n.UiTranslations? = null,
): String {
    val committed = committedSearchText(text, composition)
    if (committed == text || text.isBlank() || searchSettings(text, english = english).isNotEmpty()) return text
    return committed
}

@Composable
internal fun SettingsSearchField(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    var field by remember { mutableStateOf(TextFieldValue(query, TextRange(query.length))) }
    val english = com.kingzcheung.xime.ui.i18n.LocalUiTranslations.current
    // 外面改了搜索词（点清除、返回时恢复）才同步回输入框；拼音还在拼时 query 不变，不打断输入法。
    LaunchedEffect(query) {
        if (searchTextFor(field.text, field.composition, english) != query) field = TextFieldValue(query, TextRange(query.length))
    }
    Row(
        modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Default.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f).padding(vertical = 14.dp)) {
            BasicTextField(value = field, onValueChange = {
                    field = it
                    val next = searchTextFor(it.text, it.composition, english)
                    if (next != query) onQueryChange(next)
                }, singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.fillMaxWidth().testTag("settings-search"))
            if (field.text.isEmpty()) Text("搜索设置，如“拂动”“长按”“字号”", style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f))
        }
        if (field.text.isNotEmpty()) IconButton(onClick = { field = TextFieldValue(""); onQueryChange("") }) { Icon(Icons.Default.Close, "清除搜索") }
        else Spacer(Modifier.size(48.dp))
    }
}

@Composable
internal fun SettingsSearchResults(query: String, onOpen: (SettingsSearchEntry) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val english = com.kingzcheung.xime.ui.i18n.LocalUiTranslations.current
    val results = withJapaneseState(withCaptionPluginState(searchSettings(query, english = english),
        com.kingzcheung.xime.ui.caption.CaptionPlugin.isActive(context)),
        com.kingzcheung.xime.settings.LanguagePreferences.japaneseOn(context))
    if (results.isEmpty()) {
        Text("没有找到「$query」相关的设置", style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(16.dp))
        return
    }
    SettingsSection(title = "搜索结果", content = {
        results.take(30).forEachIndexed { index, entry ->
            if (index > 0) HorizontalDivider(Modifier.padding(horizontal = 16.dp))
            Column(Modifier.fillMaxWidth().clickable { SettingsSearchFocus.open(entry); onOpen(entry) }.testTag("settings-search-result:${entry.title}")
                .padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(entry.title, style = MaterialTheme.typography.bodyLarge)
                Text(entry.path, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    })
}

private fun nowMs() = System.nanoTime() / 1_000_000

/** 页面切换动画（[SettingsPageMotion] 300 ms）结束后再滚动、高亮，用户看得到是哪一项。 */
private const val SEARCH_SETTLE_MS = 360L

/** 超过这个时间还没找到就放弃，免得以后进别的页面时突然亮起来。 */
private const val SEARCH_EXPIRE_MS = 8_000L

/**
 * 点开搜索结果后要定位的那一项。目标页上标了 [settingsSearchAnchor] 的项出现时，
 * 按请求里的先后（先具体那一行，再它所在的组）选一个滚到可见处并渐变高亮一次，然后清掉请求。
 */
internal object SettingsSearchFocus {
    internal class Request(val keys: List<String>, val at: Long)

    var request by mutableStateOf<Request?>(null)
        private set

    private val shown = mutableMapOf<String, Int>()

    fun open(entry: SettingsSearchEntry) {
        val keys = listOfNotNull(entry.anchor, entry.section)
        request = if (keys.isEmpty()) null else Request(keys, nowMs())
    }

    internal fun register(key: String) { shown[key] = (shown[key] ?: 0) + 1 }

    internal fun unregister(key: String) {
        val n = (shown[key] ?: 0) - 1
        if (n > 0) shown[key] = n else shown.remove(key)
    }

    internal fun isLive(r: Request) = request === r && nowMs() - r.at < SEARCH_EXPIRE_MS

    /** 请求里有一项已经出现在页面上（懒加载列表据此停止往下翻）。 */
    internal fun anyShown(r: Request) = r.keys.any { it in shown }

    /** [key] 是不是该亮的那一项：排在它前面的项已在页面上就让给那一项。认领后清掉请求，只亮一次。 */
    internal fun claim(key: String, r: Request): Boolean {
        if (!isLive(r)) return false
        val rank = r.keys.indexOf(key)
        if (rank < 0 || r.keys.take(rank).any { it in shown }) return false
        request = null
        return true
    }
}

/** 设置首页本身不作为定位目标：它和子页面有同名项，切页动画期间首页还在，不能抢先亮。 */
internal val LocalSettingsSearchAnchors = staticCompositionLocalOf { true }

/**
 * 标出设置搜索能定位到的一项，[key] 与索引里的 anchor / section 相同（通常就是这一行的标题）。
 * 被搜索点中时滚到可见处（上下留出空隙，不贴边），再用主题色渐变亮起、停一下、慢慢褪去。
 * 高亮叠在内容上面，有自己底色的卡片也看得见；[bleed] 让内边距里的项把高亮铺到卡片两边。
 */
internal fun Modifier.settingsSearchAnchor(key: String, bleed: Dp = 0.dp, bleedVertical: Dp = 0.dp): Modifier = composed {
    if (!LocalSettingsSearchAnchors.current) return@composed Modifier
    val requester = remember { BringIntoViewRequester() }
    val glow = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var size by remember { mutableStateOf(IntSize.Zero) }
    val density = LocalDensity.current
    DisposableEffect(key) {
        SettingsSearchFocus.register(key)
        onDispose { SettingsSearchFocus.unregister(key) }
    }
    val request = SettingsSearchFocus.request
    LaunchedEffect(request, key) {
        val r = request ?: return@LaunchedEffect
        if (key !in r.keys) return@LaunchedEffect
        val wait = r.at + SEARCH_SETTLE_MS - nowMs()
        if (wait > 0) delay(wait)
        withFrameNanos { }
        if (!SettingsSearchFocus.claim(key, r)) return@LaunchedEffect
        // 认领后请求清空会让本 effect 重启，动画放到不随它取消的作用域里。
        scope.launch {
            val margin = with(density) { 96.dp.toPx() }
            requester.bringIntoView(Rect(0f, -margin, size.width.toFloat(), size.height + margin))
            glow.animateTo(1f, tween(220))
            delay(650)
            glow.animateTo(0f, tween(1400, easing = LinearOutSlowInEasing))
        }
    }
    val color = MaterialTheme.colorScheme.primary
    Modifier
        .bringIntoViewRequester(requester)
        .onSizeChanged { size = it }
        .drawWithContent {
            drawContent()
            val a = glow.value
            if (a > 0f) {
                val bx = bleed.toPx()
                val by = bleedVertical.toPx()
                drawRoundRect(color.copy(alpha = 0.2f * a), topLeft = Offset(-bx, -by),
                    size = Size(this.size.width + 2 * bx, this.size.height + 2 * by),
                    cornerRadius = CornerRadius(12.dp.toPx()))
            }
        }
        .testTag("settings-search-anchor:$key")
}

/**
 * 懒加载列表页用的 [LazyListState]：要定位的项还没组合出来时往下翻，直到它出现或到底；
 * 出现后由 [settingsSearchAnchor] 自己滚准并高亮。
 */
@Composable
internal fun rememberSettingsSearchListState(): LazyListState = rememberLazyListState().also { SettingsSearchAutoScroll(it) }

/** 已有自己 [LazyListState] 的页面（如可拖动排序的语言列表）直接调这个。 */
@Composable
internal fun SettingsSearchAutoScroll(state: LazyListState) {
    TypingTrialKeepsPosition(state)
    val request = SettingsSearchFocus.request
    LaunchedEffect(request) {
        val r = request ?: return@LaunchedEffect
        withFrameNanos { }
        while (SettingsSearchFocus.isLive(r) && !SettingsSearchFocus.anyShown(r) && state.canScrollForward) {
            state.scrollBy(state.layoutInfo.viewportSize.height * 0.8f)
            withFrameNanos { }
        }
    }
}

/** 试打框关掉后，列表还要被焦点、键盘收起推着动这么久；这段时间里位置一变就放回去。 */
internal const val TYPING_TRIAL_RESTORE_MS = 800L

/**
 * 打开试打框时记住列表位置，关掉后放回去。关试打框那一下焦点会落到下面的设置项上，列表跟着滚过去，
 * 看起来就是返回后跳到了下面（11-08 反馈，主题与外观页）。只在关掉后的一小段时间里纠正，不影响之后的正常滚动。
 */
@Composable
internal fun TypingTrialKeepsPosition(state: LazyListState) {
    val open = LocalTypingTrialOpen.current
    var saved by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    LaunchedEffect(open) {
        if (open) {
            saved = state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset
            return@LaunchedEffect
        }
        val (index, offset) = saved ?: return@LaunchedEffect
        saved = null
        if (state.firstVisibleItemIndex != index || state.firstVisibleItemScrollOffset != offset) {
            state.scrollToItem(index, offset)
        }
    }
}
