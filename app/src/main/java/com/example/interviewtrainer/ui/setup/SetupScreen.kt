package com.example.interviewtrainer.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.interviewtrainer.data.model.QuestionBankResponse
import com.example.interviewtrainer.ui.theme.*
import com.example.interviewtrainer.viewmodel.InterviewViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    viewModel: InterviewViewModel,
    onStartInterview: () -> Unit,
    onOpenCvGenerator: () -> Unit = {}
) {
    val rawGistUrl = "https://gist.githubusercontent.com/iXalbert/d6f75eebf201f1efa3b108e514c74061/raw/questions.json"

    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val savedInterviews by viewModel.savedInterviews.collectAsState()
    var questionBank by remember { mutableStateOf<QuestionBankResponse?>(null) }
    var isLoadingBank by remember { mutableStateOf(true) }
    var showDailyAnswer by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        try {
            questionBank = viewModel.repository.fetchQuestionBank(rawGistUrl)
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            isLoadingBank = false
        }
    }

    val dailyQuestion = remember(questionBank) {
        val allQuestions = questionBank?.domains
            ?.flatMap { it.specializations }
            ?.flatMap { it.roles }
            ?.flatMap { it.questions }
            .orEmpty()
        if (allQuestions.isNotEmpty()) {
            val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            allQuestions[dayOfYear % allQuestions.size]
        } else null
    }

    val domains = questionBank?.domains?.map { it.name } ?: emptyList()
    var selectedDomain by remember(domains) { mutableStateOf(domains.firstOrNull() ?: "IT & Software") }

    val currentDomainObj = questionBank?.domains?.find { it.name == selectedDomain }
    val specializations = currentDomainObj?.specializations?.map { it.name } ?: emptyList()
    var selectedSpecialization by remember(selectedDomain, specializations) {
        mutableStateOf(specializations.firstOrNull() ?: "")
    }

    val currentSpecObj = currentDomainObj?.specializations?.find { it.name == selectedSpecialization }
    val roles = currentSpecObj?.roles?.map { it.title } ?: emptyList()
    var selectedRole by remember(selectedSpecialization, roles) {
        mutableStateOf(roles.firstOrNull() ?: "")
    }

    val levels = listOf("Junior", "Mid-Level", "Senior")
    var selectedLevel by remember { mutableStateOf(levels.first()) }

    val languages = listOf("Română", "Engleză")
    var selectedLanguage by remember { mutableStateOf(languages.first()) }

    val sessionModes = listOf("Antrenament", "Simulare (2 min)")
    var selectedMode by remember { mutableStateOf(sessionModes.first()) }

    var isVideoCallSelected by remember { mutableStateOf(true) }
    val interviewerStyles = listOf("Friendly HR", "Tech Lead")
    var selectedStyle by remember { mutableStateOf(interviewerStyles.first()) }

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
                                text = "Interview Trainer",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = CrispWarmWhite
                            )
                            Text(
                                text = "Simulator AI & Pregătire Tehnică",
                                style = MaterialTheme.typography.labelMedium,
                                color = MutedSandTaupe
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.toggleDarkMode() },
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .size(40.dp)
                                .warmGlassCard(cornerRadius = 12.dp)
                        ) {
                            Icon(
                                imageVector = if (isDarkMode) Icons.Default.LightMode else Icons.Default.DarkMode,
                                contentDescription = "Comută Tema",
                                tint = ChampagneGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            }
        ) { padding ->
            if (isLoadingBank) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = ChampagneGold)
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = "Se sincronizează banca de întrebări...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MutedSandTaupe
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Bento Stats Strip (Sesiuni & Ultimul Scor)
                    val recentScore = savedInterviews.firstOrNull()?.score
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .warmGlassCard(cornerRadius = 16.dp, copperAlpha = 0.45f)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = WarmAmber,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = "${savedInterviews.size} Sesiuni",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CrispWarmWhite
                                )
                                Text(
                                    text = "Istoric completat",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSandTaupe
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .warmGlassCard(cornerRadius = 16.dp, copperAlpha = 0.45f)
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(24.dp)
                            )
                            Column {
                                Text(
                                    text = if (recentScore != null) "$recentScore%" else "CtCI AI",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = CrispWarmWhite
                                )
                                Text(
                                    text = if (recentScore != null) "Ultimul scor" else "Evaluare live",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSandTaupe
                                )
                            }
                        }
                    }

                    // Card: Generare Interviu din CV / Job Description
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(
                                cornerRadius = 18.dp,
                                borderWidth = 1.2.dp,
                                containerColor = Color(0xD9261E18),
                                copperAlpha = 0.65f,
                                goldAlpha = 0.30f
                            )
                            .clickable {
                                viewModel.updateConfig(
                                    domain = selectedDomain,
                                    specialization = selectedSpecialization,
                                    role = selectedRole,
                                    experienceLevel = selectedLevel,
                                    language = selectedLanguage,
                                    isTimedMode = (selectedMode == sessionModes[1]),
                                    isVideoCallMode = isVideoCallSelected,
                                    interviewerStyle = selectedStyle
                                )
                                onOpenCvGenerator()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WarmCopper.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = ChampagneGold,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Generează Interviu din CV / Job (AI)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = CrispWarmWhite
                            )
                            Text(
                                text = "Personalizat cu Gemini AI pe profilul tău",
                                style = MaterialTheme.typography.bodySmall,
                                color = MutedSandTaupe
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = ChampagneGold
                        )
                    }

                    // Card: Daily Warmup / Întrebarea Zilei
                    dailyQuestion?.let { dq ->
                        val isEn = selectedLanguage == "Engleză"
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .warmGlassCard(
                                    cornerRadius = 18.dp,
                                    containerColor = Color(0xCC221B16),
                                    copperAlpha = 0.55f
                                )
                                .clickable { showDailyAnswer = !showDailyAnswer }
                                .padding(16.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = WarmAmber,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (isEn) "DAILY WARMUP" else "ÎNTREBAREA ZILEI",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = ChampagneGold
                                    )
                                }
                                Text(
                                    text = if (showDailyAnswer) "Ascunde" else "Vezi răspuns",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChampagneGold,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isEn) dq.questionEn else dq.questionRo,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = CrispWarmWhite
                            )
                            AnimatedVisibility(visible = showDailyAnswer) {
                                Column {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = SoftCopper.copy(alpha = 0.25f))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = if (isEn) dq.referenceAnswerEn else dq.referenceAnswerRo,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrispWarmWhite
                                    )
                                }
                            }
                        }
                    }

                    // 1. Experiență Interviu (Scris + Audio vs Apel cu Amalia)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(cornerRadius = 18.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "1. Experiență Interviu",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChampagneGold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val chatSelected = !isVideoCallSelected
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (chatSelected) WarmCopper.copy(alpha = 0.26f)
                                        else Color(0xFF231E1A)
                                    )
                                    .border(
                                        width = if (chatSelected) 1.5.dp else 1.dp,
                                        color = if (chatSelected) SoftGold else SoftCopper.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { isVideoCallSelected = false }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Chat,
                                    contentDescription = null,
                                    tint = if (chatSelected) ChampagneGold else MutedSandTaupe
                                )
                                Text(
                                    text = "Scris + Audio",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (chatSelected) CrispWarmWhite else MutedSandTaupe,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Chat & Whiteboard",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSandTaupe,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isVideoCallSelected) WarmCopper.copy(alpha = 0.26f)
                                        else Color(0xFF231E1A)
                                    )
                                    .border(
                                        width = if (isVideoCallSelected) 1.5.dp else 1.dp,
                                        color = if (isVideoCallSelected) SoftGold else SoftCopper.copy(alpha = 0.25f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { isVideoCallSelected = true }
                                    .padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Videocam,
                                    contentDescription = null,
                                    tint = if (isVideoCallSelected) ChampagneGold else MutedSandTaupe
                                )
                                Text(
                                    text = "Apel cu Amalia",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVideoCallSelected) CrispWarmWhite else MutedSandTaupe,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Hands-Free + AI Vision",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MutedSandTaupe,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        AnimatedVisibility(visible = isVideoCallSelected) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                PillSelectorGroup(
                                    label = "Stil Intervievator (Amalia)",
                                    options = interviewerStyles,
                                    selectedOption = selectedStyle,
                                    onOptionSelected = { selectedStyle = it }
                                )
                                Text(
                                    text = if (selectedStyle == "Tech Lead")
                                        "Tech Lead: Cere obligatoriu complexitatea Big O și edge cases + analiză video/vocală live."
                                    else
                                        "Friendly HR: Conversație hands-free naturală + analiză postură, privire și încredere vocală.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSandTaupe
                                )
                            }
                        }
                    }

                    // 2. Poziția vizată
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(cornerRadius = 18.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "2. Poziția vizată",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChampagneGold
                        )

                        DropdownSelector(
                            label = "Domeniu",
                            options = domains,
                            selectedOption = selectedDomain,
                            onOptionSelected = { selectedDomain = it }
                        )

                        DropdownSelector(
                            label = "Specializare",
                            options = specializations,
                            selectedOption = selectedSpecialization,
                            onOptionSelected = { selectedSpecialization = it }
                        )

                        DropdownSelector(
                            label = "Rol / Poziție",
                            options = roles,
                            selectedOption = selectedRole,
                            onOptionSelected = { selectedRole = it }
                        )
                    }

                    // 3. Parametri sesiune
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(cornerRadius = 18.dp)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "3. Parametri sesiune",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = ChampagneGold
                        )

                        PillSelectorGroup(
                            label = "Nivel de experiență",
                            options = levels,
                            selectedOption = selectedLevel,
                            onOptionSelected = { selectedLevel = it }
                        )

                        PillSelectorGroup(
                            label = "Limba interviului",
                            options = languages,
                            selectedOption = selectedLanguage,
                            onOptionSelected = { selectedLanguage = it }
                        )

                        PillSelectorGroup(
                            label = "Mod de desfășurare",
                            options = sessionModes,
                            selectedOption = selectedMode,
                            onOptionSelected = { selectedMode = it }
                        )

                        if (selectedMode == sessionModes[1]) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = WarmAmber,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Fără indicii • Cronometru 02:00 per întrebare",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MutedSandTaupe
                                )
                            }
                        }
                    }

                    // Buton Principal CTA Copper-Gold
                    CopperGoldGradientButton(
                        text = if (isVideoCallSelected) "Sună-o pe Amalia (Start)" else "Începe Interviul",
                        onClick = {
                            viewModel.updateConfig(
                                domain = selectedDomain,
                                specialization = selectedSpecialization,
                                role = selectedRole,
                                experienceLevel = selectedLevel,
                                language = selectedLanguage,
                                isTimedMode = (selectedMode == sessionModes[1]),
                                isVideoCallMode = isVideoCallSelected,
                                interviewerStyle = selectedStyle
                            )
                            viewModel.startInterview(rawGistUrl)
                            onStartInterview()
                        },
                        enabled = selectedRole.isNotBlank(),
                        icon = {
                            Icon(
                                imageVector = if (isVideoCallSelected) Icons.Default.Videocam else Icons.Default.PlayArrow,
                                contentDescription = null,
                                tint = WarmObsidianBg
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
fun PillSelectorGroup(
    label: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MutedSandTaupe
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { option ->
                val isSelected = option == selectedOption
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (isSelected) Brush.horizontalGradient(listOf(WarmCopper, WarmAmber))
                            else Brush.horizontalGradient(listOf(Color(0xFF231E1A), Color(0xFF231E1A)))
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) ChampagneGold.copy(alpha = 0.6f) else SoftCopper.copy(alpha = 0.25f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        .clickable { onOptionSelected(option) }
                        .padding(vertical = 10.dp, horizontal = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) WarmObsidianBg else MutedSandTaupe,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun CustomQuestionFormDialog(
    title: String,
    initialQuestion: String,
    initialAnswer: String,
    initialKeywords: String,
    initialHint: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    var questionText by remember { mutableStateOf(initialQuestion) }
    var referenceAnswer by remember { mutableStateOf(initialAnswer) }
    var keywordsCsv by remember { mutableStateOf(initialKeywords) }
    var hint by remember { mutableStateOf(initialHint) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF1C1916),
        title = { Text(title, fontWeight = FontWeight.Bold, color = CrispWarmWhite) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("Întrebarea", color = MutedSandTaupe) },
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3
                )
                OutlinedTextField(
                    value = referenceAnswer,
                    onValueChange = { referenceAnswer = it },
                    label = { Text("Răspuns ideal", color = MutedSandTaupe) },
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3
                )
                OutlinedTextField(
                    value = keywordsCsv,
                    onValueChange = { keywordsCsv = it },
                    label = { Text("Cuvinte cheie (ex: O(1), HashMap)", color = MutedSandTaupe) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text("Indiciu (opțional)", color = MutedSandTaupe) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (questionText.isNotBlank()) {
                        onSave(questionText.trim(), referenceAnswer.trim(), keywordsCsv.trim(), hint.trim())
                    }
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
                Text("Anulează", color = MutedSandTaupe)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropdownSelector(
    label: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = selectedOption,
            onValueChange = {},
            readOnly = true,
            label = { Text(label, color = MutedSandTaupe) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = CrispWarmWhite,
                unfocusedTextColor = CrispWarmWhite,
                focusedBorderColor = WarmAmber,
                unfocusedBorderColor = SoftCopper.copy(alpha = 0.30f),
                focusedContainerColor = Color(0xFF231E1A),
                unfocusedContainerColor = Color(0xFF231E1A)
            ),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(Color(0xFF231E1A))
        ) {
            options.forEach { selection ->
                DropdownMenuItem(
                    text = { Text(selection, color = CrispWarmWhite) },
                    onClick = {
                        onOptionSelected(selection)
                        expanded = false
                    }
                )
            }
        }
    }
}