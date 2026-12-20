package com.kingzcheung.xime.ui.keyboard

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Matrix
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTag
import androidx.core.graphics.withSave
import com.kingzcheung.xime.ui.theme.CyMotion
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.ceil
import kotlin.math.floor

/** The decor overlay draws above the clipped keyboard card and has no touch or focus target. */
@Composable
internal fun PressBubbleLayer(controller: SwipeBubbleController, background: Color, text: Color,
    accent: Color, keyboardWidth: Float) {
    val composeView = LocalView.current
    val root = composeView.rootView
    val layer = remember(root, composeView) { PressBubbleDrawable(root, composeView) }
    val rotation = LocalFloatingKeyboardRotation.current
    val density = LocalDensity.current
    val referenceHeight = bubbleReferenceHeightDp()
    val typeface = AppFonts.keyLabelTypeface
    val ios18Style = com.kingzcheung.xime.ui.theme.LocalIos18Style.current
    val effectiveBackground = if (ios18Style) {
        com.kingzcheung.xime.ui.theme.LocalKeyboardPalette.current?.key ?: background
    } else background
    DisposableEffect(root, layer) {
        root.overlay.add(layer)
        onDispose { root.overlay.remove(layer) }
    }
    // 带着系统动画时长缩放的协程环境：松手淡出跟着系统「移除动画」走。
    val scope = rememberCoroutineScope()
    DisposableEffect(controller, layer, rotation, density, referenceHeight, keyboardWidth, effectiveBackground, text, accent, typeface, ios18Style) {
        var fadeJob: Job? = null
        var popJob: Job? = null
        var generation = 0
        var lastPressGeneration = -1L
        val draw: (SwipeState, Rect) -> Unit = { state, bounds ->
            val data = if (state.isPlainPress()) measureSwipeBubble(state, bounds, effectiveBackground, text,
                accent, bounds.width, keyboardWidth, density, referenceHeight, keyLabelTypeface = typeface,
                ios18Teardrop = ios18Style) else null
            fadeJob?.cancel()
            fadeJob = null
            val current = ++generation
            if (data == null && controller.clearedAfterRelease && layer.isShowing) {
                popJob?.cancel()
                popJob = null
                // 松手停留结束后淡出（[CyMotion.EXIT_FAST]），不是一下没了；淡出中按下别的键或同一键直接换成新气泡。
                fadeJob = scope.launch {
                    try {
                        animate(1f, 0f, animationSpec = CyMotion.exit(PRESS_BUBBLE_FADE_MS)) { value, _ -> layer.fade(value) }
                    } finally {
                        // 被新按键打断时新气泡已经画上，不能把它清掉。
                        if (current == generation) layer.show(null, rotation)
                    }
                }
            } else if (data != null) {
                val isFreshPress = controller.pressGeneration != lastPressGeneration
                lastPressGeneration = controller.pressGeneration
                popJob?.cancel()
                popJob = null
                layer.show(data, rotation, popProgress = if (isFreshPress) 0f else 1f, forceRedraw = isFreshPress)
                if (isFreshPress) {
                    popJob = scope.launch {
                        animate(0f, 1f, animationSpec = tween(PRESS_BUBBLE_POP_MS, easing = FastOutSlowInEasing)) { value, _ ->
                            if (current == generation) layer.pop(value)
                        }
                    }
                }
            } else {
                popJob?.cancel()
                popJob = null
                layer.show(null, rotation)
            }
        }
        controller.onPreviewChanged = draw
        draw(controller.state, controller.keyBounds)
        onDispose {
            fadeJob?.cancel()
            popJob?.cancel()
            controller.onPreviewChanged = null
        }
    }
    Spacer(Modifier.onGloballyPositioned { coordinates ->
        layer.anchorTo(coordinates.parentLayoutCoordinates ?: coordinates)
    }.semantics { if (controller.state.isPlainPress()) testTag = "key-choice-popup" })
}

private const val PRESS_BUBBLE_POP_MS = 80
private const val PRESS_BUBBLE_FADE_MS = 72

/**
 * 按压弹窗轻弹缩放曲线（锚定在键帽底边中点）：
 * 0 -> 0.58 快速弹起到轻微过冲（1.03x），0.58 -> 1.0 平顺回落至 1.0x，
 * 确保快速连按同一个键时每一次敲击都有清晰、干净、不脱节的弹起反馈。
 */
internal fun pressBubblePopScale(progress: Float): Pair<Float, Float> {
    val p = progress.coerceIn(0f, 1f)
    if (p >= 1f) return 1f to 1f
    val overshoot = if (p < 0.58f) {
        val t = p / 0.58f
        val eased = 1f - (1f - t) * (1f - t)
        eased * 1.035f
    } else {
        val t = (p - 0.58f) / 0.42f
        1.035f - 0.035f * t * t * (3f - 2f * t)
    }
    val sx = 0.92f + 0.08f * overshoot
    val sy = 0.84f + 0.16f * overshoot
    return sx to sy
}

