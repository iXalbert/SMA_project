package com.example.interviewtrainer.ui.bank

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.interviewtrainer.data.model.BookmarkedQuestionEntity
import com.example.interviewtrainer.data.model.CustomQuestionEntity
import com.example.interviewtrainer.data.model.QuestionDto
import com.example.interviewtrainer.ui.setup.CustomQuestionFormDialog
import com.example.interviewtrainer.ui.theme.*
import com.example.interviewtrainer.viewmodel.InterviewViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuestionBankScreen(
    viewModel: InterviewViewModel,
    onPracticeQuestion: (QuestionDto) -> Unit = {}
) {
    val bookmarks by viewModel.bookmarks.collectAsState()
    val customQuestions by viewModel.customQuestions.collectAsState()
    val preloadedBank by viewModel.preloadedBank.collectAsState()
    val bankStatus by viewModel.questionBankStatus.collectAsState()
    val config by viewModel.config.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Salvate, 1 = Întrebările Mele, 2 = Toată Banca
    var isFlashcardMode by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingCustomQuestion by remember { mutableStateOf<CustomQuestionEntity?>(null) }

    val allBankQuestions = remember(preloadedBank) {
        preloadedBank?.domains
            ?.flatMap { it.specializations }
            ?.flatMap { it.roles }
            ?.flatMap { it.questions }
            .orEmpty()
    }

    val filteredBankQuestions = remember(allBankQuestions, searchQuery) {
        if (searchQuery.isBlank()) allBankQuestions
        else allBankQuestions.filter {
            it.questionRo.contains(searchQuery, ignoreCase = true) ||
                    it.questionEn.contains(searchQuery, ignoreCase = true) ||
                    it.keywordsRo.any { kw -> kw.contains(searchQuery, ignoreCase = true) }
        }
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
                        Column {
                            Text(
                                text = "Bancă & Recapitulare",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = WarmTheme.colors.textPrimary
                            )
                            Text(
                                text = "$bankStatus • ${bookmarks.size} salvate",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmTheme.colors.textSecondary
                            )
                        }
                    },
                    actions = {
                        if (selectedTab == 0 && bookmarks.isNotEmpty()) {
                            FilledTonalButton(
                                onClick = { isFlashcardMode = !isFlashcardMode },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = WarmCopper.copy(alpha = 0.25f),
                                    contentColor = WarmTheme.colors.accentText
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Style,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isFlashcardMode) "Listă" else "Flashcards",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else if (selectedTab == 1) {
                            FilledTonalIconButton(
                                onClick = { showCreateDialog = true },
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = WarmCopper.copy(alpha = 0.25f),
                                    contentColor = WarmTheme.colors.accentText
                                ),
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Adaugă Întrebare")
                            }
                        } else if (selectedTab == 2) {
                            IconButton(
                                onClick = { viewModel.refreshQuestionBank(forceRefresh = true) },
                                modifier = Modifier.padding(end = 8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Sync,
                                    contentDescription = "Sincronizează",
                                    tint = WarmTheme.colors.accentText
                                )
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.Transparent,
                    contentColor = WarmTheme.colors.accentText
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Text(
                                "Salvate (${bookmarks.size})",
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedTab == 0) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = {
                            selectedTab = 1
                            isFlashcardMode = false
                        },
                        text = {
                            Text(
                                "Proprii (${customQuestions.size})",
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedTab == 1) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = {
                            selectedTab = 2
                            isFlashcardMode = false
                        },
                        text = {
                            Text(
                                "Catalog (${allBankQuestions.size})",
                                fontWeight = FontWeight.SemiBold,
                                color = if (selectedTab == 2) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary
                            )
                        }
                    )
                }

                when (selectedTab) {
                    0 -> {
                        if (bookmarks.isEmpty()) {
                            EmptyBankState(
                                title = "Nicio întrebare salvată încă",
                                subtitle = "Apasă pe iconița de salvare în timpul interviului, în raport sau din tab-ul Catalog pentru a recapitula întrebările dificile."
                            )
                        } else if (isFlashcardMode) {
                            FlashcardDeckView(
                                bookmarks = bookmarks,
                                onExitFlashcards = { isFlashcardMode = false }
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(bookmarks, key = { it.questionId }) { item ->
                                    BookmarkCard(
                                        bookmark = item,
                                        onRemove = { viewModel.removeBookmark(item.questionId) },
                                        onPractice = {
                                            onPracticeQuestion(
                                                QuestionDto(
                                                    id = item.questionId,
                                                    questionRo = item.questionRo,
                                                    questionEn = item.questionEn,
                                                    referenceAnswerRo = item.referenceAnswerRo,
                                                    referenceAnswerEn = item.referenceAnswerEn,
                                                    keywordsRo = emptyList(),
                                                    keywordsEn = emptyList(),
                                                    hintRo = item.hintRo,
                                                    hintEn = item.hintEn,
                                                    interviewerTipRo = "",
                                                    interviewerTipEn = ""
                                                )
                                            )
                                        }
                                    )
                                }
                            }
                        }
                    }

                    1 -> {
                        if (customQuestions.isEmpty()) {
                            EmptyBankState(
                                title = "Nu ai întrebări proprii",
                                subtitle = "Adaugă întrebări personalizate cu cuvinte cheie, iar simulatorul le va include automat în interviuri.",
                                actionLabel = "Creează prima întrebare",
                                onAction = { showCreateDialog = true }
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                items(customQuestions, key = { it.id }) { q ->
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .warmGlassCard(cornerRadius = 16.dp)
                                            .padding(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(WarmCopper.copy(alpha = 0.22f))
                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                            ) {
                                                Text(
                                                    text = q.role,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = WarmTheme.colors.accentText,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Row {
                                                IconButton(onClick = { editingCustomQuestion = q }, modifier = Modifier.size(34.dp)) {
                                                    Icon(
                                                        Icons.Default.Edit,
                                                        contentDescription = "Editează",
                                                        tint = WarmTheme.colors.accentText,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                                IconButton(onClick = { viewModel.deleteCustomQuestion(q) }, modifier = Modifier.size(34.dp)) {
                                                    Icon(
                                                        Icons.Default.Delete,
                                                        contentDescription = "Șterge",
                                                        tint = SoftCoral,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = q.questionText,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = WarmTheme.colors.textPrimary
                                        )
                                        if (q.keywordsCsv.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Cuvinte cheie: ${q.keywordsCsv}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = WarmTheme.colors.textSecondary
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(10.dp))
                                        FilledTonalButton(
                                            onClick = { onPracticeQuestion(q.toQuestionDto()) },
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = WarmCopper.copy(alpha = 0.22f),
                                                contentColor = WarmTheme.colors.accentText
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Exersează cu Amalia", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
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
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Caută în catalog (ex: Coroutines, Big O, SQL)...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(bottom = 24.dp)
                            ) {
                                items(filteredBankQuestions, key = { it.id }) { question ->
                                    val isBookmarked = bookmarks.any { it.questionId == question.id }
                                    var expanded by remember { mutableStateOf(false) }

                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .warmGlassCard(cornerRadius = 16.dp)
                                            .clickable { expanded = !expanded }
                                            .padding(16.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = question.questionRo,
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = WarmTheme.colors.textPrimary,
                                                modifier = Modifier.weight(1f)
                                            )
                                            IconButton(
                                                onClick = { viewModel.toggleBookmark(question) },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                                    contentDescription = "Salvează",
                                                    tint = if (isBookmarked) WarmAmber else WarmTheme.colors.textSecondary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }

                                        if (expanded) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            HorizontalDivider(color = WarmTheme.colors.dividerColor)
                                            Spacer(modifier = Modifier.height(10.dp))
                                            Text(
                                                text = "Răspuns ideal:",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = WarmTheme.colors.accentText,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = question.referenceAnswerRo,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = WarmTheme.colors.textPrimary
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))
                                        FilledTonalButton(
                                            onClick = { onPracticeQuestion(question) },
                                            colors = ButtonDefaults.filledTonalButtonColors(
                                                containerColor = WarmCopper.copy(alpha = 0.22f),
                                                contentColor = WarmTheme.colors.accentText
                                            ),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Exersează cu Amalia", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showCreateDialog) {
                CustomQuestionFormDialog(
                    title = "Întrebare Nouă",
                    initialQuestion = "",
                    initialAnswer = "",
                    initialKeywords = "",
                    initialHint = "",
                    onDismiss = { showCreateDialog = false },
                    onSave = { qText, refAns, kw, hint ->
                        viewModel.addCustomQuestion(
                            CustomQuestionEntity(
                                domain = config.domain,
                                specialization = config.specialization,
                                role = config.role.ifBlank { "Software Engineer" },
                                questionText = qText,
                                referenceAnswer = refAns,
                                keywordsCsv = kw,
                                hint = hint
                            )
                        )
                        showCreateDialog = false
                    }
                )
            }

            editingCustomQuestion?.let { current ->
                CustomQuestionFormDialog(
                    title = "Editează Întrebarea",
                    initialQuestion = current.questionText,
                    initialAnswer = current.referenceAnswer,
                    initialKeywords = current.keywordsCsv,
                    initialHint = current.hint,
                    onDismiss = { editingCustomQuestion = null },
                    onSave = { qText, refAns, kw, hint ->
                        viewModel.updateCustomQuestion(
                            current.copy(
                                questionText = qText,
                                referenceAnswer = refAns,
                                keywordsCsv = kw,
                                hint = hint
                            )
                        )
                        editingCustomQuestion = null
                    }
                )
            }
        }
    }
}

@Composable
fun BookmarkCard(
    bookmark: BookmarkedQuestionEntity,
    onRemove: () -> Unit,
    onPractice: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .warmGlassCard(cornerRadius = 16.dp)
            .clickable { expanded = !expanded }
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(WarmCopper.copy(alpha = 0.22f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = bookmark.role,
                    style = MaterialTheme.typography.labelSmall,
                    color = WarmTheme.colors.accentText,
                    fontWeight = FontWeight.Bold
                )
            }
            IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                Icon(
                    imageVector = Icons.Default.BookmarkRemove,
                    contentDescription = "Elimină din salvate",
                    tint = WarmTheme.colors.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = bookmark.questionRo,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = WarmTheme.colors.textPrimary
        )

        if (expanded) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = WarmTheme.colors.dividerColor)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Răspuns ideal:",
                style = MaterialTheme.typography.labelSmall,
                color = WarmTheme.colors.accentText,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = bookmark.referenceAnswerRo,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmTheme.colors.textPrimary
            )
        } else {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Apasă pentru a vedea răspunsul ideal",
                style = MaterialTheme.typography.labelSmall,
                color = WarmTheme.colors.accentText
            )
        }

        Spacer(modifier = Modifier.height(10.dp))
        FilledTonalButton(
            onClick = onPractice,
            colors = ButtonDefaults.filledTonalButtonColors(
                containerColor = WarmCopper.copy(alpha = 0.22f),
                contentColor = WarmTheme.colors.accentText
            ),
            shape = RoundedCornerShape(10.dp),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Exersează cu Amalia", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun FlashcardDeckView(
    bookmarks: List<BookmarkedQuestionEntity>,
    onExitFlashcards: () -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    val safeIndex = currentIndex.coerceIn(0, bookmarks.lastIndex)
    val currentCard = bookmarks[safeIndex]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "Card ${safeIndex + 1} din ${bookmarks.size} • ${currentCard.role}",
            style = MaterialTheme.typography.labelLarge,
            color = WarmTheme.colors.textSecondary,
            fontWeight = FontWeight.SemiBold
        )

        AnimatedContent(targetState = isFlipped, label = "flashcard_flip") { showAnswer ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .warmGlassCard(
                        cornerRadius = 24.dp,
                        borderWidth = 1.5.dp,
                        containerColor = if (showAnswer) WarmTheme.colors.glassElevated else WarmTheme.colors.glassSurface,
                        copperAlpha = if (showAnswer) 0.70f else 0.40f
                    )
                    .clickable { isFlipped = !isFlipped }
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = if (showAnswer) "RĂSPUNS DE REFERINȚĂ" else "ÎNTREBARE",
                    style = MaterialTheme.typography.labelMedium,
                    color = WarmTheme.colors.accentText,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (showAnswer) currentCard.referenceAnswerRo else currentCard.questionRo,
                    style = if (showAnswer) MaterialTheme.typography.bodyLarge else MaterialTheme.typography.titleLarge,
                    fontWeight = if (showAnswer) FontWeight.Normal else FontWeight.SemiBold,
                    color = WarmTheme.colors.textPrimary,
                    textAlign = TextAlign.Center
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Flip,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = WarmTheme.colors.textSecondary
                    )
                    Text(
                        text = if (showAnswer) "Apasă pentru a reveni la întrebare" else "Apasă pentru a dezvălui răspunsul",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmTheme.colors.textSecondary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (safeIndex > 0) {
                        currentIndex = safeIndex - 1
                        isFlipped = false
                    }
                },
                enabled = safeIndex > 0,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = WarmTheme.colors.textPrimary)
                Spacer(modifier = Modifier.width(6.dp))
                Text("Anterior", color = WarmTheme.colors.textPrimary)
            }

            Button(
                onClick = {
                    if (safeIndex < bookmarks.lastIndex) {
                        currentIndex = safeIndex + 1
                        isFlipped = false
                    } else {
                        onExitFlashcards()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = WarmAmber,
                    contentColor = WarmObsidianBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
            ) {
                Text(if (safeIndex < bookmarks.lastIndex) "Următorul" else "Finalizează", fontWeight = FontWeight.Bold)
                if (safeIndex < bookmarks.lastIndex) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
                }
            }
        }
    }
}

@Composable
fun EmptyBankState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = WarmTheme.colors.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = WarmTheme.colors.textSecondary,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                CopperGoldGradientButton(
                    text = actionLabel,
                    onClick = onAction
                )
            }
        }
    }
}