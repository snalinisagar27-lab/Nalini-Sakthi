package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.AudioVisualizer
import com.example.viewmodel.Message
import com.example.viewmodel.Recruiter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InterviewScreen(
    conversation: List<Message>,
    recruiter: Recruiter,
    targetRole: String,
    targetCompany: String,
    difficulty: String,
    questionCount: Int,
    isInterviewerSpeaking: Boolean,
    isMicListening: Boolean,
    speechPartialText: String,
    speechInputText: String,
    speakingVolume: Float,
    isApiProcessing: Boolean,
    apiError: String?,
    onToggleListening: () -> Unit,
    onSubmitManualResponse: () -> Unit,
    onManualInputChanged: (String) -> Unit,
    onSkipQuestion: () -> Unit,
    onEndAndEvaluate: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberLazyListState()
    val focusManager = LocalFocusManager.current

    // Auto-scroll to lowest bubble whenever conversation expands
    LaunchedEffect(conversation.size, speechPartialText) {
        if (conversation.isNotEmpty()) {
            scrollState.animateScrollToItem(conversation.lastIndex + (if (speechPartialText.isNotBlank()) 1 else 0))
        }
    }

    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "${recruiter.name} (Room)",
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "$targetRole Mock · $difficulty",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.Close, contentDescription = "Exit Room")
                    }
                },
                actions = {
                    IconButton(onClick = onSkipQuestion) {
                        Icon(Icons.Default.SkipNext, contentDescription = "Skip question button")
                    }
                    Button(
                        onClick = onEndAndEvaluate,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer
                        ),
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .testTag("end_evaluate_button")
                    ) {
                        Text("Finish", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Recruiter Status Block (Thinking, Speaking, etc.)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp, horizontal = 16.dp)
            ) {
                RecruiterStatusHeader(
                    recruiter = recruiter,
                    isSpeaking = isInterviewerSpeaking,
                    isProcessing = isApiProcessing,
                    isListening = isMicListening
                )
            }

            // Central Chat Log / Voice Transcript Panel
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                state = scrollState,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp)
            ) {
                items(conversation) { message ->
                    DialogueBubble(
                        message = message,
                        recruiter = recruiter
                    )
                }

                // If candidate is actively speaking via MIC, show partial recognition in real-time
                if (isMicListening && speechPartialText.isNotBlank()) {
                    item {
                        DialogueBubble(
                            message = Message(
                                sender = Message.Sender.CANDIDATE,
                                text = speechPartialText
                            ),
                            recruiter = recruiter,
                            isPartial = true
                        )
                    }
                }
            }

            // Error Warning Banner
            if (apiError != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.Warning, contentDescription = "Warning", tint = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = apiError,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Intermediary Voice Panel with Pulse Indicators
            AudioFeedConsole(
                isListening = isMicListening,
                isInterviewerSpeaking = isInterviewerSpeaking,
                isProcessing = isApiProcessing,
                speakingVolume = speakingVolume,
                recruiter = recruiter,
                onToggleListening = onToggleListening
            )

            // Keyboard/Typewriter Fallback Panel
            KeyboardFallbackDock(
                inputText = speechInputText,
                onInputChanged = onManualInputChanged,
                onSubmit = {
                    onSubmitManualResponse()
                    focusManager.clearFocus()
                },
                isMicActive = isMicListening,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }
    }
}

@Composable
private fun RecruiterStatusHeader(
    recruiter: Recruiter,
    isSpeaking: Boolean,
    isProcessing: Boolean,
    isListening: Boolean
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
        )
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Recruiter Icon
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color(recruiter.primaryColor)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = recruiter.avatarText,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = recruiter.name,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = when {
                        isProcessing -> "Formulating follow-up question..."
                        isSpeaking -> "Speaking (TTS active)..."
                        isListening -> "Listening to your answer..."
                        else -> "Ready. Press Mic to Speak."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = when {
                        isProcessing -> MaterialTheme.colorScheme.primary
                        isSpeaking -> Color(recruiter.primaryColor)
                        isListening -> Color(0xFF4CAF50)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    }
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Wave Visualizers Staggered
            AudioVisualizer(
                isActive = isSpeaking || isListening,
                color = if (isListening) Color(0xFF4CAF50) else Color(recruiter.primaryColor),
                maxHeight = 32f,
                waveCount = 6
            )
        }
    }
}

