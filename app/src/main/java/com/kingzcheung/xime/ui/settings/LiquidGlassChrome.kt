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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
                canvas = Color(0xFF0C0E12),
                orbPrimary = Color(0xFF2575FC),
                orbSecondary = Color(0xFF00B4D8),
                cardFill = Color(0xFF171A21).copy(alpha = 0.88f),
                innerTileFill = Color(0xFF222630).copy(alpha = 0.78f),
                accent = Color(0xFF2F80FF),
                accentGlow = Color(0xFF1A4B9C),
                capsuleTint = Color(0xFF141822).copy(alpha = 0.56f),
                dropletFill = Color(0xFF153466).copy(alpha = 0.78f),
                dropletGlow = Color(0xFF4BA3FF),
                textPrimary = Color(0xFFF3F6FB),
                textSecondary = Color(0xFF939DAE),
                divider = Color.White.copy(alpha = 0.07f),
                success = Color(0xFF34D399),
                warning = Color(0xFFFBBF24),
            )
        } else {
            LiquidAppPalette(
                dark = false,
                canvas = Color(0xFFEEF2F8),
                orbPrimary = Color(0xFF2F80FF),
                orbSecondary = Color(0xFF38BDF8),
                cardFill = Color(0xFFFFFFFF).copy(alpha = 0.86f),
                innerTileFill = Color(0xFFF2F5FB).copy(alpha = 0.92f),
                accent = Color(0xFF007AFF),
                accentGlow = Color(0xFF60A5FA),
                capsuleTint = Color(0xFFFFFFFF).copy(alpha = 0.58f),
                dropletFill = Color(0xFF007AFF).copy(alpha = 0.14f),
                dropletGlow = Color(0xFF38BDF8),
                textPrimary = Color(0xFF101521),
                textSecondary = Color(0xFF647084),
                divider = Color(0xFF0F172A).copy(alpha = 0.065f),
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
                val topOrbCenter = Offset(size.width * 0.86f, size.height * 0.10f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.orbPrimary.copy(alpha = if (palette.dark) 0.16f else 0.13f),
                            Color.Transparent,
                        ),
                        center = topOrbCenter,
                        radius = size.width * 0.78f,
                    ),
                    radius = size.width * 0.78f,
                    center = topOrbCenter,
                )
                val bottomOrbCenter = Offset(size.width * 0.14f, size.height * 0.88f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            palette.orbSecondary.copy(alpha = if (palette.dark) 0.10f else 0.10f),
                            Color.Transparent,
                        ),
                        center = bottomOrbCenter,
                        radius = size.width * 0.72f,
                    ),
                    radius = size.width * 0.72f,
                    center = bottomOrbCenter,
                )
            },
    )
}

/**
 * Android 13+ AGSL 实时液态玻璃透镜着色器：
 * - 对背后已模糊的滚动内容做胶囊外圈光学折射 + 轻微 RGB 色散；
 * - 对当前滑动的液态水滴胶囊区域施加凸透镜放大折射（拖动时放大感增强）；
 * - 叠加真实菲涅尔左上镜面高光与底部折射回光。
 */
