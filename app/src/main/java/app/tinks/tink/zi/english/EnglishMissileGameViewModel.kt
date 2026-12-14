package app.tinks.tink.zi.english

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class EnglishGamePhase {
    Lobby,
    Playing,
    Paused,
    Result,
}

enum class EnglishGameSoundEffect {
    MissileLaunch,
    Firework,
    Miss,
    StageClear,
}

enum class EnglishGameFeedbackKind {
    Listening,
    MissileFired,
    Hit,
    Wrong,
    Missed,
    Ignored,
    Muted,
}

data class EnglishFallingTile(
    val letter: Char,
    val displayText: String,
    /** Normalized horizontal center in [0.18f, 0.82f]. */
    val xFraction: Float,
    /** Normalized vertical progress: 0f = top edge, 1f = defense line. */
    val yFraction: Float,
    val locked: Boolean = false,
    val wobbleTime: Float = 0f,
)

data class EnglishMissileTrailDot(
    val x: Float,
    val y: Float,
    val life: Float,
    val maxLife: Float = 0.25f,
)

data class EnglishMissile(
    val startX: Float,
    val startY: Float,
    val targetX: Float,
    val targetY: Float,
    /** 0f at turret muzzle -> 1f at target impact. */
    val progress: Float = 0f,
    val targetLetter: Char,
    val trail: List<EnglishMissileTrailDot> = emptyList(),
) {
    val currentX: Float
        get() {
            val ease = 1f - (1f - progress.coerceIn(0f, 1f)) * (1f - progress.coerceIn(0f, 1f))
            return startX + (targetX - startX) * ease
        }

    val currentY: Float
        get() {
            val ease = 1f - (1f - progress.coerceIn(0f, 1f)) * (1f - progress.coerceIn(0f, 1f))
            return startY + (targetY - startY) * ease
        }
}

data class EnglishFireworkParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val sizeDp: Float,
    val color: Color,
    val life: Float,
    val maxLife: Float,
    val gravity: Float = 0.72f,
)

data class EnglishFloatingText(
    val x: Float,
    val y: Float,
    val text: String,
    val color: Color,
    val life: Float,
    val maxLife: Float = 0.95f,
)

data class EnglishMissileGameUiState(
    val phase: EnglishGamePhase = EnglishGamePhase.Lobby,
    val selectedStage: EnglishGameStage = EnglishGameLevels.stageForNumber(1),
    val highestUnlockedStage: Int = 1,
    val stageStars: Map<Int, Int> = emptyMap(),
    val bestScore: Int = 0,
    val speed: EnglishGameSpeed = EnglishGameSpeed.Slow,
    val caseMode: EnglishGameCaseMode = EnglishGameCaseMode.Mixed,
    val hasMicPermission: Boolean = false,
    val modelState: EnglishVoiceModelState = EnglishVoiceModelState.Checking,
    val isListening: Boolean = false,
    val micLevel: Float = 0f,
    val feedbackBanner: String = "正在听你读字母… 仅接收英文字母语音",
    val feedbackKind: EnglishGameFeedbackKind = EnglishGameFeedbackKind.Listening,
    val totalLettersInStage: Int = ENGLISH_ALPHABET.size,
    val completedCount: Int = 0,
    val hitCount: Int = 0,
    val score: Int = 0,
    val combo: Int = 0,
    val maxCombo: Int = 0,
    val currentTile: EnglishFallingTile? = null,
    val activeMissile: EnglishMissile? = null,
    val turretRecoilTime: Float = 0f,
    val particles: List<EnglishFireworkParticle> = emptyList(),
    val floatingTexts: List<EnglishFloatingText> = emptyList(),
    val shakeTime: Float = 0f,
    val groundFlashTime: Float = 0f,
    val missedLetters: List<Char> = emptyList(),
    val newlyUnlockedStage: EnglishGameStage? = null,
) {
    val accuracyPercent: Int
        get() = if (totalLettersInStage <= 0) 0 else ((hitCount * 100f) / totalLettersInStage).toInt()

    val earnedStars: Int
        get() = when {
            accuracyPercent >= 90 -> 3
            accuracyPercent >= 65 -> 2
            else -> 1
        }

    val canStartGame: Boolean
        get() = hasMicPermission && modelState is EnglishVoiceModelState.Ready
}

