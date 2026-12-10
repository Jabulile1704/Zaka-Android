package com.jabulile.zaka.ui.cards

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Size
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.dropShadow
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
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jabulile.zaka.R
import com.jabulile.zaka.core.BarcodeReader
import com.jabulile.zaka.core.BarcodeSymbology
import com.jabulile.zaka.core.CodeGenerator
import com.jabulile.zaka.core.ScanKind
import com.jabulile.zaka.core.Scanned
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import java.util.concurrent.atomic.AtomicReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Reads a card's number off its barcode: design "A · Scan", looking and found.
 *
 * Three states, and the two that are not "here is a viewfinder" matter more:
 * a device with no camera says so, and a refused permission says so. Neither
 * blocks anything — every card can be typed in, or read from a photo, which
 * is why the permission is asked for here rather than at launch.
 *
 * [onScanned] gets the code and the shop the person settled on in the found
 * sheet: a name, "" for "Other store…" (clear it, they will type it), or
 * null to leave the form's name as it is.
 */
@Composable
fun CardScannerScreen(
    onScanned: (Scanned, String?) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
    currentName: String = "",
    tintHex: String = DefaultTint,
    knownCards: List<Pair<String, String>> = emptyList(),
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

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF211B14)), contentAlignment = Alignment.Center) {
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

            else -> Viewfinder(
                onScanned = onScanned,
                onCancel = onCancel,
                currentName = currentName,
                tintHex = tintHex,
                knownCards = knownCards,
            )
        }
    }
}

/**
 * The shop a number probably belongs to, from the person's own saved cards:
 * a card of theirs whose number is the same length and starts with the same
 * six digits was very likely issued by the same scheme (and the same number
 * is that very card, scanned again). Zaka keeps no list of
 * other companies' number ranges, so with no such card there is no guess.
 */
internal fun guessStore(number: String, knownCards: List<Pair<String, String>>): String? {
    val digits = number.trim()
    if (digits.length < 8 || !digits.all(Char::isDigit)) return null
    val prefix = digits.take(6)
    return knownCards.firstOrNull { (known, name) ->
        val k = known.trim()
        name.isNotBlank() && k.length == digits.length && k.startsWith(prefix)
    }?.second?.trim()
}

/** Where the design puts things, measured from below the status bar (the design's sits 44 high). */
private object ScanLayout {
    val bar = 10.dp // top bar: 54 in the design
    val heading = 96.dp // 140
    val windowTop = 286.dp // 330
    val windowHeight = 130.dp
    val windowSide = 50.dp
    val pill = 446.dp // 490
}

