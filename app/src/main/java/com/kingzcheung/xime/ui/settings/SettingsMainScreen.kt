package com.kingzcheung.xime.ui.settings

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.HapticFeedbackConstants
import android.view.inputmethod.InputMethodManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.twotone.MenuBook
import androidx.compose.material.icons.automirrored.twotone.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.twotone.Backup
import androidx.compose.material.icons.twotone.CloudDownload
import androidx.compose.material.icons.twotone.GraphicEq
import androidx.compose.material.icons.twotone.Hearing
import androidx.compose.material.icons.twotone.Info
import androidx.compose.material.icons.twotone.Keyboard
import androidx.compose.material.icons.twotone.Palette
import androidx.compose.material.icons.twotone.PictureInPictureAlt
import androidx.compose.material.icons.twotone.Sms
import androidx.compose.material.icons.twotone.TableChart
import androidx.compose.material.icons.twotone.TouchApp
import androidx.compose.material.icons.twotone.Translate
import androidx.compose.material.icons.twotone.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TextButton
import com.kingzcheung.xime.settings.AppLanguage
import com.kingzcheung.xime.settings.AppLanguages
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.BuildConfig
import com.kingzcheung.xime.R
import com.kingzcheung.xime.service.FeedbackManager
import com.kingzcheung.xime.settings.SettingsPreferences
import com.kingzcheung.xime.settings.SpellingPatches
import com.kingzcheung.xime.ui.i18n.Text
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.catalog.components.LiquidBottomTab
import com.kyant.backdrop.catalog.components.LiquidBottomTabs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** 语义色阶（iOS 26 彩色微光图标徽章体系）。 */
private object LiquidTint {
    val Sapphire = Color(0xFF2F80FF)
    val Indigo = Color(0xFF6366F1)
    val Cyan = Color(0xFF06B6D4)
    val Violet = Color(0xFFA855F7)
    val Amber = Color(0xFFF59E0B)
    val Emerald = Color(0xFF10B981)
    val Sky = Color(0xFF0EA5E9)
    val Coral = Color(0xFFF97316)
    val Slate = Color(0xFF64748B)
    val WeChatGreen = Color(0xFF07C160)
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun SettingsMainContent(
    onNavigateToSchema: () -> Unit = {},
    onNavigateToMarket: () -> Unit = {},
    onNavigateToTheme: () -> Unit,
    onNavigateToKeyEffect: () -> Unit,
    onNavigateToLayoutDisplay: () -> Unit,
    onNavigateToDictionary: () -> Unit,
    onNavigateToPlugins: () -> Unit = {},
    onNavigateToModelLocal: () -> Unit = {},
    onNavigateToHandwritingTraining: () -> Unit = {},
    onNavigateToSmartPrediction: () -> Unit = {},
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

    var entryStatus by remember { mutableStateOf(readMainEntryStatus(context)) }
    // 仅在回到前台时于 IO 线程刷新系统输入法状态，避免主线程轮询卡顿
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
                // 顶部大标题 + 双圆形液态玻璃快捷按钮（微信风模拟聊天 + 搜索）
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
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LiquidGlassCircleButton(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            contentDescription = "模拟聊天测试",
                            palette = palette,
                            active = false,
                            onClick = {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onNavigateToRoute(SettingsRoutes.ChatPlayground)
                            },
                            modifier = Modifier.testTag("liquid-chat-playground"),
                        )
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

                // 四页常驻内存，切换零掉帧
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
                            entryStatus = entryStatus,
                            onNavigateToLayoutDisplay = onNavigateToLayoutDisplay,
                            onNavigateToRoute = onNavigateToRoute,
                            onRefreshStatus = { entryStatus = readMainEntryStatus(context) },
                            contentPadding = listPadding,
                        )
                        2 -> AppearanceTabPage(
                            palette = palette,
                            entryStatus = entryStatus,
                            onNavigateToTheme = onNavigateToTheme,
                            onNavigateToKeyEffect = onNavigateToKeyEffect,
                            onRefreshStatus = { entryStatus = readMainEntryStatus(context) },
                            contentPadding = listPadding,
                        )
                        else -> MoreTabPage(
                            palette = palette,
                            entryStatus = entryStatus,
                            onNavigateToDictionary = onNavigateToDictionary,
                            onNavigateToSpeechToText = onNavigateToSpeechToText,
                            onNavigateToClipboard = onNavigateToClipboard,
                            onNavigateToBackup = onNavigateToBackup,
                            onNavigateToAbout = onNavigateToAbout,
                            onNavigateToRoute = onNavigateToRoute,
                            onRefreshStatus = { entryStatus = readMainEntryStatus(context) },
                            contentPadding = listPadding,
                        )
                    }
                }
            }
        }

        // 悬浮底部 AndroidLiquidGlass 液态玻璃导航栏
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
    var autoFloating by remember(entryStatus.autoFloatingSmallWindow) { mutableStateOf(entryStatus.autoFloatingSmallWindow) }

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
                        iconTint = palette.warning,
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
                        iconTint = palette.warning,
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

        // 卡片 1：核心状态仪表盘（呼吸状态点 + 关键状态徽章 + 右侧发光蓝宝石圆钮）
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
                initialValue = 0.45f,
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
                            LiquidStatusPill(text = statusLabel, color = statusTint, palette = palette)
                        }

                        Spacer(Modifier.height(14.dp))

                        Text(
                            text = if (active) "已设为默认输入法" else if (entryStatus.imeEnabled) "点右侧按钮切至 18输入法" else "点右侧按钮启用 18输入法",
                            color = palette.textPrimary,
                            fontSize = 17.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(Modifier.height(9.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            HeroPillBadge(text = "26键 / 九键", palette = palette)
                            HeroPillBadge(text = "v${BuildConfig.VERSION_NAME}", palette = palette)
                        }
                    }

                    Spacer(Modifier.width(12.dp))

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
                                        onNavigateToRoute(SettingsRoutes.ChatPlayground)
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
                                contentDescription = if (active) "模拟聊天试打" else "启用或选择输入法",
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

        // 卡片 2：三段式外观切换（浅色 | 深色 | 跟随系统）
        item(key = "appearance-mode-card") {
            LiquidGlassCard(palette = palette, contentPadding = 16.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = LiquidTint.Violet,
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

        // 卡片 3：双列 Bento 磁贴（当前主题 + 小窗自动悬浮）
        item(key = "bento-tiles-card") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BentoFeatureTile(
                    icon = Icons.Rounded.Palette,
                    iconTint = LiquidTint.Violet,
                    title = "当前主题",
                    value = entryStatus.themeName.ifEmpty { "iOS 18 原生" },
                    hint = "点击切换风格与配色",
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToTheme,
                )
                BentoFeatureTile(
                    icon = Icons.Rounded.PictureInPictureAlt,
                    iconTint = if (autoFloating) LiquidTint.Indigo else palette.textSecondary,
                    title = "横屏 / 游戏小窗",
                    value = if (autoFloating) "自动悬浮" else "已关闭",
                    hint = if (autoFloating) "仅横屏/游戏开启" else "点击开启横屏悬浮",
                    valueTint = if (autoFloating) palette.success else palette.textSecondary,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        val next = !autoFloating
                        autoFloating = next
                        SettingsPreferences.setAutoFloatingSmallWindowEnabled(context, next)
                        onRefreshStatus()
                    },
                )
            }
        }

        // 卡片 4：高频快捷开关卡（输入框显示拼音 + 按键音效与震动 + 按压水滴气泡）
        item(key = "quick-toggles-card") {
            LiquidGlassCard(palette = palette) {
                LiquidGlassToggleRow(
                    icon = Icons.TwoTone.TableChart,
                    title = "拼音显示在输入框",
                    subtitle = if (preeditInInputBox) "已开启 · 边打边在输入框内呈现拼音" else "已关闭 · 拼音显示在候选栏上方",
                    checked = preeditInInputBox,
                    palette = palette,
                    iconTint = LiquidTint.Sapphire,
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
                    icon = Icons.AutoMirrored.TwoTone.VolumeUp,
                    title = "按键音效与震动",
                    subtitle = if (soundAndVibe) "已开启 · iOS 18 清脆敲击反馈" else "已静音 · 静默输入",
                    checked = soundAndVibe,
                    palette = palette,
                    iconTint = LiquidTint.Amber,
                    onCheckedChange = { enabled ->
                        soundAndVibe = enabled
                        SettingsPreferences.setSoundAndVibrationEnabled(context, enabled)
                        onRefreshStatus()
                    },
                )
                LiquidRowDivider(palette)
                LiquidGlassToggleRow(
                    icon = Icons.TwoTone.TouchApp,
                    title = "按压弹出气泡",
                    subtitle = if (showPressBubble) "已开启 · iOS 18 水滴放大弹窗" else "已关闭 · 仅键面变色反馈",
                    checked = showPressBubble,
                    palette = palette,
                    iconTint = LiquidTint.Violet,
                    onCheckedChange = { enabled ->
                        showPressBubble = enabled
                        SettingsPreferences.setShowPressBubble(context, enabled)
                        onRefreshStatus()
                    },
                )
            }
        }

        // 卡片 5：高仿微信模拟聊天测试入口卡
        item(key = "inline-typing-test") {
            val previewBg = if (palette.dark) Color(0xFF121417) else Color(0xFFEDEDED)
            val previewHeaderBg = if (palette.dark) Color(0xFF191B1F) else Color(0xFFE5E5E5)
            val incomingBg = if (palette.dark) Color(0xFF2B2D30) else Color(0xFFFFFFFF)
            val incomingFg = if (palette.dark) Color(0xFFEBEBEB) else Color(0xFF191919)
            val outgoingBg = if (palette.dark) Color(0xFF3EB575) else Color(0xFF95EC69)
            val outgoingFg = if (palette.dark) Color(0xFF0A1710) else Color(0xFF111111)

            LiquidGlassCard(
                palette = palette,
                contentPadding = 16.dp,
                modifier = Modifier
                    .clip(RoundedCornerShape(24.dp))
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onNavigateToRoute(SettingsRoutes.ChatPlayground)
                    },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                    ) {
                        LiquidIconBadge(
                            icon = Icons.Rounded.ChatBubbleOutline,
                            tint = LiquidTint.WeChatGreen,
                            palette = palette,
                            size = 32.dp,
                            iconSize = 17.dp,
                        )
                        Column {
                            Text(
                                text = "模拟聊天测试",
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "高仿微信气泡 · 回车直接发送",
                                color = palette.textSecondary,
                                fontSize = 11.5.sp,
                            )
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        LiquidStatusPill(text = "进入聊天", color = LiquidTint.WeChatGreen, palette = palette)
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = palette.textSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(previewBg)
                        .border(0.75.dp, palette.cardRimBrush, RoundedCornerShape(16.dp)),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(previewHeaderBg)
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "18小助手",
                            color = incomingFg.copy(alpha = 0.82f),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Start,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(LiquidTint.Sapphire),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text("18", color = Color.White, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(7.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(incomingBg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "试试 26 键、九键和长按连删吧 ~",
                                    color = incomingFg,
                                    fontSize = 12.5.sp,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(outgoingBg)
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                            ) {
                                Text(
                                    text = "点我立刻进去沉浸试打",
                                    color = outgoingFg,
                                    fontSize = 12.5.sp,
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
 * Tab 1 · 输入工坊：可视化 26 键 / 九键卡片 + 小窗自动悬浮 + 键盘布局与模糊音。
 * （已移除语言与方案、按键与手势。）
 */
@Composable
private fun InputTabPage(
    palette: LiquidAppPalette,
    entryStatus: MainEntryStatus,
    onNavigateToLayoutDisplay: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    var autoFloating by remember(entryStatus.autoFloatingSmallWindow) { mutableStateOf(entryStatus.autoFloatingSmallWindow) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 顶部可视化布局工坊：26 键 vs 九键双 Bento 卡片
        item(key = "layout-studio-cards") {
            LiquidSectionHeader("键盘布局", palette)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                LayoutSchematicBentoCard(
                    title = "26 键全键盘",
                    subtitle = "标准全拼 · 混输",
                    isNineKey = false,
                    accent = LiquidTint.Sapphire,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToRoute(LayoutInputCategory.Qwerty.route) },
                )
                LayoutSchematicBentoCard(
                    title = "iOS 18 九键",
                    subtitle = "原生 5×4 · 纤细字重",
                    isNineKey = true,
                    accent = LiquidTint.Cyan,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToRoute(LayoutInputCategory.Nine.route) },
                )
            }
        }

        // 小窗悬浮控制（仅横屏 / 游戏开启）
        item(key = "floating-and-size-group") {
            LiquidSectionHeader("小窗与悬浮", palette)
            LiquidGlassCard(palette) {
                LiquidGlassToggleRow(
                    icon = Icons.TwoTone.PictureInPictureAlt,
                    title = "横屏 / 游戏小窗自动悬浮",
                    subtitle = "仅在横屏打游戏或横屏挂微信小窗时自动切换紧凑悬浮键盘，竖屏保持全宽",
                    checked = autoFloating,
                    palette = palette,
                    iconTint = LiquidTint.Indigo,
                    searchKey = "横屏 / 游戏小窗自动悬浮",
                    onCheckedChange = { enabled ->
                        autoFloating = enabled
                        SettingsPreferences.setAutoFloatingSmallWindowEnabled(context, enabled)
                        onRefreshStatus()
                    },
                )
            }
        }

        // 输入偏好与模糊音
        item(key = "layout-and-fuzzy-group") {
            LiquidSectionHeader("输入偏好", palette)
            LiquidGlassCard(palette) {
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Keyboard,
                    title = "键盘布局与符号",
                    subtitle = "回车发送、成对符号、数字键盘设置",
                    palette = palette,
                    iconTint = LiquidTint.Sapphire,
                    searchKey = "键盘布局",
                    onClick = onNavigateToLayoutDisplay,
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Hearing,
                    title = "模糊音",
                    subtitle = "默认已开启全部 11 组常用模糊音（九键按数字模糊默认关）",
                    palette = palette,
                    iconTint = LiquidTint.Cyan,
                    status = if (entryStatus.fuzzyCount > 0) "已开 ${entryStatus.fuzzyCount} 组" else "已关闭",
                    statusColor = if (entryStatus.fuzzyCount > 0) palette.success else palette.textSecondary,
                    searchKey = "模糊音",
                    onClick = { onNavigateToRoute(SettingsRoutes.FuzzyPinyin) },
                )
            }
        }
    }
}

/**
 * Tab 2 · 外观与触感工坊：实时迷你 iOS 18 键盘预览 + 音色点按试听卡 + 深度外观与震动设置。
 * （已移除候选词设置入口。）
 */
@Composable
private fun AppearanceTabPage(
    palette: LiquidAppPalette,
    entryStatus: MainEntryStatus,
    onNavigateToTheme: () -> Unit,
    onNavigateToKeyEffect: () -> Unit,
    onRefreshStatus: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = remember(context) { SettingsPreferences.getPrefsPublic(context) }
    var soundStyle by remember(entryStatus.soundStyle) { mutableStateOf(entryStatus.soundStyle) }

    // 懒加载试听音频，避免冷启动占用首帧；离开时自动释放
    var previewFeedback by remember { mutableStateOf<FeedbackManager?>(null) }
    DisposableEffect(Unit) {
        onDispose { previewFeedback?.release() }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 实时迷你 iOS 18 键盘预览展台（实时映射当前选中主题配色）
        item(key = "mini-keyboard-showcase") {
            LiquidSectionHeader("视觉预览", palette)
            MiniIos18KeyboardShowcaseCard(
                palette = palette,
                themeId = entryStatus.themeId,
                themeName = entryStatus.themeName.ifEmpty { "iOS 18 原生" },
                onClick = onNavigateToTheme,
            )
        }

        // 一键切换并试听多套按键音色
        item(key = "quick-sound-style-card") {
            LiquidSectionHeader("按键音色", palette)
            LiquidGlassCard(palette = palette, contentPadding = 16.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "点按音色即可实时试听",
                        color = palette.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    LiquidStatusPill(
                        text = FeedbackManager.soundStyleTitle(soundStyle),
                        color = LiquidTint.Amber,
                        palette = palette,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FeedbackManager.ALL_SOUND_STYLES.chunked(2).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { (id, title, sub) ->
                                val selected = soundStyle == id
                                val pillShape = RoundedCornerShape(15.dp)
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(pillShape)
                                        .background(
                                            if (selected) LiquidTint.Amber.copy(alpha = if (palette.dark) 0.22f else 0.14f)
                                            else palette.innerTileFill,
                                        )
                                        .border(
                                            width = if (selected) 1.1.dp else 0.7.dp,
                                            color = if (selected) LiquidTint.Amber.copy(alpha = 0.65f) else palette.divider,
                                            shape = pillShape,
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            soundStyle = id
                                            prefs.edit().putString(FeedbackManager.KEY_SOUND_STYLE, id).apply()
                                            val fm = previewFeedback ?: FeedbackManager(context.applicationContext).also {
                                                it.initialize()
                                                previewFeedback = it
                                            }
                                            fm.playKeySound("standard")
                                            onRefreshStatus()
                                        }
                                        .padding(vertical = 10.dp, horizontal = 10.dp),
                                    horizontalAlignment = Alignment.Start,
                                ) {
                                    Text(
                                        text = title,
                                        color = if (selected) LiquidTint.Amber else palette.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = sub,
                                        color = palette.textSecondary,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                            if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 完整外观与按键效果设置入口
        item(key = "appearance-group") {
            LiquidSectionHeader("细节定制", palette)
            LiquidGlassCard(palette) {
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Palette,
                    title = stringResource(R.string.item_theme_title),
                    subtitle = "显示模式与多风格配色方案",
                    palette = palette,
                    iconTint = LiquidTint.Violet,
                    status = entryStatus.themeName,
                    statusColor = LiquidTint.Violet,
                    searchKey = "主题与外观",
                    onClick = onNavigateToTheme,
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Vibration,
                    title = stringResource(R.string.item_key_effect_title),
                    subtitle = "音量调节、马达震动与键面光效",
                    palette = palette,
                    iconTint = LiquidTint.Amber,
                    searchKey = "按键效果",
                    onClick = onNavigateToKeyEffect,
                )
            }
        }
    }
}

/**
 * Tab 3 · 更多：双列核心本地引擎磁贴（词库 / 离线语音）+ 剪贴板 / 备份 / 其他 / 关于。
 * （已移除智能联想入口。）
 */
@Composable
private fun MoreTabPage(
    palette: LiquidAppPalette,
    entryStatus: MainEntryStatus,
    onNavigateToDictionary: () -> Unit,
    onNavigateToSpeechToText: () -> Unit,
    onNavigateToClipboard: () -> Unit,
    onNavigateToBackup: () -> Unit,
    onNavigateToAbout: () -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    contentPadding: PaddingValues,
) {
    val context = LocalContext.current
    var sttEnabled by remember(entryStatus.sttEnabled) { mutableStateOf(entryStatus.sttEnabled) }

    // 一级菜单：新短信验证码自动复制（替代原剪贴板子页）
    fun hasSmsPermission() = ContextCompat.checkSelfPermission(context, Manifest.permission.RECEIVE_SMS) == PackageManager.PERMISSION_GRANTED
    var smsCodeEnabled by remember { mutableStateOf(SettingsPreferences.isSmsCodeEnabled(context) && hasSmsPermission()) }
    var smsPermissionDenied by rememberSaveable { mutableStateOf(false) }
    val smsPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        smsPermissionDenied = !granted
        SettingsPreferences.setSmsCodeEnabled(context, granted)
        smsCodeEnabled = granted
    }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        val granted = hasSmsPermission()
        if (smsPermissionDenied && granted) {
            smsPermissionDenied = false
            SettingsPreferences.setSmsCodeEnabled(context, true)
            smsCodeEnabled = true
        } else {
            smsCodeEnabled = granted && SettingsPreferences.isSmsCodeEnabled(context)
        }
    }

    // 一级菜单：界面语言（替代原其他设置子页）
    var currentLanguage by remember { mutableStateOf(AppLanguages.current(context)) }
    var languageDialogOpen by remember { mutableStateOf(false) }
    val languageSupported = AppLanguages.supported
    val currentLanguageLabel = if (currentLanguage == AppLanguage.SYSTEM) {
        stringResource(R.string.settings_app_language_system)
    } else {
        currentLanguage.nativeName
    }

    if (languageDialogOpen) {
        AlertDialog(
            onDismissRequest = { languageDialogOpen = false },
            containerColor = if (palette.dark) Color(0xFF1C2029) else Color(0xFFF6F8FC),
            title = {
                Text(
                    text = stringResource(R.string.settings_app_language),
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            text = {
                Column {
                    AppLanguage.entries.forEach { lang ->
                        val choose = {
                            languageDialogOpen = false
                            if (lang != currentLanguage) {
                                currentLanguage = lang
                                AppLanguages.set(context, lang)
                            }
                        }
                        val label = if (lang == AppLanguage.SYSTEM) {
                            stringResource(R.string.settings_app_language_system)
                        } else {
                            lang.nativeName
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = choose)
                                .padding(vertical = 8.dp, horizontal = 4.dp)
                                .testTag("app-language:${lang.name}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = lang == currentLanguage, onClick = choose)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = label,
                                color = palette.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = if (lang == currentLanguage) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_app_language_note),
                        color = palette.textSecondary,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { languageDialogOpen = false }) {
                    Text(stringResource(R.string.action_close), color = palette.accent)
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 顶部双列离线引擎 Bento 磁贴
        item(key = "offline-engines-bento") {
            LiquidSectionHeader("核心引擎", palette)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                BentoFeatureTile(
                    icon = Icons.AutoMirrored.TwoTone.MenuBook,
                    iconTint = LiquidTint.Emerald,
                    title = "本地词库",
                    value = "短语 · 查词",
                    hint = "我的短语与导入词库",
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToDictionary,
                )
                BentoFeatureTile(
                    icon = Icons.TwoTone.GraphicEq,
                    iconTint = if (sttEnabled) LiquidTint.Sky else palette.textSecondary,
                    title = "离线语音",
                    value = if (sttEnabled) "已开启" else "已关闭",
                    hint = "本地语音识别与配置",
                    valueTint = if (sttEnabled) palette.success else palette.textSecondary,
                    palette = palette,
                    modifier = Modifier.weight(1f),
                    onClick = onNavigateToSpeechToText,
                )
            }
        }

        item(key = "speech-toggle-group") {
            LiquidGlassCard(palette) {
                LiquidGlassToggleRow(
                    icon = Icons.TwoTone.GraphicEq,
                    title = stringResource(R.string.item_speech_title),
                    subtitle = stringResource(R.string.item_speech_summary),
                    checked = sttEnabled,
                    palette = palette,
                    iconTint = LiquidTint.Sky,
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
                LiquidGlassToggleRow(
                    icon = Icons.TwoTone.Sms,
                    title = "新短信验证码自动复制",
                    subtitle = "仅识别新短信里的验证码自动复制，不读历史短信，10 分钟后自动清除",
                    checked = smsCodeEnabled,
                    palette = palette,
                    iconTint = LiquidTint.Coral,
                    searchKey = "新短信验证码自动复制",
                    onCheckedChange = { checked ->
                        smsPermissionDenied = false
                        if (checked && !hasSmsPermission()) {
                            smsPermissionLauncher.launch(Manifest.permission.RECEIVE_SMS)
                        } else {
                            SettingsPreferences.setSmsCodeEnabled(context, checked)
                            smsCodeEnabled = checked
                        }
                    },
                )
                if (smsPermissionDenied) {
                    Text(
                        text = "未获得短信权限。请在系统设置 → 应用 → 18输入法 → 权限里允许接收短信，再回到这里。",
                        color = Color(0xFFFF5A5F),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                    )
                }
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Translate,
                    title = stringResource(R.string.settings_app_language),
                    subtitle = stringResource(
                        if (languageSupported) R.string.settings_app_language_summary
                        else R.string.settings_app_language_summary_old_android,
                    ),
                    palette = palette,
                    iconTint = LiquidTint.Cyan,
                    status = currentLanguageLabel,
                    statusColor = LiquidTint.Cyan,
                    searchKey = "界面语言",
                    onClick = {
                        if (languageSupported) {
                            languageDialogOpen = true
                        } else {
                            runCatching { context.startActivity(Intent(Settings.ACTION_LOCALE_SETTINGS)) }
                        }
                    },
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Backup,
                    title = "备份与恢复",
                    subtitle = "本地导出导入与 WebDAV 同步",
                    palette = palette,
                    iconTint = LiquidTint.Indigo,
                    searchKey = "备份与恢复",
                    onClick = onNavigateToBackup,
                )
                LiquidRowDivider(palette)
                LiquidGlassSettingRow(
                    icon = Icons.TwoTone.Info,
                    title = stringResource(R.string.item_about_title),
                    subtitle = stringResource(R.string.item_about_summary),
                    palette = palette,
                    iconTint = LiquidTint.Sapphire,
                    status = "v${BuildConfig.VERSION_NAME}",
                    statusColor = LiquidTint.Sapphire,
                    searchKey = "关于 18输入法",
                    onClick = onNavigateToAbout,
                )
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
private fun BentoFeatureTile(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    value: String,
    hint: String,
    palette: LiquidAppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    valueTint: Color = palette.textPrimary,
) {
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 580f),
        label = "bentoFeatureTileScale",
    )
    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(palette.cardFill)
            .border(0.85.dp, palette.cardRimBrush, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LiquidIconBadge(
                icon = icon,
                tint = iconTint,
                palette = palette,
                size = 36.dp,
                iconSize = 19.dp,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.55f),
                modifier = Modifier.size(18.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            color = palette.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            color = valueTint,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = hint,
            color = palette.textSecondary.copy(alpha = 0.78f),
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 可视化 26 键 / 九键微缩示意图 Bento 卡片。 */
@Composable
private fun LayoutSchematicBentoCard(
    title: String,
    subtitle: String,
    isNineKey: Boolean,
    accent: Color,
    palette: LiquidAppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(22.dp)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 580f),
        label = "layoutSchematicScale",
    )
    val keyBg = if (palette.dark) Color(0xFF3A3F4B) else Color(0xFFFFFFFF)
    val funcKeyBg = if (palette.dark) Color(0xFF272C36) else Color(0xFFD5DCE8)
    val stageBg = if (palette.dark) Color(0xFF101319) else Color(0xFFE4E9F2)

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(palette.cardFill)
            .border(0.85.dp, palette.cardRimBrush, shape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
            .padding(14.dp),
    ) {
        // 微缩键盘图形
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(stageBg)
                .padding(7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (!isNineKey) {
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    repeat(7) { Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(keyBg)) }
                }
                Row(
                    Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    repeat(6) { Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(keyBg)) }
                }
                Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.weight(1.2f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(funcKeyBg))
                    Box(Modifier.weight(3.6f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(keyBg))
                    Box(Modifier.weight(1.6f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(accent))
                }
            } else {
                repeat(3) { row ->
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Box(Modifier.weight(0.9f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(funcKeyBg))
                        repeat(3) { Box(Modifier.weight(1f).fillMaxSize().clip(RoundedCornerShape(3.dp)).background(keyBg)) }
                        Box(
                            Modifier
                                .weight(0.9f)
                                .fillMaxSize()
                                .clip(RoundedCornerShape(3.dp))
                                .background(if (row == 2) accent else funcKeyBg),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(11.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            color = palette.textSecondary,
            fontSize = 11.5.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** 外观页顶部实时迷你 iOS 18 键盘展台（跟随当前选中主题与浅色/深色实时渲染）。 */
@Composable
private fun MiniIos18KeyboardShowcaseCard(
    palette: LiquidAppPalette,
    themeId: String,
    themeName: String,
    onClick: () -> Unit,
) {
    val activeTheme = remember(themeId) {
        com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(themeId)
    }
    val kbBg = if (palette.dark) activeTheme.keyboardBgDark else activeTheme.keyboardBgLight
    val keyBg = if (palette.dark) activeTheme.keyBgDark else activeTheme.keyBgLight
    val funcKeyBg = if (palette.dark) activeTheme.specialKeyDark else activeTheme.specialKeyLight
    val keyFg = if (palette.dark) activeTheme.keyTextColorDark else activeTheme.keyTextColorLight
    val enterBg = (if (palette.dark) activeTheme.enterKeyDark else activeTheme.enterKeyLight) ?: palette.accent
    val enterFg = if (enterBg.luminance() < 0.5f) Color.White else Color(0xFF111111)

    LiquidGlassCard(
        palette = palette,
        contentPadding = 16.dp,
        modifier = Modifier
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidIconBadge(
                    icon = Icons.Rounded.Palette,
                    tint = LiquidTint.Violet,
                    palette = palette,
                    size = 30.dp,
                    iconSize = 16.dp,
                )
                Text(
                    text = themeName,
                    color = palette.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiquidStatusPill(text = "定制外观", color = LiquidTint.Violet, palette = palette)
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = palette.textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        // 迷你 iOS 18 键盘实时渲染
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(kbBg)
                .border(0.7.dp, palette.cardRimBrush, RoundedCornerShape(16.dp))
                .padding(horizontal = 8.dp, vertical = 9.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // 极简候选栏
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("我", "你", "那", "去", "等", "好").forEachIndexed { idx, w ->
                        Text(
                            text = w,
                            color = if (idx == 0) keyFg else keyFg.copy(alpha = 0.72f),
                            fontSize = 11.5.sp,
                            fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                        )
                    }
                }
                Text("∨", color = keyFg.copy(alpha = 0.55f), fontSize = 11.sp)
            }

            // 第一排 QWERTYUIOP
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                "qwertyuiop".forEach { ch ->
                    MiniKeyCap(ch.toString(), keyBg, keyFg, Modifier.weight(1f))
                }
            }
            // 第二排 ASDFGHJKL
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                "asdfghjkl".forEach { ch ->
                    MiniKeyCap(ch.toString(), keyBg, keyFg, Modifier.weight(1f))
                }
            }
            // 第四排 123 | 空格 | 发送
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                MiniKeyCap("123", funcKeyBg, keyFg, Modifier.weight(1.4f), fontSize = 10f)
                MiniKeyCap("空格", keyBg, keyFg, Modifier.weight(4.2f), fontSize = 10f)
                MiniKeyCap("发送", enterBg, enterFg, Modifier.weight(1.9f), fontSize = 10f)
            }
            // iOS 18 底部下巴栏（地球 + 语音）
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Public, contentDescription = null, tint = keyFg.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
                Icon(Icons.Rounded.Mic, contentDescription = null, tint = keyFg.copy(alpha = 0.78f), modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun MiniKeyCap(
    label: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier,
    fontSize: Float = 11f,
) {
    Box(
        modifier = modifier
            .height(25.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = fg,
            fontSize = fontSize.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
        )
    }
}

/** 首页入口与仪表盘状态快照。 */
internal data class MainEntryStatus(
    val imeEnabled: Boolean = false,
    val imeSelected: Boolean = false,
    val keyboardConnected: Boolean = false,
    val themeId: String = com.kingzcheung.xime.ui.theme.Ios18Theme.ID,
    val themeName: String = "",
    val sttEnabled: Boolean = false,
    val darkMode: Int = 2,
    val showPressBubble: Boolean = true,
    val preeditInInputBox: Boolean = true,
    val soundOrVibrationEnabled: Boolean = true,
    val autoFloatingSmallWindow: Boolean = true,
    val fuzzyCount: Int = 11,
    val soundStyle: String = FeedbackManager.SOUND_STYLE_IOS18,
)

internal fun readMainEntryStatus(context: android.content.Context): MainEntryStatus {
    val input = context.getSystemService(android.content.Context.INPUT_SERVICE) as? android.hardware.input.InputManager
    val devices: List<android.view.InputDevice> =
        input?.let { manager -> manager.inputDeviceIds.map { id -> manager.getInputDevice(id) }.filterNotNull() }.orEmpty()
    val themeId = SettingsPreferences.getKeyboardTheme(context)
    val theme = com.kingzcheung.xime.ui.theme.KeyboardThemes.getThemeById(themeId).name
    val prefs = SettingsPreferences.getPrefsPublic(context)
    return MainEntryStatus(
        imeEnabled = isCyimeEnabled(context),
        imeSelected = isCyimeSelected(context),
        keyboardConnected = com.kingzcheung.xime.service.hasPhysicalTextKeyboard(
            devices,
            com.kingzcheung.xime.settings.HardwareKeyboardPreferences.typedKeyboards(context),
        ),
        themeId = themeId,
        themeName = theme,
        sttEnabled = SettingsPreferences.isSttEnabled(context),
        darkMode = SettingsPreferences.getEffectiveDarkMode(context),
        showPressBubble = SettingsPreferences.shouldShowPressBubble(context),
        preeditInInputBox = SettingsPreferences.getInputTextLocation(context) == SettingsPreferences.INPUT_TEXT_INPUT_BOX,
        soundOrVibrationEnabled = SettingsPreferences.isSoundEnabled(context) || SettingsPreferences.isVibrationEnabled(context),
        autoFloatingSmallWindow = SettingsPreferences.isAutoFloatingSmallWindowEnabled(context),
        fuzzyCount = SpellingPatches.fuzzy(context).size,
        soundStyle = FeedbackManager.resolveKeySoundStyle(
            prefs.getString(FeedbackManager.KEY_SOUND_STYLE, null),
            hardware = false,
        ),
    )
}

/** 下载提示里的大小：和模型管理里写的 MB 一样按 1024 × 1024 字节算，取整。 */
internal fun formatModelMegabytes(bytes: Long): String = "${(bytes + 524_288) / 1_048_576} MB"
