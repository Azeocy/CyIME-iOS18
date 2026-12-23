package com.kingzcheung.xime.ui.settings

import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.ui.i18n.Text
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * 18输入法 极致液态玻璃视觉色板（深色对齐 FlClash 曜石深空 + iOS 26 蓝宝石高光；浅色呈现通透凝露玻璃）。
 */
@Immutable
internal data class LiquidAppPalette(
    val dark: Boolean,
    val canvas: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val cardFill: Color,
    val innerTileFill: Color,
    val accent: Color,
    val accentGlow: Color,
    val capsuleTint: Color,
    val dropletFill: Color,
    val dropletGlow: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val divider: Color,
    val success: Color,
    val warning: Color,
) {
    val cardRimBrush: Brush
        get() = Brush.linearGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.22f else 0.92f),
                Color.White.copy(alpha = if (dark) 0.04f else 0.30f),
                Color.White.copy(alpha = if (dark) 0.12f else 0.65f),
            ),
        )

    val capsuleRimBrush: Brush
        get() = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.44f else 0.96f),
                Color.White.copy(alpha = if (dark) 0.08f else 0.32f),
                Color.White.copy(alpha = if (dark) 0.26f else 0.72f),
            ),
        )

    val dropletRimBrush: Brush
        get() = Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (dark) 0.42f else 0.90f),
                accent.copy(alpha = if (dark) 0.18f else 0.16f),
                Color.White.copy(alpha = if (dark) 0.20f else 0.65f),
            ),
        )
}

@Composable
internal fun rememberLiquidAppPalette(): LiquidAppPalette {
    val surface = MaterialTheme.colorScheme.surface
    val dark = surface.luminance() < 0.5f
    return remember(dark) {
        if (dark) {
            LiquidAppPalette(
                dark = true,
                canvas = Color(0xFF090B10),
                orbPrimary = Color(0xFF2B7BFF),
                orbSecondary = Color(0xFF00C2E0),
                cardFill = Color(0xFF151922).copy(alpha = 0.86f),
                innerTileFill = Color(0xFF1E2330).copy(alpha = 0.80f),
                accent = Color(0xFF3385FF),
                accentGlow = Color(0xFF1C54B8),
                capsuleTint = Color(0xFF131722).copy(alpha = 0.58f),
                dropletFill = Color(0xFF16386F).copy(alpha = 0.78f),
                dropletGlow = Color(0xFF53A8FF),
                textPrimary = Color(0xFFF4F7FC),
                textSecondary = Color(0xFF939EB2),
                divider = Color.White.copy(alpha = 0.065f),
                success = Color(0xFF34D399),
                warning = Color(0xFFFBBF24),
            )
        } else {
            LiquidAppPalette(
                dark = false,
                canvas = Color(0xFFEEF3FA),
                orbPrimary = Color(0xFF3B82F6),
                orbSecondary = Color(0xFF38BDF8),
                cardFill = Color(0xFFFFFFFF).copy(alpha = 0.88f),
                innerTileFill = Color(0xFFF3F6FC).copy(alpha = 0.94f),
                accent = Color(0xFF007AFF),
                accentGlow = Color(0xFF60A5FA),
                capsuleTint = Color(0xFFFFFFFF).copy(alpha = 0.62f),
                dropletFill = Color(0xFF007AFF).copy(alpha = 0.14f),
                dropletGlow = Color(0xFF38BDF8),
                textPrimary = Color(0xFF0F1624),
                textSecondary = Color(0xFF647188),
                divider = Color(0xFF0F172A).copy(alpha = 0.06f),
                success = Color(0xFF10B981),
                warning = Color(0xFFD97706),
            )
        }
    }
}

/** 底部液态玻璃导航项定义。 */
@Immutable
internal data class LiquidNavTab(
    val id: String,
    val label: String,
    val icon: ImageVector,
)

/**
 * 根据触摸点横坐标计算连续标签索引（0 .. count-1），允许轻微弹性越界并在边缘阻尼回弹。
 */
