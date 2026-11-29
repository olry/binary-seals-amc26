package binary.seals.amc26.ui.favorites

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import binary.seals.amc26.R
import binary.seals.amc26.ui.theme.InstrumentSans
import binary.seals.amc26.ui.theme.LocalSeasonColors
import binary.seals.amc26.ui.theme.Orange
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import kotlinx.coroutines.delay
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Full-screen QR scanner: camera preview under a dark veil with a rounded viewfinder cut out,
 * breathing orange corners and a sweeping scan line. Shows [feedback] (wrong code: a banner, then scanning resumes;
 * stamped: the corners lock and turn green). [eventTitle] names the place being validated.
 */
@OptIn(ExperimentalGetImage::class)
@Composable
fun QrScannerOverlay(
    onDismiss: () -> Unit,
    onQrCodeScanned: (String) -> Unit,
    eventIdHint: String? = null,
    eventTitle: String? = null,
    feedback: ScanFeedback? = null,
    onFeedbackShown: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted -> hasCameraPermission = isGranted }
    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    // One code at a time: set when a code is read, cleared when a wrong code's message has been shown
    val handled = remember { AtomicBoolean(false) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var torchOn by remember { mutableStateOf(false) }

    // Kept here so closing the scanner can release them: bound to the activity's lifecycle, the camera (and torch,
    // and frame analysis, which could still stamp a code in view) otherwise stayed on after the scanner closed
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    val barcodeScanner = remember { BarcodeScanning.getClient() }
    val closed = remember { AtomicBoolean(false) }
    DisposableEffect(Unit) {
        onDispose {
            closed.set(true)
            cameraProviderFuture.addListener({ runCatching { cameraProviderFuture.get().unbindAll() } }, ContextCompat.getMainExecutor(context))
            barcodeScanner.close()
        }
    }

    val success = feedback is ScanFeedback.Stamped || feedback is ScanFeedback.AlreadyStamped
    val error = feedback == ScanFeedback.WrongPlace || feedback == ScanFeedback.NotOurCode
    LaunchedEffect(feedback) {
        when {
            success -> haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            error -> {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                delay(1800)
                onFeedbackShown()
                handled.set(false) // ready for the next code
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            if (hasCameraPermission) {
                AndroidView(
                    factory = { ctx ->
                        val previewView = PreviewView(ctx)
                        cameraProviderFuture.addListener({
                            if (closed.get()) return@addListener // closed before the camera was ready
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                            imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(ctx)) { imageProxy ->
                                val mediaImage = imageProxy.image
                                if (mediaImage != null && !handled.get() && !closed.get()) {
                                    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
                                    barcodeScanner.process(image)
                                        .addOnSuccessListener { barcodes ->
                                            val raw = barcodes.firstNotNullOfOrNull { it.rawValue?.takeIf(String::isNotEmpty) }
                                            if (raw != null && !closed.get() && handled.compareAndSet(false, true)) onQrCodeScanned(raw)
                                        }
                                        .addOnCompleteListener { imageProxy.close() }
                                } else {
                                    imageProxy.close()
                                }
                            }
                            try {
                                cameraProvider.unbindAll()
                                camera = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    imageAnalysis
                                )
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }, ContextCompat.getMainExecutor(ctx))
                        previewView
                    },
                    modifier = Modifier.fillMaxSize()
                )
                Viewfinder(locked = success, modifier = Modifier.fillMaxSize())
            } else {
                PermissionPrompt(onGrant = { permissionLauncher.launch(Manifest.permission.CAMERA) })
            }

            // Top: close, what we're scanning, flashlight
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(16.dp)
                    .align(Alignment.TopCenter),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RoundButton(R.drawable.ic_lucide_x, "Fermer", onClick = onDismiss)
                Column(Modifier.weight(1f).padding(horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Scanne le QR code", style = Title)
                    if (eventTitle != null) Text(eventTitle, style = Caption, maxLines = 1)
                }
                RoundButton(
                    if (torchOn) R.drawable.ic_lucide_flashlight_off else R.drawable.ic_lucide_flashlight,
                    if (torchOn) "Éteindre la lampe" else "Allumer la lampe",
                    enabled = camera?.cameraInfo?.hasFlashUnit() == true,
                    onClick = {
                        torchOn = !torchOn
                        camera?.cameraControl?.enableTorch(torchOn)
                    }
                )
            }

            // Feedback banner, sliding down under the top bar
            AnimatedVisibility(
                visible = feedback != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .statusBarsPadding()
                    .padding(top = 88.dp)
            ) {
                val (text, color) = when (feedback) {
                    is ScanFeedback.Stamped -> "Tampon ajouté à ton passeport !" to SuccessGreen
                    ScanFeedback.AlreadyStamped -> "Déjà tamponné, bien joué !" to SuccessGreen
                    ScanFeedback.WrongPlace -> "Ce QR code est pour un autre lieu" to ErrorRed
                    else -> "Ce n'est pas un tampon AMC" to ErrorRed
                }
                Surface(shape = CircleShape, color = color) {
                    Text(text, style = Banner, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                }
            }

            // Bottom: hint, and the simulate button for demos
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Vise le QR code affiché sur place", style = Caption, textAlign = TextAlign.Center)
                if (eventIdHint != null) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(role = Role.Button) {
                                if (handled.compareAndSet(false, true)) onQrCodeScanned(eventIdHint)
                            }
                    ) {
                        Text("Simuler le scan", style = Banner, modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp))
                    }
                }
            }
        }
    }
}

