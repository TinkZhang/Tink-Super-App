package app.tinks.tink.plant

import android.Manifest
import android.content.pm.PackageManager
import android.view.ViewGroup
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.OffsetDateTime

@Composable
fun PlantCameraScreen(
    viewModel: PlantViewModel,
    onClose: () -> Unit,
    onOpenSpeciesDetail: (String) -> Unit,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    val tts = remember { PlantTtsSpeaker(context) }
    DisposableEffect(tts) {
        onDispose {
            tts.release()
            viewModel.resetIdentifyState()
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        hasCameraPermission = grants[Manifest.permission.CAMERA] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
            PackageManager.PERMISSION_GRANTED
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val compressed = withContext(Dispatchers.IO) {
                    runCatching { PlantImageCompressor.compressUriToJpeg(context, uri) }
                }
                val coords = withContext(Dispatchers.IO) {
                    PlantLocationHelper.readExifCoordinates(context, uri)
                } ?: PlantLocationHelper.getBestEffortLocation(context)
                val capturedAt = OffsetDateTime.now().toString()
                compressed
                    .onSuccess { bytes ->
                        viewModel.identifyPhoto(
                            jpegBytes = bytes,
                            capturedAt = capturedAt,
                            latitude = coords?.latitude,
                            longitude = coords?.longitude,
                        )
                    }
                    .onFailure { err -> viewModel.reportCaptureError(err.message ?: "无法读取所选照片") }
            }
        }
    }

    LaunchedEffect(Unit) {
        val needed = buildList {
            if (!hasCameraPermission) add(Manifest.permission.CAMERA)
            if (!PlantLocationHelper.hasLocationPermission(context)) {
                add(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
        if (needed.isNotEmpty()) {
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .testTag("plant_camera_screen"),
    ) {
        if (hasCameraPermission) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        layoutParams = ViewGroup.LayoutParams(
                            ViewGroup.LayoutParams.MATCH_PARENT,
                            ViewGroup.LayoutParams.MATCH_PARENT,
                        )
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener(
                        {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.surfaceProvider = previewView.surfaceProvider
                            }
                            val capture = ImageCapture.Builder()
                                .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                                .build()
                            imageCapture = capture
                            runCatching {
                                cameraProvider.unbindAll()
                                boundCamera = cameraProvider.bindToLifecycle(
                                    lifecycleOwner,
                                    CameraSelector.DEFAULT_BACK_CAMERA,
                                    preview,
                                    capture,
                                )
                            }
                        },
                        ContextCompat.getMainExecutor(ctx),
                    )
                    previewView
                },
            )
        } else {
            // Friendly permission request view (still allows gallery pick!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF102016))
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.CameraAlt,
                    contentDescription = null,
                    tint = Color(0xFF7BE495),
                    modifier = Modifier.size(64.dp),
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "需要相机权限来拍植物哦",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "授权后就可以用镜头对准花草树木识别，也可以从相册选择照片。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.CAMERA,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            )
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PlantColors.PrimaryGreen),
                ) {
                    Text("开启相机权限")
                }
            }
        }

        // Top controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Color.White,
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Color.Black.copy(alpha = 0.48f),
            ) {
                Text(
                    text = "把植物放在框框中间",
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }

            IconButton(
                onClick = {
                    val next = !torchEnabled
                    torchEnabled = next
                    boundCamera?.cameraControl?.enableTorch(next)
                },
                enabled = hasCameraPermission,
                modifier = Modifier
                    .size(44.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape),
            ) {
                Icon(
                    imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                    contentDescription = "闪光灯",
                    tint = if (torchEnabled) Color(0xFFFFE082) else Color.White,
                )
            }
        }

        // Center green viewfinder corner frame
        if (hasCameraPermission && state.identifyState is PlantIdentifyState.Idle) {
            PlantViewfinderFrame(
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(250.dp),
            )
        }

        // Bottom shutter & gallery controls
        if (state.identifyState is PlantIdentifyState.Idle) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 32.dp, vertical = 28.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Gallery button
                IconButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier
                        .size(54.dp)
                        .background(Color.Black.copy(alpha = 0.55f), CircleShape)
                        .border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PhotoLibrary,
                        contentDescription = "从相册选择",
                        tint = Color.White,
                    )
                }

                // Big green shutter button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(82.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.28f))
                        .border(4.dp, Color.White, CircleShape)
                        .clickable(enabled = hasCameraPermission) {
                            val capture = imageCapture ?: return@clickable
                            val tempFile = File.createTempFile("plant_capture_", ".jpg", context.cacheDir)
                            val outputOptions = ImageCapture.OutputFileOptions.Builder(tempFile).build()
                            capture.takePicture(
                                outputOptions,
                                ContextCompat.getMainExecutor(context),
                                object : ImageCapture.OnImageSavedCallback {
                                    override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                        scope.launch {
                                            val result = withContext(Dispatchers.IO) {
                                                try {
                                                    Result.success(PlantImageCompressor.compressFileToJpeg(tempFile))
                                                } catch (e: Exception) {
                                                    Result.failure(e)
                                                } finally {
                                                    tempFile.delete()
                                                }
                                            }
                                            val coords = PlantLocationHelper.getBestEffortLocation(context)
                                            val capturedAt = OffsetDateTime.now().toString()
                                            result
                                                .onSuccess { bytes ->
                                                    viewModel.identifyPhoto(
                                                        jpegBytes = bytes,
                                                        capturedAt = capturedAt,
                                                        latitude = coords?.latitude,
                                                        longitude = coords?.longitude,
                                                    )
                                                }
                                                .onFailure { err ->
                                                    viewModel.reportCaptureError(err.message ?: "处理照片失败")
                                                }
                                        }
                                    }

                                    override fun onError(exception: ImageCaptureException) {
                                        tempFile.delete()
                                        viewModel.reportCaptureError("拍照失败：${exception.message}")
                                    }
                                },
                            )
                        }
                        .testTag("plant_camera_shutter_button"),
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(PlantColors.PrimaryGreen),
                    )
                }

                Spacer(modifier = Modifier.size(54.dp))
            }
        }

        // Scanning overlay
        if (state.identifyState is PlantIdentifyState.Identifying) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(PlantColors.CameraOverlay),
                contentAlignment = Alignment.Center,
            ) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 32.dp, vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        CircularProgressIndicator(color = PlantColors.PrimaryGreen)
                        Text(
                            text = "🌿 正在请 AI 老师认植物...",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = PlantColors.TextPrimary,
                        )
                        Text(
                            text = "首次发现还会绘制专属图鉴插画哦",
                            style = MaterialTheme.typography.bodySmall,
                            color = PlantColors.TextSecondary,
                        )
                    }
                }
            }
        }

        // Result bottom card
        when (val idState = state.identifyState) {
            is PlantIdentifyState.Result -> {
                PlantIdentifyResultOverlay(
                    result = idState.response,
                    onSpeak = { species -> tts.speak(buildPlantSpeechText(species)) },
                    onViewDetail = { speciesId ->
                        viewModel.resetIdentifyState()
                        onOpenSpeciesDetail(speciesId)
                    },
                    onContinue = { viewModel.resetIdentifyState() },
                )
            }
            is PlantIdentifyState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PlantColors.CameraOverlay),
                    contentAlignment = Alignment.BottomCenter,
                ) {
                    Card(
                        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                        colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = "哎呀，识别遇到一点小问题",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = PlantColors.TextPrimary,
                            )
                            Text(
                                text = idState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PlantColors.TextSecondary,
                            )
                            Button(
                                onClick = { viewModel.resetIdentifyState() },
                                colors = ButtonDefaults.buttonColors(containerColor = PlantColors.PrimaryGreen),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text("再试一次")
                            }
                        }
                    }
                }
            }
            else -> Unit
        }
    }
}