@Composable
private fun Viewfinder(
    onScanned: (Scanned, String?) -> Unit,
    onCancel: () -> Unit,
    currentName: String,
    tintHex: String,
    knownCards: List<Pair<String, String>>,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val executor = remember { Executors.newSingleThreadExecutor() }

    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<Scanned?>(null) }
    var readSeconds by remember { mutableStateOf<Double?>(null) }
    var photoProblem by remember { mutableStateOf(false) }
    var kind by rememberSaveable { mutableStateOf(ScanKind.BARCODE) }

    // Analysis stops while the person checks what was found, and starts again
    // on "Scan again". A code only counts once the same value has been read
    // in two frames running: one stray frame can misread a bar, two rarely
    // agree on the same wrong number. The analyser runs on its own thread, so
    // what it needs from the screen is passed through atomics.
    val paused = remember { AtomicBoolean(false) }
    val lastRead = remember { AtomicReference<String?>(null) }
    val lookingFor = remember { AtomicReference(kind) }
    val startedAt = remember { AtomicLong(SystemClock.elapsedRealtime()) }

    fun restart() {
        found = null
        readSeconds = null
        lastRead.set(null)
        startedAt.set(SystemClock.elapsedRealtime())
        paused.set(false)
    }

    DisposableEffect(Unit) {
        onDispose { executor.shutdown() }
    }

    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        paused.set(true)
        scope.launch {
            val read = withContext(Dispatchers.Default) { context.readCodeFromPhoto(uri) }
            if (read != null) {
                readSeconds = null
                found = read
            } else {
                photoProblem = true
                paused.set(false)
                delay(4_000)
                photoProblem = false
            }
        }
    }

    LaunchedEffect(found) {
        if (found != null) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    // Positions are the design's, measured from below its 44-high status
    // bar; a taller real one pushes everything down with it.
    val top = maxOf(WindowInsets.statusBars.asPaddingValues().calculateTopPadding(), 44.dp)
    val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF211B14))) {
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
                                val scanned = frame.scan(lookingFor.get())
                                if (scanned == null) return@setAnalyzer
                                val steady = lastRead.getAndSet(scanned.number) == scanned.number
                                if (steady && paused.compareAndSet(false, true)) {
                                    val took = (SystemClock.elapsedRealtime() - startedAt.get()) / 1000.0
                                    ContextCompat.getMainExecutor(viewContext).execute {
                                        readSeconds = took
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
                            startedAt.set(SystemClock.elapsedRealtime())
                            // Focus on the window, where the card is held,
                            // rather than wherever the camera guessed.
                            view.post { bound.focusAt(view, view.width / 2f, view.height * 0.42f) }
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

        val windowTop = top + ScanLayout.windowTop
        ScanWindow(
            found = found != null,
            windowTop = windowTop,
            modifier = Modifier.fillMaxSize(),
        )
        if (found != null) {
            FoundBadge(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = windowTop + ScanLayout.windowHeight / 2 - 28.dp),
            )
        }

        TopBar(
            torch = camera?.cameraInfo?.hasFlashUnit() == true,
            torchOn = torchOn,
            onBack = onCancel,
            onTorch = {
                torchOn = !torchOn
                camera?.cameraControl?.enableTorch(torchOn)
            },
            modifier = Modifier.padding(top = top + ScanLayout.bar, start = 20.dp, end = 20.dp),
        )

        val result = found
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = top + ScanLayout.heading),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = when {
                    result != null -> stringResource(R.string.scan_got_it)
                    kind == ScanKind.QR -> stringResource(R.string.scan_heading_qr)
                    else -> stringResource(R.string.scan_heading)
                },
                color = Color.White,
                fontSize = 24.sp,
                lineHeight = 29.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = if (result == null) {
                    stringResource(R.string.scan_subheading)
                } else {
                    readLine(result, readSeconds)
                },
                color = Color.White.copy(alpha = 0.72f),
                fontSize = 14.sp,
                lineHeight = 18.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp, start = 24.dp, end = 24.dp),
            )
            if (result == null) {
                KindSwitch(
                    kind = kind,
                    onKind = {
                        kind = it
                        lookingFor.set(it)
                        lastRead.set(null)
                        startedAt.set(SystemClock.elapsedRealtime())
                    },
                    modifier = Modifier.padding(top = 18.dp),
                )
            }
        }

        if (result == null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = top + ScanLayout.pill, start = 24.dp, end = 24.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                LookingPill(problem = photoProblem)
            }
            WontScanPanel(
                onType = onCancel,
                onPhoto = {
                    pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(start = 16.dp, end = 16.dp, bottom = 26.dp + bottom),
            )
        } else {
            FoundSheet(
                scanned = result,
                currentName = currentName,
                tintHex = tintHex,
                knownCards = knownCards,
                onUse = { name ->
                    if (torchOn) camera?.cameraControl?.enableTorch(false)
                    onScanned(result, name)
                },
                onAgain = ::restart,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 640.dp),
                bottomInset = bottom,
            )
        }
    }
}

/** "Barcode read in 0.8 seconds", or "…from your photo". */
@Composable
private fun readLine(scanned: Scanned, seconds: Double?): String {
    val square = scanned.symbology == BarcodeSymbology.QR
    return if (seconds == null) {
        stringResource(if (square) R.string.scan_read_photo_qr else R.string.scan_read_photo_barcode)
    } else {
        val shown = String.format(LocalConfiguration.current.locales[0], "%.1f", seconds.coerceAtLeast(0.1))
        stringResource(if (square) R.string.scan_read_in_qr else R.string.scan_read_in_barcode, shown)
    }
}

