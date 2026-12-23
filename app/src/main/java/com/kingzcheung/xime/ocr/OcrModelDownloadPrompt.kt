package com.kingzcheung.xime.ocr

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kingzcheung.xime.model.BuiltinModelCatalog
import com.kingzcheung.xime.model.ModelDownloadState
import com.kingzcheung.xime.model.ModelManager
import com.kingzcheung.xime.ui.i18n.Text
import com.kingzcheung.xime.ui.settings.formatModelMegabytes

/**
 * 首次使用拍照识别时的液态玻璃离线模型下载卡片：
 * 仅下载一次，之后完全离线可用；自动脱敏任何底层错误 URL，避免泄露上游路径。
 */
@Composable
internal fun OcrModelDownloadPrompt(
    textColor: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    onReady: () -> Unit,
) {
    val context = LocalContext.current
    val states by ModelManager.downloadStates.collectAsState()
    val installed by ModelManager.installedRevision.collectAsState()
    val missing = remember(installed) {
        listOfNotNull(
            BuiltinModelCatalog.OCR_MODEL.takeUnless { OcrModelFiles.available(context) },
            BuiltinModelCatalog.OCR_ENGINE.takeUnless { OcrEngine.available(context) },
        ).mapNotNull { ModelManager.getModel(it) }
    }
    val downloading = missing.mapNotNull { states[it.id] as? ModelDownloadState.Downloading }.firstOrNull()
    val failed = missing.mapNotNull { states[it.id] as? ModelDownloadState.Error }.firstOrNull()
    val size = formatModelMegabytes(missing.sumOf { model -> downloadBytes(model) })
    LaunchedEffect(missing) { if (missing.isEmpty()) onReady() }

    val dark = textColor.luminance() > 0.5f
    val cardShape = RoundedCornerShape(22.dp)
    val cardFill = if (dark) Color(0xCC222632) else Color(0xEEFFFFFF)
    val cardRim = Brush.linearGradient(
        if (dark) listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))
        else listOf(Color.White, Color(0x2894A3B8)),
    )
    val tint = Color(0xFFA855F7)

    Column(
        modifier = modifier
            .padding(horizontal = 24.dp)
            .clip(cardShape)
            .background(cardFill)
            .border(0.85.dp, cardRim, cardShape)
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .testTag("ocr-model-download"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(tint.copy(alpha = if (dark) 0.22f else 0.14f))
                .border(0.8.dp, tint.copy(alpha = 0.36f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Rounded.DocumentScanner, null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Text(
            text = when {
                downloading != null ->
                    if (downloading.progress > 0f) "正在下载离线识字模型 ${(downloading.progress * 100).toInt()}%"
                    else "正在准备离线识字模型…"
                failed != null -> sanitizeOcrDownloadError(failed.message)
                else -> "首次使用拍照识别需下载离线模型（约 $size），下载一次后完全离线可用"
            },
            color = textColor,
            textAlign = TextAlign.Center,
            fontSize = 13.sp,
            lineHeight = 18.sp,
            fontWeight = FontWeight.Medium,
        )
        if (downloading != null) {
            if (downloading.progress > 0f) {
                LinearProgressIndicator(
                    progress = { downloading.progress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = textColor.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round,
                )
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth().height(5.dp).clip(RoundedCornerShape(50)),
                    color = accent,
                    trackColor = textColor.copy(alpha = 0.14f),
                    strokeCap = StrokeCap.Round,
                )
            }
        }
        if (downloading == null && missing.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent)
                    .clickable { missing.forEach { ModelManager.downloadModelInBackground(context, it) } }
                    .padding(horizontal = 22.dp, vertical = 8.dp),
            ) {
                Text(
                    text = if (failed != null) "重试下载" else "下载模型",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

internal fun sanitizeOcrDownloadError(raw: String?): String {
    val msg = raw?.trim().orEmpty()
    if (msg.isEmpty()) return "下载失败，请检查网络后重试"
    if (msg.contains("http", ignoreCase = true) ||
        msg.contains("cyime", ignoreCase = true) ||
        msg.contains("cyletix", ignoreCase = true) ||
        msg.contains("modelscope", ignoreCase = true)
    ) {
        return "下载失败，请检查网络连接后点击重试"
    }
    return "下载失败：$msg"
}

/** 要下载的字节数：归档按压缩后的大小（目录里的 size，如 “8.9 MB”），否则按文件合计。 */
private fun downloadBytes(model: com.kingzcheung.xime.model.ModelInfo): Long {
    val version = model.resolvedVersion() ?: return 0L
    if (version.archiveUrl != null) {
        val megabytes = version.size.substringBefore(" MB").trim().toDoubleOrNull()
        if (megabytes != null) return (megabytes * 1024 * 1024).toLong()
    }
    return version.files.sumOf { it.sizeBytes }
}
