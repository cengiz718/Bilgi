package com.bilgebahce.feature.parent

import androidx.compose.foundation.Canvas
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilgebahce.core.data.prefs.ParentPreferencesDataStore
import com.bilgebahce.core.data.repository.ParentReportRepository
import com.bilgebahce.core.data.repository.ProfileRepository
import com.bilgebahce.core.model.ParentReportSummary
import com.bilgebahce.core.model.ParentSettings
import com.bilgebahce.core.ui.BilgeColors
import com.bilgebahce.core.ui.adaptiveClickable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ParentViewModel @Inject constructor(
    private val prefs: ParentPreferencesDataStore,
    private val reportRepository: ParentReportRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    val settings: StateFlow<ParentSettings> = prefs.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ParentSettings())

    private val _report = MutableStateFlow<ParentReportSummary?>(null)
    val report: StateFlow<ParentReportSummary?> = _report

    fun loadReport() {
        viewModelScope.launch {
            val id = profileRepository.activeProfileId.first().takeIf { it > 0 } ?: 1L
            _report.value = reportRepository.getWeeklyReport(id)
        }
    }

    fun verifyPinOrMath(input: String, expectedMath: Int, currentSettings: ParentSettings): Boolean {
        return if (currentSettings.isPinSet) {
            prefs.verifyPin(input.trim(), currentSettings.pinHash)
        } else {
            input.trim().toIntOrNull() == expectedMath
        }
    }

    fun savePin(pin: String) {
        if (pin.length == 4 && pin.all { it.isDigit() }) {
            viewModelScope.launch { prefs.savePin(pin) }
        }
    }

    fun updateSettings(transform: (ParentSettings) -> ParentSettings) {
        viewModelScope.launch { prefs.updateSettings(transform) }
    }

    fun acceptPrivacyConsent() {
        viewModelScope.launch { prefs.setPrivacyConsentAccepted(true) }
    }
}

