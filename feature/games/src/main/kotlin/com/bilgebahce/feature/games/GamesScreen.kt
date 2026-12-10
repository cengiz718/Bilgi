package com.bilgebahce.feature.games

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilgebahce.core.data.audio.TtsHelper
import com.bilgebahce.core.data.repository.ProfileRepository
import com.bilgebahce.core.ui.BilgeColors
import com.bilgebahce.core.ui.adaptiveClickable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class GamesViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    val ttsHelper: TtsHelper
) : ViewModel() {
    fun rewardGameStars(stars: Int) {
        viewModelScope.launch {
            val id = profileRepository.activeProfileId.first().takeIf { it > 0 } ?: 1L
            profileRepository.addStars(id, stars)
        }
    }
}

private enum class MiniGameMode { MENU, BALLOON_POP, MEMORY_CARDS }

@Composable
fun GamesScreen(
    onBack: () -> Unit,
    viewModel: GamesViewModel = hiltViewModel()
) {
    var mode by remember { mutableStateOf(MiniGameMode.MENU) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (mode == MiniGameMode.MENU) onBack() else mode = MiniGameMode.MENU },
                modifier = Modifier.adaptiveClickable {
                    if (mode == MiniGameMode.MENU) onBack() else mode = MiniGameMode.MENU
                }
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
            }
            Text("Eğitici Mini Oyunlar 🎮", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(modifier = Modifier.height(16.dp))

        when (mode) {
            MiniGameMode.MENU -> {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(160.dp)
                            .adaptiveClickable { mode = MiniGameMode.BALLOON_POP },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🎈", style = MaterialTheme.typography.headlineMedium)
                            Text("Sayı Balonu Patlatma", style = MaterialTheme.typography.titleLarge)
                            Text("Doğru sonucu seç, balonu patlat!", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .height(160.dp)
                            .adaptiveClickable { mode = MiniGameMode.MEMORY_CARDS },
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(16.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🃏", style = MaterialTheme.typography.headlineMedium)
                            Text("Kelime Hafıza Oyunu", style = MaterialTheme.typography.titleLarge)
                            Text("Aynı kartları eşleştir!", style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }

            MiniGameMode.BALLOON_POP -> {
                BalloonPopGame(
                    onWin = {
                        viewModel.rewardGameStars(4)
                        viewModel.ttsHelper.speak("Harikasın! Tüm balonları patlattın!")
                    }
                )
            }

            MiniGameMode.MEMORY_CARDS -> {
                MemoryMatchGame(
                    onWin = {
                        viewModel.rewardGameStars(5)
                        viewModel.ttsHelper.speak("Süper hafıza! Tüm kartları eşleştirdin!")
                    }
                )
            }
        }
    }
}

@Composable
private fun BalloonPopGame(onWin: () -> Unit) {
    val rounds = listOf(
        Triple("3 + 4 = ?", listOf(6, 7, 9, 5), 7),
        Triple("5 + 5 = ?", listOf(8, 12, 10, 9), 10),
        Triple("9 - 3 = ?", listOf(6, 5, 7, 4), 6)
    )
    var roundIdx by remember { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf("Doğru cevabın yazılı olduğu balona dokun veya OK'a bas!") }
    var finished by remember { mutableStateOf(false) }

    if (finished) {
        Text("🎉 Tebrikler! +4 ⭐ kazandın!", style = MaterialTheme.typography.headlineMedium)
        return
    }

    val (prompt, options, answer) = rounds[roundIdx]
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text(prompt, style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(10.dp))
        Text(feedback, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            val colors = listOf(BilgeColors.SkyBlue, BilgeColors.SoftCoral, BilgeColors.MintGreen, BilgeColors.WarmAmber)
            options.forEachIndexed { idx, value ->
                Button(
                    onClick = {
                        if (value == answer) {
                            if (roundIdx + 1 < rounds.size) {
                                roundIdx++
                                feedback = "Süper! Yeni balonlar geldi!"
                            } else {
                                finished = true
                                onWin()
                            }
                        } else {
                            feedback = "Neredeyse oldu! Bir diğer balonu deneyelim."
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors[idx % colors.size]),
                    modifier = Modifier.adaptiveClickable {
                        if (value == answer) {
                            if (roundIdx + 1 < rounds.size) {
                                roundIdx++
                                feedback = "Süper! Yeni balonlar geldi!"
                            } else {
                                finished = true
                                onWin()
                            }
                        } else {
                            feedback = "Neredeyse oldu! Bir diğer balonu deneyelim."
                        }
                    }
                ) {
                    Text("🎈 $value", color = Color.White, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}

@Composable
private fun MemoryMatchGame(onWin: () -> Unit) {
    val cards = remember { listOf("🍎 Elma", "🐶 Köpek", "⭐ Yıldız", "🍎 Elma", "🐶 Köpek", "⭐ Yıldız").shuffled() }
    val revealed = remember { mutableStateListOf(false, false, false, false, false, false) }
    val matched = remember { mutableStateListOf(false, false, false, false, false, false) }
    var firstSelected by remember { mutableIntStateOf(-1) }
    var won by remember { mutableStateOf(false) }

    if (won) {
        Text("🎉 Harika Hafıza! +5 ⭐ kazandın!", style = MaterialTheme.typography.headlineMedium)
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(cards) { index, label ->
            val isOpen = revealed[index] || matched[index]
            Card(
                modifier = Modifier
                    .height(110.dp)
                    .adaptiveClickable {
                        if (isOpen) return@adaptiveClickable
                        revealed[index] = true
                        if (firstSelected == -1) {
                            firstSelected = index
                        } else {
                            val prev = firstSelected
                            if (cards[prev] == cards[index]) {
                                matched[prev] = true
                                matched[index] = true
                                if (matched.all { it }) {
                                    won = true
                                    onWin()
                                }
                            } else {
                                revealed[prev] = false
                                revealed[index] = false
                            }
                            firstSelected = -1
                        }
                    },
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(if (isOpen) label else "❓", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}
