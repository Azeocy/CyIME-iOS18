package com.kingzcheung.xime.ocr

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Matrix
import android.os.SystemClock
import android.util.Size
import androidx.camera.core.*
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as DrawSize
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.*
import com.kingzcheung.xime.camera.CameraPreviewSession
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.flow.MutableStateFlow

/** Text or table output. Kept for this process only, so the shipped default stays plain text. */
internal object OcrTableMode { val format = MutableStateFlow<OcrTableLayout.Format?>(null) }

private val OCR_TABLE_CHOICES = listOf(null to "文字", OcrTableLayout.Format.MARKDOWN to "表格 · Markdown",
    OcrTableLayout.Format.CSV to "表格 · CSV", OcrTableLayout.Format.SPACES to "表格 · 空格分隔")

@Composable
internal fun OcrCameraPanel(
    active: Boolean, background: Color, textColor: Color, accent: Color,
    onClose: () -> Unit, onConfirmed: (String) -> Unit, modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val onResult by rememberUpdatedState(onConfirmed)
    var confirmed by remember { mutableStateOf(false) }
    var permission by remember { mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) }
    var message by remember { mutableStateOf("将文字对准中间框") }
    var liveText by remember { mutableStateOf("") }
    var ready by remember { mutableStateOf(false) }
    var capturing by remember { mutableStateOf(false) }
    var capture by remember { mutableIntStateOf(0) }
    val captureRequest = remember { java.util.concurrent.atomic.AtomicInteger(0) }
    SideEffect { captureRequest.set(capture) }
    var viewSize by remember { mutableStateOf(IntSize.Zero) }
    val galleryUri by OcrGallerySelection.uri.collectAsState()
    var galleryImage by remember(galleryUri) { mutableStateOf<Bitmap?>(null) }
    var loadingImage by remember(galleryUri) { mutableStateOf(false) }
    var imageTransform by remember(galleryUri, viewSize) { mutableStateOf(OcrImageTransform()) }
    var galleryJob by remember { mutableStateOf<Job?>(null) }
    val latestActive by rememberUpdatedState(active)
    val tableFormat by OcrTableMode.format.collectAsState()
    var tableMenu by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    // Table mode widens the frame to the space between the hint line and the floating controls.
    val scanFrame = if (tableFormat == null) OcrScanGeometry.TEXT else with(density) {
        OcrScanGeometry.table(viewSize.height, 44.dp.toPx(), 60.dp.toPx())
    }
    // The camera analyzer reads both off the main thread; a frame is read in the mode it was cropped for.
    val tableRequest = remember { AtomicReference<OcrTableLayout.Format?>(null) }
    val frameRequest = remember { AtomicReference(OcrScanGeometry.TEXT) }
    SideEffect { tableRequest.set(tableFormat); frameRequest.set(scanFrame) }
    LaunchedEffect(tableFormat) { liveText = "" }
    LaunchedEffect(capturing) { if (capturing) tableMenu = false }
    fun hint(text: String) = if (tableFormat == null) text else text.replace("将文字对准中间框", "将整张表格放进框内")
        .replace("将文字放入中间框", "将整张表格放进框内")
    LaunchedEffect(active, galleryUri) {
        galleryJob?.cancel(); capturing = false; liveText = ""; confirmed = false
    }
    LaunchedEffect(galleryUri) {
        val uri = galleryUri ?: return@LaunchedEffect
        liveText = ""; capturing = false; loadingImage = true
        try {
            galleryImage = withContext(Dispatchers.IO) { loadOcrGalleryImage(context, uri) }
            message = "移动或缩放图片，将文字放入中间框"
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { message = "无法读取图片，请重新选择" }
        finally { loadingImage = false }
    }
    val frameSize = remember { AtomicReference(IntSize.Zero) }
    LaunchedEffect(active) {
        permission = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
    }
    // 轻量版不带拍照识别模型和引擎（OpenCV）：缺哪个先给下载提示，下载完再开相机。null = 还在检查。
    var modelReady by remember { mutableStateOf<Boolean?>(null) }
    LaunchedEffect(active) { modelReady = withContext(Dispatchers.IO) { OcrModelFiles.available(context) && OcrEngine.available(context) } }
    val bindCamera: DisposableEffectScope.(PreviewView, LifecycleOwner) -> DisposableEffectResult = { previewView, owner ->
        val alive = AtomicBoolean(true)
        val busy = AtomicBoolean(false)
        val main = ContextCompat.getMainExecutor(context)
        val client = OcrRecognitionClient(context.applicationContext)
        val stablePreview = OcrPreviewStability()
        var lastFrame = 0L
        var completedCapture = captureRequest.get()
        var job: Job? = null
        val camera = CameraPreviewSession(context, owner, previewView, Size(1920, 1080), onFrame = { frame ->
                val now = SystemClock.elapsedRealtime()
                val requestId = captureRequest.get()
                val finalFrame = requestId > completedCapture
                if (alive.get() && (finalFrame || now - lastFrame >= 700) && busy.compareAndSet(false, true)) {
                    lastFrame = now
                    val table = tableRequest.get()
                    if (table != null && !finalFrame) {
                        // A table is read once, on the shutter: a live preview would re-read every cell each 0.7 s.
                        main.execute { if (alive.get()) ready = true }
                        busy.set(false)
                    } else try {
                        val bitmap = cropCameraStrip(frame, frameSize.get(), frameRequest.get())
                        val quality = OcrFrameQuality.assess(bitmap)
                        main.execute {
                            if (!alive.get()) { bitmap.recycle(); busy.set(false) }
                            else {
                                ready = true
                                if (quality != OcrFrameQuality.Verdict.READY) {
                                    stablePreview.update(""); liveText = ""
                                    message = if (quality == OcrFrameQuality.Verdict.DARK) "光线不足，请对准有光的文字" else "将文字对准中间框"
                                    if (finalFrame) { completedCapture = requestId; capturing = false }
                                    bitmap.recycle(); busy.set(false)
                                    return@execute
                                }
                                job = scope.launch {
                                    try {
                                        val result = client.recognize(bitmap, table)
                                        if (alive.get()) {
                                            if (finalFrame) {
                                                completedCapture = requestId
                                                capturing = false
                                                if (result.isNotBlank() && latestActive && !confirmed) {
                                                    confirmed = true
                                                    onResult(result.trim())
                                                } else message = "框内未识别到文字，请对准后重拍"
                                            } else if (requestId == captureRequest.get()) {
                                                liveText = stablePreview.update(result)
                                                message = if (result.isBlank()) "框内未识别到清晰文字" else "将文字对准中间框"
                                            }
                                        }
                                    } catch (_: TimeoutCancellationException) {
                                        if (alive.get()) { liveText = ""; stablePreview.update(""); capturing = false; message = "识别超时，请重拍"; completedCapture = requestId }
                                    } catch (e: CancellationException) { throw e }
                                    catch (_: Exception) {
                                        if (alive.get()) { liveText = ""; stablePreview.update(""); capturing = false; message = "识别失败，请重拍"; completedCapture = requestId }
                                    } finally { bitmap.recycle(); busy.set(false) }
                                }
                            }
                        }
                    } catch (_: Exception) { busy.set(false) }
                }
        }, onError = { ready = false; capturing = false; message = "相机无法启动，请关闭后重试" })
        onDispose {
            alive.set(false); ready = false; capturing = false; liveText = ""
            camera.close(); job?.cancel(); client.close()
        }
    }
    Box(modifier.fillMaxSize().background(background).testTag("ocr-camera-panel")) {
        Box(Modifier.fillMaxSize().clipToBounds().onSizeChanged { viewSize = it; frameSize.set(it) }) {
            OcrCameraPreview(modelReady, active, permission, galleryUri != null, bindCamera)
            if (modelReady == false) OcrModelDownloadPrompt(textColor, accent, Modifier.align(Alignment.Center)) { modelReady = true }
            else if (modelReady == true && (galleryUri != null || (permission && active))) {
                if (galleryUri != null) {
                    val image = galleryImage
                    val pixels = remember(image) { image?.asImageBitmap() }
                    Canvas(Modifier.fillMaxSize().testTag("ocr-gallery-image")
                        .pointerInput(galleryUri, viewSize, capturing) {
                            if (!capturing) detectTransformGestures { centroid, pan, zoom, _ ->
                                imageTransform = imageTransform.gesture(viewSize.width, viewSize.height,
                                    centroid.x, centroid.y, pan.x, pan.y, zoom)
                                liveText = ""
                            }
                        }) {
                        drawRect(Color.White)
                        if (image != null && pixels != null && size.width > 0 && size.height > 0) {
                            val projection = OcrImageGeometry.projection(image.width, image.height,
                                size.width.toInt(), size.height.toInt(), imageTransform)
                            withTransform({ translate(projection.left, projection.top); scale(projection.scale, projection.scale, Offset.Zero) }) {
                                drawImage(pixels)
                            }
                        }
                    }
                }
                Canvas(Modifier.fillMaxSize().testTag("ocr-scan-mask")) {
                    val l = size.width * scanFrame.left
                    val r = size.width * scanFrame.right
                    val t = size.height * scanFrame.top
                    val b = size.height * scanFrame.bottom
                    val shade = Color.Black.copy(alpha = 0.56f)
                    drawRect(shade, size = DrawSize(size.width, t))
                    drawRect(shade, Offset(0f, b), DrawSize(size.width, size.height - b))
                    drawRect(shade, Offset(0f, t), DrawSize(l, b - t))
                    drawRect(shade, Offset(r, t), DrawSize(size.width - r, b - t))
                    // 细微高光取景框底线
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.26f),
                        topLeft = Offset(l, t),
                        size = DrawSize(r - l, b - t),
                        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
                        style = Stroke(1.dp.toPx()),
                    )
                    // iOS 18 相机风格 L 形圆角发光角标
                    val arm = minOf(22.dp.toPx(), (r - l) * 0.22f, (b - t) * 0.32f)
                    val strokeW = 3.dp.toPx()
                    val bracketColor = accent
                    // 左上
                    drawLine(bracketColor, Offset(l, t + arm), Offset(l, t), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(l, t), Offset(l + arm, t), strokeW, StrokeCap.Round)
                    // 右上
                    drawLine(bracketColor, Offset(r - arm, t), Offset(r, t), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(r, t), Offset(r, t + arm), strokeW, StrokeCap.Round)
                    // 左下
                    drawLine(bracketColor, Offset(l, b - arm), Offset(l, b), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(l, b), Offset(l + arm, b), strokeW, StrokeCap.Round)
                    // 右下
                    drawLine(bracketColor, Offset(r - arm, b), Offset(r, b), strokeW, StrokeCap.Round)
                    drawLine(bracketColor, Offset(r, b), Offset(r, b - arm), strokeW, StrokeCap.Round)
                }
                val glassPillRim = Brush.linearGradient(
                    listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.22f)),
                )
                // 顶部悬浮液态玻璃状态胶囊（显示实时识别文本或引导提示）
                Box(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(start = 66.dp, end = 54.dp, top = 8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xA6141821))
                        .border(0.75.dp, glassPillRim, RoundedCornerShape(50))
                        .padding(horizontal = 12.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = if (capturing) "正在识别…" else if (loadingImage) "正在读取图片…" else liveText.ifBlank { hint(message) },
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.testTag("ocr-live-text"),
                    )
                }
                // 左上角模式切换胶囊（文字 / 表格）
                Column(Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 8.dp)) {
                    val chipShape = RoundedCornerShape(50)
                    val chipModifier = Modifier
                        .clip(chipShape)
                        .background(Color(0xA6141821))
                        .border(0.75.dp, glassPillRim, chipShape)
                    Text(
                        text = if (tableFormat == null) "文字" else "表格",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = chipModifier
                            .clickable(enabled = !capturing && !confirmed) { tableMenu = !tableMenu }
                            .padding(horizontal = 11.dp, vertical = 5.dp)
                            .testTag("ocr-table-mode"),
                    )
                    if (tableMenu) {
                        val menuShape = RoundedCornerShape(16.dp)
                        Column(
                            Modifier
                                .padding(top = 6.dp)
                                .clip(menuShape)
                                .background(Color(0xD9161A24))
                                .border(0.8.dp, glassPillRim, menuShape)
                                .padding(vertical = 4.dp)
                                .testTag("ocr-table-menu"),
                        ) {
                            OCR_TABLE_CHOICES.forEach { (format, label) ->
                                Row(
                                    Modifier
                                        .clickable {
                                            OcrTableMode.format.value = format
                                            tableMenu = false
                                        }
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        null,
                                        Modifier.size(14.dp),
                                        tint = if (format == tableFormat) accent else Color.Transparent,
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        label,
                                        color = if (format == tableFormat) Color.White else Color.White.copy(alpha = 0.82f),
                                        fontSize = 12.sp,
                                        fontWeight = if (format == tableFormat) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                }
                            }
                        }
                    }
                }
                if (galleryUri != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 10.dp, top = 8.dp)
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(0xA6141821))
                            .border(0.75.dp, glassPillRim, CircleShape)
                            .clickable(enabled = !capturing) {
                                OcrGallerySelection.uri.value = null
                                liveText = ""
                                message = "将文字对准中间框"
                            }
                            .testTag("ocr-return-camera"),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.CameraAlt, "返回拍照", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                }
            } else if (modelReady == true && active) {
                val dark = background.luminance() < 0.5f
                val cardShape = RoundedCornerShape(22.dp)
                val cardFill = if (dark) Color(0xCC242834) else Color(0xECFFFFFF)
                val cardRim = Brush.linearGradient(
                    if (dark) listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.06f))
                    else listOf(Color.White, Color(0x2894A3B8)),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 24.dp)
                        .clip(cardShape)
                        .background(cardFill)
                        .border(0.85.dp, cardRim, cardShape)
                        .padding(horizontal = 22.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(accent.copy(alpha = if (dark) 0.22f else 0.14f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Default.CameraAlt, null, tint = accent, modifier = Modifier.size(22.dp))
                    }
                    Text(
                        text = "允许相机权限后，即可在键盘内直接拍照识字",
                        color = textColor,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Medium,
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(accent)
                            .clickable { DocumentOcrActivity.requestCamera(context) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                    ) {
                        Text("允许相机", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        // 底部液态玻璃悬浮控制坞（取消 / 拍照识别快门 / 相册）
        val view = LocalView.current
        val dockRim = Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.34f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.20f)),
        )
        val captureEnabled = modelReady == true && !capturing && !confirmed && active && viewSize.width > 0 && viewSize.height > 0 &&
            (if (galleryUri == null) permission && ready else galleryImage != null && !loadingImage)
        val captureInteraction = remember { MutableInteractionSource() }
        val capturePressed by captureInteraction.collectIsPressedAsState()
        val captureScale by animateFloatAsState(
            targetValue = if (capturePressed) 0.94f else 1f,
            animationSpec = spring(dampingRatio = 0.72f, stiffness = 580f),
            label = "ocrShutterScale",
        )
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .fillMaxWidth()
                .height(50.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color(0xB8161A24))
                .border(0.85.dp, dockRim, RoundedCornerShape(26.dp))
                .padding(horizontal = 8.dp)
                .testTag("ocr-floating-controls"),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                        OcrGallerySelection.uri.value = null
                        onClose()
                    }
                    .padding(horizontal = 13.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.Close, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(16.dp))
                Text("取消", color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }

            Row(
                modifier = Modifier
                    .graphicsLayer {
                        scaleX = captureScale
                        scaleY = captureScale
                        alpha = if (captureEnabled) 1f else 0.45f
                    }
                    .clip(RoundedCornerShape(50))
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, accent.copy(alpha = 0.85f)),
                        ),
                    )
                    .border(0.85.dp, Color.White.copy(alpha = 0.42f), RoundedCornerShape(50))
                    .clickable(
                        enabled = captureEnabled,
                        interactionSource = captureInteraction,
                        indication = null,
                    ) captureClick@{
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                        if (capturing || confirmed) return@captureClick
                        if (galleryUri == null && liveText.isNotBlank()) {
                            confirmed = true
                            onResult(liveText)
                            return@captureClick
                        }
                        liveText = ""; capturing = true
                        val image = galleryImage
                        if (galleryUri == null) capture++
                        else if (image != null) {
                            val transform = imageTransform
                            val size = viewSize
                            val table = tableFormat
                            val frame = scanFrame
                            galleryJob = scope.launch {
                                var strip: Bitmap? = null
                                val client = OcrRecognitionClient(context.applicationContext)
                                try {
                                    val cropped = withContext(Dispatchers.Default) {
                                        cropGalleryStrip(image, size.width, size.height, transform, frame).also { strip = it }
                                    }
                                    val quality = withContext(Dispatchers.Default) { OcrFrameQuality.assess(cropped) }
                                    val result = if (quality == OcrFrameQuality.Verdict.READY) client.recognize(cropped, table) else ""
                                    if (result.isNotBlank() && latestActive && !confirmed) {
                                        confirmed = true
                                        onResult(result.trim())
                                    } else {
                                        message = if (table == null) "框内未识别到文字，请移动或缩放图片" else "框内未识别到表格文字，请移动或缩放图片"
                                    }
                                } catch (_: TimeoutCancellationException) { message = "识别超时，请重试" }
                                catch (e: CancellationException) { throw e }
                                catch (_: Exception) { message = "识别失败，请重试" }
                                finally { strip?.recycle(); client.close(); capturing = false }
                            }
                        } else capturing = false
                    }
                    .padding(horizontal = 20.dp, vertical = 9.dp)
                    .testTag("ocr-capture"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.DocumentScanner, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Text(
                    text = if (galleryUri == null) "拍照识别" else "识别",
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable(enabled = !capturing && !loadingImage) {
                        view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                        DocumentOcrActivity.pickImage(context)
                    }
                    .padding(horizontal = 13.dp, vertical = 8.dp)
                    .testTag("ocr-gallery"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(Icons.Rounded.PhotoLibrary, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(16.dp))
                Text("相册", color = Color.White.copy(alpha = 0.92f), fontSize = 13.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

// The download prompt has the same size as the preview. Tie the session to the actual
// PreviewView and its first layout, so completing a download starts a new session in place.
@Composable
internal fun OcrCameraPreview(
    modelReady: Boolean?, active: Boolean, permission: Boolean, fromGallery: Boolean,
    bind: DisposableEffectScope.(PreviewView, LifecycleOwner) -> DisposableEffectResult,
) {
    if (modelReady != true || !active || !permission || fromGallery) return
    val owner = LocalLifecycleOwner.current
    val context = LocalContext.current
    val preview = remember(context) { PreviewView(context).apply {
        implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        scaleType = PreviewView.ScaleType.FILL_CENTER
    } }
    var size by remember(preview) { mutableStateOf(IntSize.Zero) }
    AndroidView({ preview }, Modifier.fillMaxSize().onSizeChanged { size = it }.testTag("ocr-camera-preview"))
    if (size.width > 0 && size.height > 0) {
        DisposableEffect(owner, preview, size) { bind(preview, owner) }
    }
}

internal fun cropCameraStrip(frame: ImageProxy, view: IntSize, scan: OcrScanFrame = OcrScanGeometry.TEXT): Bitmap {
    val raw = frame.toBitmap()
    val rect = frame.cropRect
    val matrix = Matrix().apply { postRotate(frame.imageInfo.rotationDegrees.toFloat()) }
    val upright = Bitmap.createBitmap(raw, rect.left, rect.top, rect.width(), rect.height(), matrix, true)
    if (upright !== raw) raw.recycle()
    try {
        val crop = OcrScanGeometry.crop(upright.width, upright.height, view.width, view.height, scan)
        val strip = Bitmap.createBitmap(upright, crop.left, crop.top, crop.width, crop.height)
        if (strip.width <= 1600) return strip.copy(Bitmap.Config.ARGB_8888, false).also { if (strip !== upright) strip.recycle() }
        return Bitmap.createScaledBitmap(strip, 1600, (strip.height * 1600f / strip.width).toInt().coerceAtLeast(1), true)
            .also { if (strip !== upright) strip.recycle() }
    } finally { upright.recycle() }
}