@Composable
fun ParentScreen(
    onBack: () -> Unit,
    viewModel: ParentViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsState()
    val report by viewModel.report.collectAsState()
    var unlocked by remember { mutableStateOf(false) }
    var gateInput by remember { mutableStateOf("") }
    var gateError by remember { mutableStateOf(false) }
    var newPinInput by remember { mutableStateOf("") }
    val mathAnswer = 15

    LaunchedEffect(unlocked) {
        if (unlocked) viewModel.loadReport()
    }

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
            Text("Ebeveyn Kontrol Paneli 🔒", style = MaterialTheme.typography.headlineMedium)
        }
        Spacer(modifier = Modifier.height(16.dp))

        if (!unlocked) {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        if (settings.isPinSet) "4 haneli Ebeveyn PIN kodunu girin:"
                        else "Ebeveyn doğrulaması: 7 + 8 = ?",
                        style = MaterialTheme.typography.titleLarge
                    )
                    OutlinedTextField(
                        value = gateInput,
                        onValueChange = { gateInput = it; gateError = false },
                        label = { Text(if (settings.isPinSet) "PIN" else "Cevap") },
                        singleLine = true
                    )
                    if (gateError) {
                        Text("Hatalı giriş, lütfen tekrar deneyin.", color = MaterialTheme.colorScheme.error)
                    }
                    Button(
                        onClick = {
                            if (viewModel.verifyPinOrMath(gateInput, mathAnswer, settings)) {
                                unlocked = true
                            } else {
                                gateError = true
                            }
                        },
                        modifier = Modifier.adaptiveClickable {
                            if (viewModel.verifyPinOrMath(gateInput, mathAnswer, settings)) {
                                unlocked = true
                            } else {
                                gateError = true
                            }
                        }
                    ) {
                        Text("Giriş Yap")
                    }
                }
            }
            return
        }

        // Report Section
        report?.let { summary ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Haftalık Gelişim Raporu — ${summary.childName}", style = MaterialTheme.typography.titleLarge)
                    Text("Haftalık Süre: ${summary.weeklyMinutes} dk • Tamamlanan Konu: ${summary.completedTopicsCount} • Genel Başarı: %${summary.overallAccuracyPercent}")

                    if (summary.subjectReports.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                            val barWidth = size.width / (summary.subjectReports.size * 2f).coerceAtLeast(1f)
                            summary.subjectReports.forEachIndexed { idx, sr ->
                                val barHeight = (sr.accuracyPercent / 100f) * size.height
                                drawRect(
                                    color = BilgeColors.SkyBlue,
                                    topLeft = Offset(x = idx * barWidth * 2f + barWidth * 0.4f, y = size.height - barHeight),
                                    size = Size(width = barWidth, height = barHeight)
                                )
                            }
                        }
                        summary.subjectReports.forEach { sr ->
                            Text("• ${sr.subject.displayNameTr}: %${sr.accuracyPercent} başarı (${sr.totalAnswered} soru, ${sr.minutesSpent} dk)")
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Ebeveyn Önerileri:", style = MaterialTheme.typography.labelLarge)
                    summary.recommendations.forEach { rec ->
                        Text("💡 $rec", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Settings Section
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Süre ve Ders Ayarları", style = MaterialTheme.typography.titleLarge)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Günlük Süre Limiti: ${settings.dailyLimitMinutes} dk")
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 45, 60).forEach { mins ->
                            Button(
                                onClick = { viewModel.updateSettings { it.copy(dailyLimitMinutes = mins) } },
                                modifier = Modifier.adaptiveClickable { viewModel.updateSettings { it.copy(dailyLimitMinutes = mins) } }
                            ) {
                                Text("${mins}dk")
                            }
                        }
                    }
                }
                SettingSwitchRow("İngilizce Dersi Açık", settings.englishEnabled) { v ->
                    viewModel.updateSettings { it.copy(englishEnabled = v) }
                }
                SettingSwitchRow("Görsel ve Müzik Açık", settings.artsMusicEnabled) { v ->
                    viewModel.updateSettings { it.copy(artsMusicEnabled = v) }
                }
                SettingSwitchRow("Otomatik Sesli Okuma (TTS)", settings.ttsAutoReadEnabled) { v ->
                    viewModel.updateSettings { it.copy(ttsAutoReadEnabled = v) }
                }
                SettingSwitchRow("Arka Plan Müziği", settings.backgroundMusicEnabled) { v ->
                    viewModel.updateSettings { it.copy(backgroundMusicEnabled = v) }
                }
                SettingSwitchRow("Yüksek Kontrast Modu", settings.highContrastMode) { v ->
                    viewModel.updateSettings { it.copy(highContrastMode = v) }
                }
                SettingSwitchRow("Disleksi Dostu Yazı Tipi", settings.dyslexiaFontMode) { v ->
                    viewModel.updateSettings { it.copy(dyslexiaFontMode = v) }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newPinInput,
                        onValueChange = { if (it.length <= 4) newPinInput = it },
                        label = { Text("Yeni 4 Haneli PIN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = { viewModel.savePin(newPinInput); newPinInput = "" },
                        modifier = Modifier.adaptiveClickable { viewModel.savePin(newPinInput); newPinInput = "" }
                    ) {
                        Text("Kaydet")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Privacy Policy (KVKK & COPPA)
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Gizlilik Politikası ve Çocuk Güvenliği (KVKK)", style = MaterialTheme.typography.titleLarge)
                Text(
                    "BilgeBahçe tamamen çevrimdışı çalışır. Çocuğunuza ait ad, ilerleme ve kullanım süreleri yalnızca bu cihazın yerel veritabanında saklanır. Reklam, uygulama içi satın alma, harici bağlantı, analitik veya üçüncü taraf veri paylaşımı kesinlikle bulunmaz.",
                    style = MaterialTheme.typography.bodyLarge
                )
                if (!settings.privacyConsentAccepted) {
                    Button(
                        onClick = { viewModel.acceptPrivacyConsent() },
                        modifier = Modifier.adaptiveClickable { viewModel.acceptPrivacyConsent() }
                    ) {
                        Text("Ebeveyn Olarak Onaylıyorum")
                    }
                } else {
                    Text("✅ Ebeveyn gizlilik onayı verildi.", color = BilgeColors.MintGreen)
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().adaptiveClickable { onCheckedChange(!checked) },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
