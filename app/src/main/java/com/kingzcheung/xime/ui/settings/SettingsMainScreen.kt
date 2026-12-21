package com.kingzcheung.xime.ui.settings

import android.content.Intent
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.twotone.AutoAwesome
import androidx.compose.material.icons.twotone.CloudDownload
import androidx.compose.material.icons.twotone.ContentPaste
import androidx.compose.material.icons.twotone.GraphicEq
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material.icons.twotone.Language
import androidx.compose.material.icons.twotone.MoreHoriz
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.Swipe
import androidx.compose.material.icons.twotone.TableChart
import androidx.compose.material.icons.twotone.Vibration
import androidx.compose.material.icons.twotone.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.repeatOnLifecycle
import com.kingzcheung.xime.BuildConfig
import com.kingzcheung.xime.R
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.ui.i18n.Text
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsMainContent(
    onNavigateToSchema: () -> Unit,
    onNavigateToMarket: () -> Unit = {},
    onNavigateToTheme: () -> Unit,
    onNavigateToKeyEffect: () -> Unit,
    onNavigateToLayoutDisplay: () -> Unit,
    onNavigateToDictionary: () -> Unit,
    onNavigateToPlugins: () -> Unit,
    onNavigateToModelLocal: () -> Unit = {},
    onNavigateToHandwritingTraining: () -> Unit = {},
    onNavigateToSmartPrediction: () -> Unit,
    onNavigateToSpeechToText: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToClipboard: () -> Unit = {},
    onNavigateToBackup: () -> Unit = {},
    onNavigateToHardwareKeyboard: () -> Unit = {},
    onNavigateToLanguages: () -> Unit = {},
    onNavigateToRoute: (String) -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val palette = rememberLiquidAppPalette()
    val scope = rememberCoroutineScope()

    var searchOpen by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var testInputText by rememberSaveable { mutableStateOf("") }
    val testFocusRequester = remember { FocusRequester() }

    var entryStatus by remember { mutableStateOf(readMainEntryStatus(context)) }
    // 仅在回到前台时于 IO 线程刷新系统输入法状态，移除每 500ms 主线程跨进程轮询，彻底消除切换卡顿。
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        scope.launch {
            entryStatus = withContext(Dispatchers.IO) { readMainEntryStatus(context) }
        }
    }

    val waitingModelBytes by com.kingzcheung.xime.model.DefaultModelInstaller.waitingForWifiBytes.collectAsState()
    val updateState by com.kingzcheung.xime.update.AppUpdater.state.collectAsState()
    LaunchedEffect(Unit) { com.kingzcheung.xime.update.AppUpdater.checkIfDue(context) }
    val skippedUpdate by com.kingzcheung.xime.update.AppUpdater.skipped.collectAsState()
    val updatePrompt = rememberAppUpdatePrompt()
    AppUpdatePromptDialogs(updatePrompt)

    val sentenceModel by com.kingzcheung.xime.model.SentenceModelGuarantee.status.collectAsState()
    LaunchedEffect(Unit) { com.kingzcheung.xime.model.SentenceModelGuarantee.ensure(context) }

    var showReleaseNotesNotice by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        showReleaseNotesNotice = withContext(Dispatchers.IO) {
            com.kingzcheung.xime.update.ReleaseNotes.shouldPromptNow(context)
        }
    }

    val navTabs = remember {
        listOf(
            LiquidNavTab("dashboard", "概览", Icons.Rounded.GridView),
            LiquidNavTab("input", "输入", Icons.Rounded.Keyboard),
            LiquidNavTab("look", "外观", Icons.Rounded.Palette),
            LiquidNavTab("more", "更多", Icons.Rounded.Tune),
        )
    }
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { navTabs.size })

    val density = LocalDensity.current
    val imeBottomPx = WindowInsets.ime.getBottom(density)
    val imeVisible = imeBottomPx > 0
    val imeBottomDp = with(density) { imeBottomPx.toDp() }
    val bottomBarClearance = if (imeVisible) imeBottomDp + 16.dp else 112.dp

    val backdrop = rememberLayerBackdrop()

    Box(Modifier.fillMaxSize()) {
        // 内容画布层：由 AndroidLiquidGlass 的 layerBackdrop 实时录制背景与滚动页面，供底部液态玻璃导航栏折射与色散
        Box(
            modifier = Modifier
                .fillMaxSize()
                .layerBackdrop(backdrop),
        ) {
            LiquidAmbientBackdrop(palette)

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding(),
            ) {
                // 顶部极简标题栏（类 FlClash 左侧大标题 + 右侧圆形液态玻璃搜索按钮）
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    AnimatedContent(
                        targetState = pagerState.currentPage,
                        transitionSpec = {
                            fadeIn(tween(110)) togetherWith fadeOut(tween(80))
                        },
                        label = "liquidHeaderTitle",
                    ) { page ->
                        val headerTitle = when (page) {
                            0 -> "18输入法"
                            1 -> stringResource(R.string.section_input)
                            2 -> stringResource(R.string.section_look)
                            else -> "更多"
                        }
                        Text(
                            text = headerTitle,
                            color = palette.textPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    LiquidGlassCircleButton(
                        icon = if (searchOpen) Icons.Rounded.Close else Icons.Rounded.Search,
                        contentDescription = if (searchOpen) "关闭搜索" else "搜索设置",
                        palette = palette,
                        active = searchOpen,
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            searchOpen = !searchOpen
                            if (!searchOpen) searchQuery = ""
                        },
                        modifier = Modifier.testTag("liquid-search-toggle"),
                    )
                }

                // 展开式液态玻璃搜索栏
                AnimatedVisibility(
                    visible = searchOpen,
                    enter = expandVertically(spring(stiffness = 460f)) + fadeIn(tween(150)),
                    exit = shrinkVertically(spring(stiffness = 500f)) + fadeOut(tween(120)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        SettingsSearchField(searchQuery, { searchQuery = it })
                        if (searchQuery.isNotBlank()) {
                            SettingsSearchResults(searchQuery) { entry ->
                                if (entry.target == SEARCH_TARGET_CUSTOM_LAYOUT) {
                                    context.startActivity(Intent(context, com.kingzcheung.xime.CustomLayoutActivity::class.java))
                                } else if (isKeyEditorTarget(entry.target)) {
                                    openKeyEditorTarget(context, entry.target)
                                } else {
                                    onNavigateToRoute(entry.target)
                                }
                            }
                        }
                    }
                }

                // 四页全部常驻内存（仅 4 个轻量设置页），避免切换页签时现场构建导致掉帧
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    beyondViewportPageCount = 3,
                ) { page ->
                    val listPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = bottomBarClearance,
                    )
                    when (page) {
                        0 -> DashboardTabPage(
                            palette = palette,
                            entryStatus = entryStatus,
                            sentenceModel = sentenceModel,
                            waitingModelBytes = waitingModelBytes,
                            updateState = updateState,
                            skippedUpdate = skippedUpdate,
                            onShowUpdateNotes = { release -> updatePrompt.notesFor = release },
                            showReleaseNotesNotice = showReleaseNotesNotice,
                            testInputText = testInputText,
                            onTestInputChange = { testInputText = it },
                            testFocusRequester = testFocusRequester,
                            onDismissReleaseNotes = {
                                showReleaseNotesNotice = false
                                com.kingzcheung.xime.update.ReleaseNotes.markSeen(context)
                            },
                            onOpenReleaseNotes = {
                                showReleaseNotesNotice = false
                                onNavigateToRoute(SettingsRoutes.ReleaseNotes)
                            },
                            onNavigateToTheme = onNavigateToTheme,
                            onNavigateToAbout = onNavigateToAbout,
                            onNavigateToRoute = onNavigateToRoute,
                            onRefreshStatus = { entryStatus = readMainEntryStatus(context) },
                            contentPadding = listPadding,
                        )
                        1 -> InputTabPage(
                            palette = palette,
                            onNavigateToLanguages = onNavigateToLanguages,
                            onNavigateToLayoutDisplay = onNavigateToLayoutDisplay,
                            onNavigateToRoute = onNavigateToRoute,
                            contentPadding = listPadding,
                        )
                        2 -> AppearanceTabPage(
                            palette = palette,
                            entryStatus = entryStatus,
                            onNavigateToTheme = onNavigateToTheme,
                            onNavigateToKeyEffect = onNavigateToKeyEffect,
                            onNavigateToRoute = onNavigateToRoute,
                            contentPadding = listPadding,
                        )
                        else -> MoreTabPage(
                            palette = palette,
                            entryStatus = entryStatus,
                            onNavigateToDictionary = onNavigateToDictionary,
                            onNavigateToSmartPrediction = onNavigateToSmartPrediction,
                            onNavigateToSpeechToText = onNavigateToSpeechToText,
                            onNavigateToClipboard = onNavigateToClipboard,
                            onNavigateToAbout = onNavigateToAbout,
                            onNavigateToRoute = onNavigateToRoute,
                            onRefreshStatus = { entryStatus = readMainEntryStatus(context) },
                            contentPadding = listPadding,
                        )
                    }
                }
            }
        }

        // 悬浮底部 AndroidLiquidGlass 液态玻璃导航栏（键盘弹起时轻柔隐藏，避免遮挡输入测试）
        AnimatedVisibility(
            visible = !imeVisible,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(100)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp)
                .fillMaxWidth(),
        ) {
            LiquidBottomTabs(
                selectedTabIndex = { pagerState.currentPage },
                onTabSelected = { index ->
                    val current = pagerState.currentPage
                    if (index != current) {
                        scope.launch {
                            if (kotlin.math.abs(index - current) == 1) {
                                pagerState.animateScrollToPage(
                                    index,
                                    animationSpec = spring(dampingRatio = 0.92f, stiffness = 680f),
                                )
                            } else {
                                // 跨多页切换直接落位，避免连续拖拽整屏穿透实时玻璃折射导致掉帧
                                pagerState.scrollToPage(index)
                            }
                        }
                    }
                },
                backdrop = backdrop,
                tabsCount = navTabs.size,
                isLightTheme = !palette.dark,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("liquid-glass-bottom-bar"),
            ) {
                navTabs.forEachIndexed { index, tab ->
                    LiquidBottomTab(
                        onClick = {
                            val current = pagerState.currentPage
                            if (index != current) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                scope.launch {
                                    if (kotlin.math.abs(index - current) == 1) {
                                        pagerState.animateScrollToPage(
                                            index,
                                            animationSpec = spring(dampingRatio = 0.92f, stiffness = 680f),
                                        )
                                    } else {
                                        pagerState.scrollToPage(index)
                                    }
                                }
                            }
                        },
                    ) {
                        Icon(
                            imageVector = tab.icon,
                            contentDescription = tab.label,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(22.dp),
                        )
                        Text(
                            text = tab.label,
                            color = palette.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardTabPage(
    palette: LiquidAppPalette,
    entryStatus: MainEntryStatus,
    sentenceModel: com.kingzcheung.xime.model.SentenceModelGuarantee.Status,
    waitingModelBytes: Long,
    updateState: com.kingzcheung.xime.update.AppUpdateState,
    skippedUpdate: String?,
    onShowUpdateNotes: (com.kingzcheung.xime.update.AppRelease) -> Unit,
    showReleaseNotesNotice: Boolean,
    testInputText: String,
    onTestInputChange: (String) -> Unit,
    testFocusRequester: FocusRequester,
    onDismissReleaseNotes: () -> Unit,
    onOpenReleaseNotes: () -> Unit,
    onNavigateToTheme: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val view = LocalView.current
    var darkMode by remember(entryStatus.darkMode) { mutableIntStateOf(entryStatus.darkMode) }
    var showPressBubble by remember(entryStatus.showPressBubble) { mutableStateOf(entryStatus.showPressBubble) }
    var preeditInInputBox by remember(entryStatus.preeditInInputBox) { mutableStateOf(entryStatus.preeditInInputBox) }
    var soundAndVibe by remember(entryStatus.soundOrVibrationEnabled) { mutableStateOf(entryStatus.soundOrVibrationEnabled) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        com.kingzcheung.xime.model.SentenceModelGuarantee.noticeText(sentenceModel)?.let { notice ->
            item(key = "sentence-model-notice") {
                LiquidGlassCard(palette) {
                    LiquidGlassSettingRow(
                        icon = Icons.TwoTone.CloudDownload,
                        title = "整句模型还没装好",
                        subtitle = notice,
                        palette = palette,
                        status = if (sentenceModel is com.kingzcheung.xime.model.SentenceModelGuarantee.Status.Downloading) "下载中" else "自动重试",
                        statusColor = palette.warning,
                        onClick = { onNavigateToRoute(SettingsRoutes.ModelLocal) },
                    )
                }
            }
        }
        if (waitingModelBytes > 0) {
            item(key = "wifi-model-notice") {
                LiquidGlassCard(palette) {
                    LiquidGlassSettingRow(
                        icon = Icons.TwoTone.CloudDownload,
                        title = stringResource(R.string.item_wait_wifi_title),
                        subtitle = stringResource(R.string.item_wait_wifi_summary, formatModelMegabytes(waitingModelBytes)),
                        palette = palette,
                        status = stringResource(R.string.status_wait_wifi),
                        statusColor = palette.warning,
                        onClick = { com.kingzcheung.xime.model.DefaultModelInstaller.allowMeteredDownload(context) },
                    )
                }
            }
        }
        pendingUpdate(updateState)
            ?.takeIf {
                updateState !is com.kingzcheung.xime.update.AppUpdateState.Available ||
                    !com.kingzcheung.xime.update.AppUpdater.isSkipped(it, skippedUpdate)
            }
            ?.let { release ->
                item(key = "app-update-notice") {
                    AppUpdateHomeNotice(
                        updateState,
                        release,
                        onShowNotes = { onShowUpdateNotes(release) },
                        onOpenAbout = onNavigateToAbout,
                    )
                }
            }
        if (showReleaseNotesNotice) {
            item(key = "release-notes-notice") {
                ReleaseNotesHomeNotice(
                    onOpen = onOpenReleaseNotes,
                    onDismiss = onDismissReleaseNotes,
                )
            }
        }

        // 卡片 1：类 FlClash 顶部核心状态仪（运行态呼吸点 + 当前主题 + 右侧发光蓝宝石大按钮）
        item(key = "hero-status-card") {
            val active = entryStatus.imeEnabled && entryStatus.imeSelected
            val statusLabel = when {
                active -> "运行中"
                entryStatus.imeEnabled -> "待切换"
                else -> "未启用"
            }
            val statusTint = if (active) palette.success else palette.warning
            val pulse = rememberInfiniteTransition(label = "statusDotPulse")
            val dotAlpha by pulse.animateFloat(
                initialValue = 0.5f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
                label = "statusDotAlpha",
            )
            val heroBtnInteraction = remember { MutableInteractionSource() }
            val heroPressed by heroBtnInteraction.collectIsPressedAsState()
            val heroScale by animateFloatAsState(
                targetValue = if (heroPressed) 0.92f else 1f,
                animationSpec = spring(dampingRatio = 0.68f, stiffness = 560f),
                label = "heroBtnScale",
            )

            LiquidGlassCard(palette = palette, contentPadding = 18.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(statusTint.copy(alpha = if (active) dotAlpha else 1f)),
                            )
                            Spacer(Modifier.width(7.dp))
                            Text(
                                text = "状态",
                                color = palette.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(statusTint.copy(alpha = if (palette.dark) 0.16f else 0.12f))
                                    .padding(horizontal = 9.dp, vertical = 2.dp),
                            ) {
                                Text(
                                    text = statusLabel,
                                    color = statusTint,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = if (active) "已设为默认输入法" else if (entryStatus.imeEnabled) "点右侧按钮切至 18输入法" else "点右侧按钮启用 18输入法",
                            color = palette.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(Modifier.height(8.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroPillBadge(text = "26键 / 九键", palette = palette)
                            HeroPillBadge(text = "v${BuildConfig.VERSION_NAME}", palette = palette)
                        }
                    }

                    Spacer(Modifier.width(12.dp))

                    // 右侧发光蓝宝石大按钮（参考 FlClash 电源圆钮）
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer {
                                scaleX = heroScale
                                scaleY = heroScale
                            }
                            .clip(CircleShape)
                            .background(palette.accent.copy(alpha = if (palette.dark) 0.22f else 0.14f))
                            .clickable(
                                interactionSource = heroBtnInteraction,
                                indication = null,
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                when {
                                    !entryStatus.imeEnabled -> {
                                        context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                                    }
                                    !entryStatus.imeSelected -> {
                                        val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                        imm.showInputMethodPicker()
                                    }
                                    else -> {
                                        runCatching { testFocusRequester.requestFocus() }
                                    }
                                }
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .shadow(
                                    elevation = 12.dp,
                                    shape = CircleShape,
                                    ambientColor = palette.accent.copy(alpha = 0.5f),
                                    spotColor = palette.accent.copy(alpha = 0.6f),
                                )
                                .clip(CircleShape)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            palette.accent,
                                            Color(0xFF1A63E6),
                                        ),
                                    ),
                                )
                                .border(
                                    width = 1.dp,
                                    brush = Brush.verticalGradient(
                                        listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                                    ),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (active) Icons.Rounded.Keyboard else Icons.Rounded.PowerSettingsNew,
                                contentDescription = if (active) "测试输入法" else "启用或选择输入法",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }
                }

                if (!active) {
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        QuickSetupActionPill(
                            label = if (entryStatus.imeEnabled) "1. 已启用" else "1. 启用输入法",
                            done = entryStatus.imeEnabled,
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            onClick = { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS)) },
                        )
                        QuickSetupActionPill(
                            label = if (entryStatus.imeSelected) "2. 已选中" else "2. 选择输入法",
                            done = entryStatus.imeSelected,
                            palette = palette,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val imm = context.getSystemService(android.content.Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showInputMethodPicker()
                            },
                        )
                    }
                }
            }
        }

        // 卡片 2：类 FlClash 蓝宝石三段式外观切换（浅色 | 深色 | 跟随系统）
        item(key = "appearance-mode-card") {
            LiquidGlassCard(palette = palette, contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.textSecondary,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "外观模式",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                Spacer(Modifier.height(12.dp))
                val modeOptions = remember {
                    listOf(
                        Icons.Rounded.LightMode to "浅色",
                        Icons.Rounded.DarkMode to "深色",
                        Icons.Rounded.BrightnessAuto to "跟随系统",
                    )
                }
                val selectedSegment = when (darkMode) {
                    0 -> 0
                    1 -> 1
                    else -> 2
                }
                LiquidSegmentedControl(
                    options = modeOptions,
                    selectedIndex = selectedSegment,
                    palette = palette,
                    onSelect = { seg ->
                        val targetMode = when (seg) {
                            0 -> 0
                            1 -> 1
                            else -> 2
                        }
                        darkMode = targetMode
                        SettingsPreferences.setDarkMode(context, targetMode)
                        onRefreshStatus()
                    },
                )
            }
        }

        // 卡片 3：类 FlClash 双列 Bento 磁贴（当前主题 + 按压气泡）
        item(key = "bento-tiles-card") {
            LiquidGlassCard(palette = palette, contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    BentoMetricTile(
                        title = "当前主题",
                        value = entryStatus.themeName.ifEmpty { "iOS 18 原生" },
                        hint = "点击切换配色与材质",
                        accent = palette.accent,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = onNavigateToTheme,
                    )
                    BentoMetricTile(
                        title = "按压弹出气泡",
                        value = if (showPressBubble) "已开启" else "已关闭",
                        hint = "水滴弹出 · 点击切换",
                        accent = if (showPressBubble) palette.success else palette.textSecondary,
                        palette = palette,
                        modifier = Modifier.weight(1f),
                        onClick = {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            val next = !showPressBubble
                            showPressBubble = next
                            SettingsPreferences.setShowPressBubble(context, next)
                            onRefreshStatus()
                        },
                    )
                }
            }
        }

        // 卡片 4：类 FlClash 快捷开关卡（输入框显示拼音 + 按键音效与震动）
        item(key = "quick-toggles-card") {
            LiquidGlassCard(palette = palette) {
                LiquidGlassToggleRow(
                    icon = Icons.TwoTone.TableChart,
                    title = "拼音显示在输入框",
                    subtitle = if (preeditInInputBox) "已开启 · 边打边在输入框内呈现拼音" else "已关闭 · 拼音显示在候选栏上方",
                    checked = preeditInInputBox,
                    palette = palette,
                    onCheckedChange = { enabled ->
                        preeditInInputBox = enabled
                        SettingsPreferences.setInputTextLocation(
                            context,
                            if (enabled) SettingsPreferences.INPUT_TEXT_INPUT_BOX else SettingsPreferences.INPUT_TEXT_CANDIDATE_BAR,
                        )
                        onRefreshStatus()
                    },
                )
                LiquidRowDivider(palette)
                LiquidGlassToggleRow(
                    icon = Icons.TwoTone.VolumeUp,
                    title = "按键音效与震动",
                    subtitle = if (soundAndVibe) "已开启 · 清脆敲击反馈" else "已静音 · 静默输入",
                    checked = soundAndVibe,
                    palette = palette,
                    onCheckedChange = { enabled ->
                        soundAndVibe = enabled
                        SettingsPreferences.setSoundAndVibrationEnabled(context, enabled)
                        onRefreshStatus()
                    },
                )
            }
        }

        // 卡片 5：随时试打玻璃测试框
        item(key = "inline-typing-test") {
            LiquidGlassCard(palette = palette, contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "打字体验测试",
                        color = palette.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (testInputText.isNotEmpty()) {
                        TextButton(
                            onClick = { onTestInputChange("") },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.action_clear),
                                color = palette.accent,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                val fieldShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(fieldShape)
                        .background(palette.innerTileFill)
                        .border(0.75.dp, palette.cardRimBrush, fieldShape)
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                ) {
                    if (testInputText.isEmpty()) {
                        Text(
                            text = stringResource(R.string.test_input_hint),
                            color = palette.textSecondary.copy(alpha = 0.72f),
                            fontSize = 14.5.sp,
                        )
                    }
                    BasicTextField(
                        value = testInputText,
                        onValueChange = onTestInputChange,
                        textStyle = TextStyle(
                            color = palette.textPrimary,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                        ),
                        cursorBrush = SolidColor(palette.accent),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(testFocusRequester),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroPillBadge(
    text: String,
    palette: LiquidAppPalette,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(palette.innerTileFill)
            .border(0.6.dp, palette.divider, RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            color = palette.textSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun QuickSetupActionPill(
    label: String,
    done: Boolean,
    palette: LiquidAppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .clip(shape)
            .background(
                if (done) palette.success.copy(alpha = if (palette.dark) 0.16f else 0.12f)
                else palette.accent.copy(alpha = if (palette.dark) 0.20f else 0.12f),
            )
            .border(
                0.7.dp,
                if (done) palette.success.copy(alpha = 0.35f) else palette.accent.copy(alpha = 0.35f),
                shape,
            )
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (done) palette.success else palette.accent,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun BentoMetricTile(
    title: String,
    value: String,
    hint: String,
    accent: Color,
    palette: LiquidAppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 580f),
        label = "bentoTileScale",
    )
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(palette.innerTileFill)
            .border(0.7.dp, palette.cardRimBrush, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Text(
            text = title,
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = value,
            color = accent,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = hint,
            color = palette.textSecondary.copy(alpha = 0.78f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun InputTabPage(
    palette: LiquidAppPalette,
    onNavigateToLanguages: () -> Unit,
    onNavigateToLayoutDisplay: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "input-group") {
            LiquidSectionHeader(stringResource(R.string.section_input), palette)
            LiquidGlassCard(palette) {
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Language,
                    title = stringResource(R.string.item_languages_title),
                    subtitle = stringResource(R.string.item_languages_summary),
                    palette = palette,
                    searchKey = "语言与方案",
                    onClick = onNavigateToLanguages,
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Keyboard,
                    title = stringResource(R.string.item_layouts_title),
                    subtitle = stringResource(R.string.item_layouts_summary),
                    palette = palette,
                    searchKey = "键盘布局",
                    onClick = onNavigateToLayoutDisplay,
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Swipe,
                    title = stringResource(R.string.item_gestures_title),
                    subtitle = stringResource(R.string.item_gestures_summary),
                    palette = palette,
                    searchKey = "按键与手势",
                    onClick = { onNavigateToRoute("${SettingsRoutes.LayoutDisplay}?page=gestures") },
                )
            }
        }
    }
}

@Composable
private fun AppearanceTabPage(
    palette: LiquidAppPalette,
    entryStatus: MainEntryStatus,
    onNavigateToTheme: () -> Unit,
    onNavigateToKeyEffect: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    contentPadding: PaddingValues,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "appearance-group") {
            LiquidSectionHeader(stringResource(R.string.section_look), palette)
            LiquidGlassCard(palette) {
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Palette,
                    title = stringResource(R.string.item_theme_title),
                    subtitle = stringResource(R.string.item_theme_summary),
                    palette = palette,
                    status = entryStatus.themeName,
                    statusColor = palette.accent,
                    searchKey = "主题与外观",
                    onClick = onNavigateToTheme,
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.TableChart,
                    title = stringResource(R.string.item_candidates_title),
                    subtitle = stringResource(R.string.item_candidates_summary),
                    palette = palette,
                    searchKey = "候选词",
                    onClick = { onNavigateToRoute("${SettingsRoutes.LayoutDisplay}?page=candidates") },
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Vibration,
                    title = stringResource(R.string.item_key_effect_title),
                    subtitle = stringResource(R.string.item_key_effect_summary),
                    palette = palette,
                    searchKey = "按键效果",
                    onClick = onNavigateToKeyEffect,
                )
            }
        }
    }
}

@Composable
private fun MoreTabPage(
    palette: LiquidAppPalette,
    entryStatus: MainEntryStatus,
    onNavigateToDictionary: () -> Unit,
    onNavigateToSmartPrediction: () -> Unit,
    onNavigateToSpeechToText: () -> Unit,
    onNavigateToClipboard: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    var sttEnabled by remember(entryStatus.sttEnabled) { mutableStateOf(entryStatus.sttEnabled) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "smart-group") {
            LiquidSectionHeader(stringResource(R.string.section_smart), palette)
            LiquidGlassCard(palette) {
                LiquidGlassSettingRow(
                    icon = Icons.AutoMirrored.TwoTone.MenuBook,
                    title = stringResource(R.string.item_dictionary_title),
                    subtitle = stringResource(R.string.item_dictionary_summary),
                    palette = palette,
                    searchKey = "词库",
                    onClick = onNavigateToDictionary,
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.AutoAwesome,
                    title = stringResource(R.string.item_prediction_title),
                    subtitle = stringResource(R.string.item_prediction_summary),
                    palette = palette,
                    searchKey = "智能联想",
                    onClick = onNavigateToSmartPrediction,
                )
                LiquidRowDivider(palette)
                LiquidGlassToggleRow(
                    icon = Icons.TwoTone.GraphicEq,
                    title = stringResource(R.string.item_speech_title),
                    subtitle = stringResource(R.string.item_speech_summary),
                    checked = sttEnabled,
                    palette = palette,
                    searchKey = "语音转文本",
                    onClick = onNavigateToSpeechToText,
                    onCheckedChange = { enabled ->
                        sttEnabled = enabled
                        SettingsPreferences.setSttEnabled(context, enabled)
                        onRefreshStatus()
                    },
                )
            }
        }

        item(key = "system-group") {
            LiquidSectionHeader(stringResource(R.string.section_system), palette)
            LiquidGlassCard(palette) {
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.ContentPaste,
                    title = stringResource(R.string.item_clipboard_title),
                    subtitle = stringResource(R.string.item_clipboard_summary),
                    palette = palette,
                    searchKey = "剪贴板",
                    onClick = onNavigateToClipboard,
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.MoreHoriz,
                    title = stringResource(R.string.item_other_title),
                    subtitle = stringResource(
                        if (BuildConfig.DEV_TOOLS || BuildConfig.DEBUG)
                            R.string.item_other_summary_with_language
                        else R.string.item_other_summary,
                    ),
                    palette = palette,
                    searchKey = "其他设置",
                    onClick = { onNavigateToRoute(SettingsRoutes.Other) },
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Info,
                    title = stringResource(R.string.item_about_title),
                    subtitle = stringResource(R.string.item_about_summary),
                    palette = palette,
                    status = "v${BuildConfig.VERSION_NAME}",
                    statusColor = palette.accent,
                    searchKey = "关于 18输入法",
                    onClick = onNavigateToAbout,
                )
            }
        }
    }
}

/** 首页入口与仪表盘状态快照。 */
internal data class MainEntryStatus(
    val imeEnabled: Boolean = false,
    val imeSelected: Boolean = false,
    val keyboardConnected: Boolean = false,
    val themeName: String = "",
    val sttEnabled: Boolean = false,
    val darkMode: Int = 2,
    val showPressBubble: Boolean = true,
    val preeditInInputBox: Boolean = true,
    val soundOrVibrationEnabled: Boolean = true,
)

internal fun readMainEntryStatus(context: android.content.Context): MainEntryStatus {
    val input = context.getSystemService(android.content.Context.INPUT_SERVICE) as? android.hardware.input.InputManager
    val devices: List<android.view.InputDevice> =
        input?.let { manager -> manager.inputDeviceIds.map { id -> manager.getInputDevice(id) }.filterNotNull() }.orEmpty()
    val theme = com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(SettingsPreferences.getKeyboardTheme(context)).name
    val glass = com.kingzcheung.xime.settings.FrostedGlassPreferences.read(context).enabled
    return MainEntryStatus(
        imeEnabled = isCyimeEnabled(context),
        imeSelected = isCyimeSelected(context),
        keyboardConnected = com.kingzcheung.xime.service.hasPhysicalTextKeyboard(
            devices,
            com.kingzcheung.xime.settings.HardwareKeyboardPreferences.typedKeyboards(context),
        ),
        themeName = if (glass) context.getString(R.string.status_glass_suffix, theme) else theme,
        sttEnabled = SettingsPreferences.isSttEnabled(context),
        darkMode = SettingsPreferences.getEffectiveDarkMode(context),
        showPressBubble = SettingsPreferences.shouldShowPressBubble(context),
        preeditInInputBox = SettingsPreferences.getInputTextLocation(context) == SettingsPreferences.INPUT_TEXT_INPUT_BOX,
        soundOrVibrationEnabled = SettingsPreferences.isSoundEnabled(context) || SettingsPreferences.isVibrationEnabled(context),
    )
}

/** 下载提示里的大小：和模型管理里写的 MB 一样按 1024 × 1024 字节算，取整。 */
internal fun formatModelMegabytes(bytes: Long): String = "${(bytes + 524_288) / 1_048_576} MB"
