package app.tinks.tink.zi.english

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.random.Random

enum class EnglishWriteResultState {
    Idle,
    Recognizing,
    Correct,
    Wrong,
    NoMatch,
    Failed,
}

data class EnglishWriteUiState(
    val targetLetter: Char = 'A',
    val caseMode: EnglishWriteCaseMode = EnglishWriteCaseMode.AnyCase,
    val showPeekHint: Boolean = false,
    val strokes: List<List<EnglishInkPoint>> = emptyList(),
    val isDrawing: Boolean = false,
    val modelState: EnglishInkModelState = EnglishInkModelState.Loading,
    val resultState: EnglishWriteResultState = EnglishWriteResultState.Idle,
    val recognizedCandidates: List<String> = emptyList(),
    val sessionHitCount: Int = 0,
    val masteredCount: Int = 0,
    val feedbackText: String = "听发音后，在四线三格中写出这个字母",
) {
    val peekGlyph: String
        get() = when (caseMode) {
            EnglishWriteCaseMode.Lower -> targetLetter.lowercase()
            EnglishWriteCaseMode.Upper, EnglishWriteCaseMode.AnyCase -> targetLetter.toString()
        }

    val promptTitle: String
        get() = when (caseMode) {
            EnglishWriteCaseMode.AnyCase -> "请写出听到的字母（大小写均可）"
            EnglishWriteCaseMode.Upper -> "请写出听到的【大写】字母"
            EnglishWriteCaseMode.Lower -> "请写出听到的【小写】字母"
        }
}