internal fun liquidPillIndexForOffset(x: Float, width: Float, count: Int): Float {
    if (count <= 1 || width <= 1f || !x.isFinite()) return 0f
    val tabWidth = width / count.toFloat()
    val raw = (x - tabWidth * 0.5f) / tabWidth
    val maxIndex = (count - 1).toFloat()
    return when {
        raw < 0f -> (raw * 0.22f).coerceAtLeast(-0.18f)
        raw > maxIndex -> maxIndex + ((raw - maxIndex) * 0.22f).coerceAtMost(0.18f)
        else -> raw
    }
}

/**
 * 拖动液态水滴时的弹性形变（横向拉伸、纵向轻弹，模拟液体表面张力）。
 */
internal fun liquidDragStretch(velocityFractionPerSec: Float, dragging: Boolean): Pair<Float, Float> {
    val speed = abs(velocityFractionPerSec).coerceIn(0f, 12f)
    val stretch = (speed / 12f) * 0.09f
    return if (dragging) {
        (1.045f + stretch) to (1.035f - stretch * 0.35f)
    } else {
        (1f + stretch * 0.45f) to (1f - stretch * 0.18f)
    }
}

/**
 * 柔和环境光底布：为液态玻璃卡片与底部悬浮胶囊提供可折射的微光层次。
 */
@Composable
internal fun LiquidAmbientBackdrop(
    palette: LiquidAppPalette,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.canvas)
            .drawBehind {
                val topOrbCenter = Offset(size.width * 0.86f, size.height * 0.09f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.orbPrimary.copy(alpha = if (palette.dark) 0.20f else 0.14f),
                            Color.Transparent,
                        ),
                        center = topOrbCenter,
                        radius = size.width * 0.82f,
                    ),
                    radius = size.width * 0.82f,
                    center = topOrbCenter,
                )
                val midVioletCenter = Offset(size.width * 0.08f, size.height * 0.44f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF7C3AED).copy(alpha = if (palette.dark) 0.09f else 0.06f),
                            Color.Transparent,
                        ),
                        center = midVioletCenter,
                        radius = size.width * 0.65f,
                    ),
                    radius = size.width * 0.65f,
                    center = midVioletCenter,
                )
                val bottomOrbCenter = Offset(size.width * 0.22f, size.height * 0.90f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.orbSecondary.copy(alpha = if (palette.dark) 0.13f else 0.11f),
                            Color.Transparent,
                        ),
                        center = bottomOrbCenter,
                        radius = size.width * 0.76f,
                    ),
                    radius = size.width * 0.76f,
                    center = bottomOrbCenter,
                )
            },
    )
}

/**
 * 类 FlClash 液态玻璃圆角 Bento 卡片容器：大圆角、柔和半透底色与镜面亮边。
 */
@Composable
internal fun LiquidGlassCard(
    palette: LiquidAppPalette,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = 0.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(palette.cardFill)
            .border(0.85.dp, palette.cardRimBrush, shape)
            .padding(contentPadding),
        content = content,
    )
}

/**
 * 顶部圆形液态玻璃图标按钮（类似 FlClash 右上角玻璃圆钮）。
 */
@Composable
internal fun LiquidGlassCircleButton(
    icon: ImageVector,
    contentDescription: String,
    palette: LiquidAppPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.90f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 620f),
        label = "liquidCircleBtnScale",
    )
    Box(
        modifier = modifier
            .size(42.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(CircleShape)
            .background(
                if (active) palette.accent.copy(alpha = if (palette.dark) 0.24f else 0.14f)
                else palette.cardFill,
            )
            .border(
                width = 0.9.dp,
                brush = if (active) Brush.linearGradient(
                    listOf(palette.accent.copy(alpha = 0.75f), palette.accent.copy(alpha = 0.25f)),
                ) else palette.cardRimBrush,
                shape = CircleShape,
            )
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (active) palette.accent else palette.textPrimary,
            modifier = Modifier.size(20.dp),
        )
    }
}

