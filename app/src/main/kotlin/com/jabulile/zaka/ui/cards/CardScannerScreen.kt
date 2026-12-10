package com.jabulile.zaka.ui.cards

import android.Manifest
import android.util.Size
import android.view.MotionEvent
import androidx.camera.core.Camera
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.core.BarcodeSymbology
import com.jabulile.zaka.core.CodeGenerator
import com.jabulile.zaka.ui.components.CodeImage
import com.jabulile.zaka.ui.components.ZakaIcons
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jabulile.zaka.R
import com.jabulile.zaka.core.BarcodeReader
import com.jabulile.zaka.core.Scanned
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Reads a card's number off its barcode.
 *
 * Three states, and the two that are not "here is a viewfinder" matter more:
 * a device with no camera says so, and a refused permission says so. Neither
 * blocks anything — every card can be typed in, which is why the permission
 * is asked for here rather than at launch.
 */
@Composable
fun CardScannerScreen(
    onScanned: (Scanned) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val hasCamera = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }
    var granted by remember { mutableStateOf(context.hasCameraPermission()) }
    var refused by remember { mutableStateOf(false) }

    val ask = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { allowed ->
        granted = allowed
        refused = !allowed
    }

    LaunchedEffect(hasCamera, granted) {
        if (hasCamera && !granted && !refused) ask.launch(Manifest.permission.CAMERA)
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when {
            !hasCamera -> Explain(
                message = stringResource(R.string.scan_no_camera),
                onCancel = onCancel,
            )

            !granted -> Explain(
                message = stringResource(R.string.scan_no_permission),
                onCancel = onCancel,
                retry = if (refused) {
                    { refused = false }
                } else {
                    null
                },
            )

            else -> Viewfinder(onScanned = onScanned, onCancel = onCancel)
        }
    }
}

/** Bright enough to read as "done" on any card colour behind it. */
private val FoundGreen = Color(0xFF22C55E)

/** Zaka's brass, bright enough to read against a dark camera picture. */
private val ScanGold = Color(0xFFF2B930)

