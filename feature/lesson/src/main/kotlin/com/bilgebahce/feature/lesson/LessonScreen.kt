package com.bilgebahce.feature.lesson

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
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bilgebahce.core.data.audio.TtsHelper
import com.bilgebahce.core.data.curriculum.AdaptiveDifficultyEngine
import com.bilgebahce.core.data.repository.CurriculumRepository
import com.bilgebahce.core.data.repository.ParentReportRepository
import com.bilgebahce.core.data.repository.ProfileRepository
import com.bilgebahce.core.model.Difficulty
import com.bilgebahce.core.model.LessonTopic
import com.bilgebahce.core.model.Question
import com.bilgebahce.core.model.Subject
import com.bilgebahce.core.ui.BilgeColors
import com.bilgebahce.core.ui.MascotGuideBanner
import com.bilgebahce.core.ui.adaptiveClickable
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class LessonStep { TOPIC_EXPLANATION, QUIZ, SUMMARY }

data class LessonUiState(
    val subject: Subject = Subject.MATH,
    val step: LessonStep = LessonStep.TOPIC_EXPLANATION,
    val topics: List<LessonTopic> = emptyList(),
    val currentTopic: LessonTopic? = null,
    val currentQuestion: Question? = null,
    val currentDifficulty: Difficulty = Difficulty.EASY,
    val feedbackMessage: String? = null,
    val isLastAnswerCorrect: Boolean? = null,
    val answeredCount: Int = 0,
    val correctCount: Int = 0,
    val earnedStars: Int = 0
)

@HiltViewModel
class LessonViewModel @Inject constructor(
    private val curriculumRepository: CurriculumRepository,
    private val profileRepository: ProfileRepository,
    private val reportRepository: ParentReportRepository,
    val ttsHelper: TtsHelper
) : ViewModel() {

    private val _uiState = MutableStateFlow(LessonUiState())
    val uiState: StateFlow<LessonUiState> = _uiState

    private val engine = AdaptiveDifficultyEngine()
    private var allQuestions: List<Question> = emptyList()
    private val askedIds = mutableSetOf<String>()
    private var activeProfileId: Long = 1L
    private var startTimeMs: Long = System.currentTimeMillis()

    fun loadSubject(subject: Subject) {
        viewModelScope.launch {
            startTimeMs = System.currentTimeMillis()
            activeProfileId = profileRepository.activeProfileId.first().takeIf { it > 0 } ?: 1L
            val profile = profileRepository.getProfile(activeProfileId)
            val grade = profile?.grade ?: 1
            val topics = curriculumRepository.getTopics(grade, subject)
            allQuestions = curriculumRepository.getQuestions(grade, subject)
            askedIds.clear()
            _uiState.value = LessonUiState(
                subject = subject,
                step = LessonStep.TOPIC_EXPLANATION,
                topics = topics,
                currentTopic = topics.firstOrNull()
            )
        }
    }

    fun startQuiz(reviewMode: Boolean = false) {
        if (reviewMode) askedIds.clear()
        val firstQ = engine.pickNextQuestion(allQuestions, askedIds)
        if (firstQ != null) {
            askedIds.add(firstQ.id)
            _uiState.value = _uiState.value.copy(
                step = LessonStep.QUIZ,
                currentQuestion = firstQ,
                currentDifficulty = engine.currentDifficulty,
                feedbackMessage = null,
                isLastAnswerCorrect = null
            )
        } else {
            finishLesson()
        }
    }

    fun submitAnswer(selectedIndex: Int) {
        val q = _uiState.value.currentQuestion ?: return
        val isCorrect = selectedIndex == q.correctIndex
        val newDiff = engine.recordAnswer(isCorrect)

        viewModelScope.launch {
            curriculumRepository.recordQuizAttempt(
                profileId = activeProfileId,
                subject = _uiState.value.subject,
                topicId = _uiState.value.currentTopic?.id ?: q.topic,
                difficultyLevel = q.difficulty.level,
                isCorrect = isCorrect
            )
        }

        val encouragement = if (isCorrect) {
            "Harika! Doğru bildin! ⭐ ${q.explanation}"
        } else {
            "Neredeyse oldu, bir daha deneyelim! İpucu: ${q.explanation}"
        }
        if (isCorrect) {
            ttsHelper.speak("Harika, doğru bildin!")
        } else {
            ttsHelper.speak("Neredeyse oldu, bir daha deneyelim!")
        }

        _uiState.value = _uiState.value.copy(
            currentDifficulty = newDiff,
            feedbackMessage = encouragement,
            isLastAnswerCorrect = isCorrect,
            answeredCount = _uiState.value.answeredCount + 1,
            correctCount = _uiState.value.correctCount + if (isCorrect) 1 else 0
        )
    }

    fun nextQuestionOrFinish() {
        if (_uiState.value.answeredCount >= 5) {
            finishLesson()
            return
        }
        val nextQ = engine.pickNextQuestion(allQuestions, askedIds)
        if (nextQ != null) {
            askedIds.add(nextQ.id)
            _uiState.value = _uiState.value.copy(
                currentQuestion = nextQ,
                feedbackMessage = null,
                isLastAnswerCorrect = null
            )
        } else {
            finishLesson()
        }
    }

    private fun finishLesson() {
        val state = _uiState.value
        val accuracy = if (state.answeredCount == 0) 100 else (state.correctCount * 100) / state.answeredCount
        val stars = (state.correctCount * 2).coerceAtLeast(2)
        val elapsedMin = ((System.currentTimeMillis() - startTimeMs) / 60000L).toInt().coerceAtLeast(1)

        viewModelScope.launch {
            profileRepository.addStars(activeProfileId, stars)
            state.currentTopic?.let {
                curriculumRepository.markTopicCompleted(activeProfileId, it.id, state.subject, accuracy)
            }
            reportRepository.logMinutes(activeProfileId, state.subject, elapsedMin)
        }

        _uiState.value = state.copy(
            step = LessonStep.SUMMARY,
            earnedStars = stars
        )
    }
}