@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private object LiquidCapsuleLensShader {
    private const val SOURCE = """
        uniform shader content;
        uniform float2 iSize;
        uniform float radius;
        uniform float pillCenterX;
        uniform float pillHalfW;
        uniform float pillBoost;
        uniform float darkMode;

        float sdRoundRect(float2 p, float2 halfSize, float r) {
            float2 q = abs(p) - halfSize + r;
            return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
        }

        half4 main(float2 coord) {
            float2 halfSize = iSize * 0.5;
            float r = min(radius, min(halfSize.x, halfSize.y));
            float2 rel = coord - halfSize;
            float d = sdRoundRect(rel, halfSize, r);
            if (d > 1.0) return half4(0.0);

            float inner = max(-d, 0.0);
            float bevel = min(r * 0.65, 28.0);
            float rimFactor = 1.0 - clamp(inner / max(bevel, 1.0), 0.0, 1.0);
            float2 q = abs(rel) - halfSize + r;
            float2 g = (q.x > 0.0 && q.y > 0.0) ? normalize(q)
                : ((q.x > q.y) ? float2(1.0, 0.0) : float2(0.0, 1.0));
            float2 normal = g * sign(rel);

            // 胶囊外圈弯折折射（边缘最陡，中央平滑）
            float rimBend = 14.0 * rimFactor * rimFactor * rimFactor;
            float2 sampleUv = coord - normal * rimBend;

            // 液态水滴凸透镜放大折射：拖动水滴经过背后文字时呈现真实透镜形变
            float2 pillRel = coord - float2(pillCenterX, halfSize.y);
            float pillH = max(halfSize.y - 6.0, 8.0);
            float pillR = min(pillH, pillHalfW);
            float dPill = sdRoundRect(pillRel, float2(pillHalfW, pillH), pillR);
            float pillMask = clamp(0.5 - dPill * 0.25, 0.0, 1.0);
            if (pillMask > 0.001) {
                float2 normPill = float2(
                    pillRel.x / max(pillHalfW, 1.0),
                    pillRel.y / max(pillH, 1.0)
                );
                float radial = clamp(dot(normPill, normPill), 0.0, 1.0);
                float lensZoom = (0.065 + 0.055 * pillBoost) * (1.0 - radial * 0.35);
                sampleUv -= pillRel * lensZoom * pillMask;
            }

            // 边缘轻微色散（RGB 通道按梯度微偏，呈现真玻璃折射边缘）
            float disp = (1.6 + 1.4 * pillBoost) * (rimFactor * rimFactor + pillMask * 0.28);
            float2 dispVec = (length(normal) > 0.001 ? normal : float2(1.0, 0.0)) * disp;
            half4 rTap = content.eval(clamp(sampleUv - dispVec, float2(0.0), iSize));
            half4 gTap = content.eval(clamp(sampleUv, float2(0.0), iSize));
            half4 bTap = content.eval(clamp(sampleUv + dispVec, float2(0.0), iSize));
            float3 rgb = float3(rTap.r, gTap.g, bTap.b);

            // 玻璃轻微提饱和，通透不发灰
            float lum = dot(rgb, float3(0.2126, 0.7152, 0.0722));
            rgb = clamp(lum + (rgb - lum) * 1.18, 0.0, 1.0);

            // 顶部主镜面高光 + 底部回光
            float topRim = exp(-inner / 3.2) * pow(max(-normal.y, 0.0), 1.35);
            float botRim = exp(-inner / 4.2) * pow(max(normal.y, 0.0), 1.6);
            float spec = (topRim * (darkMode > 0.5 ? 0.34 : 0.60) + botRim * (darkMode > 0.5 ? 0.16 : 0.26));
            rgb = clamp(rgb + float3(spec), 0.0, 1.0);

            return half4(half3(rgb), 1.0);
        }
    """

    private val shared: RuntimeShader? by lazy {
        runCatching { RuntimeShader(SOURCE) }.getOrNull()
    }

    fun buildEffect(
        blurPx: Float,
        width: Float,
        height: Float,
        pillCenterX: Float,
        pillHalfW: Float,
        pillBoost: Float,
        dark: Boolean,
    ): androidx.compose.ui.graphics.RenderEffect? {
        if (width < 4f || height < 4f) return null
        val blur = runCatching {
            RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP)
        }.getOrNull() ?: return null
        val shader = shared ?: return blur.asComposeRenderEffect()
        return runCatching {
            shader.setFloatUniform("iSize", width, height)
            shader.setFloatUniform("radius", height * 0.5f)
            shader.setFloatUniform("pillCenterX", pillCenterX)
            shader.setFloatUniform("pillHalfW", pillHalfW.coerceAtLeast(8f))
            shader.setFloatUniform("pillBoost", pillBoost.coerceIn(0f, 1f))
            shader.setFloatUniform("darkMode", if (dark) 1f else 0f)
            val lens = RenderEffect.createRuntimeShaderEffect(shader, "content")
            RenderEffect.createChainEffect(lens, blur).asComposeRenderEffect()
        }.getOrElse { blur.asComposeRenderEffect() }
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private fun buildBlurOnlyRenderEffect(blurPx: Float): androidx.compose.ui.graphics.RenderEffect? =
    runCatching {
        RenderEffect.createBlurEffect(blurPx, blurPx, Shader.TileMode.CLAMP).asComposeRenderEffect()
    }.getOrNull()

/**
 * 极致液态玻璃底部悬浮胶囊栏：
 * - 实时采集背后滚动的页面 GraphicsLayer，在 API 33+ 上通过「高斯模糊 + AGSL 光学折射透镜」实时弯折背后文字；
 * - API 31-32 使用真实 GPU Backdrop Blur；更低版本平滑降级为多层镜面磨砂玻璃；
 * - 支持「点击切换」「在胶囊上左右滑动拖动水滴切换」「页面横滑 1:1 联动」三种交互，自带弹性形变与触觉刻度反馈。
 */
@Composable
internal fun LiquidGlassBottomBar(
    tabs: List<LiquidNavTab>,
    selectedIndex: Int,
    pagerPosition: Float,
    backdropLayer: GraphicsLayer,
    backdropOriginInRoot: Offset,
    palette: LiquidAppPalette,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tabs.isEmpty()) return
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentSelected by rememberUpdatedState(selectedIndex)
    val currentOnSelect by rememberUpdatedState(onSelectTab)

    var capsuleOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    var capsuleSize by remember { mutableStateOf(IntSize.Zero) }
    var isDragging by remember { mutableStateOf(false) }
    var dragVelocity by remember { mutableFloatStateOf(0f) }
    val dragPosition = remember { Animatable(selectedIndex.toFloat()) }
    var lastHapticTab by remember { mutableIntStateOf(selectedIndex) }

    LaunchedEffect(selectedIndex) {
        if (!isDragging) {
            lastHapticTab = selectedIndex
        }
    }

    val dragBoost by animateFloatAsState(
        targetValue = if (isDragging) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 480f),
        label = "liquidDragBoost",
    )

    val visualPosition = if (isDragging || dragPosition.isRunning) {
        dragPosition.value
    } else {
        pagerPosition.coerceIn(0f, (tabs.size - 1).toFloat())
    }

    val barHeight = 66.dp
    val capsuleShape = RoundedCornerShape(percent = 50)
    val insetPx = with(density) { 5.dp.toPx() }
    val blurPx = with(density) { 18.dp.toPx() }
    val barWidthPx = capsuleSize.width.toFloat()
    val barHeightPx = capsuleSize.height.toFloat()
    val innerWidthPx = (barWidthPx - insetPx * 2f).coerceAtLeast(1f)
    val slotWidthPx = innerWidthPx / tabs.size.toFloat()
    val (stretchX, stretchY) = liquidDragStretch(dragVelocity, isDragging)
    val pillHalfWidthPx = (slotWidthPx * 0.5f * stretchX).coerceAtLeast(18f)
    val pillCenterXPx = insetPx + (visualPosition + 0.5f) * slotWidthPx

    val backdropEffect = remember(
        barWidthPx,
        barHeightPx,
        (pillCenterXPx * 0.5f).roundToInt(),
        (pillHalfWidthPx * 0.5f).roundToInt(),
        (dragBoost * 20f).roundToInt(),
        palette.dark,
        blurPx,
    ) {
        when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU ->
                LiquidCapsuleLensShader.buildEffect(
                    blurPx = blurPx,
                    width = barWidthPx,
                    height = barHeightPx,
                    pillCenterX = pillCenterXPx,
                    pillHalfW = pillHalfWidthPx,
                    pillBoost = dragBoost,
                    dark = palette.dark,
                )
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                buildBlurOnlyRenderEffect(blurPx)
            else -> null
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(barHeight)
            .onGloballyPositioned { coords ->
                capsuleOriginInRoot = coords.positionInRoot()
            }
            .onSizeChanged { capsuleSize = it }
            .shadow(
                elevation = if (palette.dark) 22.dp else 16.dp,
                shape = capsuleShape,
                ambientColor = Color.Black.copy(alpha = if (palette.dark) 0.58f else 0.16f),
                spotColor = palette.accent.copy(alpha = if (palette.dark) 0.24f else 0.14f),
            )
            .clip(capsuleShape)
            .testTag("liquid-glass-bottom-bar"),
    ) {
        // 第 1 层：实时采样背后滚动内容，经 GPU 模糊 + AGSL 液态透镜折射输出
        if (backdropEffect != null) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        renderEffect = backdropEffect
                        clip = true
                        shape = capsuleShape
                    }
                    .drawBehind {
                        val relX = capsuleOriginInRoot.x - backdropOriginInRoot.x
                        val relY = capsuleOriginInRoot.y - backdropOriginInRoot.y
                        translate(left = -relX, top = -relY) {
                            drawLayer(backdropLayer)
                        }
                    },
            )
        }

        // 第 2 层：通透玻璃底染 + 顶部柔光渐变 + 镜面玻璃外环描边
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(palette.capsuleTint)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = if (palette.dark) 0.10f else 0.42f),
                            Color.Transparent,
                            Color.Black.copy(alpha = if (palette.dark) 0.14f else 0.03f),
                        ),
                    ),
                )
                .border(1.1.dp, palette.capsuleRimBrush, capsuleShape),
        )

        // 第 3 层：滑动液态水滴胶囊（跟随手指与 HorizontalPager 实时流动、弹性形变、镜面高光）
        Box(
            modifier = Modifier
                .matchParentSize()
                .drawBehind {
                    val pillHeight = (size.height - insetPx * 2f) * stretchY
                    val pillWidth = (slotWidthPx - 2.dp.toPx()).coerceAtLeast(24f) * stretchX
                    val left = (pillCenterXPx - pillWidth * 0.5f)
                        .coerceIn(insetPx * 0.5f, (size.width - insetPx * 0.5f - pillWidth).coerceAtLeast(insetPx * 0.5f))
                    val top = (size.height - pillHeight) * 0.5f
                    val corner = CornerRadius(pillHeight * 0.5f, pillHeight * 0.5f)
                    val pillSize = Size(pillWidth, pillHeight)

                    // 水滴主底色（拖动时提亮通透度）
                    val activeFill = lerp(
                        palette.dropletFill,
                        palette.accent.copy(alpha = if (palette.dark) 0.34f else 0.22f),
                        dragBoost * 0.55f,
                    )
                    drawRoundRect(
                        color = activeFill,
                        topLeft = Offset(left, top),
                        size = pillSize,
                        cornerRadius = corner,
                    )

                    // 水滴内部折射弧光（左上至右下柔和光斑）
                    drawRoundRect(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                palette.dropletGlow.copy(alpha = (if (palette.dark) 0.28f else 0.18f) + dragBoost * 0.14f),
                                Color.Transparent,
                            ),
                            center = Offset(left + pillWidth * 0.5f, top + pillHeight * 0.22f),
                            radius = pillWidth * 0.72f,
                        ),
                        topLeft = Offset(left, top),
                        size = pillSize,
                        cornerRadius = corner,
                    )

                    // 水滴镜面高光轮廓
                    drawRoundRect(
                        brush = palette.dropletRimBrush,
                        topLeft = Offset(left + 0.5f, top + 0.5f),
                        size = Size((pillWidth - 1f).coerceAtLeast(1f), (pillHeight - 1f).coerceAtLeast(1f)),
                        cornerRadius = corner,
                        style = Stroke(width = (1.dp + 0.35.dp * dragBoost).toPx()),
                    )
                },
        )

        // 第 4 层：可点按 + 可整条横向拖动的交互层与图标标签
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 5.dp)
                .pointerInput(tabs.size) {
                    val slop = viewConfiguration.touchSlop * 0.45f
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val startX = down.position.x
                        var dragged = false
                        var prevX = startX
                        var prevTime = down.uptimeMillis
                        val widthF = size.width.toFloat().coerceAtLeast(1f)
                        val initialIdx = currentSelected.toFloat()
                        scope.launch { dragPosition.snapTo(initialIdx) }
                        var targetPos = initialIdx

                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val dx = change.position.x - startX
                            if (!dragged && abs(dx) > slop) {
                                dragged = true
                                isDragging = true
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            }
                            if (dragged) {
                                change.consume()
                                val pos = liquidPillIndexForOffset(change.position.x, widthF, tabs.size)
                                val dtSec = ((change.uptimeMillis - prevTime).coerceAtLeast(1L)) / 1000f
                                val stepPx = change.positionChange().x
                                val slotW = (widthF / tabs.size).coerceAtLeast(1f)
                                dragVelocity = (stepPx / slotW) / dtSec
                                prevX = change.position.x
                                prevTime = change.uptimeMillis
                                targetPos = pos
                                scope.launch { dragPosition.snapTo(pos) }
                                val nearest = pos.roundToInt().coerceIn(0, tabs.lastIndex)
                                if (nearest != lastHapticTab) {
                                    lastHapticTab = nearest
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                            }
                        }

                        val finalIndex = if (dragged) {
                            targetPos.roundToInt().coerceIn(0, tabs.lastIndex)
                        } else {
                            ((startX / widthF) * tabs.size).toInt().coerceIn(0, tabs.lastIndex)
                        }
                        if (!dragged && finalIndex != currentSelected) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        }
                        dragVelocity = 0f
                        isDragging = false
                        currentOnSelect(finalIndex)
                        scope.launch {
                            dragPosition.animateTo(
                                targetValue = finalIndex.toFloat(),
                                animationSpec = spring(
                                    dampingRatio = 0.72f,
                                    stiffness = 460f,
                                ),
                            )
                        }
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tabs.forEachIndexed { index, tab ->
                val emphasis = (1f - abs(visualPosition - index)).coerceIn(0f, 1f)
                val tint = lerp(palette.textSecondary, palette.accent, emphasis)
                val iconScale = 1f + 0.08f * emphasis + 0.04f * dragBoost * emphasis
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .testTag("liquid-tab:${tab.id}")
                        .semantics { selected = index == selectedIndex },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = tab.icon,
                        contentDescription = tab.label,
                        tint = tint,
                        modifier = Modifier
                            .size(22.dp)
                            .graphicsLayer {
                                scaleX = iconScale
                                scaleY = iconScale
                            },
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = tab.label,
                        color = tint,
                        fontSize = 11.sp,
                        lineHeight = 13.sp,
                        fontWeight = if (emphasis > 0.5f) FontWeight.SemiBold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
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
 * 液态玻璃设置行（卡片内点击项，圆角玻璃图标底托 + 右侧状态胶囊 + 箭头）。
 */
@Composable
internal fun LiquidGlassSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    palette: LiquidAppPalette,
    onClick: () -> Unit,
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
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(palette.accent.copy(alpha = if (palette.dark) 0.16f else 0.10f))
                .border(
                    0.7.dp,
                    palette.accent.copy(alpha = if (palette.dark) 0.28f else 0.16f),
                    RoundedCornerShape(13.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.accent,
                modifier = Modifier.size(21.dp),
            )
        }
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
            Text(
                text = status,
                color = statusColor,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                modifier = Modifier.testTag("settings-status:$searchKey"),
            )
        }
        if (showArrow) {
            Spacer(Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = palette.textSecondary.copy(alpha = 0.7f),
                modifier = Modifier.size(20.dp),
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
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    if (checked) palette.accent.copy(alpha = if (palette.dark) 0.22f else 0.14f)
                    else palette.innerTileFill,
                )
                .border(
                    0.7.dp,
                    if (checked) palette.accent.copy(alpha = 0.35f) else palette.divider,
                    RoundedCornerShape(13.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) palette.accent else palette.textSecondary,
                modifier = Modifier.size(21.dp),
            )
        }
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
                checkedTrackColor = palette.accent,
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