@Composable
private fun DialogueBubble(
    message: Message,
    recruiter: Recruiter,
    isPartial: Boolean = false
) {
    val isInterviewer = message.sender == Message.Sender.INTERVIEWER
    val alignment = if (isInterviewer) Alignment.Start else Alignment.End

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom,
            modifier = Modifier.fillMaxWidth(0.9f)
        ) {
            if (isInterviewer) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color(recruiter.primaryColor)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = recruiter.avatarText,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }

            Card(
                shape = RoundedCornerShape(
                    topStart = 16.dp,
                    topEnd = 16.dp,
                    bottomStart = if (isInterviewer) 2.dp else 16.dp,
                    bottomEnd = if (isInterviewer) 16.dp else 2.dp
                ),
                colors = CardDefaults.cardColors(
                    containerColor = if (isInterviewer) {
                        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ),
                border = if (isPartial) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)) else null
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isInterviewer) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                    if (isPartial) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Transcribing...",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (!isInterviewer) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        contentDescription = "Monogram Candidate",
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun AudioFeedConsole(
    isListening: Boolean,
    isInterviewerSpeaking: Boolean,
    isProcessing: Boolean,
    speakingVolume: Float,
    recruiter: Recruiter,
    onToggleListening: () -> Unit
) {
    // Dynamic mic circle scaling representing volume activity
    val targetScale = if (isListening) (1f + (speakingVolume.coerceIn(0f, 20f) / 18f)) else 1f
    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "mic_pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Glowing Background Core for Button
        Box(
            modifier = Modifier.size(110.dp),
            contentAlignment = Alignment.Center
        ) {
            if (isListening) {
                // outer waves
                Box(
                    modifier = Modifier
                        .size(100.dp * animatedScale)
                        .clip(CircleShape)
                        .background(Color(0xFF4CAF50).copy(alpha = 0.15f))
                )
                Box(
                    modifier = Modifier
                        .size(80.dp * animatedScale)
                        .clip(CircleShape)
                        .background(Color(0xFF4CAF50).copy(alpha = 0.25f))
                )
            } else if (isInterviewerSpeaking) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(Color(recruiter.primaryColor).copy(alpha = 0.15f))
                )
            }

            FloatingActionButton(
                onClick = onToggleListening,
                shape = CircleShape,
                containerColor = when {
                    isListening -> Color(0xFF4CAF50)
                    isProcessing -> MaterialTheme.colorScheme.surfaceVariant
                    else -> MaterialTheme.colorScheme.primary
                },
                contentColor = when {
                    isListening -> Color.White
                    isProcessing -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.onPrimary
                },
                modifier = Modifier
                    .size(68.dp)
                    .testTag("interactive_mic_button")
            ) {
                Icon(
                    imageVector = when {
                        isListening -> Icons.Default.Mic
                        isProcessing -> Icons.Default.SettingsVoice
                        else -> Icons.Default.MicNone
                    },
                    contentDescription = "Interactive Microphone",
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Text(
            text = when {
                isListening -> "Tap mic again to lock answer, or speak"
                isProcessing -> "AI Recruiter is thinking..."
                isInterviewerSpeaking -> "Speaking... Tap mic to interrupt"
                else -> "Tap Microphone to Speak / Answer"
            },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun KeyboardFallbackDock(
    inputText: String,
    onInputChanged: (String) -> Unit,
    onSubmit: () -> Unit,
    isMicActive: Boolean,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .padding(8.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = onInputChanged,
                placeholder = { Text("Alternatively, type answer here...") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("manual_answer_input"),
                maxLines = 3,
                textStyle = MaterialTheme.typography.bodySmall,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedBorderColor = Color.Transparent,
                    focusedBorderColor = Color.Transparent
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(
                onClick = onSubmit,
                enabled = inputText.isNotBlank(),
                colors = IconButtonDefaults.iconButtonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                ),
                modifier = Modifier
                    .size(40.dp)
                    .testTag("submit_manual_answer_button")
            ) {
                Icon(
                    Icons.Default.Send,
                    contentDescription = "Send response",
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
