package com.example.interviewtrainer.ui.history

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.interviewtrainer.data.model.InterviewEntity
import com.example.interviewtrainer.data.model.QuestionDto
import com.example.interviewtrainer.data.model.QuestionReview
import com.example.interviewtrainer.ui.feedback.CompactQuestionCard
import com.example.interviewtrainer.ui.feedback.QuestionDetailScreen
import com.example.interviewtrainer.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    interviews: List<InterviewEntity>,
    onAddInterview: (InterviewEntity) -> Unit,
    onUpdateInterview: (InterviewEntity) -> Unit,
    onDeleteInterview: (InterviewEntity) -> Unit,
    onBack: () -> Unit,
    onStartSpacedRepetition: (List<QuestionDto>) -> Unit = {}
) {
    var selectedInterviewId by remember { mutableStateOf<Long?>(null) }
    var editingInterview by remember { mutableStateOf<InterviewEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Sesiuni", "Grafice Progres", "Repetiție Spațiată")

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val selectedInterview = interviews.find { it.id == selectedInterviewId }

    val weakQuestions = remember(interviews) {
        interviews
            .flatMap { it.toQuestionReviews() }
            .filter { it.missedKeywords.isNotEmpty() }
            .distinctBy { it.questionText }
            .mapIndexed { idx, rev ->
                QuestionDto(
                    id = 800 + idx,
                    questionRo = rev.questionText,
                    questionEn = rev.questionText,
                    referenceAnswerRo = rev.referenceAnswer,
                    referenceAnswerEn = rev.referenceAnswer,
                    keywordsRo = rev.missedKeywords + rev.matchedKeywords,
                    keywordsEn = rev.missedKeywords + rev.matchedKeywords,
                    hintRo = "Concentrează-te pe conceptele: ${rev.missedKeywords.joinToString(", ")}",
                    hintEn = "Focus on concepts: ${rev.missedKeywords.joinToString(", ")}"
                )
            }
    }

    if (selectedInterview != null) {
        BackHandler { selectedInterviewId = null }
        HistoryDetailScreen(
            interview = selectedInterview,
            onBack = { selectedInterviewId = null },
            onEdit = { editingInterview = selectedInterview },
            onDelete = {
                onDeleteInterview(selectedInterview)
                selectedInterviewId = null
                scope.launch {
                    snackbarHostState.showSnackbar("Sesiunea a fost ștearsă din baza de date.")
                }
            }
        )
    } else {
        WarmObsidianBackground {
            Scaffold(
                containerColor = Color.Transparent,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    Column {
                        TopAppBar(
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = Color.Transparent
                            ),
                            title = {
                                Text(
                                    "Istoric & Progres",
                                    fontWeight = FontWeight.Bold,
                                    color = WarmTheme.colors.textPrimary
                                )
                            },
                            navigationIcon = {
                                IconButton(onClick = onBack) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = "Înapoi",
                                        tint = WarmTheme.colors.textPrimary
                                    )
                                }
                            },
                            actions = {
                                FilledTonalIconButton(
                                    onClick = { showCreateDialog = true },
                                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                                        containerColor = WarmCopper.copy(alpha = 0.25f),
                                        contentColor = WarmTheme.colors.accentText
                                    ),
                                    modifier = Modifier.padding(end = 8.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = "Adaugă Sesiune")
                                }
                            }
                        )
                        TabRow(
                            selectedTabIndex = selectedTab,
                            containerColor = Color.Transparent,
                            contentColor = WarmTheme.colors.accentText
                        ) {
                            tabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    text = {
                                        Text(
                                            text = title,
                                            fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selectedTab == index) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                when (selectedTab) {
                    0 -> {
                        if (interviews.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(padding),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = "Nu ai salvat încă niciun interviu.",
                                        color = WarmTheme.colors.textSecondary
                                    )
                                    Spacer(modifier = Modifier.height(12.dp))
                                    CopperGoldGradientButton(
                                        text = "Adaugă o sesiune de test",
                                        onClick = { showCreateDialog = true }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(padding)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                item {
                                    val avgScore = interviews.map { it.score }.average().toInt()
                                    val bestScore = interviews.maxOf { it.score }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .warmGlassCard(cornerRadius = 18.dp, copperAlpha = 0.5f)
                                            .padding(16.dp),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "${interviews.size}",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = WarmTheme.colors.accentText
                                            )
                                            Text(
                                                text = "Sesiuni",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarmTheme.colors.textSecondary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$avgScore%",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = WarmAmber
                                            )
                                            Text(
                                                text = "Scor Mediu",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarmTheme.colors.textSecondary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$bestScore%",
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = SageEmerald
                                            )
                                            Text(
                                                text = "Record",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarmTheme.colors.textSecondary
                                            )
                                        }
                                    }
                                }

                                item {
                                    Text(
                                        text = "Apasă pe un interviu pentru a vedea întrebările, răspunsurile și recomandările",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmTheme.colors.textSecondary
                                    )
                                }

                                items(interviews, key = { it.id }) { item ->
                                    CompactHistoryCard(
                                        interview = item,
                                        onClick = { selectedInterviewId = item.id }
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        val chronological = remember(interviews) {
                            interviews.sortedBy { it.timestamp }.takeLast(10)
                        }
                        val gridColor = WarmTheme.colors.textPrimary.copy(alpha = 0.10f)
                        val dotCenterColor = WarmTheme.colors.background
                        val dotOuterColor = WarmTheme.colors.accentText

                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .warmGlassCard(cornerRadius = 20.dp, copperAlpha = 0.5f)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = "Evoluția Scorului CtCI (ultimele ${chronological.size} sesiuni)",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmTheme.colors.accentText
                                )

                                if (chronological.size < 2) {
                                    Text(
                                        text = "Finalizează cel puțin 2 interviuri pentru a vizualiza curba de evoluție.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmTheme.colors.textSecondary
                                    )
                                } else {
                                    Canvas(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(200.dp)
                                            .padding(8.dp)
                                    ) {
                                        val w = size.width
                                        val h = size.height

                                        listOf(0f, 0.5f, 1f).forEach { ratio ->
                                            val y = h * ratio
                                            drawLine(
                                                color = gridColor,
                                                start = Offset(0f, y),
                                                end = Offset(w, y),
                                                strokeWidth = 1.dp.toPx()
                                            )
                                        }

                                        val stepX = w / (chronological.size - 1).coerceAtLeast(1)
                                        val linePath = Path()
                                        val fillPath = Path()

                                        chronological.forEachIndexed { i, entity ->
                                            val x = i * stepX
                                            val y = h * (1f - (entity.score.coerceIn(0, 100) / 100f))
                                            if (i == 0) {
                                                linePath.moveTo(x, y)
                                                fillPath.moveTo(x, h)
                                                fillPath.lineTo(x, y)
                                            } else {
                                                linePath.lineTo(x, y)
                                                fillPath.lineTo(x, y)
                                            }
                                            if (i == chronological.lastIndex) {
                                                fillPath.lineTo(x, h)
                                                fillPath.close()
                                            }
                                        }

                                        drawPath(
                                            path = fillPath,
                                            brush = Brush.verticalGradient(
                                                colors = listOf(
                                                    WarmAmber.copy(alpha = 0.32f),
                                                    WarmCopper.copy(alpha = 0.06f),
                                                    Color.Transparent
                                                )
                                            )
                                        )

                                        drawPath(
                                            path = linePath,
                                            brush = Brush.horizontalGradient(listOf(WarmCopper, WarmAmber, dotOuterColor)),
                                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                                        )

                                        chronological.forEachIndexed { i, entity ->
                                            val x = i * stepX
                                            val y = h * (1f - (entity.score.coerceIn(0, 100) / 100f))
                                            drawCircle(
                                                color = dotCenterColor,
                                                radius = 5.5.dp.toPx(),
                                                center = Offset(x, y)
                                            )
                                            drawCircle(
                                                color = dotOuterColor,
                                                radius = 4.dp.toPx(),
                                                center = Offset(x, y)
                                            )
                                        }
                                    }

                                    val avgScore = chronological.map { it.score }.average().toInt()
                                    val bestScore = chronological.maxOf { it.score }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("$avgScore%", fontWeight = FontWeight.Bold, color = WarmTheme.colors.accentText)
                                            Text("Medie", style = MaterialTheme.typography.labelSmall, color = WarmTheme.colors.textSecondary)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("$bestScore%", fontWeight = FontWeight.Bold, color = SageEmerald)
                                            Text("Record", style = MaterialTheme.typography.labelSmall, color = WarmTheme.colors.textSecondary)
                                        }
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text("${interviews.size}", fontWeight = FontWeight.Bold, color = WarmTheme.colors.textPrimary)
                                            Text("Total Sesiuni", style = MaterialTheme.typography.labelSmall, color = WarmTheme.colors.textSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .warmGlassCard(cornerRadius = 20.dp, copperAlpha = 0.55f)
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, tint = WarmTheme.colors.accentText)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "Antrenament Repetiție Spațiată",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WarmTheme.colors.textPrimary
                                    )
                                }
                                Text(
                                    text = "Aplicația extrage automat întrebările din istoricul tău unde ai omis cuvinte cheie sau analiza Big O.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmTheme.colors.textSecondary
                                )
                                CopperGoldGradientButton(
                                    text = "Exersează ${weakQuestions.take(5).size} Întrebări Slabe",
                                    onClick = { onStartSpacedRepetition(weakQuestions.take(5)) },
                                    enabled = weakQuestions.isNotEmpty(),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            if (weakQuestions.isEmpty()) {
                                Text(
                                    text = "Nu există încă întrebări cu lacune detectate în sesiunile tale.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmTheme.colors.textSecondary
                                )
                            } else {
                                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(weakQuestions) { q ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .warmGlassCard(cornerRadius = 16.dp)
                                                .padding(14.dp)
                                        ) {
                                            Text(
                                                text = q.questionRo,
                                                style = MaterialTheme.typography.bodyMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = WarmTheme.colors.textPrimary
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Concepte de revizuit: ${q.keywordsRo.joinToString(", ")}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarmTheme.colors.accentText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        InterviewFormDialog(
            title = "Adaugă Sesiune Nouă",
            initialDomain = "IT & Software",
            initialRole = "Software Engineer",
            initialLevel = "Junior",
            initialScore = "85",
            initialSummary = "Simulare practică CtCI - HashMap și LinkedList.",
            onDismiss = { showCreateDialog = false },
            onConfirm = { domain, role, level, score, summary ->
                onAddInterview(
                    InterviewEntity(
                        domain = domain,
                        role = role,
                        level = level,
                        score = score,
                        summary = summary
                    )
                )
                showCreateDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar("Sesiune adăugată în Room DB.")
                }
            }
        )
    }

    editingInterview?.let { current ->
        InterviewFormDialog(
            title = "Editează Sesiunea",
            initialDomain = current.domain,
            initialRole = current.role,
            initialLevel = current.level,
            initialScore = current.score.toString(),
            initialSummary = current.summary,
            onDismiss = { editingInterview = null },
            onConfirm = { domain, role, level, score, summary ->
                onUpdateInterview(
                    current.copy(
                        domain = domain,
                        role = role,
                        level = level,
                        score = score,
                        summary = summary
                    )
                )
                editingInterview = null
                scope.launch {
                    snackbarHostState.showSnackbar("Modificările au fost salvate.")
                }
            }
        )
    }
}

@Composable
fun CompactHistoryCard(
    interview: InterviewEntity,
    onClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    val dateStr = dateFormat.format(Date(interview.timestamp))
    val scoreColor = when {
        interview.score >= 80 -> SageEmerald
        interview.score >= 50 -> WarmAmber
        else -> SoftCoral
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .warmGlassCard(cornerRadius = 18.dp)
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${interview.role} (${interview.level})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = WarmTheme.colors.textPrimary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(scoreColor.copy(alpha = 0.18f))
                        .border(1.dp, scoreColor.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "${interview.score}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = scoreColor
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dateStr,
                style = MaterialTheme.typography.bodySmall,
                color = WarmTheme.colors.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = interview.summary,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmTheme.colors.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = "Deschide",
            tint = WarmTheme.colors.textSecondary
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun HistoryDetailScreen(
    interview: InterviewEntity,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val reviews = remember(interview.detailsJson) { interview.toQuestionReviews() }
    var selectedReviewPair by remember { mutableStateOf<Pair<Int, QuestionReview>?>(null) }

    val strengths = remember(reviews) {
        reviews.flatMap { it.matchedKeywords }.distinct()
    }
    val improvements = remember(reviews) {
        reviews.flatMap { it.missedKeywords }.distinct()
    }

    selectedReviewPair?.let { (index, review) ->
        BackHandler { selectedReviewPair = null }
        QuestionDetailScreen(
            questionNumber = index + 1,
            review = review,
            isEn = false,
            onBack = { selectedReviewPair = null }
        )
        return
    }

    val dateFormat = SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
    val dateStr = dateFormat.format(Date(interview.timestamp))
    val scoreColor = when {
        interview.score >= 80 -> SageEmerald
        interview.score >= 50 -> WarmAmber
        else -> SoftCoral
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
                            "${interview.role} (${interview.level})",
                            fontWeight = FontWeight.Bold,
                            color = WarmTheme.colors.textPrimary
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Înapoi",
                                tint = WarmTheme.colors.textPrimary
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = "Editează", tint = WarmTheme.colors.accentText)
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = "Șterge",
                                tint = SoftCoral
                            )
                        }
                    }
                )
            }
        ) { padding ->
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(cornerRadius = 18.dp)
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Scor obținut",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = WarmTheme.colors.textPrimary
                            )
                            Text(
                                text = "${interview.score} / 100",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = scoreColor
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Domeniu: ${interview.domain}", style = MaterialTheme.typography.bodyMedium, color = WarmTheme.colors.textPrimary)
                        Text(
                            text = "Data: $dateStr",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmTheme.colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = interview.summary, style = MaterialTheme.typography.bodyMedium, color = WarmTheme.colors.textPrimary)
                    }
                }

                if (strengths.isNotEmpty() || improvements.isNotEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .warmGlassCard(cornerRadius = 18.dp)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (strengths.isNotEmpty()) {
                                Text(
                                    text = "✓ Puncte tari",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = SageEmerald
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    strengths.forEach { kw ->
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

                            if (improvements.isNotEmpty()) {
                                Text(
                                    text = "⚡ Ce poți îmbunătăți",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmAmber
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    improvements.forEach { kw ->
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

                if (reviews.isNotEmpty()) {
                    item {
                        Column(modifier = Modifier.padding(top = 4.dp)) {
                            Text(
                                text = "Întrebări și Răspunsuri (${reviews.size})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = WarmTheme.colors.textPrimary
                            )
                            Text(
                                text = "Apasă pe o întrebare pentru răspunsul tău, cuvinte cheie și răspunsul ideal",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmTheme.colors.textSecondary
                            )
                        }
                    }

                    itemsIndexed(reviews) { index, review ->
                        CompactQuestionCard(
                            questionNumber = index + 1,
                            review = review,
                            isEn = false,
                            onClick = { selectedReviewPair = index to review }
                        )
                    }
                } else {
                    item {
                        Text(
                            text = "Această sesiune nu are întrebări detaliate salvate.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WarmTheme.colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InterviewFormDialog(
    title: String,
    initialDomain: String,
    initialRole: String,
    initialLevel: String,
    initialScore: String,
    initialSummary: String,
    onDismiss: () -> Unit,
    onConfirm: (domain: String, role: String, level: String, score: Int, summary: String) -> Unit
) {
    var domain by remember { mutableStateOf(initialDomain) }
    var role by remember { mutableStateOf(initialRole) }
    var level by remember { mutableStateOf(initialLevel) }
    var scoreText by remember { mutableStateOf(initialScore) }
    var summary by remember { mutableStateOf(initialSummary) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WarmTheme.colors.dialogSurface,
        title = { Text(title, fontWeight = FontWeight.Bold, color = WarmTheme.colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = role,
                    onValueChange = { role = it },
                    label = { Text("Rol", color = WarmTheme.colors.textSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = level,
                    onValueChange = { level = it },
                    label = { Text("Nivel (Junior / Mid / Senior)", color = WarmTheme.colors.textSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = scoreText,
                    onValueChange = { scoreText = it },
                    label = { Text("Scor (0-100)", color = WarmTheme.colors.textSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("Rezumat / Notițe", color = WarmTheme.colors.textSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedScore = scoreText.toIntOrNull()?.coerceIn(0, 100) ?: 0
                    onConfirm(
                        domain.ifBlank { "IT & Software" },
                        role.ifBlank { "Developer" },
                        level.ifBlank { "Junior" },
                        parsedScore,
                        summary
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WarmAmber,
                    contentColor = WarmObsidianBg
                )
            ) {
                Text("Salvează", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Anulează", color = WarmTheme.colors.textSecondary)
            }
        }
    )
}