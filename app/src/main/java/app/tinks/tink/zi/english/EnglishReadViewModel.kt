package app.tinks.tink.zi.english

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

enum class EnglishReadFeedbackKind {
    Listening,
    Hit,
    Wrong,
    Ignored,
    Muted,
}

data class EnglishReadUiState(
    val currentLetter: Char = 'A',
    val showLowercase: Boolean = false,
    val caseMode: EnglishReadCaseMode = EnglishReadCaseMode.MixedSingle,
    val sessionHitCount: Int = 0,
    val masteredCount: Int = 0,
    val isCurrentMastered: Boolean = false,
    val hasMicPermission: Boolean = false,
    val modelState: EnglishVoiceModelState = EnglishVoiceModelState.Checking,
    val isListening: Boolean = false,
    val micLevel: Float = 0f,
    val feedbackKind: EnglishReadFeedbackKind = EnglishReadFeedbackKind.Listening,
    val feedbackMessage: String = "请大声读出这个字母（仅识别英文字母语音）",
) {
    val displayText: String
        get() = when (caseMode) {
            EnglishReadCaseMode.MixedSingle -> if (showLowercase) currentLetter.lowercase() else currentLetter.toString()
            EnglishReadCaseMode.Pair -> "$currentLetter ${currentLetter.lowercase()}"
            EnglishReadCaseMode.Upper -> currentLetter.toString()
            EnglishReadCaseMode.Lower -> currentLetter.lowercase()
        }

    val ipa: String
        get() = EnglishAlphabetCatalog.ipaFor(currentLetter)
}

