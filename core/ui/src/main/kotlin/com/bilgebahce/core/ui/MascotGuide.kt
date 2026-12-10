package com.bilgebahce.core.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun MascotGuideBanner(
    message: String,
    outfitId: String = "classic_rabbit",
    onSpeakClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mascotEmoji = when (outfitId) {
        "astronaut_rabbit" -> "🐰🚀"
        "painter_rabbit" -> "🐰🎨"
        "scientist_rabbit" -> "🐰🔬"
        else -> "🐰"
    }
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(BilgeColors.WarmAmber.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(text = mascotEmoji, style = MaterialTheme.typography.headlineMedium)
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Bilge Tavşan Pati",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
            }
            IconButton(
                onClick = onSpeakClick,
                modifier = Modifier
                    .adaptiveClickable(onClick = onSpeakClick)
                    .semantics { contentDescription = "Sesli oku" }
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Sesli oku",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    }
}

@Composable
fun BreakReminderDialog(
    onContinue: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onContinue,
        title = { Text("Küçük Bir Mola Zamanı! 🌿", style = MaterialTheme.typography.titleLarge) },
        text = {
            Text(
                "20 dakikadır harika çalışıyorsun! Gözlerini dinlendirmek için 2 dakika pencereden uzağa bakabilir veya biraz su içebilirsin.",
                style = MaterialTheme.typography.bodyLarge
            )
        },
        confirmButton = {
            Button(
                onClick = onContinue,
                modifier = Modifier.adaptiveClickable(onClick = onContinue)
            ) {
                Text("Hazırım, Devam Edelim!")
            }
        }
    )
}
