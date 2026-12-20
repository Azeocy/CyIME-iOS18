package com.kingzcheung.xime.ui.menubar

import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.settings.*
import com.kingzcheung.xime.ui.common.wheelScroll
import com.kingzcheung.xime.ui.keyboard.keyboardPanelBackground
import com.kingzcheung.xime.ui.keyboard.keyboardPhysicalMetrics
import com.kingzcheung.xime.ui.keyboard.CALIBRATED_QWERTY_PITCH_MM
import com.kingzcheung.xime.ui.settings.ChoiceRowSpacing
import com.kingzcheung.xime.ui.settings.LayoutPreviewChoices
import com.kingzcheung.xime.ui.settings.MiniatureKeyboard
import com.kingzcheung.xime.ui.settings.ProfileChoiceRow
import com.kingzcheung.xime.ui.settings.chosenFill
import com.kingzcheung.xime.ui.settings.idleBorderAlpha
import com.kingzcheung.xime.ui.settings.isNearBlack
import com.kingzcheung.xime.ui.theme.liquidGlassEdge
import com.kingzcheung.xime.viewmodel.SchemaSwitchUiState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Language stays unchanged; layout/encoding selectors expose installed combinations. */
@Composable
fun SchemaListView(
    schemas: List<SchemaInfo>, currentSchemaId: String,
    backgroundColor: Color, accentColor: Color, keyTextColor: Color, keyBgColor: Color,
    onSelectSchema: (String) -> Unit,
    modifier: Modifier = Modifier, availableSchemas: List<SchemaInfo> = schemas,
    /** 点了布局（不是方案）：手写开着时要回到所选的键盘布局。 */
    onSelectLayout: (String) -> Unit = onSelectSchema,
    /**
     * 键盘里为 true：读装着的方案，方案一行和「语言与方案」列同一份（[SchemaPicking]）——关着的五笔、仓颉、
     * 注音等也列出，点了启用（用户 11-22：设置里有，键盘面板里没有）。
     */
    listInstalled: Boolean = false,
    /** 点了关着的方案：面板先收起，启用和部署在后台做完再换上。 */
    onClose: () -> Unit = {},
    /** 当前方案在 Rime `switches` 里定义的开关（含全角/半角及第三方自定义开关，对应 F4 方案选单）。 */
    schemaSwitches: List<SchemaSwitchUiState> = emptyList(),
    /** 点击某个方案开关时立即切换状态，不收起面板，方便连续调整多个开关。 */
    onToggleSchemaSwitch: ((SchemaSwitchUiState) -> Unit)? = null,
) {
    val context = LocalContext.current
    val all = remember(schemas, availableSchemas) {
        InputModes.available((schemas + availableSchemas).distinctBy { it.schemaId })
            .filter { it.profile.mode == InputMode.KEYBOARD }
    }
    val current = remember(all, currentSchemaId) { all.firstOrNull { it.schemaId == currentSchemaId } }
    var layoutId by remember(currentSchemaId, current?.profile) { mutableStateOf(current?.profile?.layout?.id) }
    val ios18Style = com.kingzcheung.xime.ui.theme.LocalIos18Style.current
    // 方案一行和设置页同一个来源、同一个函数：只列当前布局能打字的方案；别的布局才有的方案（注音、笔画）从布局一行进。
    val switchable = remember(schemas, availableSchemas) {
        (schemas + availableSchemas).map { it.schemaId }.toSet()
    }
    val ios18HasBothInMemory = remember(ios18Style, all) {
        ios18Style &&
            all.any { it.profile.layout.id == InputLayout.QWERTY.id } &&
            all.any { it.profile.layout.id == InputLayout.T9.id }
    }
    val installed by produceState<Pair<List<SchemaInfo>, List<String>>?>(null, listInstalled, ios18HasBothInMemory) {
        if (listInstalled && !ios18HasBothInMemory) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            SchemaManager.discoverSchemas(context).map { it.toSchemaInfo() } to SchemaManager.getEnabledSchemas(context)
        }
    }
    val pool = remember(context, all, installed, switchable) {
        InputModes.ordered(context, installed?.let { (found, enabled) ->
            SchemaPicking.offered((all + found).distinctBy { it.schemaId }, enabled + switchable)
        } ?: all)
    }
    val schemes = remember(pool, current) { current?.let { SchemaPicking.schemeRow(pool, it) }.orEmpty() }
    // 布局一行也按同一份方案列（只有启用的方案），和设置页一样。
    val poolEntries = remember(pool, current) {
        pool.filter { current != null && it.profile.mode == InputMode.KEYBOARD && it.profile.language == current.profile.language }
    }
    // 关着的方案：和设置页一样启用并部署，好了键盘自动换上；面板先收起，不用等。
    val enableOff: (SchemaInfo) -> Unit = { entry ->
        android.widget.Toast.makeText(context, "正在启用${entry.schemeLabel}，预计几秒后生效",
            android.widget.Toast.LENGTH_SHORT).show()
        SchemaPicking.enableAndPick(context, entry.schemaId, entry.profile.language) { ok ->
            if (!ok) android.widget.Toast.makeText(context, "方案部署失败，到「已安装的方案」点「重新部署(修复)」可看原因",
                android.widget.Toast.LENGTH_LONG).show()
        }
        onClose()
    }
    if (ios18Style) {
        val pickEntry: (String) -> SchemaInfo? = { id ->
            val currentLangMatch = current?.let {
                InputProfileSelection.switchLayout(poolEntries, it, id, pool)?.entry
            }
            currentLangMatch?.takeIf { it.profile.layout.id == id }
                ?: pool.firstOrNull { it.profile.language == InputLanguage.CHINESE && it.profile.layout.id == id }
                ?: pool.firstOrNull { it.profile.layout.id == id }
        }
        Ios18AnimatedLayoutSwitcher(
            selectedId = layoutId,
            backgroundColor = backgroundColor,
            cardColor = keyBgColor,
            contentColor = keyTextColor,
            accentColor = accentColor,
            language = current?.profile?.language ?: InputLanguage.CHINESE,
            onSelect = { id ->
                layoutId = id
                pickEntry(id)?.let { entry ->
                    LetterLayouts.selectFor(context, entry, id)
                    if (entry.schemaId in switchable) onSelectLayout(entry.schemaId) else enableOff(entry)
                } ?: onClose()
            },
            onClose = onClose,
            modifier = modifier,
        )
        return
    }
    BoxWithConstraints(modifier.fillMaxWidth().keyboardPanelBackground(backgroundColor).testTag("input-profile-panel")) {
    val density = LocalDensity.current
    val display = LocalView.current.display
    val configuration = LocalConfiguration.current
    val targetCellDp = remember(context, display, configuration, density.density) {
        keyboardPhysicalMetrics(context, display, density.density)?.dpFromMillimeters(CALIBRATED_QWERTY_PITCH_MM)
    }
    // 分体键盘与正常 26 键错位一致；预览随「三行错位」设置。
    val qwertyStagger = com.kingzcheung.xime.ui.keyboard.LocalKeyboardInputPreferences.current.let {
        com.kingzcheung.xime.ui.keyboard.resolvedQwertyStagger(it.qwertyStagger, it.qwertyStaggerCustom,
            ((maxWidth.value - 16f) / 10f).coerceAtLeast(0f), targetCellDp)
    }
    val visibleSwitches = remember(schemaSwitches, onToggleSchemaSwitch) {
        if (onToggleSchemaSwitch == null) emptyList()
        else schemaSwitches.filter { it.states.isNotEmpty() && (it.name.isNotEmpty() || it.options.isNotEmpty()) }
    }
    val typography = MaterialTheme.typography
    // Both rows share the actual content height; no independent preview/text caps
    // that leave the scheme row tiny and most of a tall panel unused.
    val (layoutHeight, schemeHeight, switchHeight) = with(density) {
        val schemeHeight = maxOf(48.dp,
            typography.labelSmall.lineHeight.toDp() + typography.bodyMedium.lineHeight.toDp() + 6.dp)
        val layoutLabelHeight = typography.labelLarge.lineHeight.toDp() + 4.dp
        val minimum = maxOf(schemeHeight, layoutLabelHeight + 24.dp)
        val switchRowHeight = if (visibleSwitches.isNotEmpty()) {
            maxOf(42.dp, typography.labelSmall.lineHeight.toDp() + typography.bodyMedium.lineHeight.toDp() + 6.dp)
        } else 0.dp
        val switchReserve = if (visibleSwitches.isNotEmpty()) switchRowHeight + 5.dp else 0.dp
        val available = if (constraints.hasBoundedHeight) maxHeight - 17.dp - switchReserve else minimum * 2.5f
        // Keep 60:40 except when a short panel needs the scheme's minimum touch/text height.
        val bottom = (available * .4f).coerceAtLeast(schemeHeight)
        Triple((available - bottom).coerceAtLeast(minimum), bottom, switchRowHeight)
    }
    Column(Modifier.fillMaxWidth()
        .verticalScroll(rememberScrollState()).padding(horizontal = 6.dp, vertical = 6.dp)) {
        if (current == null) {
            Text("正在读取当前输入方式…", color = keyTextColor)
        } else {
            val menu = LayoutMenuPreferences.observe(current.profile.language)
            val layouts = menu.shown(menu.ordered(InputProfileSelection.layoutRow(poolEntries, pool)))
            val switches = layouts.associate { it.id to InputProfileSelection.switchLayout(poolEntries, current, it.id, pool) }
            LayoutPreviewChoices(layouts, current.profile.language, layoutId,
                "profile-layout-list", itemTagPrefix = "panel-layout:",
                unavailableIds = switches.filterValues { it?.keepsScheme == false }.keys,
                unavailableNotes = InputProfileSelection.unavailableNotes(current, switches),
                rowHeight = layoutHeight,
                qwertyPreviewStagger = qwertyStagger,
                onManage = {
                    context.startActivity(Intent(context, com.kingzcheung.xime.CustomLayoutActivity::class.java)
                        .putExtra(com.kingzcheung.xime.CustomLayoutActivity.EXTRA_LANGUAGE, current.profile.language.id)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                },
                containerColor = keyBgColor, contentColor = keyTextColor, accentColor = accentColor) { id ->
                layoutId = id
                // This is an explicit combination choice, not a layout rebind: one tap switches,
                // keeping the current scheme when the layout offers it (拼音 26 → 拼音 14).
                // 布局没有当前方案（小鹤双拼 → 九键）时照样切换，但要说出换成了什么方案。
                switches[id]?.let { switch ->
                    if (!switch.keepsScheme) layouts.firstOrNull { it.id == id }?.let { layout ->
                        android.widget.Toast.makeText(context, InputProfileSelection.switchHint(layout, current, switch.entry),
                            android.widget.Toast.LENGTH_LONG).show()
                    }
                    LetterLayouts.selectFor(context, switch.entry, id)
                    if (switch.entry.schemaId in switchable) onSelectLayout(switch.entry.schemaId) else enableOff(switch.entry)
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 2.dp), color = keyTextColor.copy(alpha = .15f))
            ProfileChoiceRow("方案", "profile-scheme-list",
                schemes.map { it.schemaId to it.schemeLabel },
                currentSchemaId, itemTagPrefix = "panel-scheme:",
                previews = schemes.associate { it.schemaId to InputProfiles.schemePreview(it.profile) },
                rowHeight = schemeHeight,
                containerColor = keyBgColor, contentColor = keyTextColor, accentColor = accentColor,
                onManage = {
                    // 设置已开着（从键盘齿轮进的、或正在设置页里打字）时，只带 NEW_TASK 的同一个 Intent
                    // 只会把旧页面拉到前面、收不到 onNewIntent，看起来就是点了没反应；和齿轮、长按菜单走同一个入口。
                    context.startActivity(com.kingzcheung.xime.service.settingsActivityIntent(context,
                        com.kingzcheung.xime.ui.settings.SettingsRoutes.Schema))
                }) { id ->
                if (id in switchable) onSelectSchema(id)
                else schemes.firstOrNull { it.schemaId == id }?.let(enableOff)
            }
            if (visibleSwitches.isNotEmpty() && onToggleSchemaSwitch != null) {
                HorizontalDivider(Modifier.padding(vertical = 2.dp), color = keyTextColor.copy(alpha = .15f))
                SchemaSwitchRow(
                    switches = visibleSwitches,
                    containerColor = keyBgColor,
                    contentColor = keyTextColor,
                    accentColor = accentColor,
                    rowHeight = switchHeight,
                    onToggle = onToggleSchemaSwitch,
                )
            }
        }
    }
    }
}

