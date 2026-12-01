package com.example.interviewtrainer.ui.chat

import android.app.Activity
import android.content.ActivityNotFoundException
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.interviewtrainer.data.model.ChatMessage
import com.example.interviewtrainer.data.model.MessageRole
import com.example.interviewtrainer.ui.theme.*
import com.example.interviewtrainer.utils.VoiceHelper
import com.example.interviewtrainer.viewmodel.InterviewViewModel
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: InterviewViewModel,
    onFinishSession: () -> Unit
) {
    val context = LocalContext.current
    val messages by viewModel.messages.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()
    val config by viewModel.config.collectAsState()
    val bookmarks by viewModel.bookmarks.collectAsState()
    val isTimedMode by viewModel.isTimedMode.collectAsState()
    val isEn = config.language == "Engleză"

    var userText by remember { mutableStateOf("") }
    var showWhiteboard by remember { mutableStateOf(false) }
    var editingMessageIndex by remember { mutableStateOf<Int?>(null) }
    var editingMessageText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    var remainingSeconds by remember { mutableIntStateOf(120) }

    val voiceHelper = remember {
        VoiceHelper(context) {}
    }

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val matches = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                val spokenText = matches[0]
                userText = if (userText.isBlank()) spokenText else "$userText $spokenText"
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            voiceHelper.shutdown()
        }
    }

    LaunchedEffect(messages.size, isTimedMode) {
        if (isTimedMode) {
            remainingSeconds = 120
            while (remainingSeconds > 0) {
                delay(1000L)
                remainingSeconds--
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
        val lastMsg = messages.lastOrNull()
        if (lastMsg != null && lastMsg.role == MessageRole.INTERVIEWER) {
            voiceHelper.speak(lastMsg.text, config.language)
        }
    }

    val timerMinutes = remainingSeconds / 60
    val timerSecs = remainingSeconds % 60
    val timerFormatted = String.format("%02d:%02d", timerMinutes, timerSecs)
    val timerUrgent = remainingSeconds <= 20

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
                                text = config.role,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = WarmTheme.colors.textPrimary
                            )
                            Text(
                                text = "${config.experienceLevel} • ${config.language}",
                                style = MaterialTheme.typography.labelSmall,
                                color = WarmTheme.colors.textSecondary
                            )
                        }
                    },
                    actions = {
                        if (isTimedMode) {
                            Row(
                                modifier = Modifier
                                    .padding(end = 6.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (timerUrgent) SoftCoral.copy(alpha = 0.22f) else WarmCopper.copy(alpha = 0.22f))
                                    .border(
                                        1.dp,
                                        if (timerUrgent) SoftCoral.copy(alpha = 0.5f) else SoftCopper.copy(alpha = 0.4f),
                                        RoundedCornerShape(10.dp)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Timer,
                                    contentDescription = null,
                                    tint = if (timerUrgent) SoftCoral else WarmTheme.colors.accentText,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = timerFormatted,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (timerUrgent) SoftCoral else WarmTheme.colors.accentText
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .padding(end = 10.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Brush.horizontalGradient(listOf(WarmCopper, WarmAmber)))
                                .clickable {
                                    voiceHelper.shutdown()
                                    viewModel.setVideoReport(null)
                                    if (userText.isNotBlank()) {
                                        viewModel.sendMessageAndFinish(userText.trim(), onFinishSession)
                                        userText = ""
                                    } else {
                                        viewModel.finishInterview(onFinishSession)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = WarmObsidianBg,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (isEn) "Finish" else "Încheie",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = WarmObsidianBg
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
                HorizontalDivider(color = WarmTheme.colors.dividerColor)

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(messages) { index, message ->
                        val qData = message.questionData
                        val isBookmarked = qData != null && bookmarks.any { it.questionId == qData.id }

                        ChatBubble(
                            message = message,
                            isEn = isEn,
                            isBookmarked = isBookmarked,
                            onToggleBookmark = if (qData != null) {
                                { viewModel.toggleBookmark(qData) }
                            } else null,
                            onEditUserMessage = if (message.role == MessageRole.USER) {
                                {
                                    editingMessageIndex = index
                                    editingMessageText = message.text
                                }
                            } else null
                        )
                    }

                    if (isLoading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Row(
                                    modifier = Modifier
                                        .warmGlassCard(cornerRadius = 16.dp)
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = WarmTheme.colors.accentText
                                    )
                                    Text(
                                        text = if (isEn) "Amalia is thinking..." else "Amalia analizează...",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = WarmTheme.colors.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .warmGlassCard(
                            cornerRadius = 24.dp,
                            containerColor = WarmTheme.colors.dialogSurface,
                            copperAlpha = 0.45f
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isTimedMode) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(50.dp))
                                    .background(WarmTheme.colors.inputSurface)
                                    .border(1.dp, WarmAmber.copy(alpha = 0.4f), RoundedCornerShape(50.dp))
                                    .clickable(enabled = !isLoading) { viewModel.requestHint() }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Lightbulb,
                                    contentDescription = "Indiciu",
                                    tint = WarmTheme.colors.accentText,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Hint (CtCI)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WarmTheme.colors.textPrimary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(50.dp))
                                .background(WarmTheme.colors.inputSurface)
                                .border(1.dp, SoftCopper.copy(alpha = 0.4f), RoundedCornerShape(50.dp))
                                .clickable(enabled = !isLoading) { showWhiteboard = true }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = "Code Scratchpad",
                                tint = SoftCopper,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Code Scratchpad",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = WarmTheme.colors.textPrimary
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        IconButton(
                            onClick = {
                                try {
                                    val intent = voiceHelper.createSpeechIntent(config.language)
                                    speechLauncher.launch(intent)
                                } catch (e: ActivityNotFoundException) {
                                    val simulatedText = if (isEn)
                                        "I would use a HashMap with O(1) time complexity."
                                    else
                                        "Aș folosi un HashMap cu complexitate O(1)."

                                    userText = if (userText.isBlank()) simulatedText else "$userText $simulatedText"
                                    Toast.makeText(context, "Simulare dictare vocală (Emulator Mode)", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(WarmTheme.colors.inputSurface)
                                .border(1.dp, SoftCopper.copy(alpha = 0.4f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Mic,
                                contentDescription = "Dictare Vocală",
                                tint = WarmTheme.colors.accentText,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        OutlinedTextField(
                            value = userText,
                            onValueChange = { userText = it },
                            placeholder = {
                                Text(
                                    text = if (isEn) "Type or dictate..." else "Scrie sau dictează...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = WarmTheme.colors.textSecondary
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = WarmTheme.colors.textPrimary,
                                unfocusedTextColor = WarmTheme.colors.textPrimary,
                                focusedBorderColor = WarmAmber,
                                unfocusedBorderColor = SoftCopper.copy(alpha = 0.3f),
                                focusedContainerColor = WarmTheme.colors.background,
                                unfocusedContainerColor = WarmTheme.colors.background
                            ),
                            modifier = Modifier.weight(1f),
                            maxLines = 4
                        )

                        IconButton(
                            onClick = {
                                viewModel.sendMessage(userText)
                                userText = ""
                            },
                            enabled = userText.isNotBlank() && !isLoading,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(
                                    if (userText.isNotBlank() && !isLoading)
                                        Brush.linearGradient(listOf(WarmCopper, SoftGold))
                                    else
                                        Brush.linearGradient(listOf(WarmTheme.colors.inputSurface, WarmTheme.colors.inputSurface))
                                )
                        ) {
                            Icon(
                                imageVector = Icons.Default.Send,
                                contentDescription = "Trimite",
                                tint = if (userText.isNotBlank() && !isLoading) WarmObsidianBg else WarmTheme.colors.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        if (showWhiteboard) {
            CodeScratchpadSheet(
                isEn = isEn,
                initialCode = userText,
                onDismiss = { showWhiteboard = false },
                onAttachCodeToAnswer = { codeBlock ->
                    userText = codeBlock
                }
            )
        }

        if (editingMessageIndex != null) {
            AlertDialog(
                onDismissRequest = { editingMessageIndex = null },
                containerColor = WarmTheme.colors.dialogSurface,
                title = {
                    Text(
                        text = if (isEn) "Edit Transcribed Answer" else "Corectează răspunsul",
                        fontWeight = FontWeight.Bold,
                        color = WarmTheme.colors.textPrimary
                    )
                },
                text = {
                    OutlinedTextField(
                        value = editingMessageText,
                        onValueChange = { editingMessageText = it },
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = WarmTheme.colors.textPrimary,
                            unfocusedTextColor = WarmTheme.colors.textPrimary,
                            focusedBorderColor = WarmAmber,
                            unfocusedBorderColor = SoftCopper.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 5
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            editingMessageIndex?.let { idx ->
                                viewModel.updateUserMessage(idx, editingMessageText)
                            }
                            editingMessageIndex = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = WarmAmber,
                            contentColor = WarmObsidianBg
                        )
                    ) {
                        Text(if (isEn) "Save" else "Salvează", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { editingMessageIndex = null }) {
                        Text(if (isEn) "Cancel" else "Anulează", color = WarmTheme.colors.textSecondary)
                    }
                }
            )
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    isEn: Boolean = false,
    isBookmarked: Boolean = false,
    onToggleBookmark: (() -> Unit)? = null,
    onEditUserMessage: (() -> Unit)? = null
) {
    val isUser = message.role == MessageRole.USER
    val isHint = message.role == MessageRole.HINT

    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart

    val bubbleShape = when {
        isUser -> RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp)
        isHint -> RoundedCornerShape(14.dp)
        else -> RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp)
    }

    val containerColor = when {
        isUser -> WarmTheme.colors.userBubble
        isHint -> WarmCopper.copy(alpha = 0.22f)
        else -> WarmTheme.colors.glassSurface
    }

    val borderColor = when {
        isUser -> SoftCopper.copy(alpha = 0.45f)
        isHint -> WarmAmber.copy(alpha = 0.55f)
        else -> SoftGold.copy(alpha = 0.28f)
    }

    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 295.dp)
                .clip(bubbleShape)
                .background(containerColor)
                .border(1.dp, borderColor, bubbleShape)
                .padding(14.dp)
        ) {
            if (!isUser && !isHint) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = WarmTheme.colors.accentText,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (isEn) "Amalia • AI Interviewer" else "Amalia • Intervievator AI",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = WarmTheme.colors.accentText
                        )
                    }

                    if (onToggleBookmark != null) {
                        IconButton(
                            onClick = onToggleBookmark,
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                imageVector = if (isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                                contentDescription = "Salvează întrebarea",
                                tint = if (isBookmarked) WarmTheme.colors.accentText else WarmTheme.colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Text(
                text = message.text,
                color = WarmTheme.colors.textPrimary,
                style = MaterialTheme.typography.bodyMedium
            )

            if (isUser && onEditUserMessage != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(WarmTheme.colors.textPrimary.copy(alpha = 0.12f))
                            .clickable(onClick = onEditUserMessage)
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editează răspunsul",
                            tint = WarmTheme.colors.textPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = if (isEn) "Edit" else "Editează",
                            style = MaterialTheme.typography.labelSmall,
                            color = WarmTheme.colors.textPrimary
                        )
                    }
                }
            }
        }
    }
}