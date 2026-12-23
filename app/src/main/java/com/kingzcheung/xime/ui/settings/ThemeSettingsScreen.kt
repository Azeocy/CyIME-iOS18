package com.kingzcheung.xime.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.kingzcheung.xime.settings.FrostedGlassProfiles
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.keyboard.rememberKeyboardInputPreferences
import com.kingzcheung.xime.ui.theme.KeyboardColorScheme
import com.kingzcheung.xime.ui.theme.KeyboardThemes
import com.kingzcheung.xime.viewmodel.ThemeSettingsViewModel

/**
 * 18输入法「主题与外观」精简旗舰版：
 * 仅保留「显示模式」（浅色 / 深色 / 跟随系统）与「配色方案」（含 6 套 18输入法 主打风格与经典色系），
 * 全面采用与主界面一致的 Liquid Glass 卡片与底部预览抽屉。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ThemeSettingsContent(
    onBack: () -> Unit,
    onThemeChanged: () -> Unit = {},
) {
    val viewModel: ThemeSettingsViewModel = viewModel()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val palette = rememberLiquidAppPalette()
    val glass = FrostedGlassProfiles(
        rememberKeyboardInputPreferences(false).frostedGlass,
        rememberKeyboardInputPreferences(true).frostedGlass,
    )

    var previewTheme by remember { mutableStateOf<KeyboardColorScheme?>(null) }
    val schemeId = KeyboardThemes.getThemeById(uiState.colorTheme).id
    val schemes = uiState.colorThemes.filter { it.id != com.kingzcheung.xime.ui.theme.CustomImageTheme.ID }
    val currentTheme = schemes.firstOrNull { it.id == schemeId } ?: KeyboardThemes.getThemeById(schemeId)

    KeyboardSettingsScaffold("主题与外观", onBack, preview = previewTheme == null) { modifier ->
        val listState = rememberSettingsSearchListState()
        LazyColumn(
            state = listState,
            modifier = modifier
                .settingsGutterScroll(listState)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = keyboardPreviewContentPadding(),
        ) {
            item(key = "theme-display-mode") {
                LiquidSectionHeader("显示模式", palette)
                LiquidGlassCard(
                    palette = palette,
                    contentPadding = 16.dp,
                    modifier = Modifier.settingsSearchAnchor("显示模式", bleed = 6.dp, bleedVertical = 6.dp),
                ) {
                    val modeOptions = remember {
                        listOf(
                            Icons.Rounded.LightMode to "浅色",
                            Icons.Rounded.DarkMode to "深色",
                            Icons.Rounded.BrightnessAuto to "跟随系统",
                        )
                    }
                    val selectedSegment = when (uiState.darkMode) {
                        0 -> 0
                        1 -> 1
                        else -> 2
                    }
                    LiquidSegmentedControl(
                        options = modeOptions,
                        selectedIndex = selectedSegment,
                        palette = palette,
                        onSelect = { seg ->
                            val target = when (seg) {
                                0 -> 0
                                1 -> 1
                                else -> 2
                            }
                            changeAppearance(context, onThemeChanged) { viewModel.setDarkMode(target) }
                        },
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        KeyboardThemeCard(
                            theme = currentTheme,
                            glass = glass,
                            previewAspectRatio = 1.32f,
                            isSelected = uiState.darkMode == 2,
                            onClick = { changeAppearance(context, onThemeChanged) { viewModel.setDarkMode(2) } },
                            modifier = Modifier.weight(1f),
                            title = "跟随系统",
                        )
                        KeyboardThemeCard(
                            theme = currentTheme,
                            glass = glass,
                            previewAspectRatio = 1.32f,
                            title = "浅色",
                            isSelected = uiState.darkMode == 0,
                            previewDark = false,
                            onClick = { changeAppearance(context, onThemeChanged) { viewModel.setDarkMode(0) } },
                            modifier = Modifier.weight(1f),
                        )
                        KeyboardThemeCard(
                            theme = currentTheme,
                            glass = glass,
                            previewAspectRatio = 1.32f,
                            title = "深色",
                            isSelected = uiState.darkMode == 1,
                            previewDark = true,
                            onClick = { changeAppearance(context, onThemeChanged) { viewModel.setDarkMode(1) } },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            item(key = "theme-color-schemes") {
                LiquidSectionHeader("配色方案", palette)
                LiquidGlassCard(
                    palette = palette,
                    contentPadding = 16.dp,
                    modifier = Modifier.settingsSearchAnchor("配色方案", bleed = 6.dp, bleedVertical = 6.dp),
                ) {
                    Text(
                        text = "全套主题均保持 18输入法 原生布局，点按任意配色可预览浅/深效果并一键应用。",
                        color = palette.textSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp,
                    )
                    Spacer(Modifier.height(14.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        schemes.chunked(3).forEach { rowThemes ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                rowThemes.forEach { theme ->
                                    KeyboardThemeCard(
                                        theme = theme,
                                        glass = glass,
                                        isSelected = schemeId == theme.id,
                                        onClick = { previewTheme = theme },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(3 - rowThemes.size) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    previewTheme?.let { theme ->
        ThemePreviewSheet(
            theme = theme,
            onDismiss = { previewTheme = null },
            onApply = {
                changeAppearance(context, onThemeChanged) { viewModel.setColorTheme(theme.id) }
                previewTheme = null
            },
        )
    }
}