@Composable
private fun Viewfinder(
    onScanned: (Scanned) -> Unit,
    onCancel: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val executor = remember { Executors.newSingleThreadExecutor() }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<Scanned?>(null) }

    // Analysis stops while the person checks what was found, and starts again
    // on "Scan again". A code only counts once the same value has been read
    // in two frames running: one stray frame can misread a bar, two rarely
    // agree on the same wrong number.
    val paused = remember { AtomicBoolean(false) }
    val lastRead = remember { AtomicReference<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { viewContext ->
                PreviewView(viewContext).also { view ->
                    view.scaleType = PreviewView.ScaleType.FILL_CENTER
                    val future = ProcessCameraProvider.getInstance(viewContext)
                    future.addListener(
                        {
                            val provider = future.get()
                            val preview = Preview.Builder().build().apply {
                                setSurfaceProvider(view.surfaceProvider)
                            }
                            // The default analysis size is 640x480, too coarse
                            // for the thin bars of a loyalty card. Ask for
                            // 1080p, or the nearest the camera offers.
                            val analysis = ImageAnalysis.Builder()
                                .setResolutionSelector(
                                    ResolutionSelector.Builder()
                                        .setResolutionStrategy(
                                            ResolutionStrategy(
                                                Size(1920, 1080),
                                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                                            ),
                                        )
                                        .build(),
                                )
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()

                            analysis.setAnalyzer(executor) { frame ->
                                if (paused.get()) {
                                    frame.close()
                                    return@setAnalyzer
                                }
                                val scanned = frame.scan()
                                if (scanned == null) return@setAnalyzer
                                val steady = lastRead.getAndSet(scanned.number) == scanned.number
                                if (steady && paused.compareAndSet(false, true)) {
                                    ContextCompat.getMainExecutor(viewContext).execute {
                                        found = scanned
                                    }
                                }
                            }

                            provider.unbindAll()
                            val bound = provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                analysis,
                            )
                            camera = bound
                            // Focus on the middle, where the card is held,
                            // rather than wherever the camera guessed.
                            view.post { bound.focusAt(view, view.width / 2f, view.height / 2f) }
                        },
                        ContextCompat.getMainExecutor(viewContext),
                    )
                    view.setOnTouchListener { touched, event ->
                        if (event.action == MotionEvent.ACTION_UP) {
                            camera?.focusAt(view, event.x, event.y)
                            touched.performClick()
                        }
                        true
                    }
                }
            },
        )

        ScanWindow(found = found != null, modifier = Modifier.fillMaxSize())

        LaunchedEffect(found) {
            if (found != null) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ScannerButton(
                icon = ZakaIcons.Close,
                label = stringResource(R.string.scan_close),
                onClick = onCancel,
            )
            Spacer(Modifier.weight(1f))
            if (camera?.cameraInfo?.hasFlashUnit() == true) {
                ScannerButton(
                    icon = if (torchOn) ZakaIcons.TorchOff else ZakaIcons.TorchOn,
                    label = stringResource(if (torchOn) R.string.scan_torch_off else R.string.scan_torch_on),
                    onClick = {
                        torchOn = !torchOn
                        camera?.cameraControl?.enableTorch(torchOn)
                    },
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(top = 92.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(if (found == null) R.string.scan_heading else R.string.scan_got_it),
                color = Color.White,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            if (found == null) {
                Text(
                    text = stringResource(R.string.scan_subheading),
                    color = Color.White.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        }

        val result = found
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            if (result == null) {
                Looking(onTypeInstead = onCancel)
            } else {
                ConfirmScan(
                    scanned = result,
                    onUse = {
                        if (torchOn) camera?.cameraControl?.enableTorch(false)
                        onScanned(result)
                    },
                    onAgain = {
                        found = null
                        lastRead.set(null)
                        paused.set(false)
                    },
                )
            }
        }
    }
}

/**
 * The dimmed camera with a clear window cut out of it, corner brackets, and a
 * line sweeping down and back while it looks. Once a code is found the line
 * stops and the brackets turn green.
 */
@Composable
private fun ScanWindow(found: Boolean, modifier: Modifier = Modifier) {
    val sweep by rememberInfiniteTransition(label = "sweep").animateFloat(
        initialValue = 0.08f,
        targetValue = 0.92f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "sweep",
    )
    val accent = ScanGold
    val bracket by animateColorAsState(if (found) FoundGreen else ScanGold, label = "bracket")

    Canvas(modifier = modifier) {
        val w = size.width * 0.84f
        val h = w * 0.62f
        val left = (size.width - w) / 2f
        val top = size.height * 0.40f - h / 2f
        val radius = 24.dp.toPx()
        val window = RoundRect(left, top, left + w, top + h, CornerRadius(radius))

        val shade = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(0f, 0f, size.width, size.height))
            addRoundRect(window)
        }
        drawPath(shade, Color.Black.copy(alpha = 0.55f))

        if (found) {
            drawRoundRect(
                color = FoundGreen.copy(alpha = 0.18f),
                topLeft = Offset(left, top),
                size = androidx.compose.ui.geometry.Size(w, h),
                cornerRadius = CornerRadius(radius),
            )
            val c = Offset(left + w / 2f, top + h / 2f)
            val r = 30.dp.toPx()
            drawCircle(FoundGreen, radius = r, center = c)
            val tick = Path().apply {
                moveTo(c.x - r * 0.42f, c.y + r * 0.02f)
                lineTo(c.x - r * 0.1f, c.y + r * 0.34f)
                lineTo(c.x + r * 0.45f, c.y - r * 0.3f)
            }
            drawPath(tick, Color.White, style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round))
        } else {
            val y = top + h * sweep
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, accent.copy(alpha = 0.35f), Color.Transparent),
                    startY = y - 28.dp.toPx(),
                    endY = y + 28.dp.toPx(),
                ),
                topLeft = Offset(left + 12.dp.toPx(), y - 28.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(w - 24.dp.toPx(), 56.dp.toPx()),
            )
            drawLine(
                color = accent,
                start = Offset(left + 16.dp.toPx(), y),
                end = Offset(left + w - 16.dp.toPx(), y),
                strokeWidth = 3.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }

        val arm = 34.dp.toPx()
        val stroke = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
        val corners = listOf(
            Triple(Offset(left, top), 1f, 1f),
            Triple(Offset(left + w, top), -1f, 1f),
            Triple(Offset(left, top + h), 1f, -1f),
            Triple(Offset(left + w, top + h), -1f, -1f),
        )
        corners.forEach { (corner, dx, dy) ->
            val path = Path().apply {
                moveTo(corner.x, corner.y + dy * arm)
                lineTo(corner.x, corner.y + dy * radius)
                quadraticTo(corner.x, corner.y, corner.x + dx * radius, corner.y)
                lineTo(corner.x + dx * arm, corner.y)
            }
            drawPath(path, bracket, style = stroke)
        }
    }
}