/**
 * The dimmed camera with a clear window cut out of it, corner brackets, and a
 * gold line sweeping down and back while it looks. Once a code is found the
 * line stops and the brackets turn green.
 *
 * The window is the design's: 50 in from each side, 130 high, corners of 22.
 * The brackets are its 44 by 44 corner borders, 5 thick and set 3 outside
 * the window, so each stroke is drawn on a line half a point outside it.
 */
@Composable
private fun ScanWindow(found: Boolean, windowTop: Dp, modifier: Modifier = Modifier) {
    val sweep by rememberInfiniteTransition(label = "sweep").animateFloat(
        initialValue = 0.16f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "sweep",
    )
    // A straight switch: an animated colour here stalled at gold when the
    // code came from the photo picker, while the app was coming back.
    val bracket = if (found) ScanColors.foundBracket else ScanColors.gold

    Canvas(modifier = modifier) {
        val side = ScanLayout.windowSide.toPx()
        val left = side
        val right = size.width - side
        val top = windowTop.toPx()
        val bottom = top + ScanLayout.windowHeight.toPx()
        val w = right - left
        val h = bottom - top
        val radius = 22.dp.toPx()

        val shade = Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(0f, 0f, size.width, size.height))
            addRoundRect(RoundRect(left, top, right, bottom, CornerRadius(radius)))
        }
        drawPath(shade, ScanColors.scrim)

        if (!found) {
            // left 16, right 16, 3 high, a gold glow of 18 either side.
            val y = top + h * sweep
            val glow = 10.dp.toPx()
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color.Transparent, ScanColors.gold.copy(alpha = 0.3f), Color.Transparent),
                    startY = y - glow,
                    endY = y + glow,
                ),
                topLeft = Offset(left + 16.dp.toPx() - glow / 2, y - glow),
                size = androidx.compose.ui.geometry.Size(w - 32.dp.toPx() + glow, glow * 2),
            )
            drawRoundRect(
                color = ScanColors.gold,
                topLeft = Offset(left + 16.dp.toPx(), y - 1.5.dp.toPx()),
                size = androidx.compose.ui.geometry.Size(w - 32.dp.toPx(), 3.dp.toPx()),
                cornerRadius = CornerRadius(2.dp.toPx()),
            )
        }

        val thick = 5.dp.toPx()
        val out = 3.dp.toPx() - thick / 2 // the stroke's centre line, outside the window
        val arm = 44.dp.toPx() - 3.dp.toPx() // the border's far end, from the window edge
        val bend = 24.dp.toPx() - thick / 2 // the outer radius 24, at the stroke's centre
        val stroke = Stroke(width = thick, cap = StrokeCap.Butt)
        listOf(
            Triple(Offset(left - out, top - out), 1f, 1f),
            Triple(Offset(right + out, top - out), -1f, 1f),
            Triple(Offset(left - out, bottom + out), 1f, -1f),
            Triple(Offset(right + out, bottom + out), -1f, -1f),
        ).forEach { (corner, dx, dy) ->
            val path = Path().apply {
                moveTo(corner.x, corner.y + dy * (arm + out))
                lineTo(corner.x, corner.y + dy * bend)
                quadraticTo(corner.x, corner.y, corner.x + dx * bend, corner.y)
                lineTo(corner.x + dx * (arm + out), corner.y)
            }
            drawPath(path, bracket, style = stroke)
        }
    }
}

