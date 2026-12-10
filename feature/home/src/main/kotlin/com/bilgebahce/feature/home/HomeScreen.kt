package com.bilgebahce.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilgebahce.core.data.audio.TtsHelper
import com.bilgebahce.core.data.prefs.ParentPreferencesDataStore
import com.bilgebahce.core.data.repository.ParentReportRepository
import com.bilgebahce.core.data.repository.ProfileRepository
import com.bilgebahce.core.model.ChildProfile
import com.bilgebahce.core.model.DeviceFormFactor
import com.bilgebahce.core.model.ParentSettings
import com.bilgebahce.core.model.Subject
import com.bilgebahce.core.ui.BilgeColors
import com.bilgebahce.core.ui.LocalFormFactor
import com.bilgebahce.core.ui.MascotGuideBanner
import com.bilgebahce.core.ui.adaptiveClickable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class HomeUiState(
    val profile: ChildProfile? = null,
    val settings: ParentSettings = ParentSettings(),
    val todayMinutes: Int = 0,
    val isTimeLimitReached: Boolean = false,
    val isBedtimeLocked: Boolean = false
)

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val reportRepository: ParentReportRepository,
    private val prefs: ParentPreferencesDataStore,
    val ttsHelper: TtsHelper
) : ViewModel() {

    private val todayMinutesFlow = MutableStateFlow(0)

    val uiState: StateFlow<HomeUiState> = combine(
        profileRepository.observeProfiles(),
        profileRepository.activeProfileId,
        prefs.settingsFlow,
        todayMinutesFlow
    ) { profiles, activeId, settings, usedMin ->
        val profile = profiles.firstOrNull { it.id == activeId } ?: profiles.firstOrNull()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val bedtime = isInBedtime(hour, settings.bedtimeStartHour, settings.bedtimeEndHour)
        HomeUiState(
            profile = profile,
            settings = settings,
            todayMinutes = usedMin,
            isTimeLimitReached = usedMin >= settings.dailyLimitMinutes,
            isBedtimeLocked = bedtime
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), HomeUiState())

    fun refreshUsage(profileId: Long) {
        viewModelScope.launch {
            todayMinutesFlow.value = reportRepository.getTodayMinutes(profileId)
        }
    }

    private fun isInBedtime(hour: Int, start: Int, end: Int): Boolean {
        return if (start > end) {
            hour >= start || hour < end
        } else {
            hour in start until end
        }
    }
}

@Composable
fun HomeScreen(
    onOpenSubject: (Subject) -> Unit,
    onOpenGames: () -> Unit,
    onOpenRewards: () -> Unit,
    onSwitchProfile: () -> Unit,
    onOpenParentPanel: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val profile = state.profile
    val formFactor = LocalFormFactor.current
    val columns = when (formFactor) {
        DeviceFormFactor.PHONE -> 2
        DeviceFormFactor.TABLET -> 3
        DeviceFormFactor.TV -> 4
    }

    LaunchedEffect(profile?.id) {
        profile?.id?.let { viewModel.refreshUsage(it) }
    }

    if (state.isTimeLimitReached || state.isBedtimeLocked) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(32.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("🌙 Bugünlük Bu Kadar!", style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                "Harika çalıştın! Yarın yeni maceralarla görüşürüz.",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onOpenParentPanel,
                modifier = Modifier.adaptiveClickable(onClick = onOpenParentPanel)
            ) {
                Text("Ebeveyn Kilidini Aç")
            }
        }
        return
    }

    val availableSubjects = Subject.entries.filter { subject ->
        val gradeOk = (profile?.grade ?: 1) >= subject.minGrade
        val englishOk = subject != Subject.ENGLISH || state.settings.englishEnabled
        val artsOk = subject != Subject.ARTS_MUSIC || state.settings.artsMusicEnabled
        gradeOk && englishOk && artsOk
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Merhaba ${profile?.name ?: "Öğrenci"}! 👋",
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = "${profile?.grade ?: 1}. Sınıf • ⭐ ${profile?.stars ?: 0} Yıldız • 🔥 ${profile?.dailyStreak ?: 1} Gün Seri",
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(
                    onClick = onSwitchProfile,
                    modifier = Modifier.adaptiveClickable(onClick = onSwitchProfile)
                ) { Text("Profil") }
                TextButton(
                    onClick = onOpenRewards,
                    modifier = Modifier.adaptiveClickable(onClick = onOpenRewards)
                ) { Text("Ödüller") }
                TextButton(
                    onClick = onOpenParentPanel,
                    modifier = Modifier.adaptiveClickable(onClick = onOpenParentPanel)
                ) { Text("Ebeveyn") }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        val welcomeText = "Bugün ne öğrenelim? Bir ders seç veya günlük görevini tamamla!"
        MascotGuideBanner(
            message = welcomeText,
            outfitId = profile?.mascotOutfitId ?: "classic_rabbit",
            onSpeakClick = { viewModel.ttsHelper.speak(welcomeText) }
        )

        Spacer(modifier = Modifier.height(12.dp))

        // Daily Task Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = BilgeColors.MintGreen.copy(alpha = 0.14f))
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("🎯 Günlük Görev: Bugün 1 ders veya 1 mini oyun tamamla (+5 ⭐)", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                val progress = (state.todayMinutes.toFloat() / state.settings.dailyLimitMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(availableSubjects, key = { it.name }) { subject ->
                SubjectTile(
                    title = subject.displayNameTr,
                    emoji = subjectEmoji(subject),
                    color = subjectColor(subject),
                    onClick = { onOpenSubject(subject) }
                )
            }
            item {
                SubjectTile(
                    title = "Mini Oyunlar",
                    emoji = "🎈",
                    color = BilgeColors.WarmAmber,
                    onClick = onOpenGames
                )
            }
        }
    }
}

@Composable
private fun SubjectTile(title: String, emoji: String, color: Color, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(130.dp)
            .adaptiveClickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(emoji, style = MaterialTheme.typography.headlineMedium)
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleLarge)
        }
    }
}

private fun subjectEmoji(subject: Subject): String = when (subject) {
    Subject.TURKISH -> "📖"
    Subject.MATH -> "🔢"
    Subject.LIFE_SCIENCE -> "🌱"
    Subject.SCIENCE -> "🔬"
    Subject.ENGLISH -> "🇬🇧"
    Subject.ARTS_MUSIC -> "🎨"
}

private fun subjectColor(subject: Subject): Color = when (subject) {
    Subject.TURKISH -> BilgeColors.SoftCoral
    Subject.MATH -> BilgeColors.SkyBlue
    Subject.LIFE_SCIENCE -> BilgeColors.MintGreen
    Subject.SCIENCE -> Color(0xFF6A5ACD)
    Subject.ENGLISH -> Color(0xFF00838F)
    Subject.ARTS_MUSIC -> BilgeColors.WarmAmber
}