@HiltViewModel
class EnglishWriteViewModel @Inject constructor(
    private val repository: EnglishLettersRepository,
    private val inkRecognizer: EnglishInkRecognizer,
) : ViewModel() {

    private val random = Random.Default
    private var modelJob: Job? = null
    private var recognizeJob: Job? = null
    private var autoNextJob: Job? = null

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState = _uiState.asStateFlow()

    private val _speakEvents = MutableSharedFlow<Pair<Char, EnglishWriteCaseMode>>(extraBufferCapacity = 4)
    val speakEvents = _speakEvents.asSharedFlow()

    private val _hitSounds = MutableSharedFlow<Unit>(extraBufferCapacity = 4)
    val hitSounds = _hitSounds.asSharedFlow()

    init {
        prepareModel()
    }

    private fun createInitialState(): EnglishWriteUiState {
        val snap = repository.snapshot.value
        val letter = pickNextLetter(previous = null, snapshot = snap)
        return EnglishWriteUiState(
            targetLetter = letter,
            caseMode = EnglishWriteCaseMode.AnyCase,
            masteredCount = snap.writeMasteredCount,
        )
    }

    fun prepareModel() {
        if (modelJob?.isActive == true) return
        modelJob = viewModelScope.launch {
            _uiState.update { it.copy(modelState = EnglishInkModelState.Loading) }
            try {
                inkRecognizer.ensureModelReady()
                _uiState.update { it.copy(modelState = EnglishInkModelState.Ready) }
                if (_uiState.value.strokes.isNotEmpty()) {
                    recognize()
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update { it.copy(modelState = EnglishInkModelState.Failed) }
            }
        }
    }

    fun speakCurrent() {
        val current = _uiState.value
        _speakEvents.tryEmit(current.targetLetter to current.caseMode)
    }

    fun selectCaseMode(mode: EnglishWriteCaseMode) {
        if (_uiState.value.caseMode == mode) return
        _uiState.update { it.copy(caseMode = mode) }
        speakCurrent()
        if (_uiState.value.strokes.isNotEmpty() && _uiState.value.resultState != EnglishWriteResultState.Correct) {
            recognize()
        }
    }

    fun togglePeekHint() {
        _uiState.update { it.copy(showPeekHint = !it.showPeekHint) }
    }

    fun beginStroke() {
        if (_uiState.value.resultState == EnglishWriteResultState.Correct) return
        recognizeJob?.cancel()
        _uiState.update {
            it.copy(
                isDrawing = true,
                resultState = EnglishWriteResultState.Idle,
                recognizedCandidates = emptyList(),
            )
        }
    }

    fun finishStroke(points: List<EnglishInkPoint>) {
        if (!_uiState.value.isDrawing) return
        _uiState.update {
            it.copy(
                strokes = if (points.isEmpty()) it.strokes else it.strokes + listOf(points),
                isDrawing = false,
            )
        }
        recognize()
    }

    fun undo() {
        if (_uiState.value.isDrawing || _uiState.value.resultState == EnglishWriteResultState.Correct) return
        _uiState.update {
            it.copy(
                strokes = it.strokes.dropLast(1),
                recognizedCandidates = emptyList(),
                resultState = EnglishWriteResultState.Idle,
                feedbackText = "听发音后，在四线三格中写出这个字母",
            )
        }
        recognize()
    }

    fun clear() {
        recognizeJob?.cancel()
        autoNextJob?.cancel()
        _uiState.update {
            it.copy(
                strokes = emptyList(),
                recognizedCandidates = emptyList(),
                resultState = EnglishWriteResultState.Idle,
                feedbackText = "听发音后，在四线三格中写出这个字母",
            )
        }
    }

    fun nextLetter() {
        recognizeJob?.cancel()
        autoNextJob?.cancel()
        val snap = repository.snapshot.value
        val next = pickNextLetter(previous = _uiState.value.targetLetter, snapshot = snap)
        val mode = _uiState.value.caseMode
        _uiState.update {
            it.copy(
                targetLetter = next,
                showPeekHint = false,
                strokes = emptyList(),
                isDrawing = false,
                recognizedCandidates = emptyList(),
                resultState = EnglishWriteResultState.Idle,
                masteredCount = snap.writeMasteredCount,
                feedbackText = "已切换新字母，请先听发音再书写",
            )
        }
        _speakEvents.tryEmit(next to mode)
    }

    fun skipAndMarkReview() {
        repository.markNeedsReview(_uiState.value.targetLetter)
        nextLetter()
    }

    fun recognize() {
        recognizeJob?.cancel()
        val snapshot = _uiState.value
        if (snapshot.modelState != EnglishInkModelState.Ready ||
            snapshot.strokes.isEmpty() ||
            snapshot.isDrawing ||
            snapshot.resultState == EnglishWriteResultState.Correct
        ) {
            return
        }

        recognizeJob = viewModelScope.launch {
            delay(500)
            _uiState.update {
                it.copy(
                    resultState = EnglishWriteResultState.Recognizing,
                    feedbackText = "正在离线识别你的手写字母…",
                )
            }
            try {
                val raw = inkRecognizer.recognize(snapshot.strokes)
                val candidates = filterEnglishInkCandidates(raw, snapshot.caseMode)
                if (candidates.isEmpty()) {
                    _uiState.update {
                        it.copy(
                            recognizedCandidates = emptyList(),
                            resultState = EnglishWriteResultState.NoMatch,
                            feedbackText = "没认出这个字母，可以补写一笔或清空重写",
                        )
                    }
                    return@launch
                }

                val matched = doesEnglishInkMatch(snapshot.targetLetter, candidates, snapshot.caseMode)
                if (matched) {
                    repository.recordWriteHit(snapshot.targetLetter)
                    val updatedSnap = repository.snapshot.value
                    _hitSounds.tryEmit(Unit)
                    _uiState.update {
                        it.copy(
                            recognizedCandidates = candidates,
                            resultState = EnglishWriteResultState.Correct,
                            sessionHitCount = it.sessionHitCount + 1,
                            masteredCount = updatedSnap.writeMasteredCount,
                            feedbackText = "写对了！字母 ${snapshot.targetLetter}",
                        )
                    }
                    autoNextJob?.cancel()
                    autoNextJob = viewModelScope.launch {
                        delay(1200)
                        nextLetter()
                    }
                } else {
                    val topGuess = candidates.first()
                    _uiState.update {
                        it.copy(
                            recognizedCandidates = candidates,
                            resultState = EnglishWriteResultState.Wrong,
                            feedbackText = "识别为「$topGuess」，可以补写或清空再试一次",
                        )
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                _uiState.update {
                    it.copy(
                        resultState = EnglishWriteResultState.Failed,
                        feedbackText = "手写识别失败，请点击重试",
                    )
                }
            }
        }
    }

    private fun pickNextLetter(previous: Char?, snapshot: EnglishLettersSnapshot): Char {
        val candidates = ENGLISH_ALPHABET.filter { it != previous }
        val priority = candidates.filter {
            val prog = snapshot.progressFor(it)
            prog.needsReview || !prog.writeMastered
        }
        val pool = if (priority.isNotEmpty() && random.nextFloat() < 0.7f) priority else candidates
        return pool.random(random)
    }

    override fun onCleared() {
        modelJob?.cancel()
        recognizeJob?.cancel()
        autoNextJob?.cancel()
    }
}