/** The green disc with a tick, centred on the window once a code is read. */
@Composable
private fun FoundBadge(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(56.dp)
            .dropShadow(CircleShape, Shadow(radius = 24.dp, color = Color.Black, offset = DpOffset(0.dp, 8.dp), alpha = 0.35f))
            .background(ScanColors.foundBadge, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(AddCardIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
    }
}

/** Back, "Scan your card", and the torch where the phone has one. */
@Composable
private fun TopBar(
    torch: Boolean,
    torchOn: Boolean,
    onBack: () -> Unit,
    onTorch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier = modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        GlassButton(
            label = stringResource(R.string.scan_back),
            onClick = onBack,
        ) {
            Icon(AddCardIcons.Back, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
        }
        Text(
            text = stringResource(R.string.scan_title),
            color = Color.White,
            fontSize = 17.sp,
            lineHeight = 21.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f),
        )
        if (torch) {
            GlassButton(
                label = stringResource(if (torchOn) R.string.scan_torch_off else R.string.scan_torch_on),
                onClick = onTorch,
                lit = torchOn,
            ) {
                Icon(AddCardIcons.Torch, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
            }
        } else {
            Spacer(modifier = Modifier.size(42.dp))
        }
    }
}

@Composable
private fun GlassButton(
    label: String,
    onClick: () -> Unit,
    lit: Boolean = false,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(if (lit) Color.White.copy(alpha = 0.36f) else ScanColors.glassButton)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

/** Barcode, QR code or Auto: what the camera looks for. */
@Composable
private fun KindSwitch(kind: ScanKind, onKind: (ScanKind) -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.scan_kind_label)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(ScanColors.switchTrack)
            .padding(4.dp)
            .selectableGroup()
            .semantics { contentDescription = label },
    ) {
        listOf(
            ScanKind.BARCODE to R.string.scan_kind_barcode,
            ScanKind.QR to R.string.scan_kind_qr,
            ScanKind.ANY to R.string.scan_kind_auto,
        ).forEach { (option, text) ->
            val chosen = option == kind
            Text(
                text = stringResource(text),
                color = if (chosen) Color(0xFF1D1B16) else Color.White,
                fontSize = 14.sp,
                lineHeight = 17.sp,
                fontWeight = if (chosen || option != ScanKind.ANY) FontWeight.Bold else FontWeight.SemiBold,
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp))
                    .background(if (chosen) Color.White else Color.Transparent)
                    .selectable(selected = chosen, role = Role.RadioButton) { onKind(option) }
                    .padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
    }
}

/** A glowing gold dot and "Looking for a code…", or why a photo gave nothing. */
@Composable
private fun LookingPill(problem: Boolean) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(ScanColors.pill)
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!problem) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .drawBehind {
                        drawCircle(
                            Brush.radialGradient(
                                listOf(ScanColors.gold.copy(alpha = 0.6f), Color.Transparent),
                                radius = size.minDimension,
                            ),
                            radius = size.minDimension,
                        )
                    }
                    .background(ScanColors.gold, CircleShape),
            )
        }
        Text(
            text = stringResource(if (problem) R.string.scan_photo_nothing else R.string.scan_looking),
            color = Color.White,
            fontSize = 13.sp,
            lineHeight = 17.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
    }
}

/** "Card won't scan?" with the two ways round it. */
@Composable
private fun WontScanPanel(onType: () -> Unit, onPhoto: () -> Unit, modifier: Modifier = Modifier) {
    val colors = addCardColors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(colors.page.copy(alpha = 0.96f))
            .padding(18.dp),
    ) {
        Text(
            text = stringResource(R.string.scan_wont_scan),
            color = colors.muted,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PanelButton(text = stringResource(R.string.scan_type_it), onClick = onType, modifier = Modifier.weight(1f), pencil = true)
            PanelButton(text = stringResource(R.string.scan_from_photo), onClick = onPhoto, modifier = Modifier.weight(1f))
        }
    }
}

