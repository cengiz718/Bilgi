package com.bilgebahce.app

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bilgebahce.core.data.audio.TtsHelper
import com.bilgebahce.core.data.prefs.ParentPreferencesDataStore
import com.bilgebahce.core.model.DeviceFormFactor
import com.bilgebahce.core.model.ParentSettings
import com.bilgebahce.core.model.Subject
import com.bilgebahce.core.ui.BilgeBahceTheme
import com.bilgebahce.core.ui.BreakReminderDialog
import com.bilgebahce.core.ui.DeviceUtils
import com.bilgebahce.core.ui.adaptiveClickable
import com.bilgebahce.feature.games.GamesScreen
import com.bilgebahce.feature.home.HomeScreen
import com.bilgebahce.feature.lesson.LessonScreen
import com.bilgebahce.feature.parent.ParentScreen
import com.bilgebahce.feature.profile.ProfileScreen
import com.bilgebahce.feature.rewards.RewardsScreen
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject lateinit var prefs: ParentPreferencesDataStore
    @Inject lateinit var ttsHelper: TtsHelper

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val formFactor = DeviceUtils.detectFormFactor(this)
        if (formFactor == DeviceFormFactor.TV) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }

        setContent {
            val settings by prefs.settingsFlow.collectAsState(initial = ParentSettings())
            val scope = rememberCoroutineScope()
            var showBreakDialog by remember { mutableStateOf(false) }
            // Update the onboarding state immediately; DataStore persistence follows asynchronously.
            var consentAccepted by remember { mutableStateOf<Boolean?>(null) }

            // 20-minute gentle break reminder
            LaunchedEffect(Unit) {
                while (true) {
                    delay(20 * 60 * 1000L)
                    showBreakDialog = true
                }
            }

            BilgeBahceTheme(
                formFactor = formFactor,
                highContrast = settings.highContrastMode,
                dyslexiaMode = settings.dyslexiaFontMode,
                fontScaleMultiplier = settings.fontScaleMultiplier
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    if (!(consentAccepted ?: settings.privacyConsentAccepted)) {
                        PrivacyConsentOnboarding(
                            onAccept = {
                                consentAccepted = true
                                scope.launch { prefs.setPrivacyConsentAccepted(true) }
                            }
                        )
                    } else {
                        BilgeNavHost()
                    }

                    if (showBreakDialog) {
                        BreakReminderDialog(onContinue = { showBreakDialog = false })
                    }
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        ttsHelper.release()
    }
}

@Composable
private fun PrivacyConsentOnboarding(onAccept: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("BilgeBahçe'ye Hoş Geldiniz! 🌱", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            "Ebeveyn Bilgilendirmesi (KVKK): Bu uygulama tamamen çevrimdışı çalışır. Reklam, satın alma veya harici bağlantı içermez. Çocuğunuzun ilerleme verileri yalnızca bu cihazda saklanır.",
            style = MaterialTheme.typography.bodyLarge
        )
        Spacer(modifier = Modifier.height(24.dp))
        Button(
            onClick = onAccept
        ) {
            Text("Ebeveyn Olarak Onaylıyorum ve Başla")
        }
    }
}

@Composable
private fun BilgeNavHost() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = "profile") {
        composable("profile") {
            ProfileScreen(
                onProfileSelected = {
                    navController.navigate("home") {
                        popUpTo("profile") { inclusive = false }
                    }
                },
                onOpenParentPanel = { navController.navigate("parent") }
            )
        }
        composable("home") {
            HomeScreen(
                onOpenSubject = { subject -> navController.navigate("lesson/${subject.name}") },
                onOpenGames = { navController.navigate("games") },
                onOpenRewards = { navController.navigate("rewards") },
                onSwitchProfile = { navController.navigate("profile") },
                onOpenParentPanel = { navController.navigate("parent") }
            )
        }
        composable(
            route = "lesson/{subject}",
            arguments = listOf(navArgument("subject") { type = NavType.StringType })
        ) { backStackEntry ->
            val subjectName = backStackEntry.arguments?.getString("subject") ?: Subject.MATH.name
            val subject = Subject.valueOf(subjectName)
            LessonScreen(subject = subject, onBack = { navController.popBackStack() })
        }
        composable("games") {
            GamesScreen(onBack = { navController.popBackStack() })
        }
        composable("rewards") {
            RewardsScreen(onBack = { navController.popBackStack() })
        }
        composable("parent") {
            ParentScreen(onBack = { navController.popBackStack() })
        }
    }
}
