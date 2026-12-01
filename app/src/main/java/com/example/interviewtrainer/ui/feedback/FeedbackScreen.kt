package com.example.interviewtrainer.ui.feedback

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.interviewtrainer.data.model.QuestionReview
import com.example.interviewtrainer.ui.theme.*
import com.example.interviewtrainer.viewmodel.InterviewViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FeedbackScreen(
    viewModel: InterviewViewModel,
    onBackToSetup: () -> Unit
) {
    val context = LocalContext.current
    val report by viewModel.report.collectAsState()
    val analytics by viewModel.sessionAnalytics.collectAsState()
    val videoReport by viewModel.videoReport.collectAsState()
    val voiceMetrics by viewModel.voiceMetricsReport.collectAsState()
    val config by viewModel.config.collectAsState()
    val isEn = config.language == "Engleză"

    var selectedReviewPair by remember { mutableStateOf<Pair<Int, QuestionReview>?>(null) }

    selectedReviewPair?.let { (index, review) ->
        BackHandler { selectedReviewPair = null }
        QuestionDetailScreen(
            questionNumber = index + 1,
            review = review,
            isEn = isEn,
            onBack = { selectedReviewPair = null }
        )
        return
    }

    WarmObsidianBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    title = {
                        Text(
                            text = if (isEn) "Interview Report" else "Raport Evaluare",
                            fontWeight = FontWeight.Bold,
                            color = WarmTheme.colors.textPrimary
                        )
                    },
                    actions = {
                        report?.let { rep ->
                            IconButton(
                                onClick = {
                                    val shareText = buildString {
                                        appendLine("📋 Raport Interview Trainer — ${config.role} (${config.experienceLevel})")
                                        appendLine("🏆 Scor CtCI: ${rep.score}%")
                                        appendLine("📝 Rezumat: ${rep.summary}")
                                        analytics?.let { a ->
                                            appendLine("⏱ Medie răspuns: ${a.averageSecondsPerAnswer}s • Ritm: ${a.wordsPerMinute} cuv/min • Cuvinte umplutură: ${a.fillerWordsCount}")
                                        }
                                        videoReport?.let { v ->
                                            appendLine("👁 Contact vizual: ${v.eyeContactScore}% • Postură umeri: ${v.postureStabilityScore}% • Gesticulație: ${v.handGestureScore}%")
                                        }
                                        voiceMetrics?.let { vm ->
                                            appendLine("🎙 Încredere voce: ${vm.confidenceScore}% • Inflexiune: ${vm.inflectionScore}%")
                                        }
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                    }
                                    context.startActivity(Intent.createChooser(sendIntent, "Trimite raportul"))
                                }
                            ) {
                                Icon(Icons.Default.Share, contentDescription = "Trimite raport", tint = WarmTheme.colors.accentText)
                            }
                        }
                    }
                )
            }
        ) { padding ->
            val currentReport = report
            if (currentReport == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(color = WarmTheme.colors.accentText)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = if (isEn) "Generating evaluation report..." else "Se generează raportul de evaluare...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmTheme.colors.textSecondary
                    )
                    Spacer(modifier = Modifier.height(20.dp))
                    OutlinedButton(onClick = onBackToSetup) {
                        Text(if (isEn) "Back to Setup" else "Înapoi la configurare", color = WarmTheme.colors.textPrimary)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .warmGlassCard(cornerRadius = 22.dp, copperAlpha = 0.55f, goldAlpha = 0.3f)
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isEn) "OVERALL SCORE (CtCI RUBRIC)" else "SCOR GENERAL (RUBRICĂ CtCI)",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmTheme.colors.accentText,
                                fontWeight = FontWeight.Bold
                            )
                            WarmSemanticScoreRing(
                                percentage = currentReport.score,
                                ringSize = 118.dp,
                                strokeWidth = 11.dp
                            )
                            Text(
                                text = currentReport.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                color = WarmTheme.colors.textPrimary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (currentReport.strengths.isNotEmpty() || currentReport.improvements.isNotEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .warmGlassCard(cornerRadius = 18.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (currentReport.strengths.isNotEmpty()) {
                                    Text(
                                        text = if (isEn) "✓ Strengths" else "✓ Puncte tari",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = SageEmerald
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        currentReport.strengths.forEach { kw ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50.dp))
                                                    .background(SageEmerald.copy(alpha = 0.18f))
                                                    .border(1.dp, SageEmerald.copy(alpha = 0.5f), RoundedCornerShape(50.dp))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = kw,
                                                    color = SageEmerald,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }

                                if (currentReport.improvements.isNotEmpty()) {
                                    Text(
                                        text = if (isEn) "⚡ Areas to Improve" else "⚡ Ce poți îmbunătăți",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WarmAmber
                                    )
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        currentReport.improvements.forEach { kw ->
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50.dp))
                                                    .background(WarmAmber.copy(alpha = 0.18f))
                                                    .border(1.dp, WarmAmber.copy(alpha = 0.5f), RoundedCornerShape(50.dp))
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = kw,
                                                    color = WarmTheme.colors.accentText,
                                                    style = MaterialTheme.typography.labelMedium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    analytics?.let { stats ->
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .warmGlassCard(cornerRadius = 18.dp)
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                MetricMiniItem(
                                    value = "${stats.averageSecondsPerAnswer}s",
                                    label = if (isEn) "Avg / Answer" else "Medie / Răspuns"
                                )
                                MetricMiniItem(
                                    value = "${stats.wordsPerMinute}",
                                    label = if (isEn) "Words / Min" else "Cuvinte / Min"
                                )
                                MetricMiniItem(
                                    value = "${stats.fillerWordsCount}",
                                    label = if (isEn) "Filler Words" else "Cuv. Umplutură"
                                )
                            }
                        }
                    }

                    voiceMetrics?.let { vm ->
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .warmGlassCard(cornerRadius = 18.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isEn) "VOCAL CONFIDENCE & INFLECTION" else "ANALIZĂ VOCALĂ (INFLEXIUNE & ÎNCREDERE)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmTheme.colors.accentText,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    MetricMiniItem(
                                        value = "${vm.confidenceScore}%",
                                        label = if (isEn) "Voice Confidence" else "Încredere Voce"
                                    )
                                    MetricMiniItem(
                                        value = "${vm.inflectionScore}%",
                                        label = if (isEn) "Inflection" else "Inflexiune"
                                    )
                                }
                                Text(
                                    text = if (isEn) vm.feedbackEn else vm.feedbackRo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmTheme.colors.textPrimary
                                )
                            }
                        }
                    }

                    videoReport?.let { vReport ->
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .warmGlassCard(cornerRadius = 18.dp)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = if (isEn) "NON-VERBAL & BODY LANGUAGE (MEDIAPIPE)" else "LIMBAJ NONVERBAL & POSTURĂ (MEDIAPIPE)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmTheme.colors.accentText,
                                    fontWeight = FontWeight.Bold
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    MetricMiniItem(
                                        value = "${vReport.eyeContactScore}%",
                                        label = if (isEn) "Eye Contact" else "Contact Vizual"
                                    )
                                    MetricMiniItem(
                                        value = "${vReport.postureStabilityScore}%",
                                        label = if (isEn) "Shoulders" else "Postură Umeri"
                                    )
                                    MetricMiniItem(
                                        value = "${vReport.handGestureScore}%",
                                        label = if (isEn) "Gestures" else "Gesticulație"
                                    )
                                    MetricMiniItem(
                                        value = "${vReport.engagementScore}%",
                                        label = if (isEn) "Engagement" else "Expresivitate"
                                    )
                                }

                                HorizontalDivider(color = WarmTheme.colors.dividerColor)

                                Text(
                                    text = if (isEn) vReport.feedbackEn else vReport.feedbackRo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmTheme.colors.textPrimary
                                )
                            }
                        }
                    }

                    if (currentReport.reviews.isNotEmpty()) {
                        item {
                            Column(modifier = Modifier.padding(top = 4.dp)) {
                                Text(
                                    text = if (isEn) "Questions & Answers" else "Întrebări și Răspunsuri",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmTheme.colors.textPrimary
                                )
                                Text(
                                    text = if (isEn) "Tap a question to inspect CtCI criteria & ideal answer"
                                    else "Apasă pe o întrebare pentru criteriile CtCI și răspunsul ideal",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmTheme.colors.textSecondary
                                )
                            }
                        }

                        itemsIndexed(currentReport.reviews) { index, review ->
                            CompactQuestionCard(
                                questionNumber = index + 1,
                                review = review,
                                isEn = isEn,
                                onClick = { selectedReviewPair = index to review }
                            )
                        }
                    }

                    item {
                        CopperGoldGradientButton(
                            text = if (isEn) "Start New Session" else "Interviu Nou",
                            onClick = onBackToSetup,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MetricMiniItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = WarmTheme.colors.accentText
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = WarmTheme.colors.textSecondary
        )
    }
}