@Composable
private fun ScannerButton(icon: ImageVector, label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.22f))
            .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)
            .clickable(onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = Color.White)
    }
}

@Composable
private fun Looking(onTypeInstead: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Color.Black.copy(alpha = 0.5f))
                .padding(horizontal = 14.dp, vertical = 8.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ScanGold)
            Text(text = stringResource(R.string.scan_looking), color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(26.dp))
                .background(MaterialTheme.colorScheme.surface)
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = stringResource(R.string.scan_wont_scan),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = stringResource(R.string.scan_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onTypeInstead,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(16.dp),
            ) {
                Text(stringResource(R.string.scan_type_it), fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * The check before anything is filled in: the code as Zaka will draw it, the
 * number large enough to compare with the card, and what kind it was read as.
 */
@Composable
internal fun ConfirmScan(
    scanned: Scanned,
    onUse: () -> Unit,
    onAgain: () -> Unit,
) {
    val symbology = scanned.symbology ?: BarcodeSymbology.detected(scanned.number)
    val code = remember(scanned) { CodeGenerator.of(scanned.number, symbology) }
    val kind = scanned.formatName ?: symbology.label

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(MaterialTheme.colorScheme.surface.copy(alpha = 1f))
            .padding(20.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                modifier = Modifier.size(26.dp).clip(CircleShape).background(FoundGreen),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ZakaIcons.Save, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            }
            Text(
                text = stringResource(R.string.scan_found),
                color = Color(0xFF1B7A3E),
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = stringResource(R.string.scan_confirm_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = stringResource(R.string.scan_confirm_body),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (code != null) {
            CodeImage(
                code = code,
                description = stringResource(R.string.scan_preview_description),
                modifier = Modifier.fillMaxWidth(),
                barHeight = 64.dp,
            )
        }
        Text(
            text = scanned.number,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Text(
            text = stringResource(R.string.scan_confirm_type, kind),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Button(
            onClick = onUse,
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = RoundedCornerShape(27.dp),
        ) {
            Text(stringResource(R.string.scan_use), fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        OutlinedButton(
            onClick = onAgain,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = RoundedCornerShape(25.dp),
        ) {
            Text(stringResource(R.string.scan_again), fontWeight = FontWeight.SemiBold)
        }
    }
}

private fun Camera.focusAt(view: PreviewView, x: Float, y: Float) {
    val point = view.meteringPointFactory.createPoint(x, y)
    val action = FocusMeteringAction.Builder(point, FocusMeteringAction.FLAG_AF or FocusMeteringAction.FLAG_AE)
        .setAutoCancelDuration(3, TimeUnit.SECONDS)
        .build()
    cameraControl.startFocusAndMetering(action)
}

@Composable
private fun Explain(
    message: String,
    onCancel: () -> Unit,
    retry: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        if (retry != null) {
            Button(onClick = retry) { Text(stringResource(R.string.scan_try_again)) }
        }
        TextButton(onClick = onCancel) {
            Text(stringResource(R.string.scan_type_instead))
        }
    }
}

/**
 * The Y plane of a camera frame is already a plane of luminance bytes, so it
 * goes straight to the reader with no bitmap in between. [rowStride] is passed
 * because cameras pad rows out to an alignment boundary.
 */
private fun ImageProxy.scan(): Scanned? = try {
    val plane = planes[0]
    val buffer = plane.buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    BarcodeReader.readAnyOrientation(bytes, width, height, plane.rowStride)
} finally {
    close()
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
