package com.example.interviewtrainer

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.interviewtrainer.ui.bank.QuestionBankScreen
import com.example.interviewtrainer.ui.chat.ChatScreen
import com.example.interviewtrainer.ui.chat.VideoCallScreen
import com.example.interviewtrainer.ui.feedback.FeedbackScreen
import com.example.interviewtrainer.ui.history.HistoryScreen
import com.example.interviewtrainer.ui.setup.CvJobGeneratorScreen
import com.example.interviewtrainer.ui.setup.SetupScreen
import com.example.interviewtrainer.ui.theme.AIInterviewTrainerTheme
import com.example.interviewtrainer.ui.theme.WarmAmber
import com.example.interviewtrainer.ui.theme.WarmObsidianBg
import com.example.interviewtrainer.ui.theme.WarmTheme
import com.example.interviewtrainer.utils.StreakReminderWorker
import com.example.interviewtrainer.viewmodel.InterviewViewModel

private data class BottomNavItem(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Programează verificările periodice pentru notificările de streak
        StreakReminderWorker.schedulePeriodicChecks(applicationContext)

        setContent {
            val viewModel: InterviewViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsState()
            val savedInterviews by viewModel.savedInterviews.collectAsState()

            // Cerere permisiune notificări pe Android 13+ (pentru alertele de streak)
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(
                        this@MainActivity,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }

            AIInterviewTrainerTheme(darkTheme = isDarkMode) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val navItems = listOf(
                    BottomNavItem("setup", "Antrenament", Icons.Default.PlayArrow),
                    BottomNavItem("bank", "Bancă", Icons.Default.MenuBook),
                    BottomNavItem("history", "Istoric", Icons.Default.History)
                )

                val showBottomBar = currentRoute in listOf("setup", "bank", "history")

                Scaffold(
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = WarmTheme.colors.dialogSurface,
                                contentColor = WarmTheme.colors.accentText
                            ) {
                                navItems.forEach { item ->
                                    NavigationBarItem(
                                        selected = currentRoute == item.route,
                                        onClick = {
                                            navController.navigate(item.route) {
                                                popUpTo(navController.graph.findStartDestination().id) {
                                                    saveState = true
                                                }
                                                launchSingleTop = true
                                                restoreState = true
                                            }
                                        },
                                        icon = { Icon(item.icon, contentDescription = item.label) },
                                        label = { Text(item.label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = WarmObsidianBg,
                                            selectedTextColor = WarmTheme.colors.accentText,
                                            indicatorColor = WarmAmber,
                                            unselectedIconColor = WarmTheme.colors.textSecondary,
                                            unselectedTextColor = WarmTheme.colors.textSecondary
                                        )
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "setup",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable("setup") {
                            SetupScreen(
                                viewModel = viewModel,
                                onStartInterview = {
                                    if (viewModel.isVideoCallMode.value) {
                                        navController.navigate("video_call")
                                    } else {
                                        navController.navigate("chat")
                                    }
                                },
                                onOpenCvGenerator = {
                                    navController.navigate("cv_generator")
                                }
                            )
                        }

                        composable("cv_generator") {
                            CvJobGeneratorScreen(
                                viewModel = viewModel,
                                onBack = { navController.popBackStack() },
                                onInterviewGenerated = {
                                    val target = if (viewModel.isVideoCallMode.value) "video_call" else "chat"
                                    navController.navigate(target) {
                                        popUpTo("setup")
                                    }
                                }
                            )
                        }

                        composable("bank") {
                            QuestionBankScreen(
                                viewModel = viewModel,
                                onPracticeQuestion = { question ->
                                    viewModel.startSingleQuestionPractice(question) {
                                        val target = if (viewModel.isVideoCallMode.value) "video_call" else "chat"
                                        navController.navigate(target)
                                    }
                                }
                            )
                        }

                        composable("history") {
                            HistoryScreen(
                                interviews = savedInterviews,
                                onAddInterview = { viewModel.addInterviewRecord(it) },
                                onUpdateInterview = { viewModel.updateInterviewRecord(it) },
                                onDeleteInterview = { viewModel.deleteInterviewRecord(it) },
                                onBack = { navController.popBackStack() },
                                onStartSpacedRepetition = { weakQuestions ->
                                    viewModel.startSpacedRepetitionInterview(weakQuestions) {
                                        val target = if (viewModel.isVideoCallMode.value) "video_call" else "chat"
                                        navController.navigate(target)
                                    }
                                }
                            )
                        }

                        composable("chat") {
                            ChatScreen(
                                viewModel = viewModel,
                                onFinishSession = {
                                    navController.navigate("feedback") {
                                        popUpTo("setup")
                                    }
                                }
                            )
                        }

                        composable("video_call") {
                            VideoCallScreen(
                                viewModel = viewModel,
                                onFinishSession = {
                                    navController.navigate("feedback") {
                                        popUpTo("setup")
                                    }
                                }
                            )
                        }

                        composable("feedback") {
                            FeedbackScreen(
                                viewModel = viewModel,
                                onBackToSetup = {
                                    navController.navigate("setup") {
                                        popUpTo("setup") { inclusive = true }
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}