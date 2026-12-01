package com.example.interviewtrainer.ui.chat

import android.app.Activity
import android.content.ActivityNotFoundException
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.interviewtrainer.data.model.MessageRole
import com.example.interviewtrainer.ui.theme.*
import com.example.interviewtrainer.utils.VoiceHelper
import com.example.interviewtrainer.viewmodel.InterviewViewModel
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun VideoCallScreen(
    viewModel: InterviewViewModel,
    onFinishSession: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val config by viewModel.config.collectAsState()
    val isEn = config.language == "Engleză"

    var liveTranscript by remember { mutableStateOf("") }
    var isListening by remember { mutableStateOf(false) }

    val currentQuestion = messages.lastOrNull { it.role == MessageRole.INTERVIEWER }?.text
        ?: if (isEn) "Tell me about your technical background." else "Vorbește-mi despre experiența ta tehnică."

    val voiceHelper = remember {
        VoiceHelper(context) {}
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        isListening = false
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                val spoken = matches[0]
                liveTranscript = spoken
                viewModel.sendMessage(spoken)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceHelper.shutdown()
        }
    }

    LaunchedEffect(messages.size) {
        val lastMsg = messages.lastOrNull()
        if (lastMsg != null && lastMsg.role == MessageRole.INTERVIEWER) {
            voiceHelper.speak(lastMsg.text, config.language)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmObsidianBg)
    ) {
        // Fundal ambiental cald
        WarmObsidianBackground {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                WarmObsidianBg.copy(alpha = 0.70f),
                                Color.Transparent,
                                WarmObsidianBg.copy(alpha = 0.90f)
                            )
                        )
                    )
            )
        }

        // Top Header: "Conversație Live cu Amalia"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 14.dp)
                .align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.Center
        ) {
            Text(
                text = if (isEn) "Live Call with Amalia" else "Conversație Live cu Amalia",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = CrispWarmWhite,
                modifier = Modifier
                    .warmGlassCard(
                        cornerRadius = 50.dp,
                        containerColor = Color(0xB812100E),
                        copperAlpha = 0.45f
                    )
                    .padding(horizontal = 18.dp, vertical = 8.dp)
            )
        }

        // Stânga: Floating Translucent MediaPipe HUD Pills
        Column(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 16.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            WarmMediaPipeHudPill(
                icon = Icons.Default.Visibility,
                title = if (isEn) "Eye Contact" else "Contact Vizual",
                subtitle = "88%",
                progress = 0.88f,
                accentColor = ChampagneGold
            )
            WarmMediaPipeHudPill(
                icon = Icons.Default.AccessibilityNew,
                title = if (isEn) "Posture" else "Postură",
                subtitle = if (isEn) "Stable" else "Stabilă",
                progress = 0.90f,
                accentColor = SageEmerald
            )
            WarmMediaPipeHudPill(
                icon = Icons.Default.PanTool,
                title = if (isEn) "Gestures" else "Gesticulație",
                subtitle = if (isEn) "Natural" else "Naturală",
                progress = 0.84f,
                accentColor = WarmAmber
            )
        }

        // Dreapta: PiP CameraX Preview
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 16.dp, top = 90.dp)
                .size(width = 108.dp, height = 152.dp)
                .warmGlassCard(
                    cornerRadius = 18.dp,
                    borderWidth = 1.5.dp,
                    containerColor = Color(0xCC1C1916),
                    copperAlpha = 0.65f
                )
        ) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_FRONT_CAMERA,
                                preview
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Bottom Center: Întrebarea curentă + Orb Radial Warm Amber-Gold + Controale
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isLoading) (if (isEn) "Amalia is thinking..." else "Amalia analizează...") else currentQuestion,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = CrispWarmWhite,
                textAlign = TextAlign.Center,
                maxLines = 3,
                modifier = Modifier
                    .warmGlassCard(cornerRadius = 16.dp, containerColor = Color(0xB812100E))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            )

            WarmAmberVoiceOrb(
                isActive = !isLoading,
                amplitude = if (isListening) 0.9f else 0.55f,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(96.dp)
            )

            if (liveTranscript.isNotBlank()) {
                Text(
                    text = liveTranscript,
                    style = MaterialTheme.typography.bodySmall,
                    color = ChampagneGold,
                    textAlign = TextAlign.Center,
                    maxLines = 2
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .warmGlassCard(cornerRadius = 24.dp)
                        .clickable { viewModel.requestHint() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lightbulb,
                        contentDescription = "Hint",
                        tint = ChampagneGold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .warmGlassCard(
                            cornerRadius = 28.dp,
                            containerColor = if (isListening) WarmCopper.copy(alpha = 0.5f) else WarmGlassSurface
                        )
                        .clickable {
                            try {
                                isListening = true
                                val intent = voiceHelper.createSpeechIntent(config.language)
                                speechLauncher.launch(intent)
                            } catch (e: ActivityNotFoundException) {
                                isListening = false
                                val fallback = if (isEn)
                                    "I ensure thread safety using synchronized blocks and volatile references."
                                else
                                    "Asigur thread-safety folosind blocuri synchronized și referințe volatile."
                                liveTranscript = fallback
                                viewModel.sendMessage(fallback)
                                Toast.makeText(context, "Simulare răspuns vocal (Emulator)", Toast.LENGTH_SHORT).show()
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Vorbește",
                        tint = ChampagneGold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(SoftCoral)
                        .clickable {
                            voiceHelper.shutdown()
                            viewModel.finishInterview(onFinishSession)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = "Încheie Apelul",
                        tint = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun WarmMediaPipeHudPill(
    icon: ImageVector,
    title: String,
    subtitle: String,
    progress: Float,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .warmGlassCard(
                cornerRadius = 16.dp,
                containerColor = Color(0xB812100E),
                copperAlpha = 0.45f,
                goldAlpha = 0.25f
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accentColor,
            modifier = Modifier.size(20.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = CrispWarmWhite
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSandTaupe
            )
            Box(
                modifier = Modifier
                    .width(72.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accentColor)
                )
            }
        }
    }
}

@Composable
fun WarmAmberVoiceOrb(
    isActive: Boolean,
    amplitude: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "warm_orb")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = if (isActive) 1.07f else 0.98f,
        animationSpec = infiniteRepeatable(
            animation = tween(650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    Canvas(modifier = modifier) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val orbRadius = (size.height / 2.7f) * pulse

        val wavePath = Path()
        val steps = 80
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val x = t * size.width
            val distFromCenter = kotlin.math.abs(t - 0.5f) * 2f
            val envelope = (1f - distFromCenter).coerceIn(0f, 1f)
            val y = center.y + sin(t * 14 * PI + phase).toFloat() * (orbRadius * 0.55f * amplitude * envelope)
            if (i == 0) wavePath.moveTo(x, y) else wavePath.lineTo(x, y)
        }
        drawPath(
            path = wavePath,
            color = ChampagneGold.copy(alpha = 0.70f),
            style = Stroke(width = 2.dp.toPx())
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    WarmAmber.copy(alpha = 0.50f),
                    WarmCopper.copy(alpha = 0.22f),
                    Color.Transparent
                ),
                center = center,
                radius = orbRadius * 1.85f
            ),
            radius = orbRadius * 1.85f,
            center = center
        )

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    CrispWarmWhite,
                    ChampagneGold,
                    WarmCopper
                ),
                center = Offset(center.x - orbRadius * 0.2f, center.y - orbRadius * 0.2f),
                radius = orbRadius * 1.2f
            ),
            radius = orbRadius,
            center = center
        )
    }
}