@Composable
private fun PlantViewfinderFrame(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val corner = size.minDimension * 0.18f
        val stroke = 10f
        val color = Color(0xFF7BE495)
        // Top-left
        drawLine(color, Offset(0f, 0f), Offset(corner, 0f), stroke, StrokeCap.Round)
        drawLine(color, Offset(0f, 0f), Offset(0f, corner), stroke, StrokeCap.Round)
        // Top-right
        drawLine(color, Offset(size.width, 0f), Offset(size.width - corner, 0f), stroke, StrokeCap.Round)
        drawLine(color, Offset(size.width, 0f), Offset(size.width, corner), stroke, StrokeCap.Round)
        // Bottom-left
        drawLine(color, Offset(0f, size.height), Offset(corner, size.height), stroke, StrokeCap.Round)
        drawLine(color, Offset(0f, size.height), Offset(0f, size.height - corner), stroke, StrokeCap.Round)
        // Bottom-right
        drawLine(color, Offset(size.width, size.height), Offset(size.width - corner, size.height), stroke, StrokeCap.Round)
        drawLine(color, Offset(size.width, size.height), Offset(size.width, size.height - corner), stroke, StrokeCap.Round)
    }
}

@Composable
private fun PlantIdentifyResultOverlay(
    result: PlantIdentifyResponseDto,
    onSpeak: (PlantSpeciesDto) -> Unit,
    onViewDetail: (String) -> Unit,
    onContinue: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PlantColors.CameraOverlay),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Card(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            colors = CardDefaults.cardColors(containerColor = PlantColors.CardSurface),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding(),
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                val species = result.species
                if (!result.isPlant || species == null) {
                    Text(
                        text = "🤔 这好像不是植物哦",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = PlantColors.TextPrimary,
                    )
                    Text(
                        text = result.message ?: "试着靠近花朵、树叶或小草再拍一张吧！",
                        style = MaterialTheme.typography.bodyLarge,
                        color = PlantColors.TextSecondary,
                    )
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(containerColor = PlantColors.PrimaryGreen),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("重新拍一张")
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (result.isNewSpecies) PlantColors.AccentAmberSoft else PlantColors.PrimaryGreenSoft,
                        border = BorderStroke(
                            1.dp,
                            if (result.isNewSpecies) PlantColors.AccentAmberBorder else PlantColors.CardBorder,
                        ),
                    ) {
                        Text(
                            text = if (result.isNewSpecies) {
                                "🎉 点亮新图鉴 #%03d！".format(species.slotNumber)
                            } else {
                                "📸 再次发现 · 第 ${species.sightingCount} 次拍到"
                            },
                            color = if (result.isNewSpecies) Color(0xFF92400E) else PlantColors.PrimaryGreenDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AsyncImage(
                            model = species.standardImageUrl ?: result.sighting?.imageUrl,
                            contentDescription = species.commonName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(84.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(PlantColors.PrimaryGreenSoft),
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            if (species.pinyin.isNotBlank()) {
                                Text(
                                    text = species.pinyin,
                                    fontSize = 12.sp,
                                    color = PlantColors.TextSecondary,
                                )
                            }
                            Text(
                                text = species.commonName,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = PlantColors.TextPrimary,
                            )
                            if (!species.familyName.isNullOrBlank()) {
                                Text(
                                    text = species.familyName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PlantColors.PrimaryGreen,
                                )
                            }
                        }
                        IconButton(
                            onClick = { onSpeak(species) },
                            modifier = Modifier
                                .size(44.dp)
                                .background(PlantColors.PrimaryGreenSoft, CircleShape),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "听一听",
                                tint = PlantColors.PrimaryGreenDark,
                            )
                        }
                    }

                    Text(
                        text = species.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PlantColors.TextPrimary,
                        lineHeight = 22.sp,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = onContinue,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("继续拍")
                        }
                        Button(
                            onClick = { onViewDetail(species.id) },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PlantColors.PrimaryGreen),
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("查看图鉴详情")
                        }
                    }
                }
            }
        }
    }
}