/** Dark veil with a rounded hole, breathing orange corners and a sweeping scan line. [locked]: success, corners close in green. */
@Composable
private fun Viewfinder(locked: Boolean, modifier: Modifier = Modifier) {
    val accent = LocalSeasonColors.current.accent
    val idle = rememberInfiniteTransition(label = "viewfinder")
    val sweep by idle.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "sweep")
    val breathe by idle.animateFloat(0f, 1f, infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Reverse), label = "breathe")
    val lock = remember { Animatable(0f) }
    LaunchedEffect(locked) {
        lock.animateTo(if (locked) 1f else 0f, spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium))
    }

    Canvas(modifier = modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) {
        val side = size.minDimension * 0.68f
        val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f - size.height * 0.04f)
        val radius = 28.dp.toPx()

        // veil with the viewfinder cut out
        drawRect(Color.Black.copy(alpha = 0.62f))
        drawRoundRect(Color.Transparent, topLeft, Size(side, side), CornerRadius(radius), blendMode = BlendMode.Clear)

        // corners: breathe outward while scanning, snap inward and turn green on success
        val l = lock.value
        val inset = (6.dp.toPx() * breathe) * (1f - l) - 10.dp.toPx() * l
        val color = lerpColor(accent, SuccessGreen, l.coerceIn(0f, 1f))
        val arm = side * 0.18f
        val stroke = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
        val x0 = topLeft.x - inset
        val y0 = topLeft.y - inset
        val x1 = topLeft.x + side + inset
        val y1 = topLeft.y + side + inset
        fun corner(cx: Float, cy: Float, dx: Float, dy: Float) {
            val path = androidx.compose.ui.graphics.Path().apply {
                moveTo(cx, cy + dy * arm)
                lineTo(cx, cy + dy * radius * 0.6f)
                quadraticTo(cx, cy, cx + dx * radius * 0.6f, cy)
                lineTo(cx + dx * arm, cy)
            }
            drawPath(path, color, style = stroke)
        }
        corner(x0, y0, 1f, 1f)
        corner(x1, y0, -1f, 1f)
        corner(x0, y1, 1f, -1f)
        corner(x1, y1, -1f, -1f)

        // scan line, hidden once locked
        if (l < 0.99f) {
            val y = topLeft.y + 18.dp.toPx() + (side - 36.dp.toPx()) * sweep
            val glow = Brush.horizontalGradient(
                listOf(Color.Transparent, accent.copy(alpha = 0.9f * (1f - l)), Color.Transparent),
                startX = topLeft.x, endX = topLeft.x + side
            )
            drawLine(glow, Offset(topLeft.x + 16.dp.toPx(), y), Offset(topLeft.x + side - 16.dp.toPx(), y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
            drawRect(
                Brush.verticalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.18f * (1f - l))), startY = y - 60.dp.toPx(), endY = y),
                topLeft = Offset(topLeft.x + 16.dp.toPx(), y - 60.dp.toPx()),
                size = Size(side - 32.dp.toPx(), 60.dp.toPx())
            )
        }
    }
}

@Composable
private fun RoundButton(icon: Int, description: String, enabled: Boolean = true, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = if (enabled) 0.18f else 0.08f),
        modifier = Modifier
            .size(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                painter = painterResource(icon),
                contentDescription = description,
                tint = Color.White.copy(alpha = if (enabled) 1f else 0.4f),
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun PermissionPrompt(onGrant: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(painterResource(R.drawable.ic_lucide_scan_line), contentDescription = null, tint = Orange, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text("Autorise la caméra pour scanner le QR code du lieu", style = Title, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Surface(shape = CircleShape, color = LocalSeasonColors.current.accent, modifier = Modifier.clip(CircleShape).clickable(role = Role.Button, onClick = onGrant)) {
            Text("Autoriser la caméra", style = Banner, modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp))
        }
        Spacer(Modifier.width(1.dp))
    }
}

private fun lerpColor(a: Color, b: Color, t: Float) =
    Color(a.red + (b.red - a.red) * t, a.green + (b.green - a.green) * t, a.blue + (b.blue - a.blue) * t, 1f)

private val SuccessGreen = Color(0xFF1FB86A)
private val ErrorRed = Color(0xFFE5484D)

private val Title = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 22.sp, color = Color.White)
private val Caption = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 17.sp, color = Color.White.copy(alpha = 0.85f))
private val Banner = TextStyle(fontFamily = InstrumentSans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 17.sp, color = Color.White)