private fun SwipeState.isPlainPress() =
    isPressed && !isSwiping && !isLongPress && keyFlick == null && !pressedText.isNullOrEmpty()

private class PressBubbleDrawable(private val host: View, private val composeView: View) : Drawable() {
    private val location = IntArray(2)
    private val composeLocation = IntArray(2)
    private val transform = Matrix()
    private val area = RectF()
    private var anchor: LayoutCoordinates? = null
    private var rotation = 0f
    private var preview: BubbleDrawData? = null
    private var drawing: BubbleDrawData? = null
    private var fadeAlpha = 1f
    private var popProgress = 1f

    val isShowing get() = preview != null

    fun anchorTo(coordinates: LayoutCoordinates) {
        anchor = coordinates
        place()
    }

    /**
     * 每次显示时现算键盘在窗口里的位置，不用上次布局时记下的值：键盘窗口里的内容会在没有
     * Compose 重新布局的情况下挪动（语音悬浮条和键盘互换时的上浮动画、窗口高度变化），
     * 记下的旧位置会让气泡落到别的行（用户 11-06：按住 j，气泡出在最下面一排）。
     */
    private fun currentOrigin(): Offset? {
        val coordinates = anchor?.takeIf { it.isAttached } ?: return null
        // 键盘在 Compose 根里的位置 + Compose 视图在窗口里的位置，后者每次直接问 View 系统，
        // 不用 localToWindow 里 Compose 自己缓存的窗口位置。#417（用户 11-16 复现）：排列面板拉高、点对勾回来后，
        // 气泡全被夹到窗口底边，说明算出的键盘位置低出了屏幕；窗口高度刚从拉高的样子缩回，最可能旧的是那份缓存。
        val inRoot = coordinates.findRootCoordinates().localPositionOf(coordinates, Offset.Zero)
        composeView.getLocationInWindow(composeLocation)
        host.getLocationInWindow(location)
        return Offset(composeLocation[0] - location[0] + inRoot.x, composeLocation[1] - location[1] + inRoot.y)
    }

    fun show(data: BubbleDrawData?, angle: Float, popProgress: Float = 1f, forceRedraw: Boolean = false) {
        val clampedPop = popProgress.coerceIn(0f, 1f)
        if (!forceRedraw && preview == data && rotation == angle && fadeAlpha == 1f && this.popProgress == clampedPop) return
        preview = data
        rotation = angle
        fadeAlpha = 1f
        this.popProgress = clampedPop
        place()
    }

    /** 每次新按下时的轻弹进度：只重画这一块画布，不重组键盘。 */
    fun pop(progress: Float) {
        if (preview == null) return
        popProgress = progress.coerceIn(0f, 1f)
        invalidateSelf()
    }

    /** 松手后的淡出：只改这一块的透明度重画，不动位置。 */
    fun fade(alpha: Float) {
        if (preview == null) return
        fadeAlpha = alpha.coerceIn(0f, 1f)
        invalidateSelf()
    }

    private fun place() {
        val data = preview
        val origin = if (data == null) null else currentOrigin()
        if (data == null || origin == null) {
            drawing = null
            setBounds(0, 0, 0, 0)
            return
        }
        val shadow = ceil(data.shadowRadiusPx) + 6f
        area.set(data.boxLeft - shadow, data.boxTop - shadow,
            data.boxLeft + maxOf(data.pathBodyLeft + data.pathBodyWidth, data.pointerLeftInBox + data.keyWidthPx) + shadow,
            data.boxTop + data.bodyHeightPx + data.pointerHeightPx + shadow)
        transform.setRotate(rotation)
        transform.postTranslate(origin.x, origin.y)
        transform.mapRect(area)
        val dx = area.left.coerceIn(0f, (host.width - area.width()).coerceAtLeast(0f)) - area.left
        val dy = area.top.coerceIn(0f, (host.height - area.height()).coerceAtLeast(0f)) - area.top
        transform.postTranslate(dx, dy)
        area.offset(dx, dy)
        drawing = if (rotation == 0f && dy != 0f) data.copy(pointerHeightPx = (data.pointerHeightPx - dy).coerceAtLeast(0f)) else data
        setBounds(floor(area.left).toInt(), floor(area.top).toInt(), ceil(area.right).toInt(), ceil(area.bottom).toInt())
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        val data = drawing ?: return
        canvas.withSave {
            canvas.concat(transform)
            if (popProgress < 1f) {
                val (sx, sy) = pressBubblePopScale(popProgress)
                val pivotX = data.boxLeft + data.pointerLeftInBox + data.keyWidthPx * 0.5f
                val pivotY = data.boxTop + data.bodyHeightPx + data.pointerHeightPx
                canvas.scale(sx, sy, pivotX, pivotY)
            }
            paintSwipeBubble(canvas, if (fadeAlpha < 1f) data.copy(alpha = fadeAlpha) else data)
        }
    }

    override fun setAlpha(alpha: Int) {}
    override fun setColorFilter(colorFilter: ColorFilter?) {}
    @Deprecated("Deprecated in Android")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}