@HiltViewModel
class EnglishMissileGameViewModel @Inject constructor(
    private val repository: EnglishLettersRepository,
    private val modelProvider: EnglishVoiceModelProvider,
    private val speechEngine: EnglishSpeechEngine,
) : ViewModel() {

    private val random = Random.Default
    private var stageQueue: List<Char> = emptyList()
    private var nextSpawnDelay: Float = 0f
    private var modelJob: Job? = null

    private val _uiState = MutableStateFlow(initialUiState())
    val uiState = _uiState.asStateFlow()

    private val _soundEffects = MutableSharedFlow<EnglishGameSoundEffect>(extraBufferCapacity = 8)
    val soundEffects = _soundEffects.asSharedFlow()

    init {
        checkOrPrepareModel(autoDownload = false)
    }

    private fun initialUiState(): EnglishMissileGameUiState {
        val snap = repository.snapshot.value
        val initialStage = EnglishGameLevels.stageForNumber(snap.highestUnlockedStage)
        return EnglishMissileGameUiState(
            phase = EnglishGamePhase.Lobby,
            selectedStage = initialStage,
            highestUnlockedStage = snap.highestUnlockedStage,
            stageStars = snap.stageStars,
            bestScore = snap.bestScore,
            speed = snap.gameSpeed,
            caseMode = snap.gameCaseMode,
        )
    }

    fun updateMicPermission(granted: Boolean) {
        _uiState.update { it.copy(hasMicPermission = granted) }
    }

    fun checkOrPrepareModel(autoDownload: Boolean = true) {
        if (modelProvider.isModelReady()) {
            _uiState.update { it.copy(modelState = EnglishVoiceModelState.Ready) }
            return
        }
        if (!autoDownload) {
            _uiState.update { it.copy(modelState = EnglishVoiceModelState.NotDownloaded) }
            return
        }
        if (modelJob?.isActive == true) return
        modelJob = modelProvider.ensureModelReady().onEach { state ->
            _uiState.update { it.copy(modelState = state) }
        }.launchIn(viewModelScope)
    }

    fun selectStage(stageNumber: Int) {
        val clamped = stageNumber.coerceIn(1, _uiState.value.highestUnlockedStage)
        _uiState.update {
            it.copy(selectedStage = EnglishGameLevels.stageForNumber(clamped))
        }
    }

    fun selectSpeed(speed: EnglishGameSpeed) {
        repository.saveGameSpeed(speed)
        _uiState.update { it.copy(speed = speed) }
    }

    fun selectCaseMode(caseMode: EnglishGameCaseMode) {
        repository.saveGameCaseMode(caseMode)
        _uiState.update { it.copy(caseMode = caseMode) }
    }

    fun startGame() {
        val current = _uiState.value
        if (!current.canStartGame) return

        stageQueue = ENGLISH_ALPHABET.shuffled(random)
        nextSpawnDelay = 0f
        _uiState.update {
            it.copy(
                phase = EnglishGamePhase.Playing,
                totalLettersInStage = stageQueue.size,
                completedCount = 0,
                hitCount = 0,
                score = 0,
                combo = 0,
                maxCombo = 0,
                currentTile = null,
                activeMissile = null,
                turretRecoilTime = 0f,
                particles = emptyList(),
                floatingTexts = emptyList(),
                shakeTime = 0f,
                groundFlashTime = 0f,
                missedLetters = emptyList(),
                newlyUnlockedStage = null,
                feedbackBanner = "正在听你读字母… 仅接收英文字母语音",
                feedbackKind = EnglishGameFeedbackKind.Listening,
            )
        }
        spawnNextTile()
        startListening()
    }

    fun startNextStage() {
        val nextNumber = (_uiState.value.selectedStage.number + 1)
            .coerceAtMost(_uiState.value.highestUnlockedStage)
        selectStage(nextNumber)
        startGame()
    }

    fun pauseGame() {
        if (_uiState.value.phase != EnglishGamePhase.Playing) return
        stopListening()
        _uiState.update { it.copy(phase = EnglishGamePhase.Paused) }
    }

    fun resumeGame() {
        if (_uiState.value.phase != EnglishGamePhase.Paused) return
        _uiState.update {
            it.copy(
                phase = EnglishGamePhase.Playing,
                feedbackBanner = "正在听你读字母… 仅接收英文字母语音",
                feedbackKind = EnglishGameFeedbackKind.Listening,
            )
        }
        startListening()
    }

    fun returnToLobby() {
        stopListening()
        _uiState.update {
            it.copy(
                phase = EnglishGamePhase.Lobby,
                currentTile = null,
                activeMissile = null,
                particles = emptyList(),
                floatingTexts = emptyList(),
            )
        }
    }

    fun toggleListening() {
        if (_uiState.value.phase != EnglishGamePhase.Playing) return
        if (_uiState.value.isListening) {
            stopListening()
            _uiState.update {
                it.copy(
                    feedbackBanner = "麦克风已暂停，点击麦克风恢复聆听",
                    feedbackKind = EnglishGameFeedbackKind.Muted,
                )
            }
        } else {
            startListening()
            _uiState.update {
                it.copy(
                    feedbackBanner = "正在听你读字母… 仅接收英文字母语音",
                    feedbackKind = EnglishGameFeedbackKind.Listening,
                )
            }
        }
    }

    fun onSpeechRecognized(spokenText: String) {
        val current = _uiState.value
        if (current.phase != EnglishGamePhase.Playing) return
        val tile = current.currentTile ?: return
        // Ignore input while a missile is already locked onto this tile.
        if (tile.locked || current.activeMissile != null) return

        when (val result = EnglishLetterVoiceMatcher.evaluate(tile.letter, spokenText)) {
            is EnglishVoiceMatchResult.Matched -> {
                fireMissileAt(tile)
            }

            is EnglishVoiceMatchResult.WrongLetter -> {
                _uiState.update {
                    it.copy(
                        currentTile = it.currentTile?.copy(wobbleTime = 0.28f),
                        feedbackBanner = "听到字母「${result.heardLetter}」不对哦，再大声读一次",
                        feedbackKind = EnglishGameFeedbackKind.Wrong,
                    )
                }
            }

            EnglishVoiceMatchResult.Ignored -> {
                _uiState.update {
                    it.copy(
                        feedbackBanner = "已过滤非字母语音 · 仅识别 A-Z 字母",
                        feedbackKind = EnglishGameFeedbackKind.Ignored,
                    )
                }
            }
        }
    }

    private fun fireMissileAt(tile: EnglishFallingTile) {
        speechEngine.resetUtterance()
        _soundEffects.tryEmit(EnglishGameSoundEffect.MissileLaunch)
        val missile = EnglishMissile(
            startX = TURRET_X,
            startY = TURRET_MUZZLE_Y,
            targetX = tile.xFraction,
            targetY = tile.yFraction,
            progress = 0f,
            targetLetter = tile.letter,
        )
        _uiState.update {
            it.copy(
                currentTile = tile.copy(locked = true, wobbleTime = 0f),
                activeMissile = missile,
                turretRecoilTime = 0.16f,
                feedbackBanner = "锁定字母 ${tile.letter}！导弹发射！",
                feedbackKind = EnglishGameFeedbackKind.MissileFired,
            )
        }
    }

    fun tick(dtSeconds: Float) {
        val dt = dtSeconds.coerceIn(0f, 0.05f)
        val current = _uiState.value
        if (current.phase != EnglishGamePhase.Playing) return

        val updatedParticles = current.particles.mapNotNull { p ->
            val nextLife = p.life - dt
            if (nextLife <= 0f) null
            else p.copy(
                x = p.x + p.vx * dt,
                y = p.y + p.vy * dt,
                vy = p.vy + p.gravity * dt,
                life = nextLife,
            )
        }
        val updatedFloats = current.floatingTexts.mapNotNull { f ->
            val nextLife = f.life - dt
            if (nextLife <= 0f) null
            else f.copy(y = f.y - 0.14f * dt, life = nextLife)
        }
        val nextShake = (current.shakeTime - dt).coerceAtLeast(0f)
        val nextGroundFlash = (current.groundFlashTime - dt).coerceAtLeast(0f)
        val nextRecoil = (current.turretRecoilTime - dt).coerceAtLeast(0f)

        // Advance active homing missile
        val missile = current.activeMissile
        if (missile != null) {
            val nextProgress = (missile.progress + dt * MISSILE_FLIGHT_RATE).coerceAtMost(1f)
            val updatedTrail = missile.trail.mapNotNull { dot ->
                val remaining = dot.life - dt
                if (remaining <= 0f) null else dot.copy(life = remaining)
            } + EnglishMissileTrailDot(x = missile.currentX, y = missile.currentY, life = 0.24f)

            val advancedMissile = missile.copy(progress = nextProgress, trail = updatedTrail)
            if (nextProgress >= 1f) {
                detonateMissileOnTarget(
                    missile = advancedMissile,
                    existingParticles = updatedParticles,
                    existingFloats = updatedFloats,
                    shakeTime = nextShake,
                    groundFlashTime = nextGroundFlash,
                    recoilTime = nextRecoil,
                )
                return
            } else {
                _uiState.update {
                    it.copy(
                        activeMissile = advancedMissile,
                        turretRecoilTime = nextRecoil,
                        particles = updatedParticles,
                        floatingTexts = updatedFloats,
                        shakeTime = nextShake,
                        groundFlashTime = nextGroundFlash,
                    )
                }
                return
            }
        }

        val tile = current.currentTile
        if (tile == null) {
            nextSpawnDelay = (nextSpawnDelay - dt).coerceAtLeast(0f)
            _uiState.update {
                it.copy(
                    turretRecoilTime = nextRecoil,
                    particles = updatedParticles,
                    floatingTexts = updatedFloats,
                    shakeTime = nextShake,
                    groundFlashTime = nextGroundFlash,
                )
            }
            if (nextSpawnDelay <= 0f) {
                if (current.completedCount >= current.totalLettersInStage) {
                    finishStage()
                } else {
                    spawnNextTile()
                }
            }
            return
        }

        val nextY = tile.yFraction + current.speed.normalizedVelocityPerSec * dt
        val nextWobble = (tile.wobbleTime - dt).coerceAtLeast(0f)
        if (nextY >= 1.0f) {
            onTileMissed(tile, updatedParticles, updatedFloats)
        } else {
            _uiState.update {
                it.copy(
                    currentTile = tile.copy(yFraction = nextY, wobbleTime = nextWobble),
                    turretRecoilTime = nextRecoil,
                    particles = updatedParticles,
                    floatingTexts = updatedFloats,
                    shakeTime = nextShake,
                    groundFlashTime = nextGroundFlash,
                )
            }
        }
    }

    private fun detonateMissileOnTarget(
        missile: EnglishMissile,
        existingParticles: List<EnglishFireworkParticle>,
        existingFloats: List<EnglishFloatingText>,
        shakeTime: Float,
        groundFlashTime: Float,
        recoilTime: Float,
    ) {
        val current = _uiState.value
        val nextCombo = current.combo + 1
        val nextMaxCombo = maxOf(current.maxCombo, nextCombo)
        val bonus = minOf(nextCombo - 1, 5) * 20
        val points = 100 + bonus
        val nextCompleted = current.completedCount + 1
        val nextHit = current.hitCount + 1

        repository.recordReadHit(missile.targetLetter)
        _soundEffects.tryEmit(EnglishGameSoundEffect.Firework)

        val burst = createFireworkBurst(missile.targetX, missile.targetY)
        val label = if (nextCombo >= 2) "+$points  x$nextCombo!" else "+$points"
        val floatText = EnglishFloatingText(
            x = missile.targetX,
            y = (missile.targetY - 0.03f).coerceAtLeast(0.08f),
            text = label,
            color = if (nextCombo >= 3) Color(0xFFFACC15) else Color(0xFF4ADE80),
            life = 0.95f,
        )

        nextSpawnDelay = 0.34f
        _uiState.update {
            it.copy(
                currentTile = null,
                activeMissile = null,
                completedCount = nextCompleted,
                hitCount = nextHit,
                score = it.score + points,
                combo = nextCombo,
                maxCombo = nextMaxCombo,
                turretRecoilTime = recoilTime,
                particles = existingParticles + burst,
                floatingTexts = existingFloats + floatText,
                shakeTime = maxOf(shakeTime, 0.12f),
                groundFlashTime = groundFlashTime,
                feedbackBanner = "击落字母 ${missile.targetLetter}！+$points 分",
                feedbackKind = EnglishGameFeedbackKind.Hit,
            )
        }
    }

    private fun onTileMissed(
        tile: EnglishFallingTile,
        existingParticles: List<EnglishFireworkParticle>,
        existingFloats: List<EnglishFloatingText>,
    ) {
        val nextCompleted = _uiState.value.completedCount + 1
        val updatedMissed = if (tile.letter in _uiState.value.missedLetters) {
            _uiState.value.missedLetters
        } else {
            _uiState.value.missedLetters + tile.letter
        }
        speechEngine.resetUtterance()
        _soundEffects.tryEmit(EnglishGameSoundEffect.Miss)

        val missText = EnglishFloatingText(
            x = tile.xFraction,
            y = 0.84f,
            text = "${tile.letter} 漏掉了",
            color = Color(0xFFFDA4AF),
            life = 0.95f,
        )
        nextSpawnDelay = 0.48f
        _uiState.update {
            it.copy(
                currentTile = null,
                activeMissile = null,
                completedCount = nextCompleted,
                combo = 0,
                shakeTime = 0.25f,
                groundFlashTime = 0.35f,
                missedLetters = updatedMissed,
                particles = existingParticles,
                floatingTexts = existingFloats + missText,
                feedbackBanner = "「${tile.letter}」掉到地面了，已记入本地待巩固",
                feedbackKind = EnglishGameFeedbackKind.Missed,
            )
        }
    }

    private fun spawnNextTile() {
        val current = _uiState.value
        val index = current.completedCount
        if (index >= stageQueue.size) {
            finishStage()
            return
        }
        val letter = stageQueue[index]
        val display = when (current.caseMode) {
            EnglishGameCaseMode.Upper -> letter.toString()
            EnglishGameCaseMode.Lower -> letter.lowercase()
            EnglishGameCaseMode.Mixed -> if (random.nextBoolean()) letter.toString() else letter.lowercase()
        }
        val xFrac = 0.20f + random.nextFloat() * 0.60f
        speechEngine.resetUtterance()
        _uiState.update {
            it.copy(
                currentTile = EnglishFallingTile(
                    letter = letter,
                    displayText = display,
                    xFraction = xFrac,
                    yFraction = 0.08f,
                ),
                feedbackBanner = if (it.isListening) {
                    "正在听你读字母… 仅接收英文字母语音"
                } else {
                    "麦克风已暂停，点击麦克风恢复聆听"
                },
                feedbackKind = if (it.isListening) {
                    EnglishGameFeedbackKind.Listening
                } else {
                    EnglishGameFeedbackKind.Muted
                },
            )
        }
    }

    private fun finishStage() {
        stopListening()
        val current = _uiState.value
        val prevUnlocked = current.highestUnlockedStage
        val updated = repository.recordGameStageResult(
            stageNumber = current.selectedStage.number,
            score = current.score,
            stars = current.earnedStars,
            missedLetters = current.missedLetters,
        )
        val newlyUnlocked = if (updated.highestUnlockedStage > prevUnlocked) {
            EnglishGameLevels.stageForNumber(updated.highestUnlockedStage)
        } else null

        _soundEffects.tryEmit(EnglishGameSoundEffect.StageClear)
        _uiState.update {
            it.copy(
                phase = EnglishGamePhase.Result,
                currentTile = null,
                activeMissile = null,
                highestUnlockedStage = updated.highestUnlockedStage,
                stageStars = updated.stageStars,
                bestScore = updated.bestScore,
                newlyUnlockedStage = newlyUnlocked,
            )
        }
    }

    private fun startListening() {
        val files = modelProvider.modelFilesOrNull() ?: return
        if (!_uiState.value.hasMicPermission) return
        _uiState.update { it.copy(isListening = true) }
        speechEngine.start(
            modelFiles = files,
            onPartialText = { text -> onSpeechRecognized(text) },
            onMicLevel = { level -> _uiState.update { it.copy(micLevel = level) } },
            onError = { err ->
                _uiState.update {
                    it.copy(
                        isListening = false,
                        micLevel = 0f,
                        feedbackBanner = err,
                        feedbackKind = EnglishGameFeedbackKind.Muted,
                    )
                }
            },
        )
    }

    private fun stopListening() {
        speechEngine.stop()
        _uiState.update { it.copy(isListening = false, micLevel = 0f) }
    }

    private fun createFireworkBurst(cx: Float, cy: Float): List<EnglishFireworkParticle> {
        val palette = listOf(
            Color(0xFFFACC15),
            Color(0xFF38BDF8),
            Color(0xFFF97316),
            Color(0xFF22C55E),
            Color(0xFFF43F5E),
            Color(0xFFFFFFFF),
        )
        val count = 28
        return List(count) { i ->
            val angle = (2.0 * PI * i / count) + random.nextDouble(-0.18, 0.18)
            val speed = 0.22f + random.nextFloat() * 0.42f
            val life = 0.48f + random.nextFloat() * 0.34f
            EnglishFireworkParticle(
                x = cx,
                y = cy,
                vx = (cos(angle) * speed).toFloat(),
                vy = (sin(angle) * speed - 0.14).toFloat(),
                sizeDp = 4f + (i % 3) * 2f,
                color = palette[i % palette.size],
                life = life,
                maxLife = life,
            )
        }
    }

    override fun onCleared() {
        modelJob?.cancel()
        speechEngine.stop()
    }

    internal companion object {
        const val TURRET_X = 0.5f
        const val TURRET_MUZZLE_Y = 0.90f
        const val MISSILE_FLIGHT_RATE = 3.8f
    }
}