@Composable
fun LessonScreen(
    subject: Subject,
    onBack: () -> Unit,
    viewModel: LessonViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    LaunchedEffect(subject) {
        viewModel.loadSubject(subject)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(20.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.adaptiveClickable(onClick = onBack)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Geri")
                }
                Text(subject.displayNameTr, style = MaterialTheme.typography.headlineMedium)
            }
            Text("Seviye: ${state.currentDifficulty.labelTr}", style = MaterialTheme.typography.labelLarge)
        }

        Spacer(modifier = Modifier.height(16.dp))

        when (state.step) {
            LessonStep.TOPIC_EXPLANATION -> {
                val topic = state.currentTopic
                if (topic != null) {
                    MascotGuideBanner(
                        message = topic.mascotTip,
                        onSpeakClick = { viewModel.ttsHelper.speak(topic.ttsSummary, isEnglish = subject == Subject.ENGLISH) }
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text(topic.title, style = MaterialTheme.typography.titleLarge)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(topic.summaryText, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = { viewModel.startQuiz(reviewMode = false) },
                            modifier = Modifier.adaptiveClickable { viewModel.startQuiz(reviewMode = false) }
                        ) {
                            Text("Alıştırmaya Başla ▶")
                        }
                        OutlinedButton(
                            onClick = { viewModel.ttsHelper.speak(topic.ttsSummary, isEnglish = subject == Subject.ENGLISH) },
                            modifier = Modifier.adaptiveClickable {
                                viewModel.ttsHelper.speak(topic.ttsSummary, isEnglish = subject == Subject.ENGLISH)
                            }
                        ) {
                            Text("Sesli Dinle 🔊")
                        }
                    }
                } else {
                    Text("Bu ders için konu yükleniyor...", style = MaterialTheme.typography.bodyLarge)
                }
            }

            LessonStep.QUIZ -> {
                val q = state.currentQuestion
                if (q != null) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(q.questionText, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = { viewModel.ttsHelper.speak(q.ttsText, isEnglish = subject == Subject.ENGLISH) },
                                modifier = Modifier.adaptiveClickable {
                                    viewModel.ttsHelper.speak(q.ttsText, isEnglish = subject == Subject.ENGLISH)
                                }
                            ) {
                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Soruyu Sesli Oku")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))

                    q.options.forEachIndexed { idx, option ->
                        Button(
                            onClick = { if (state.feedbackMessage == null) viewModel.submitAnswer(idx) },
                            enabled = state.feedbackMessage == null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp)
                                .adaptiveClickable(enabled = state.feedbackMessage == null) {
                                    viewModel.submitAnswer(idx)
                                }
                        ) {
                            Text(option, style = MaterialTheme.typography.bodyLarge)
                        }
                    }

                    state.feedbackMessage?.let { msg ->
                        Spacer(modifier = Modifier.height(14.dp))
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = if (state.isLastAnswerCorrect == true)
                                    BilgeColors.MintGreen.copy(alpha = 0.2f)
                                else
                                    BilgeColors.WarmAmber.copy(alpha = 0.22f)
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(msg, style = MaterialTheme.typography.bodyLarge)
                                Spacer(modifier = Modifier.height(12.dp))
                                Button(
                                    onClick = { viewModel.nextQuestionOrFinish() },
                                    modifier = Modifier.adaptiveClickable { viewModel.nextQuestionOrFinish() }
                                ) {
                                    Text("Sonraki Soru ➡")
                                }
                            }
                        }
                    }
                }
            }

            LessonStep.SUMMARY -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = BilgeColors.MintGreen.copy(alpha = 0.16f))
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("🎉 Harika İş Çıkardın!", style = MaterialTheme.typography.headlineMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            "${state.answeredCount} sorudan ${state.correctCount} tanesini doğru yaptın! +${state.earnedStars} ⭐ kazandın!",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { viewModel.startQuiz(reviewMode = true) },
                                modifier = Modifier.adaptiveClickable { viewModel.startQuiz(reviewMode = true) }
                            ) {
                                Text("Tekrar Modu 🔄")
                            }
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier.adaptiveClickable(onClick = onBack)
                            ) {
                                Text("Ana Ekrana Dön")
                            }
                        }
                    }
                }
            }
        }
    }
}