@Composable
fun CompactQuestionCard(
    questionNumber: Int,
    review: QuestionReview,
    isEn: Boolean,
    onClick: () -> Unit
) {
    val totalKeywords = review.matchedKeywords.size + review.missedKeywords.size

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .warmGlassCard(cornerRadius = 18.dp)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isEn) "Question #$questionNumber" else "Întrebarea #$questionNumber",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmTheme.colors.accentText,
                    fontWeight = FontWeight.Bold
                )
                if (totalKeywords > 0) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WarmCopper.copy(alpha = 0.22f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = "${review.matchedKeywords.size}/$totalKeywords ${if (isEn) "keywords" else "cuvinte cheie"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmTheme.colors.accentText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Text(
                text = review.questionText,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = WarmTheme.colors.textPrimary
            )

            Text(
                text = "${if (isEn) "Your answer: " else "Răspunsul tău: "}${review.userResponse}",
                style = MaterialTheme.typography.bodyMedium,
                color = WarmTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Vezi detalii",
            tint = WarmTheme.colors.textSecondary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuestionDetailScreen(
    questionNumber: Int,
    review: QuestionReview,
    isEn: Boolean,
    onBack: () -> Unit
) {
    val totalKw = (review.matchedKeywords.size + review.missedKeywords.size).coerceAtLeast(1)
    val matchPercent = ((review.matchedKeywords.size.toFloat() / totalKw) * 100).toInt()

    WarmObsidianBackground {
        Scaffold(
            containerColor = Color.Transparent,
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent
                    ),
                    title = {
                        Text(
                            text = if (isEn) "Question #$questionNumber Analysis" else "Analiză Întrebare #$questionNumber",
                            fontWeight = FontWeight.Bold,
                            color = WarmTheme.colors.textPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = if (isEn) "Back" else "Înapoi",
                                tint = WarmTheme.colors.textPrimary
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .warmGlassCard(cornerRadius = 18.dp)
                        .padding(16.dp)
                ) {
                    Text(
                        text = if (isEn) "QUESTION #$questionNumber" else "ÎNTREBAREA #$questionNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmTheme.colors.accentText,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = review.questionText,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = WarmTheme.colors.textPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .warmGlassCard(cornerRadius = 18.dp)
                        .padding(16.dp)
                ) {
                    Text(
                        text = if (isEn) "YOUR ANSWER" else "RĂSPUNSUL TĂU",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmTheme.colors.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = review.userResponse,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmTheme.colors.textPrimary
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .warmGlassCard(
                            cornerRadius = 18.dp,
                            borderWidth = 1.4.dp,
                            containerColor = WarmTheme.colors.glassElevated,
                            copperAlpha = 0.70f,
                            goldAlpha = 0.45f
                        )
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = WarmTheme.colors.accentText,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isEn) "IDEAL AI ANSWER (AMALIA)" else "RĂSPUNS IDEAL AI (AMALIA)",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmTheme.colors.accentText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = review.referenceAnswer,
                        style = MaterialTheme.typography.bodyMedium,
                        color = WarmTheme.colors.textPrimary
                    )
                }

                if (review.matchedKeywords.isNotEmpty() || review.missedKeywords.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(cornerRadius = 18.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isEn) "CtCI KEYWORDS" else "CUVINTE-CHEIE CtCI",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmTheme.colors.textPrimary,
                            fontWeight = FontWeight.Bold
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            review.matchedKeywords.forEach { kw ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(SageEmerald.copy(alpha = 0.18f))
                                        .border(1.dp, SageEmerald.copy(alpha = 0.55f), RoundedCornerShape(50.dp))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "✓ $kw",
                                        color = SageEmerald,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            review.missedKeywords.forEach { kw ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50.dp))
                                        .background(SoftCoral.copy(alpha = 0.18f))
                                        .border(1.dp, SoftCoral.copy(alpha = 0.55f), RoundedCornerShape(50.dp))
                                        .padding(horizontal = 12.dp, vertical = 5.dp)
                                ) {
                                    Text(
                                        text = "✗ $kw",
                                        color = SoftCoral,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .warmGlassCard(cornerRadius = 18.dp, copperAlpha = 0.5f)
                        .padding(18.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isEn) "Semantic Match Score" else "Scor de potrivire semantică",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = WarmTheme.colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (isEn) "CtCI concepts coverage" else "Acoperire concepte CtCI",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmTheme.colors.textSecondary
                        )
                    }
                    WarmSemanticScoreRing(
                        percentage = matchPercent,
                        ringSize = 86.dp,
                        strokeWidth = 8.dp
                    )
                }

                if (!review.interviewerTip.isNullOrBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(cornerRadius = 18.dp, copperAlpha = 0.55f)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = if (isEn) "💡 INTERVIEWER CRITERIA" else "💡 LA CE SE UITĂ INTERVIEVATORUL",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = WarmTheme.colors.accentText
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = review.interviewerTip,
                            style = MaterialTheme.typography.bodyMedium,
                            color = WarmTheme.colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WarmSemanticScoreRing(
    percentage: Int,
    ringSize: Dp = 100.dp,
    strokeWidth: Dp = 10.dp
) {
    val textColor = WarmTheme.colors.textPrimary
    val trackColor = textColor.copy(alpha = 0.12f)
    val accentGold = WarmTheme.colors.accentText

    val animatedProgress by animateFloatAsState(
        targetValue = (percentage.coerceIn(0, 100)) / 100f,
        animationSpec = tween(durationMillis = 850),
        label = "semantic_ring"
    )

    Box(
        modifier = Modifier.size(ringSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(WarmCopper, WarmAmber, accentGold, WarmCopper)
                ),
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Text(
            text = "$percentage%",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = textColor
        )
    }
}