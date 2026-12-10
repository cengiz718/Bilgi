package com.bilgebahce.feature.rewards

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilgebahce.core.data.repository.ProfileRepository
import com.bilgebahce.core.model.ChildProfile
import com.bilgebahce.core.ui.BilgeColors
import com.bilgebahce.core.ui.adaptiveClickable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class RewardsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository
) : ViewModel() {
    val activeProfile: StateFlow<ChildProfile?> = combine(
        profileRepository.observeProfiles(),
        profileRepository.activeProfileId
    ) { list, id -> list.firstOrNull { it.id == id } ?: list.firstOrNull() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    fun getBadges(stars: Int) = profileRepository.getBadgesForStars(stars)
    fun getOutfits(stars: Int) = profileRepository.getOutfitsForStars(stars)

    fun equipOutfit(profileId: Long, outfitId: String) {
        viewModelScope.launch { profileRepository.equipOutfit(profileId, outfitId) }
    }
}

@Composable
fun RewardsScreen(
    onBack: () -> Unit,
    viewModel: RewardsViewModel = hiltViewModel()
) {
    val profile by viewModel.activeProfile.collectAsState()
    val stars = profile?.stars ?: 0
    val badges = viewModel.getBadges(stars)
    val outfits = viewModel.getOutfits(stars)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.adaptiveClickable(onClick = onBack)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
            }
            Text("Ödüllerim ve Rozetlerim 🏆", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            "Seviye ${profile?.level ?: 1} • ⭐ $stars Yıldız • 🔥 ${profile?.dailyStreak ?: 1} Gün Seri",
            style = MaterialTheme.typography.titleLarge
        )
        Spacer(modifier = Modifier.height(18.dp))

        Text("Rozet Koleksiyonu", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        badges.forEach { badge ->
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (badge.unlocked) BilgeColors.MintGreen.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
                )
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(if (badge.unlocked) "🏅 ${badge.title}" else "🔒 ${badge.title}", style = MaterialTheme.typography.labelLarge)
                        Text(badge.description, style = MaterialTheme.typography.bodyLarge)
                    }
                    Text("${badge.requiredStars} ⭐", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))
        Text("Maskot Kıyafetleri", style = MaterialTheme.typography.titleLarge)
        Spacer(modifier = Modifier.height(8.dp))
        outfits.forEach { outfit ->
            val equipped = profile?.mascotOutfitId == outfit.id
            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(outfit.title, style = MaterialTheme.typography.labelLarge)
                        Text("Gereken: ${outfit.requiredStars} ⭐", style = MaterialTheme.typography.bodyLarge)
                    }
                    if (outfit.unlocked && profile != null) {
                        Button(
                            onClick = { viewModel.equipOutfit(profile!!.id, outfit.id) },
                            enabled = !equipped,
                            modifier = Modifier.adaptiveClickable(enabled = !equipped) {
                                viewModel.equipOutfit(profile!!.id, outfit.id)
                            }
                        ) {
                            Text(if (equipped) "Giyili ✓" else "Giydir")
                        }
                    } else {
                        Text("🔒 Kilitli", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
