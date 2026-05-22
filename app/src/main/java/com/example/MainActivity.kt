package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.SettingsVoice
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.InterviewScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.InterviewState
import com.example.viewmodel.InterviewViewModel
import com.example.viewmodel.Recruiter

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppHost()
            }
        }
    }
}

@Composable
fun MainAppHost() {
    val context = LocalContext.current
    val viewModel: InterviewViewModel = viewModel()

    // State bindings
    val uiState by viewModel.uiState.collectAsState()
    val recruiters = remember { InterviewViewModel.getRecruiters() }
    val currentRecruiter by viewModel.currentRecruiter.collectAsState()
    val targetRole by viewModel.targetRole.collectAsState()
    val targetCompany by viewModel.targetCompany.collectAsState()
    val difficulty by viewModel.difficulty.collectAsState()
    val conversation by viewModel.conversation.collectAsState()
    val isTtsReady by viewModel.isTtsReady.collectAsState()
    val isInterviewerSpeaking by viewModel.isInterviewerSpeaking.collectAsState()
    val isMicListening by viewModel.isMicListening.collectAsState()
    val speechPartialText by viewModel.speechPartialText.collectAsState()
    val speechInputText by viewModel.speechInputText.collectAsState()
    val speakingVolume by viewModel.speakingVolume.collectAsState()
    val isApiProcessing by viewModel.isApiProcessing.collectAsState()
    val apiError by viewModel.apiError.collectAsState()
    val currentReport by viewModel.currentReport.collectAsState()
    val questionCount by viewModel.questionCount.collectAsState()
    val savedReports by viewModel.savedReports.collectAsState()

    // Permission launcher for Recording Audio
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCameraPermission = granted
            if (granted) {
                viewModel.toggleListening()
            } else {
                Toast.makeText(
                    context,
                    "Mic permission is required for voice input. Keyboard typing is available.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    )

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                fadeIn() togetherWith fadeOut()
            },
            label = "app_navigation_crossfade"
        ) { state ->
            when (state) {
                InterviewState.WELCOME -> {
                    WelcomeScreen(
                        savedReports = savedReports,
                        onStartNew = { viewModel.navigateToSetup() },
                        onViewReport = { reportResult ->
                            viewModel.loadReport(reportResult)
                        },
                        onDeleteReport = { id ->
                            viewModel.deleteReport(id)
                        }
                    )
                }

                InterviewState.SETUP -> {
                    SetupScreen(
                        recruiters = recruiters,
                        selectedRecruiter = currentRecruiter,
                        onSelectRecruiter = { viewModel.selectRecruiter(it) },
                        targetRole = targetRole,
                        onRoleChanged = { viewModel.updateRole(it) },
                        targetCompany = targetCompany,
                        onCompanyChanged = { viewModel.updateCompany(it) },
                        difficulty = difficulty,
                        onDifficultyChanged = { viewModel.updateDifficulty(it) },
                        onStartSession = { viewModel.startNewSession() },
                        onBack = { viewModel.resetToWelcome() }
                    )
                }

                InterviewState.ACTIVE -> {
                    InterviewScreen(
                        conversation = conversation,
                        recruiter = currentRecruiter,
                        targetRole = targetRole,
                        targetCompany = targetCompany,
                        difficulty = difficulty,
                        questionCount = questionCount,
                        isInterviewerSpeaking = isInterviewerSpeaking,
                        isMicListening = isMicListening,
                        speechPartialText = speechPartialText,
                        speechInputText = speechInputText,
                        speakingVolume = speakingVolume,
                        isApiProcessing = isApiProcessing,
                        apiError = apiError,
                        onToggleListening = {
                            if (ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                            ) {
                                viewModel.toggleListening()
                            } else {
                                launcher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        },
                        onSubmitManualResponse = {
                            viewModel.submitCandidateResponse()
                        },
                        onManualInputChanged = { text ->
                            viewModel.updateManualInput(text)
                        },
                        onSkipQuestion = { viewModel.skipQuestion() },
                        onEndAndEvaluate = { viewModel.evaluateAndEndInterview() },
                        onBack = { viewModel.resetToWelcome() }
                    )
                }

                InterviewState.EVALUATING -> {
                    EvaluatingLoaderScreen(
                        recruiter = currentRecruiter,
                        role = targetRole,
                        company = targetCompany
                    )
                }

                InterviewState.REPORT -> {
                    currentReport?.let { report ->
                        ReportScreen(
                            report = report,
                            role = targetRole,
                            company = targetCompany,
                            difficulty = difficulty,
                            onBackToWelcome = { viewModel.resetToWelcome() }
                        )
                    } ?: run {
                        // Fallback loader if not fully parsed yet
                        EvaluatingLoaderScreen(
                            recruiter = currentRecruiter,
                            role = targetRole,
                            company = targetCompany
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EvaluatingLoaderScreen(
    recruiter: Recruiter,
    role: String,
    company: String
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
            modifier = Modifier.padding(24.dp)
        ) {
            // Interactive circular metrics processing loader
            Box(
                modifier = Modifier.size(90.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.fillMaxSize(),
                    color = Color(recruiter.primaryColor),
                    strokeWidth = 6.dp
                )
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color(recruiter.primaryColor).copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.SettingsVoice,
                        contentDescription = "Loading metrics",
                        tint = Color(recruiter.primaryColor),
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "${recruiter.name} is assessing...",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "Analyzing speech structures, problem logic guidelines, and STAR alignment for $role position.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.6f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
