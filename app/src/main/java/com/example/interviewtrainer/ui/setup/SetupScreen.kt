package com.example.interviewtrainer.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.interviewtrainer.ui.theme.*
import com.example.interviewtrainer.viewmodel.InterviewViewModel
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SetupScreen(
    viewModel: InterviewViewModel,
    onStartInterview: () -> Unit,
    onOpenCvGenerator: () -> Unit = {}
) {
    val rawGistUrl = "https://gist.githubusercontent.com/iXalbert/d6f75eebf201f1efa3b108e514c74061/raw/questions.json"

    val isDarkMode by viewModel.isDarkMode.collectAsState()
    val savedInterviews by viewModel.savedInterviews.collectAsState()
    val streakState by viewModel.streakState.collectAsState()
    val questionBankStatus by viewModel.questionBankStatus.collectAsState()
    val questionBank by viewModel.preloadedBank.collectAsState()

    var showDailyAnswer by remember { mutableStateOf(false) }

    // Stare pentru Bottom Sheet-ul de configurare interactivă
    var showConfigSheet by remember { mutableStateOf(false) }
    var configSheetTab by remember { mutableIntStateOf(0) } // 0 = Poziție & Nivel, 1 = Stil & Mod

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

    val isFirstTimeUser = savedInterviews.isEmpty()

    fun syncAndStart() {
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
                                text = if (isFirstTimeUser) "Bun venit!" else "Pregătit de interviu?",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = WarmTheme.colors.textPrimary
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.clickable { viewModel.refreshQuestionBank(forceRefresh = true) }
                            ) {
                                Text(
                                    text = questionBankStatus,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (questionBankStatus.startsWith("✓")) SageEmerald else WarmTheme.colors.accentText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "Sincronizează banca",
                                    tint = WarmTheme.colors.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        // Pastilă Streak (stil Duolingo)
                        Row(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (streakState.isCompletedToday) SageEmerald.copy(alpha = 0.20f)
                                    else WarmAmber.copy(alpha = 0.20f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (streakState.isCompletedToday) SageEmerald.copy(alpha = 0.6f)
                                    else WarmAmber.copy(alpha = 0.6f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = "Streak",
                                tint = if (streakState.isCompletedToday) SageEmerald else WarmAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${streakState.currentStreak}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = WarmTheme.colors.textPrimary
                            )
                        }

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
                                tint = WarmTheme.colors.accentText,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    CopperGoldGradientButton(
                        text = if (isVideoCallSelected) "Sună-o pe Amalia" else "Începe Interviul",
                        onClick = { syncAndStart() },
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
        ) { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 1. BANNER STREAK ZILNIC (Numărătoare inversă până la expirare + Streak Freeze)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .warmGlassCard(
                            cornerRadius = 18.dp,
                            containerColor = WarmTheme.colors.glassElevated,
                            copperAlpha = if (streakState.isCompletedToday) 0.35f else 0.70f,
                            goldAlpha = 0.30f
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (streakState.isCompletedToday) SageEmerald.copy(alpha = 0.20f)
                                    else WarmAmber.copy(alpha = 0.22f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (streakState.isCompletedToday) Icons.Default.CheckCircle else Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = if (streakState.isCompletedToday) SageEmerald else WarmAmber,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (streakState.isCompletedToday)
                                    "Streak completat azi! (${streakState.currentStreak} zile)"
                                else if (streakState.currentStreak > 0)
                                    "Streak: ${streakState.currentStreak} zile • Expiră în ${streakState.hoursLeftToday}h ${streakState.minutesLeftToday}m"
                                else
                                    "Pornește-ți streak-ul zilnic azi!",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WarmTheme.colors.textPrimary
                            )
                            Text(
                                text = "Record: ${streakState.bestStreak} zile • ${if (streakState.hasStreakFreeze) "❄️ Streak Freeze activ" else "❄️ Freeze folosit"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmTheme.colors.textSecondary
                            )
                        }
                    }
                }

                // 2. HERO CARD INTERACTIV (Configurația curentă dintr-o privire)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .warmGlassCard(
                            cornerRadius = 24.dp,
                            borderWidth = 1.3.dp,
                            containerColor = WarmTheme.colors.glassElevated,
                            copperAlpha = 0.65f,
                            goldAlpha = 0.30f
                        )
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(WarmCopper, WarmAmber))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isVideoCallSelected) Icons.Default.Videocam else Icons.Default.Chat,
                                    contentDescription = null,
                                    tint = WarmObsidianBg,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(SageEmerald)
                                    )
                                    Text(
                                        text = if (isVideoCallSelected) "Amalia • $selectedStyle" else "Mod Scris + Audio",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WarmTheme.colors.accentText
                                    )
                                }
                                Text(
                                    text = selectedRole.ifBlank { "Alege un rol" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmTheme.colors.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        FilledTonalButton(
                            onClick = {
                                configSheetTab = 0
                                showConfigSheet = true
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = WarmCopper.copy(alpha = 0.22f),
                                contentColor = WarmTheme.colors.accentText
                            ),
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Schimbă",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        InteractiveSummaryChip(
                            icon = Icons.Default.WorkOutline,
                            text = selectedDomain,
                            onClick = {
                                configSheetTab = 0
                                showConfigSheet = true
                            }
                        )
                        InteractiveSummaryChip(
                            icon = Icons.Default.TrendingUp,
                            text = selectedLevel,
                            onClick = {
                                configSheetTab = 0
                                showConfigSheet = true
                            }
                        )
                        InteractiveSummaryChip(
                            icon = Icons.Default.Language,
                            text = selectedLanguage,
                            onClick = {
                                configSheetTab = 0
                                showConfigSheet = true
                            }
                        )
                        InteractiveSummaryChip(
                            icon = if (selectedMode == sessionModes[1]) Icons.Default.Timer else Icons.Default.School,
                            text = selectedMode,
                            onClick = {
                                configSheetTab = 1
                                showConfigSheet = true
                            }
                        )
                    }
                }

                // 3. CARD GHIDAT PENTRU UTILIZATORI NOI
                if (isFirstTimeUser) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(
                                cornerRadius = 18.dp,
                                copperAlpha = 0.55f,
                                goldAlpha = 0.25f
                            )
                            .clickable {
                                isVideoCallSelected = true
                                selectedStyle = "Friendly HR"
                                selectedMode = sessionModes[0]
                                syncAndStart()
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(SageEmerald.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.WavingHand,
                                contentDescription = null,
                                tint = SageEmerald,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Ești la prima sesiune? Încearcă modul ghidat",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WarmTheme.colors.textPrimary
                            )
                            Text(
                                text = "Conversație relaxată (Friendly HR) cu indicii incluse",
                                style = MaterialTheme.typography.bodySmall,
                                color = WarmTheme.colors.textSecondary
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.PlayCircleOutline,
                            contentDescription = null,
                            tint = SageEmerald
                        )
                    }
                }

                // 4. ACȚIUNI RAPIDE ORIZONTALE (Carusel interactiv)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Explorează & Pregătește-te",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = WarmTheme.colors.textPrimary
                    )

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            QuickActionTile(
                                icon = Icons.Default.AutoAwesome,
                                badge = "GEMINI AI",
                                title = "Interviu din CV / Job",
                                subtitle = "Întrebări pe profilul tău",
                                accentColor = WarmTheme.colors.accentText,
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
                                    onOpenCvGenerator()
                                }
                            )
                        }

                        item {
                            QuickActionTile(
                                icon = if (isVideoCallSelected) Icons.Default.Chat else Icons.Default.Videocam,
                                badge = "COMUTĂ MOD",
                                title = if (isVideoCallSelected) "Preferi să scrii?" else "Încearcă Apel Live",
                                subtitle = if (isVideoCallSelected) "Chat + Code Scratchpad" else "Voce + Analiză Cameră",
                                accentColor = SoftCopper,
                                onClick = { isVideoCallSelected = !isVideoCallSelected }
                            )
                        }

                        item {
                            QuickActionTile(
                                icon = Icons.Default.Psychology,
                                badge = "STIL AMALIA",
                                title = if (selectedStyle == "Friendly HR") "Treci la Tech Lead" else "Treci la Friendly HR",
                                subtitle = if (selectedStyle == "Friendly HR") "Focus pe Big O & edge cases" else "Conversație naturală HR",
                                accentColor = WarmAmber,
                                onClick = {
                                    selectedStyle = if (selectedStyle == "Friendly HR") "Tech Lead" else "Friendly HR"
                                }
                            )
                        }
                    }
                }

                // 5. ÎNTREBAREA ZILEI (Daily Warmup interactiv)
                dailyQuestion?.let { dq ->
                    val isEn = selectedLanguage == "Engleză"
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .warmGlassCard(
                                cornerRadius = 18.dp,
                                copperAlpha = 0.45f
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
                                    text = if (isEn) "DAILY WARMUP (1 MIN)" else "ÎNTREBAREA ZILEI (1 MIN)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmTheme.colors.accentText
                                )
                            }
                            Text(
                                text = if (showDailyAnswer) "Ascunde" else "Vezi răspuns",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmTheme.colors.accentText,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (isEn) dq.questionEn else dq.questionRo,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = WarmTheme.colors.textPrimary
                        )
                        AnimatedVisibility(visible = showDailyAnswer) {
                            Column {
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = WarmTheme.colors.dividerColor)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = if (isEn) dq.referenceAnswerEn else dq.referenceAnswerRo,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WarmTheme.colors.textPrimary
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }

        // BOTTOM SHEET INTERACTIV DE CONFIGURARE (2 tab-uri)
        if (showConfigSheet) {
            ModalBottomSheet(
                onDismissRequest = { showConfigSheet = false },
                containerColor = WarmTheme.colors.dialogSurface,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "Personalizează Interviul",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = WarmTheme.colors.textPrimary
                    )

                    TabRow(
                        selectedTabIndex = configSheetTab,
                        containerColor = Color.Transparent,
                        contentColor = WarmTheme.colors.accentText
                    ) {
                        Tab(
                            selected = configSheetTab == 0,
                            onClick = { configSheetTab = 0 },
                            text = {
                                Text(
                                    text = "1. Poziție & Nivel",
                                    fontWeight = FontWeight.Bold,
                                    color = if (configSheetTab == 0) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary
                                )
                            }
                        )
                        Tab(
                            selected = configSheetTab == 1,
                            onClick = { configSheetTab = 1 },
                            text = {
                                Text(
                                    text = "2. Format & Stil AI",
                                    fontWeight = FontWeight.Bold,
                                    color = if (configSheetTab == 1) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary
                                )
                            }
                        )
                    }

                    if (configSheetTab == 0) {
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
                    } else {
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
                                        if (chatSelected) WarmCopper.copy(alpha = 0.22f)
                                        else WarmTheme.colors.inputSurface
                                    )
                                    .border(
                                        width = if (chatSelected) 1.5.dp else 1.dp,
                                        color = if (chatSelected) WarmAmber else SoftCopper.copy(alpha = 0.25f),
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
                                    tint = if (chatSelected) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary
                                )
                                Text(
                                    text = "Scris + Audio",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (chatSelected) WarmTheme.colors.textPrimary else WarmTheme.colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Chat & Whiteboard",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmTheme.colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isVideoCallSelected) WarmCopper.copy(alpha = 0.22f)
                                        else WarmTheme.colors.inputSurface
                                    )
                                    .border(
                                        width = if (isVideoCallSelected) 1.5.dp else 1.dp,
                                        color = if (isVideoCallSelected) WarmAmber else SoftCopper.copy(alpha = 0.25f),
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
                                    tint = if (isVideoCallSelected) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary
                                )
                                Text(
                                    text = "Apel cu Amalia",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isVideoCallSelected) WarmTheme.colors.textPrimary else WarmTheme.colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = "Hands-Free + Vision",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = WarmTheme.colors.textSecondary,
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
                                    color = WarmTheme.colors.textSecondary
                                )
                            }
                        }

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
                                    color = WarmTheme.colors.textSecondary
                                )
                            }
                        }
                    }

                    CopperGoldGradientButton(
                        text = "Aplică Setările",
                        onClick = { showConfigSheet = false },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun InteractiveSummaryChip(
    icon: ImageVector,
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(WarmTheme.colors.inputSurface)
            .border(1.dp, SoftCopper.copy(alpha = 0.30f), RoundedCornerShape(50.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = WarmTheme.colors.accentText,
            modifier = Modifier.size(15.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = WarmTheme.colors.textPrimary
        )
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    badge: String,
    title: String,
    subtitle: String,
    accentColor: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(185.dp)
            .warmGlassCard(cornerRadius = 18.dp, copperAlpha = 0.45f)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = WarmTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = WarmTheme.colors.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun PillSelectorGroup(
    label: String,
    options: List<String>,
    selectedOption: String,
    onOptionSelected: (String) -> Unit
) {
    val unselectedBg = WarmTheme.colors.inputSurface
    val unselectedText = WarmTheme.colors.textSecondary

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = unselectedText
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
                            else Brush.horizontalGradient(listOf(unselectedBg, unselectedBg))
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
                        color = if (isSelected) WarmObsidianBg else unselectedText,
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
        containerColor = WarmTheme.colors.dialogSurface,
        title = { Text(title, fontWeight = FontWeight.Bold, color = WarmTheme.colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = questionText,
                    onValueChange = { questionText = it },
                    label = { Text("Întrebarea", color = WarmTheme.colors.textSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3
                )
                OutlinedTextField(
                    value = referenceAnswer,
                    onValueChange = { referenceAnswer = it },
                    label = { Text("Răspuns ideal", color = WarmTheme.colors.textSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    maxLines = 3
                )
                OutlinedTextField(
                    value = keywordsCsv,
                    onValueChange = { keywordsCsv = it },
                    label = { Text("Cuvinte cheie (ex: O(1), HashMap)", color = WarmTheme.colors.textSecondary) },
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )
                OutlinedTextField(
                    value = hint,
                    onValueChange = { hint = it },
                    label = { Text("Indiciu (opțional)", color = WarmTheme.colors.textSecondary) },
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
                Text("Anulează", color = WarmTheme.colors.textSecondary)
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
            label = { Text(label, color = WarmTheme.colors.textSecondary) },
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = WarmTheme.colors.textPrimary,
                unfocusedTextColor = WarmTheme.colors.textPrimary,
                focusedBorderColor = WarmAmber,
                unfocusedBorderColor = SoftCopper.copy(alpha = 0.30f),
                focusedContainerColor = WarmTheme.colors.inputSurface,
                unfocusedContainerColor = WarmTheme.colors.inputSurface
            ),
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(WarmTheme.colors.inputSurface)
        ) {
            options.forEach { selection ->
                DropdownMenuItem(
                    text = { Text(selection, color = WarmTheme.colors.textPrimary) },
                    onClick = {
                        onOptionSelected(selection)
                        expanded = false
                    }
                )
            }
        }
    }
}