@HiltViewModel
class EnglishReadViewModel @Inject constructor(
    private val repository: EnglishLettersRepository,
    private val modelProvider: EnglishVoiceModelProvider,
    private val speechEngine: EnglishSpeechEngine,
) : ViewModel() {

    private val random = Random.Default
    private var modelJob: Job? = null
    private var autoNextJob: Job? = null
    private var hitLockedForCurrent = false
    private var userPausedMic = false

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState = _uiState.asStateFlow()

    private val _hitSounds = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val hitSounds = _hitSounds.asSharedFlow()

    init {
        checkOrPrepareModel(autoDownload = false)
    }

    private fun createInitialState(): EnglishReadUiState {
        val snap = repository.snapshot.value
        val letter = pickNextLetter(previous = null, snapshot = snap)
        return EnglishReadUiState(
            currentLetter = letter,
            showLowercase = random.nextBoolean(),
            caseMode = EnglishReadCaseMode.MixedSingle,
            masteredCount = snap.readMasteredCount,
            isCurrentMastered = snap.progressFor(letter).readMastered,
        )
    }

    fun updateMicPermission(granted: Boolean) {
        _uiState.update { it.copy(hasMicPermission = granted) }
        if (granted && _uiState.value.modelState is EnglishVoiceModelState.Ready && !userPausedMic) {
            startListening()
        }
    }

    fun checkOrPrepareModel(autoDownload: Boolean = true) {
        if (modelProvider.isModelReady()) {
            _uiState.update { it.copy(modelState = EnglishVoiceModelState.Ready) }
            if (_uiState.value.hasMicPermission && !userPausedMic) {
                startListening()
            }
            return
        }
        if (!autoDownload) {
            _uiState.update { it.copy(modelState = EnglishVoiceModelState.NotDownloaded) }
            return
        }
        if (modelJob?.isActive == true) return
        modelJob = modelProvider.ensureModelReady().onEach { state ->
            _uiState.update { it.copy(modelState = state) }
            if (state is EnglishVoiceModelState.Ready && _uiState.value.hasMicPermission && !userPausedMic) {
                startListening()
            }
        }.launchIn(viewModelScope)
    }

    fun selectCaseMode(mode: EnglishReadCaseMode) {
        _uiState.update { it.copy(caseMode = mode) }
    }

    fun toggleListening() {
        if (_uiState.value.isListening) {
            userPausedMic = true
            stopListening()
            _uiState.update {
                it.copy(
                    feedbackKind = EnglishReadFeedbackKind.Muted,
                    feedbackMessage = "麦克风已暂停，点击麦克风恢复聆听",
                )
            }
        } else {
            userPausedMic = false
            startListening()
        }
    }

    fun onHostResumed() {
        if (!userPausedMic && _uiState.value.hasMicPermission && _uiState.value.modelState is EnglishVoiceModelState.Ready) {
            startListening()
        }
    }

    fun onHostPaused() {
        stopListening()
    }

    fun nextLetter() {
        autoNextJob?.cancel()
        hitLockedForCurrent = false
        val snap = repository.snapshot.value
        val next = pickNextLetter(previous = _uiState.value.currentLetter, snapshot = snap)
        speechEngine.resetUtterance()
        _uiState.update {
            it.copy(
                currentLetter = next,
                showLowercase = random.nextBoolean(),
                masteredCount = snap.readMasteredCount,
                isCurrentMastered = snap.progressFor(next).readMastered,
                feedbackKind = if (it.isListening) EnglishReadFeedbackKind.Listening else EnglishReadFeedbackKind.Muted,
                feedbackMessage = if (it.isListening) {
                    "请大声读出这个字母（仅识别英文字母语音）"
                } else {
                    "麦克风已暂停，点击麦克风恢复聆听"
                },
            )
        }
    }

    fun skipAndMarkReview() {
        repository.markNeedsReview(_uiState.value.currentLetter)
        nextLetter()
    }

    fun onSpeechRecognized(spokenText: String) {
        if (hitLockedForCurrent) return
        val target = _uiState.value.currentLetter
        when (val result = EnglishLetterVoiceMatcher.evaluate(target, spokenText)) {
            is EnglishVoiceMatchResult.Matched -> {
                hitLockedForCurrent = true
                repository.recordReadHit(target)
                val snap = repository.snapshot.value
                speechEngine.resetUtterance()
                _hitSounds.tryEmit(Unit)
                _uiState.update {
                    it.copy(
                        sessionHitCount = it.sessionHitCount + 1,
                        masteredCount = snap.readMasteredCount,
                        isCurrentMastered = true,
                        feedbackKind = EnglishReadFeedbackKind.Hit,
                        feedbackMessage = "太棒了！读对了字母 $target",
                    )
                }
                autoNextJob?.cancel()
                autoNextJob = viewModelScope.launch {
                    delay(950)
                    nextLetter()
                }
            }

            is EnglishVoiceMatchResult.WrongLetter -> {
                _uiState.update {
                    it.copy(
                        feedbackKind = EnglishReadFeedbackKind.Wrong,
                        feedbackMessage = "听到字母「${result.heardLetter}」，再大声读一次吧",
                    )
                }
            }

            EnglishVoiceMatchResult.Ignored -> {
                _uiState.update {
                    it.copy(
                        feedbackKind = EnglishReadFeedbackKind.Ignored,
                        feedbackMessage = "已过滤非字母语音，请大声读出这个字母",
                    )
                }
            }
        }
    }

    private fun startListening() {
        val files = modelProvider.modelFilesOrNull() ?: return
        if (!_uiState.value.hasMicPermission) return
        _uiState.update {
            it.copy(
                isListening = true,
                feedbackKind = EnglishReadFeedbackKind.Listening,
                feedbackMessage = "正在听你读字母… 仅接收英文字母发音",
            )
        }
        speechEngine.start(
            modelFiles = files,
            onPartialText = { text -> onSpeechRecognized(text) },
            onMicLevel = { level -> _uiState.update { it.copy(micLevel = level) } },
            onError = { err ->
                _uiState.update {
                    it.copy(
                        isListening = false,
                        micLevel = 0f,
                        feedbackKind = EnglishReadFeedbackKind.Muted,
                        feedbackMessage = err,
                    )
                }
            },
        )
    }

    private fun stopListening() {
        speechEngine.stop()
        _uiState.update { it.copy(isListening = false, micLevel = 0f) }
    }

    private fun pickNextLetter(previous: Char?, snapshot: EnglishLettersSnapshot): Char {
        val candidates = ENGLISH_ALPHABET.filter { it != previous }
        val priority = candidates.filter {
            val prog = snapshot.progressFor(it)
            prog.needsReview || !prog.readMastered
        }
        val pool = if (priority.isNotEmpty() && random.nextFloat() < 0.7f) priority else candidates
        return pool.random(random)
    }

    override fun onCleared() {
        autoNextJob?.cancel()
        modelJob?.cancel()
        speechEngine.stop()
    }
}