internal fun schemaSwitchKey(sw: SchemaSwitchUiState): String =
    sw.name.ifEmpty { sw.options.joinToString(",") }.ifEmpty { sw.states.joinToString("/") }

@Composable
private fun SchemaSwitchRow(
    switches: List<SchemaSwitchUiState>,
    containerColor: Color,
    contentColor: Color,
    accentColor: Color,
    rowHeight: Dp,
    onToggle: (SchemaSwitchUiState) -> Unit,
) {
    val list = androidx.compose.foundation.lazy.rememberLazyListState()
    Row(
        Modifier.fillMaxWidth().testTag("profile-switch-list"),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        com.kingzcheung.xime.ui.i18n.Text(
            "开\n关",
            Modifier.align(Alignment.CenterVertically),
            color = contentColor.copy(alpha = .75f),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 2,
        )
        LazyRow(
            Modifier.weight(1f).wheelScroll(list).testTag("profile-switch-list:list"),
            state = list,
            horizontalArrangement = Arrangement.spacedBy(ChoiceRowSpacing),
        ) {
            items(switches, key = ::schemaSwitchKey) { sw ->
                val active = sw.currentIndex > 0
                val currentLabel = sw.states.getOrElse(sw.currentIndex) { sw.states.first() }
                val nextLabel = if (sw.states.size > 1) {
                    sw.states[(sw.currentIndex + 1) % sw.states.size]
                } else ""
                val liquid = !active && com.kingzcheung.xime.ui.theme.LiquidGlass.surfacesOn()
                val tag = "panel-switch:${schemaSwitchKey(sw)}"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    border = if (liquid) null else BorderStroke(
                        if (active) 1.5.dp else 1.dp,
                        if (active) accentColor else contentColor.copy(alpha = idleBorderAlpha(containerColor)),
                    ),
                    color = if (active) chosenFill(containerColor, accentColor) else containerColor,
                ) {
                    Box(
                        Modifier
                            .then(if (liquid) Modifier.liquidGlassEdge(14.dp) else Modifier)
                            .widthIn(min = 68.dp)
                            .height(rowHeight)
                            .testTag(tag)
                            .clickable(role = Role.Button, onClick = { onToggle(sw) })
                            .semantics {
                                stateDescription = currentLabel
                                contentDescription = if (nextLabel.isNotEmpty()) "$currentLabel，点击切换为$nextLabel" else currentLabel
                            }
                            .padding(horizontal = 12.dp, vertical = 3.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = currentLabel,
                                style = MaterialTheme.typography.bodyMedium,
                                color = contentColor,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (nextLabel.isNotEmpty()) {
                                Text(
                                    text = "→ $nextLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = contentColor.copy(alpha = .68f),
                                    textAlign = TextAlign.Center,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * iOS 18 长按地球仪专属 26 键 / 九键液态玻璃切换器：
 * - 零磁盘扫描卡顿；
 * - 两张玻璃预览卡片错峰弹簧入场 + 按压缩放反馈 + 流光选中边框 + 轻柔切换交接。
 */
@Composable
private fun Ios18AnimatedLayoutSwitcher(
    selectedId: String?,
    backgroundColor: Color,
    cardColor: Color,
    contentColor: Color,
    accentColor: Color,
    language: InputLanguage,
    onSelect: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var activeId by remember(selectedId) { mutableStateOf(selectedId ?: InputLayout.QWERTY.id) }
    var switching by remember { mutableStateOf(false) }
    val panelFade = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        panelFade.animateTo(1f, tween(110))
    }
    LaunchedEffect(switching) {
        if (switching) {
            // 正常情况下 Rime 切换完成后会同帧关闭浮层；兜底保护避免预览态滞留。
            delay(650L)
            onClose()
        }
    }
    val dark = backgroundColor.luminance() < 0.5f
    val layouts = remember { listOf(InputLayout.QWERTY, InputLayout.T9) }
    val qwertyRows = remember(language) { KeysConfigHelper.previewKeyRows(InputLayout.QWERTY, language) }
    val t9Rows = remember { listOf(listOf("1", "ABC", "DEF"), listOf("GHI", "JKL", "MNO"), listOf("PQRS", "TUV", "WXYZ")) }

    BoxWithConstraints(
        modifier
            .fillMaxSize()
            .graphicsLayer { alpha = panelFade.value }
            .keyboardPanelBackground(backgroundColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClose,
            )
            .testTag("input-profile-panel"),
        contentAlignment = Alignment.Center,
    ) {
        val cardHeight = if (constraints.hasBoundedHeight) (maxHeight * 0.66f).coerceIn(106.dp, 148.dp) else 124.dp
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("profile-layout-list"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                layouts.forEachIndexed { index, layout ->
                    val chosen = activeId == layout.id
                    val enterProgress = remember { Animatable(0f) }
                    LaunchedEffect(Unit) {
                        if (index > 0) delay(36L * index)
                        enterProgress.animateTo(
                            1f,
                            spring(dampingRatio = 0.72f, stiffness = 460f),
                        )
                    }
                    val interaction = remember { MutableInteractionSource() }
                    val pressed by interaction.collectIsPressedAsState()
                    val pressScale by animateFloatAsState(
                        targetValue = if (pressed) 0.95f else if (chosen) 1.015f else 0.99f,
                        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
                        label = "ios18LayoutCardScale",
                    )
                    val borderBrush = remember(chosen, dark, accentColor) {
                        if (chosen) {
                            Brush.linearGradient(
                                listOf(
                                    accentColor.copy(alpha = 0.95f),
                                    accentColor.copy(alpha = 0.45f),
                                    accentColor.copy(alpha = 0.85f),
                                ),
                            )
                        } else {
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (dark) 0.28f else 0.85f),
                                    Color.White.copy(alpha = if (dark) 0.06f else 0.25f),
                                    Color.White.copy(alpha = if (dark) 0.16f else 0.55f),
                                ),
                            )
                        }
                    }
                    val surfaceColor by animateColorAsState(
                        targetValue = when {
                            chosen -> accentColor.copy(alpha = if (dark) 0.16f else 0.12f)
                            dark -> cardColor.copy(alpha = 0.72f)
                            else -> cardColor.copy(alpha = 0.92f)
                        },
                        animationSpec = tween(160),
                        label = "ios18LayoutCardFill",
                    )
                    val checkScale by animateFloatAsState(
                        targetValue = if (chosen) 1f else 0f,
                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 560f),
                        label = "ios18LayoutCheckScale",
                    )
                    val shape = RoundedCornerShape(20.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(cardHeight)
                            .graphicsLayer {
                                val e = enterProgress.value
                                val s = (0.88f + 0.12f * e) * pressScale
                                scaleX = s
                                scaleY = s
                                alpha = e.coerceIn(0f, 1f)
                                translationY = (1f - e) * 16.dp.toPx()
                            }
                            .clip(shape)
                            .background(surfaceColor)
                            .border(if (chosen) 1.5.dp else 0.9.dp, borderBrush, shape)
                            .testTag("panel-layout:${layout.id}")
                            .clickable(
                                interactionSource = interaction,
                                indication = null,
                                role = Role.RadioButton,
                            ) {
                                if (switching) return@clickable
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                if (layout.id == activeId) {
                                    onClose()
                                } else {
                                    switching = true
                                    activeId = layout.id
                                    // 立即触发后台 Rime 方案切换，同时卡片高亮平滑过渡，切完同帧切出新键盘零卡顿。
                                    onSelect(layout.id)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                                    .padding(horizontal = 2.dp, vertical = 2.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                MiniatureKeyboard(
                                    rows = if (layout == InputLayout.QWERTY) qwertyRows else t9Rows,
                                    letterLayout = layout == InputLayout.QWERTY,
                                    contentColor = if (chosen) accentColor else contentColor,
                                    modifier = Modifier.testTag("layout-preview:${layout.id}"),
                                    fillKeys = !cardColor.isNearBlack(),
                                )
                                if (checkScale > 0.01f) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(20.dp)
                                            .graphicsLayer {
                                                scaleX = checkScale
                                                scaleY = checkScale
                                                alpha = checkScale
                                            }
                                            .clip(CircleShape)
                                            .background(accentColor),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = "已选中",
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = layout.displayName,
                                color = if (chosen) accentColor else contentColor,
                                fontSize = 14.sp,
                                fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}