/**
 * 类 FlClash 滑动蓝宝石分段胶囊（如 `浅色 | 深色 | 跟随系统`）。
 */
@Composable
internal fun LiquidSegmentedControl(
    options: List<Pair<ImageVector, String>>,
    selectedIndex: Int,
    palette: LiquidAppPalette,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val view = LocalView.current
    val animatedIndex by animateFloatAsState(
        targetValue = selectedIndex.coerceIn(0, options.lastIndex).toFloat(),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 460f),
        label = "liquidSegmentSlide",
    )
    val outerShape = RoundedCornerShape(18.dp)
    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .clip(outerShape)
            .background(palette.innerTileFill)
            .border(0.7.dp, palette.cardRimBrush, outerShape)
            .padding(4.dp),
    ) {
        val count = options.size
        val pillShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val slotW = size.width / count.toFloat()
                    val left = animatedIndex * slotW
                    val corner = CornerRadius(14.dp.toPx(), 14.dp.toPx())
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                palette.accent,
                                lerp(palette.accent, Color(0xFF1557C0), 0.22f),
                            ),
                        ),
                        topLeft = Offset(left, 0f),
                        size = Size(slotW, size.height),
                        cornerRadius = corner,
                    )
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            listOf(
                                Color.White.copy(alpha = 0.35f),
                                Color.Transparent,
                            ),
                        ),
                        topLeft = Offset(left + 0.5f, 0.5f),
                        size = Size((slotW - 1f).coerceAtLeast(1f), (size.height - 1f).coerceAtLeast(1f)),
                        cornerRadius = corner,
                        style = Stroke(width = 0.9.dp.toPx()),
                    )
                },
        )
        Row(Modifier.fillMaxSize()) {
            options.forEachIndexed { idx, (icon, label) ->
                val chosen = idx == selectedIndex
                val contentColor by animateColorAsState(
                    targetValue = if (chosen) Color.White else palette.textSecondary,
                    animationSpec = tween(160),
                    label = "liquidSegmentTint",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(pillShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.RadioButton,
                        ) {
                            if (idx != selectedIndex) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelect(idx)
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = label,
                        color = contentColor,
                        fontSize = 12.sp,
                        lineHeight = 14.sp,
                        fontWeight = if (chosen) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/**
 * 液态玻璃分组标题。
 */
@Composable
internal fun LiquidSectionHeader(
    title: String,
    palette: LiquidAppPalette,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title,
        color = palette.textSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = modifier.padding(start = 6.dp, bottom = 8.dp),
    )
}

/**
 * 液态玻璃彩色圆角图标底托（iOS 26 柔和发光色阶 + 镜面微边）。
 */
@Composable
internal fun LiquidIconBadge(
    icon: ImageVector,
    tint: Color,
    palette: LiquidAppPalette,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    active: Boolean = true,
) {
    val badgeShape = RoundedCornerShape(13.dp)
    val effectiveTint = if (active) tint else palette.textSecondary
    Box(
        modifier = modifier
            .size(size)
            .clip(badgeShape)
            .background(
                if (active) {
                    Brush.verticalGradient(
                        listOf(
                            tint.copy(alpha = if (palette.dark) 0.26f else 0.16f),
                            tint.copy(alpha = if (palette.dark) 0.13f else 0.08f),
                        ),
                    )
                } else {
                    Brush.verticalGradient(listOf(palette.innerTileFill, palette.innerTileFill))
                },
            )
            .border(
                0.75.dp,
                if (active) tint.copy(alpha = if (palette.dark) 0.36f else 0.22f) else palette.divider,
                badgeShape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = effectiveTint,
            modifier = Modifier.size(iconSize),
        )
    }
}

/**
 * 液态玻璃状态胶囊。
 */
@Composable
internal fun LiquidStatusPill(
    text: String,
    color: Color,
    palette: LiquidAppPalette,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = if (palette.dark) 0.18f else 0.11f))
            .border(0.6.dp, color.copy(alpha = if (palette.dark) 0.30f else 0.18f), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 3.dp),
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

/**
 * 液态玻璃设置行（卡片内点击项，圆角玻璃图标底托 + 右侧状态胶囊 + 箭头）。
 */
@Composable
internal fun LiquidGlassSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    palette: LiquidAppPalette,
    onClick: () -> Unit,
    iconTint: Color = palette.accent,
    status: String? = null,
    statusColor: Color = palette.textSecondary,
    showArrow: Boolean = true,
    searchKey: String = title,
) {
    Row(
        modifier = Modifier
            .settingsSearchAnchor(searchKey)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidIconBadge(icon = icon, tint = iconTint, palette = palette)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (status != null) {
            Spacer(Modifier.width(10.dp))
            LiquidStatusPill(
                text = status,
                color = statusColor,
                palette = palette,
                modifier = Modifier.testTag("settings-status:$searchKey"),
            )
        }
        if (showArrow) {
            Spacer(Modifier.width(6.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.65f),
                modifier = Modifier.size(19.dp),
            )
        }
    }
}

/**
 * 液态玻璃卡片内带开关的设置行（支持行点击进详情页 + 右侧独立蓝宝石开关）。
 */
@Composable
internal fun LiquidGlassToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    palette: LiquidAppPalette,
    onCheckedChange: (Boolean) -> Unit,
    iconTint: Color = palette.accent,
    onClick: (() -> Unit)? = null,
    searchKey: String = title,
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .settingsSearchAnchor(searchKey)
            .fillMaxWidth()
            .clickable {
                if (onClick != null) onClick()
                else {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onCheckedChange(!checked)
                }
            }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidIconBadge(icon = icon, tint = iconTint, palette = palette, active = checked)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = title,
                color = palette.textPrimary,
                fontSize = 15.5.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
            )
            if (subtitle.isNotEmpty()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    color = palette.textSecondary,
                    fontSize = 12.5.sp,
                    lineHeight = 16.sp,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Switch(
            checked = checked,
            onCheckedChange = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onCheckedChange(it)
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = iconTint,
                checkedBorderColor = Color.Transparent,
                uncheckedThumbColor = Color.White.copy(alpha = if (palette.dark) 0.85f else 1f),
                uncheckedTrackColor = if (palette.dark) Color(0xFF2B303B) else Color(0xFFD5DCE8),
                uncheckedBorderColor = Color.Transparent,
            ),
        )
    }
}

