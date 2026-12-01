package com.example.interviewtrainer.ui.chat

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.interviewtrainer.data.model.MessageRole
import com.example.interviewtrainer.ui.theme.*
import com.example.interviewtrainer.utils.BodyLanguageAnalyzer
import com.example.interviewtrainer.utils.HandsFreeVoiceManager
import com.example.interviewtrainer.utils.LiveVideoMetrics
import com.example.interviewtrainer.viewmodel.InterviewViewModel
import kotlinx.coroutines.delay
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll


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
    val interviewerStyle by viewModel.interviewerStyle.collectAsState()
    val isEn = config.language == "Engleză"

    // Permisiuni Cameră + Microfon
    var hasPermissions by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED &&
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        hasPermissions = (perms[Manifest.permission.CAMERA] == true) &&
                (perms[Manifest.permission.RECORD_AUDIO] == true)
    }

    LaunchedEffect(Unit) {
        if (!hasPermissions) {
            permissionLauncher.launch(
                arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)
            )
        }
    }

    // Stări live MediaPipe / TensorFlow
    var liveMetrics by remember { mutableStateOf(LiveVideoMetrics()) }

    // Stări live Hands-Free Voice
    var isAmaliaSpeaking by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var isMicMuted by remember { mutableStateOf(false) }
    var liveTranscript by remember { mutableStateOf("") }
    var lastSpokenMsgKey by remember { mutableStateOf<String?>(null) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    val currentQuestion = messages.lastOrNull { it.role == MessageRole.INTERVIEWER }?.text
        ?: if (isEn) "Tell me about your technical background." else "Vorbește-mi despre experiența ta tehnică."

    // 1. HandsFreeVoiceManager (TTS + SpeechRecognizer + Metrici Vocale)
    val voiceManager = remember {
        HandsFreeVoiceManager(
            context = context,
            onSpeakingStateChanged = { speaking ->
                isAmaliaSpeaking = speaking
            },
            onListeningStateChanged = { listening ->
                isListening = listening
            },
            onPartialResult = { partial ->
                liveTranscript = partial
            },
            onFinalSpeechResult = { finalText, vocalMetrics ->
                liveTranscript = finalText
                viewModel.recordVoiceMetrics(vocalMetrics)
                viewModel.sendMessage(finalText)
            },
            onError = { _ -> }
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceManager.shutdown()
        }
    }

    // 2. BodyLanguageAnalyzer (MediaPipe Face + Pose + Hands)
    val bodyAnalyzer = remember {
        BodyLanguageAnalyzer(context) { updated ->
            liveMetrics = updated
        }
    }

    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }

    DisposableEffect(Unit) {
        onDispose {
            bodyAnalyzer.close()
            analysisExecutor.shutdown()
        }
    }

    // Cronometru apel
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    val callTimerFormatted = remember(elapsedSeconds) {
        String.format("%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
    }

    // Amalia citește automat fiecare întrebare nouă (inclusiv imediat după ce accepți permisiunile)
    LaunchedEffect(messages.size, hasPermissions) {
        if (!hasPermissions) return@LaunchedEffect
        val lastMsg = messages.lastOrNull()
        if (lastMsg != null && lastMsg.role == MessageRole.INTERVIEWER) {
            val key = "${messages.size}_${lastMsg.text.hashCode()}"
            if (lastSpokenMsgKey != key) {
                lastSpokenMsgKey = key
                liveTranscript = ""
                voiceManager.speak(lastMsg.text, config.language)
            }
        }
    }

    val isPositiveFeedback = liveMetrics.faceDetected &&
            liveMetrics.eyeContactOk &&
            liveMetrics.shouldersAligned &&
            !liveMetrics.nervousFaceTouch

    val liveFeedbackText = if (isEn) liveMetrics.statusLabelEn else liveMetrics.statusLabelRo

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(WarmObsidianBg)
    ) {
        // =========================================================================
        // 1. FUNDAL FULL-SCREEN: TU (Camera Frontală CameraX + BodyLanguageAnalyzer)
        // =========================================================================
        if (hasPermissions) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    cameraProviderFuture.addListener({
                        runCatching {
                            val cameraProvider = cameraProviderFuture.get()
                            val preview = Preview.Builder().build().also {
                                it.setSurfaceProvider(previewView.surfaceProvider)
                            }
                            val imageAnalysis = ImageAnalysis.Builder()
                                .setTargetResolution(Size(480, 360))
                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                .build()
                                .also { analysis ->
                                    analysis.setAnalyzer(analysisExecutor, bodyAnalyzer)
                                }

                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_FRONT_CAMERA,
                                preview,
                                imageAnalysis
                            )
                        }
                    }, ContextCompat.getMainExecutor(ctx))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            WarmObsidianBackground {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isEn) "Camera & Microphone permissions required"
                        else "Permisiunile pentru Cameră și Microfon sunt necesare",
                        color = CrispWarmWhite
                    )
                }
            }
        }

        // Gradient subtil sus și jos pentru lizibilitatea textelor peste imaginea camerei
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB312100E),
                            Color.Transparent,
                            Color.Transparent,
                            Color(0xE612100E)
                        )
                    )
                )
        )

        // =========================================================================
        // 2. OVERLAY UI: Status Apel (stânga-sus) + PiP AMALIA (dreapta-sus) + JOS
        // =========================================================================
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // RÂNDUL DE SUS: Status Hands-Free (stânga) + Fereastra mică PiP AMALIA (dreapta)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .padding(end = 12.dp)
                        .warmGlassCard(
                            cornerRadius = 18.dp,
                            containerColor = Color(0xB812100E),
                            copperAlpha = 0.45f
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(if (isListening) SageEmerald else WarmAmber)
                        )
                        Text(
                            text = "HANDS-FREE • $callTimerFormatted",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isListening) SageEmerald else ChampagneGold
                        )
                    }
                    Text(
                        text = config.role,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = CrispWarmWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = when {
                            isAmaliaSpeaking -> if (isEn) "Amalia is speaking..." else "Amalia vorbește..."
                            isListening -> if (isEn) "Listening automatically..." else "Te ascult automat..."
                            isMicMuted -> if (isEn) "Microphone muted" else "Microfon pe pauză"
                            else -> if (isEn) "Analyzing response..." else "Analizez răspunsul..."
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MutedSandTaupe
                    )
                }

                // FEREASTRA PiP CU AMALIA (în colțul mic din dreapta-sus)
                Column(
                    modifier = Modifier
                        .size(width = 114.dp, height = 152.dp)
                        .warmGlassCard(
                            cornerRadius = 20.dp,
                            borderWidth = 1.5.dp,
                            containerColor = Color(0xD91A1512),
                            copperAlpha = 0.70f,
                            goldAlpha = 0.35f
                        )
                        .padding(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Amalia",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CrispWarmWhite
                        )
                        Box(
                            modifier = Modifier
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(if (isAmaliaSpeaking) ChampagneGold else SageEmerald)
                        )
                    }

                    WarmAmberVoiceOrb(
                        isActive = isAmaliaSpeaking || isLoading,
                        amplitude = if (isAmaliaSpeaking) 0.90f else if (isListening) 0.45f else 0.25f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                    )

                    Text(
                        text = if (isAmaliaSpeaking) (if (isEn) "Speaking" else "Vorbește")
                        else interviewerStyle,
                        style = MaterialTheme.typography.labelSmall,
                        color = ChampagneGold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // ZONA DE JOS: Banner Feedback Live MediaPipe + Indicatori + Întrebare + Controale
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // BANNER LIVE MEDIAPIPE: Ce faci bine (verde) / Ce trebuie corectat (portocaliu/roșu)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            when {
                                liveMetrics.nervousFaceTouch || !liveMetrics.faceDetected -> SoftCoral.copy(alpha = 0.24f)
                                isPositiveFeedback -> SageEmerald.copy(alpha = 0.22f)
                                else -> WarmAmber.copy(alpha = 0.24f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            color = when {
                                liveMetrics.nervousFaceTouch || !liveMetrics.faceDetected -> SoftCoral.copy(alpha = 0.75f)
                                isPositiveFeedback -> SageEmerald.copy(alpha = 0.65f)
                                else -> WarmAmber.copy(alpha = 0.75f)
                            },
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = when {
                            liveMetrics.nervousFaceTouch || !liveMetrics.faceDetected -> Icons.Default.ErrorOutline
                            isPositiveFeedback -> Icons.Default.CheckCircle
                            else -> Icons.Default.WarningAmber
                        },
                        contentDescription = null,
                        tint = when {
                            liveMetrics.nervousFaceTouch || !liveMetrics.faceDetected -> SoftCoral
                            isPositiveFeedback -> SageEmerald
                            else -> ChampagneGold
                        },
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = liveFeedbackText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = CrispWarmWhite,
                        maxLines = 2
                    )
                }

                // Cei 3 indicatori live MediaPipe pe un singur rând
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CompactMediaPipeChip(
                        icon = Icons.Default.Visibility,
                        label = if (isEn) "Eye Contact" else "Privire",
                        value = if (!liveMetrics.faceDetected) "—" else if (liveMetrics.eyeContactOk) "OK" else "Ajustează",
                        isGood = liveMetrics.faceDetected && liveMetrics.eyeContactOk,
                        accentColor = ChampagneGold,
                        modifier = Modifier.weight(1f)
                    )
                    CompactMediaPipeChip(
                        icon = Icons.Default.AccessibilityNew,
                        label = if (isEn) "Posture" else "Postură",
                        value = if (!liveMetrics.faceDetected) "—" else if (liveMetrics.shouldersAligned) "Stabilă" else "Înclinat",
                        isGood = liveMetrics.faceDetected && liveMetrics.shouldersAligned,
                        accentColor = SageEmerald,
                        modifier = Modifier.weight(1f)
                    )
                    CompactMediaPipeChip(
                        icon = Icons.Default.PanTool,
                        label = if (isEn) "Gestures" else "Gesturi",
                        value = when {
                            liveMetrics.nervousFaceTouch -> "Mână la față"
                            liveMetrics.handsActive -> "Active"
                            else -> "Calme"
                        },
                        isGood = !liveMetrics.nervousFaceTouch,
                        accentColor = if (liveMetrics.nervousFaceTouch) SoftCoral else WarmAmber,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Întrebarea Amaliei + Transcript live din vocea ta
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .warmGlassCard(
                            cornerRadius = 18.dp,
                            containerColor = Color(0xCC161310),
                            copperAlpha = 0.50f
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Spacer(modifier = Modifier.size(28.dp))
                        Text(
                            text = if (isEn) "AMALIA" else "AMALIA",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChampagneGold
                        )
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(WarmCopper.copy(alpha = 0.25f))
                                .clickable(enabled = !isLoading) {
                                    voiceManager.speak(currentQuestion, config.language)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.VolumeUp,
                                contentDescription = "Repetă întrebarea",
                                tint = ChampagneGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    val questionScrollState = rememberScrollState()
                    LaunchedEffect(currentQuestion) {
                        questionScrollState.scrollTo(0)
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 115.dp)
                            .verticalScroll(questionScrollState),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (isLoading) (if (isEn) "Amalia is thinking..." else "Amalia analizează răspunsul...") else currentQuestion,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = CrispWarmWhite,
                            textAlign = TextAlign.Center
                        )
                    }

                    AnimatedVisibility(visible = liveTranscript.isNotBlank()) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            HorizontalDivider(color = SoftCopper.copy(alpha = 0.25f))
                            Text(
                                text = "„$liveTranscript”",
                                style = MaterialTheme.typography.bodySmall,
                                color = ChampagneGold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Control Dock plutitor jos
                Row(
                    modifier = Modifier
                        .warmGlassCard(
                            cornerRadius = 32.dp,
                            containerColor = Color(0xD91C1916),
                            copperAlpha = 0.55f,
                            goldAlpha = 0.25f
                        )
                        .padding(horizontal = 20.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Hint
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.clickable { viewModel.requestHint() }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF26211D))
                                .border(1.dp, SoftCopper.copy(alpha = 0.35f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lightbulb,
                                contentDescription = "Hint",
                                tint = ChampagneGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = "Hint",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSandTaupe
                        )
                    }

                    // Toggle Hands-Free Mic (Activ / Mute)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.clickable {
                            isMicMuted = !isMicMuted
                            voiceManager.isHandsFreeEnabled = !isMicMuted
                            if (isMicMuted) {
                                voiceManager.stopListening()
                            } else if (!isAmaliaSpeaking && !isLoading) {
                                voiceManager.startListening(config.language)
                            }
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(
                                    if (!isMicMuted)
                                        Brush.linearGradient(listOf(WarmCopper, WarmAmber))
                                    else
                                        Brush.linearGradient(listOf(Color(0xFF2D241E), Color(0xFF231C17)))
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (!isMicMuted) ChampagneGold else SoftCoral.copy(alpha = 0.7f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Microfon Hands-Free",
                                tint = if (!isMicMuted) WarmObsidianBg else SoftCoral,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Text(
                            text = if (isMicMuted) "Muted" else (if (isEn) "Hands-Free" else "Activ"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isMicMuted) SoftCoral else ChampagneGold
                        )
                    }

                    // Încheie Apelul & Generează Raportul MediaPipe
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.clickable {
                            voiceManager.shutdown()
                            val realReport = bodyAnalyzer.buildSessionReport()
                            viewModel.setVideoReport(realReport)
                            viewModel.finishInterview(onFinishSession)
                        }
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(SoftCoral),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CallEnd,
                                contentDescription = "Încheie Apelul",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Text(
                            text = if (isEn) "End" else "Încheie",
                            style = MaterialTheme.typography.labelSmall,
                            color = MutedSandTaupe
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactMediaPipeChip(
    icon: ImageVector,
    label: String,
    value: String,
    isGood: Boolean,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .warmGlassCard(
                cornerRadius = 14.dp,
                containerColor = Color(0xB812100E),
                copperAlpha = 0.40f,
                goldAlpha = 0.20f
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MutedSandTaupe,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (isGood) CrispWarmWhite else SoftCoral
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (isGood) 0.90f else 0.40f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(accentColor)
            )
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
            val distFromCenter = abs(t - 0.5f) * 2f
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