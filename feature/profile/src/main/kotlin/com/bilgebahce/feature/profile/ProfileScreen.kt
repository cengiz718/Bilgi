package com.bilgebahce.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilgebahce.core.data.repository.ProfileRepository
import com.bilgebahce.core.model.ChildProfile
import com.bilgebahce.core.model.DeviceFormFactor
import com.bilgebahce.core.ui.BilgeColors
import com.bilgebahce.core.ui.LocalFormFactor
import com.bilgebahce.core.ui.adaptiveClickable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository
) : ViewModel() {

    val profiles: StateFlow<List<ChildProfile>> = profileRepository.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectProfile(id: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            profileRepository.selectProfile(id)
            onDone()
        }
    }

    fun createProfile(name: String, avatarId: String, grade: Int, onDone: () -> Unit) {
        if (name.isBlank()) return
        viewModelScope.launch {
            profileRepository.createProfile(name, avatarId, grade)
            onDone()
        }
    }
}

@Composable
fun ProfileScreen(
    onProfileSelected: () -> Unit,
    onOpenParentPanel: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val profiles by viewModel.profiles.collectAsState()
    val formFactor = LocalFormFactor.current
    val columns = if (formFactor == DeviceFormFactor.PHONE) 1 else 3
    var showCreateDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Kim Öğreniyor? 🎒", style = MaterialTheme.typography.headlineMedium)
            TextButton(
                onClick = onOpenParentPanel,
                modifier = Modifier.adaptiveClickable(onClick = onOpenParentPanel)
            ) {
                Text("Ebeveyn Alanı")
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            contentPadding = PaddingValues(8.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(profiles, key = { it.id }) { profile ->
                ProfileCard(
                    profile = profile,
                    onClick = { viewModel.selectProfile(profile.id, onProfileSelected) }
                )
            }
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .adaptiveClickable { showCreateDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Add, contentDescription = "Yeni Profil", modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Yeni Öğrenci Ekle", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreateProfileDialog(
            onDismiss = { showCreateDialog = false },
            onConfirm = { name, avatar, grade ->
                showCreateDialog = false
                viewModel.createProfile(name, avatar, grade, onProfileSelected)
            }
        )
    }
}

@Composable
private fun ProfileCard(profile: ChildProfile, onClick: () -> Unit) {
    val emoji = when (profile.avatarId) {
        "fox" -> "🦊"
        "owl" -> "🦉"
        "cat" -> "🐱"
        else -> "🐰"
    }
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(140.dp)
            .adaptiveClickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(BilgeColors.SkyBlue.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(profile.name, style = MaterialTheme.typography.titleLarge)
                Text("${profile.grade}. Sınıf • ⭐ ${profile.stars}", style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun CreateProfileDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, Int) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var selectedAvatar by remember { mutableStateOf("rabbit") }
    var selectedGrade by remember { mutableIntStateOf(1) }
    val avatars = listOf("rabbit" to "🐰", "fox" to "🦊", "owl" to "🦉", "cat" to "🐱")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Yeni Öğrenci Profili", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Adın nedir?") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Maskotunu Seç:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    avatars.forEach { (id, emoji) ->
                        Button(
                            onClick = { selectedAvatar = id },
                            modifier = Modifier.adaptiveClickable { selectedAvatar = id }
                        ) {
                            Text(if (selectedAvatar == id) "$emoji ✓" else emoji)
                        }
                    }
                }
                Text("Sınıfın:", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (1..4).forEach { grade ->
                        Button(
                            onClick = { selectedGrade = grade },
                            modifier = Modifier.adaptiveClickable { selectedGrade = grade }
                        ) {
                            Text(if (selectedGrade == grade) "$grade. ✓" else "$grade.")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, selectedAvatar, selectedGrade) },
                modifier = Modifier.adaptiveClickable { if (name.isNotBlank()) onConfirm(name, selectedAvatar, selectedGrade) }
            ) {
                Text("Başla")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Vazgeç") }
        }
    )
}