@Composable
internal fun LiquidRowDivider(palette: LiquidAppPalette) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 70.dp, end = 16.dp)
            .height(0.6.dp)
            .background(palette.divider),
    )
}

/**
 * 统一的一/二级页面液态玻璃顶栏（圆形液态玻璃返回按钮 + 粗体标题 + 右侧可选动作）。
 */
@Composable
internal fun LiquidSettingsTopBar(
    title: String,
    onBack: () -> Unit,
    palette: LiquidAppPalette = rememberLiquidAppPalette(),
    actions: @Composable RowScope.() -> Unit = {},
) {
    val view = LocalView.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        LiquidGlassCircleButton(
            icon = Icons.AutoMirrored.Filled.ArrowBack,
            contentDescription = "返回",
            palette = palette,
            onClick = {
                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                onBack()
            },
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            color = palette.textPrimary,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            content = actions,
        )
    }
}

/**
 * 统一的二级设置页面液态玻璃容器（柔和极光底布 + 透明 Scaffold + 液态玻璃顶栏）。
 */
@Composable
internal fun LiquidSettingsScaffold(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val palette = rememberLiquidAppPalette()
    Box(modifier.fillMaxSize()) {
        LiquidAmbientBackdrop(palette)
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = Color.Transparent,
            topBar = { LiquidSettingsTopBar(title = title, onBack = onBack, palette = palette, actions = actions) },
            snackbarHost = snackbarHost,
            bottomBar = bottomBar,
            floatingActionButton = floatingActionButton,
            content = content,
        )
    }
}
