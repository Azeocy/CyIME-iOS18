package com.kingzcheung.xime.service

import android.graphics.Matrix
import android.view.inputmethod.EditorInfo
import kotlin.math.hypot
import kotlin.math.roundToInt

/**
 * 横屏 / 游戏小窗（Freeform）自动悬浮键盘的识别结果与避让建议。
 *
 * 规则（v0.0.9）：
 * - **竖屏绝不自动切小窗悬浮**，保持常规全宽固定键盘；
 * - **横屏（含打游戏、游戏上叠加微信/QQ 小窗）**：启用开关后首帧直接切入紧凑悬浮键盘，
 *   `onComputeInsets` 上报完整窗口高度（零底边挤压，绝不把小窗顶上去）；
 *   若拿到小窗输入框坐标，进一步自动停靠到另一侧底角，既不顶升也不遮挡小窗。
 */
internal data class FreeformWindowHint(
    val isFreeform: Boolean,
    val preferredWidthDp: Int = 0,
    val preferredOffsetXDp: Int = 0,
    val preferredOffsetYDp: Int = 0,
)

internal object FreeformSmallWindow {
    private val MATRIX_VALUES = ThreadLocal.withInitial { FloatArray(9) }

    /** 从 CursorAnchorInfo.matrix 提取 X/Y 轴缩放比（HyperOS/MIUI 等系统小窗通常 < 0.94）。 */
    fun matrixScale(matrix: Matrix): Pair<Float, Float> {
        val v = MATRIX_VALUES.get() ?: FloatArray(9)
        matrix.getValues(v)
        val sx = hypot(v[Matrix.MSCALE_X].toDouble(), v[Matrix.MSKEW_Y].toDouble()).toFloat()
        val sy = hypot(v[Matrix.MSKEW_X].toDouble(), v[Matrix.MSCALE_Y].toDouble()).toFloat()
        return sx to sy
    }

    /** 检查 EditorInfo.extras 中是否带有常见厂商的小窗提示标记（仅作辅助信号）。 */
    fun hasEditorFreeformHint(info: EditorInfo?): Boolean {
        val extras = info?.extras ?: return false
        return runCatching {
            extras.keySet().any { key ->
                val lower = key.lowercase()
                (lower.contains("freeform") || lower.contains("small_window") || lower.contains("mini_window")) &&
                    (extras.getBoolean(key, false) || extras.getInt(key, 0) == 1)
            }
        }.getOrDefault(false)
    }

    /**
     * 仅在横屏（打游戏或横屏叠加小窗）下返回悬浮小窗模式建议；竖屏始终返回 `isFreeform = false`。
     * 根据小窗在屏幕左/右侧智能把紧凑悬浮键盘停靠到另一侧底角，默认停靠右下偏中区域。
     */
    fun detect(
        editorBounds: HardwareCursorAnchor?,
        cursorAnchor: HardwareCursorAnchor?,
        matrixScaleX: Float,
        matrixScaleY: Float,
        hostWidthPx: Int,
        hostHeightPx: Int,
        density: Float,
        isLandscape: Boolean,
        editorExtraHint: Boolean = false,
    ): FreeformWindowHint {
        // 竖屏绝不自动切入小窗模式
        if (!isLandscape || hostWidthPx <= 0 || hostHeightPx <= 0 || density <= 0f) {
            return FreeformWindowHint(isFreeform = false)
        }

        val hostWidthDp = hostWidthPx / density
        val preferredWidthDp = (hostWidthDp * 0.48f).roundToInt().coerceIn(300, 420)
        val anchorCenterX = editorBounds?.let { (it.left + it.right) * 0.5f }
            ?: cursorAnchor?.let { (it.left + it.right) * 0.5f }

        val maxHalfShift = ((hostWidthDp - preferredWidthDp) * 0.5f - 14f).coerceAtLeast(0f)
        val preferredOffsetXDp = if (anchorCenterX != null) {
            val centerRatio = anchorCenterX / hostWidthPx.toFloat()
            when {
                // 小窗在左侧（如横屏游戏左挂微信小窗）：悬浮键盘自动停靠右侧底角
                centerRatio < 0.48f -> maxHalfShift.roundToInt()
                // 小窗在右侧：悬浮键盘自动停靠左侧底角
                centerRatio > 0.52f -> -maxHalfShift.roundToInt()
                else -> 0
            }
        } else {
            // 未收到小窗具体位置时（例如横屏游戏内或系统未回传 CursorAnchorInfo），默认轻巧居中靠底
            0
        }

        val preferredOffsetYDp = 12
        return FreeformWindowHint(
            isFreeform = true,
            preferredWidthDp = preferredWidthDp,
            preferredOffsetXDp = preferredOffsetXDp,
            preferredOffsetYDp = preferredOffsetYDp,
        )
    }

    /** 竖屏回退检查：仅在已退出横屏时返回 true。 */
    fun shouldExitAutoFloating(isLandscape: Boolean): Boolean = !isLandscape
}