@Composable
private fun PanelButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, pencil: Boolean = false) {
    val colors = addCardColors
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .height(50.dp)
            .clip(shape)
            .background(colors.chip)
            .border(1.dp, colors.chipBorder, shape)
            .clickable(role = Role.Button, onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (pencil) {
            Icon(AddCardIcons.Pencil, contentDescription = null, tint = colors.ink, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(text = text, color = colors.ink, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

/**
 * The sheet that rises once a code is read: whose card Zaka thinks it is,
 * the card as it will be saved, a shop to settle on, and scan again or use.
 * Nothing reaches the form until "Use this card".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FoundSheet(
    scanned: Scanned,
    onUse: (String?) -> Unit,
    onAgain: () -> Unit,
    modifier: Modifier = Modifier,
    currentName: String = "",
    tintHex: String = DefaultTint,
    knownCards: List<Pair<String, String>> = emptyList(),
    bottomInset: Dp = 0.dp,
) {
    val colors = addCardColors
    val symbology = scanned.symbology ?: BarcodeSymbology.detected(scanned.number)
    val code = remember(scanned) { CodeGenerator.of(scanned.number, symbology) }
    val guess = remember(scanned, knownCards) { guessStore(scanned.number, knownCards) }
    val start = guess ?: currentName.trim().takeIf { it.isNotEmpty() }
    // Null until the person taps a chip: then their pick, "" for Other store.
    var picked by rememberSaveable(scanned.number) { mutableStateOf<String?>(null) }
    val shownName = picked ?: start ?: ""
    val stores = buildList {
        start?.let { add(it) }
        PopularStores.filterNot { s -> any { it.equals(s, ignoreCase = true) } }.forEach { if (size < 2) add(it) }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .background(colors.page)
            .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 26.dp + bottomInset)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = 40.dp, height = 5.dp)
                .background(colors.ink.copy(alpha = 0.18f), RoundedCornerShape(3.dp)),
        )
        Text(
            text = if (guess != null) stringResource(R.string.scan_guess, guess) else stringResource(R.string.scan_found),
            color = colors.good,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 14.dp),
        )
        CardFace(
            name = shownName,
            number = scanned.number,
            tintHex = tintHex,
            code = code,
            height = 190.dp,
            modifier = Modifier.padding(top = 10.dp),
        )
        FlowRow(
            modifier = Modifier.padding(top = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalArrangement = Arrangement.spacedBy(7.dp),
        ) {
            stores.forEach { store ->
                StoreChip(
                    label = store,
                    chosen = shownName.equals(store, ignoreCase = true),
                    onClick = { picked = store },
                )
            }
            StoreChip(
                label = stringResource(R.string.scan_other_store),
                chosen = picked == "",
                onClick = { picked = "" },
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val shape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(54.dp)
                    .clip(shape)
                    .border(1.5.dp, colors.brass, shape)
                    .clickable(role = Role.Button, onClick = onAgain),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.scan_again), color = colors.brass, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .weight(1.5f)
                    .height(54.dp)
                    .clip(shape)
                    .background(colors.brassButton)
                    .clickable(role = Role.Button) { onUse(picked ?: start) },
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.scan_use), color = colors.onBrassButton, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Reads a code out of a picked photo. Large photos are decoded at a reduced
 * size first: a 12-megapixel picture is far more than a barcode needs, and
 * reading every pixel of one would take seconds.
 */
private fun Context.readCodeFromPhoto(uri: Uri): Scanned? = runCatching {
    val bitmap = decodeScaled(uri, longest = 2048) ?: return null
    val soft = if (bitmap.config == Bitmap.Config.HARDWARE) bitmap.copy(Bitmap.Config.ARGB_8888, false) else bitmap
    val pixels = IntArray(soft.width * soft.height)
    soft.getPixels(pixels, 0, soft.width, 0, 0, soft.width, soft.height)
    BarcodeReader.readPixels(pixels, soft.width, soft.height, ScanKind.ANY)
}.getOrNull()

private fun Context.decodeScaled(uri: Uri, longest: Int): Bitmap? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        val source = ImageDecoder.createSource(contentResolver, uri)
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            val big = maxOf(info.size.width, info.size.height)
            if (big > longest) {
                val scale = longest.toFloat() / big
                decoder.setTargetSize((info.size.width * scale).toInt(), (info.size.height * scale).toInt())
            }
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= longest) sample *= 2
        contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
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
private fun ImageProxy.scan(kind: ScanKind): Scanned? = try {
    val plane = planes[0]
    val buffer = plane.buffer
    val bytes = ByteArray(buffer.remaining())
    buffer.get(bytes)
    BarcodeReader.readAnyOrientation(bytes, width, height, plane.rowStride, kind)
} finally {
    close()
}

private fun Context.hasCameraPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) ==
        PackageManager.PERMISSION_GRANTED
