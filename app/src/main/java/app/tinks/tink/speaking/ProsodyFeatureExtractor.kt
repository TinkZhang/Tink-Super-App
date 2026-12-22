package app.tinks.tink.speaking

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.ln
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sqrt

data class TrimmedAudioResult(
    val samples: FloatArray,
    val trimStartMs: Double,
    val trimEndMs: Double,
    val originalDurationMs: Double,
)

object ProsodyFeatureExtractor {
    const val SAMPLE_RATE: Double = 16_000.0
    const val FRAME_HOP_SAMPLES: Int = 160      // 10 ms
    const val ENERGY_WINDOW_SAMPLES: Int = 480  // 30 ms
    const val PITCH_WINDOW_SAMPLES: Int = 640   // 40 ms
    const val MIN_F0_HZ: Double = 70.0
    const val MAX_F0_HZ: Double = 420.0
    private const val YIN_THRESHOLD: Float = 0.20f

    fun resampleTo16k(samples: FloatArray, sourceSampleRate: Double): FloatArray {
        if (samples.isEmpty()) return samples
        if (abs(sourceSampleRate - SAMPLE_RATE) < 1.0) return samples
        val ratio = sourceSampleRate / SAMPLE_RATE
        val outCount = max(1, floor(samples.size / ratio).toInt())
        val out = FloatArray(outCount)
        val maxIndex = samples.size - 1
        for (i in 0 until outCount) {
            val pos = i * ratio
            val lo = min(maxIndex, floor(pos).toInt())
            val hi = min(maxIndex, lo + 1)
            val frac = (pos - lo).toFloat()
            out[i] = samples[lo] * (1f - frac) + samples[hi] * frac
        }
        return out
    }

    fun highPassFilter70Hz(input: FloatArray): FloatArray {
        if (input.size <= 1) return input
        val rc = 1.0 / (2.0 * PI * 70.0)
        val dt = 1.0 / SAMPLE_RATE
        val alpha = (rc / (rc + dt)).toFloat()
        val out = FloatArray(input.size)
        out[0] = input[0]
        for (i in 1 until input.size) {
            out[i] = alpha * (out[i - 1] + input[i] - input[i - 1])
        }
        return out
    }

    fun computeShortTimeRMS(samples: FloatArray): FloatArray {
        if (samples.size < FRAME_HOP_SAMPLES) return FloatArray(0)
        if (samples.size < ENERGY_WINDOW_SAMPLES) {
            var sumSq = 0.0
            for (v in samples) sumSq += (v * v).toDouble()
            return floatArrayOf(sqrt(sumSq / samples.size).toFloat())
        }
        val frameCount = max(1, (samples.size - ENERGY_WINDOW_SAMPLES) / FRAME_HOP_SAMPLES + 1)
        val out = FloatArray(frameCount)
        for (idx in 0 until frameCount) {
            val offset = idx * FRAME_HOP_SAMPLES
            val len = min(ENERGY_WINDOW_SAMPLES, samples.size - offset)
            var sumSq = 0.0
            for (j in 0 until len) {
                val s = samples[offset + j]
                sumSq += (s * s).toDouble()
            }
            out[idx] = sqrt(sumSq / max(1, len)).toFloat()
        }
        return out
    }

    fun preprocessAndTrim(rawSamples: FloatArray): TrimmedAudioResult {
        val originalMs = rawSamples.size / SAMPLE_RATE * 1000.0
        if (rawSamples.size < PITCH_WINDOW_SAMPLES) {
            return TrimmedAudioResult(rawSamples, 0.0, originalMs, originalMs)
        }
        val filtered = highPassFilter70Hz(rawSamples)
        val rmsFrames = computeShortTimeRMS(filtered)
        if (rmsFrames.isEmpty()) {
            return TrimmedAudioResult(filtered, 0.0, originalMs, originalMs)
        }

        val dbFrames = DoubleArray(rmsFrames.size) { i ->
            20.0 * log10(max(rmsFrames[i].toDouble(), 1e-6))
        }
        val sorted = dbFrames.sortedArray()
        val noiseFloor = sorted[max(0, (sorted.size * 0.10).toInt())]
        val peakDb = sorted.lastOrNull() ?: noiseFloor
        val thresholdDb = max(noiseFloor + 10.0, peakDb - 30.0)

        var firstActive = 0
        var lastActive = dbFrames.size - 1
        if (peakDb - noiseFloor > 6.0) {
            val first = dbFrames.indexOfFirst { it >= thresholdDb }
            if (first >= 0) firstActive = max(0, first - 5)
            val last = dbFrames.indexOfLast { it >= thresholdDb }
            if (last >= 0) lastActive = min(dbFrames.size - 1, last + 6)
        }
        if (lastActive <= firstActive) {
            return TrimmedAudioResult(filtered, 0.0, originalMs, originalMs)
        }

        val startSample = min(filtered.size - 1, firstActive * FRAME_HOP_SAMPLES)
        val endSample = min(filtered.size, (lastActive + 1) * FRAME_HOP_SAMPLES + ENERGY_WINDOW_SAMPLES)
        if (endSample - startSample < PITCH_WINDOW_SAMPLES) {
            return TrimmedAudioResult(filtered, 0.0, originalMs, originalMs)
        }
        val slice = filtered.copyOfRange(startSample, endSample)
        val startMs = startSample / SAMPLE_RATE * 1000.0
        val endMs = endSample / SAMPLE_RATE * 1000.0
        return TrimmedAudioResult(slice, startMs, endMs, originalMs)
    }

    fun extractRawF0Frames(samples: FloatArray, rmsFrames: FloatArray): Array<Double?> {
        val frameCount = rmsFrames.size
        if (frameCount == 0 || samples.size < PITCH_WINDOW_SAMPLES) {
            return arrayOfNulls(frameCount)
        }
        val minLag = floor(SAMPLE_RATE / MAX_F0_HZ).toInt()
        val maxLag = ceil(SAMPLE_RATE / MIN_F0_HZ).toInt()
        val integrationLen = PITCH_WINDOW_SAMPLES - maxLag

        val dbFrames = DoubleArray(frameCount) { i -> 20.0 * log10(max(rmsFrames[i].toDouble(), 1e-6)) }
        val peakDb = dbFrames.maxOrNull() ?: -60.0
        val silenceGateDb = peakDb - 34.0

        val rawF0 = arrayOfNulls<Double>(frameCount)
        val cmndf = FloatArray(maxLag + 1)

        for (frameIdx in 0 until frameCount) {
            if (dbFrames[frameIdx] < silenceGateDb) continue
            val offset = frameIdx * FRAME_HOP_SAMPLES
            if (offset + PITCH_WINDOW_SAMPLES > samples.size) continue

            var energy0 = 0f
            for (k in 0 until integrationLen) {
                val v = samples[offset + k]
                energy0 += v * v
            }
            if (energy0 < 1e-7f) continue

            var runningEnergyTau = energy0
            var runningDiffSum = 0f
            cmndf[0] = 1f

            for (tau in 1..maxLag) {
                val leaving = samples[offset + tau - 1]
                val entering = samples[offset + tau - 1 + integrationLen]
                runningEnergyTau += entering * entering - leaving * leaving

                var autocorr = 0f
                val lagBase = offset + tau
                for (k in 0 until integrationLen) {
                    autocorr += samples[offset + k] * samples[lagBase + k]
                }
                val d = max(0f, energy0 + runningEnergyTau - 2f * autocorr)
                runningDiffSum += d
                cmndf[tau] = if (runningDiffSum > 1e-9f) (d * tau) / runningDiffSum else 1f
            }

            var bestTau: Int? = null
            var tau = minLag
            while (tau <= maxLag) {
                if (cmndf[tau] < YIN_THRESHOLD) {
                    while (tau + 1 <= maxLag && cmndf[tau + 1] < cmndf[tau]) {
                        tau++
                    }
                    bestTau = tau
                    break
                }
                tau++
            }

            if (bestTau == null) {
                var minVal = 1f
                var minIdx = minLag
                for (t in minLag..maxLag) {
                    if (cmndf[t] < minVal) {
                        minVal = cmndf[t]
                        minIdx = t
                    }
                }
                if (minVal < 0.34f) bestTau = minIdx
            }

            if (bestTau != null) {
                val refinedLag = if (bestTau > minLag && bestTau < maxLag) {
                    val s0 = cmndf[bestTau - 1].toDouble()
                    val s1 = cmndf[bestTau].toDouble()
                    val s2 = cmndf[bestTau + 1].toDouble()
                    val denom = 2.0 * (2.0 * s1 - s2 - s0)
                    if (abs(denom) > 1e-9) {
                        val delta = ((s2 - s0) / denom).coerceIn(-0.5, 0.5)
                        bestTau + delta
                    } else {
                        bestTau.toDouble()
                    }
                } else {
                    bestTau.toDouble()
                }
                val hz = SAMPLE_RATE / refinedLag
                if (hz in MIN_F0_HZ..MAX_F0_HZ) {
                    rawF0[frameIdx] = hz
                }
            }
        }

        return medianFilterVoicedF0(rawF0, window = 5)
    }

    private fun medianFilterVoicedF0(frames: Array<Double?>, window: Int): Array<Double?> {
        if (frames.size < window) return frames
        val half = window / 2
        val out = frames.copyOf()
        for (i in frames.indices) {
            if (frames[i] == null) continue
            val lo = max(0, i - half)
            val hi = min(frames.size - 1, i + half)
            val neighbors = (lo..hi).mapNotNull { frames[it] }.sorted()
            if (neighbors.size >= 2) {
                out[i] = neighbors[neighbors.size / 2]
            }
        }
        return out
    }

    fun buildFingerprint(
        rawSamples16k: FloatArray,
        rawWordTimings: List<WordTiming> = emptyList(),
        expectedScript: String = "",
    ): TargetProsodyFingerprint {
        val trimmed = preprocessAndTrim(rawSamples16k)
        val samples = trimmed.samples
        val trimmedDurationMs = max(60.0, samples.size / SAMPLE_RATE * 1000.0)

        val rmsFrames = computeShortTimeRMS(samples)
        val f0Frames = extractRawF0Frames(samples, rmsFrames)

        val voicedHz = f0Frames.filterNotNull().sorted()
        val medianF0 = if (voicedHz.isEmpty()) 130.0 else voicedHz[voicedHz.size / 2]

        var semitones: Array<Double?> = Array(f0Frames.size) { i ->
            val hz = f0Frames[i]
            if (hz != null && hz > 0.0) {
                (12.0 * (ln(hz / medianF0) / ln(2.0))).coerceIn(-18.0, 18.0)
            } else {
                null
            }
        }
        semitones = bridgeShortUnvoicedGaps(semitones, maxGapFrames = 9)
        semitones = smoothContiguousSemitones(semitones)

        val rawDb = DoubleArray(rmsFrames.size) { i -> 20.0 * log10(max(rmsFrames[i].toDouble(), 1e-6)) }
        val voicedDbs = rawDb.indices.mapNotNull { idx -> if (semitones.getOrNull(idx) != null) rawDb[idx] else null }.sorted()
        val refDb = if (voicedDbs.isNotEmpty()) {
            voicedDbs[voicedDbs.size / 2]
        } else {
            val allSorted = rawDb.sortedArray()
            if (allSorted.isEmpty()) -30.0 else allSorted[allSorted.size / 2]
        }
        val relEnergyDb = rawDb.map { (it - refDb).coerceIn(-30.0, 18.0) }

        val validSt = semitones.filterNotNull()
        val pitchStd = standardDeviation(validSt)
        val terminalSlope = computeTerminalSlope(semitones, frameHopMs = 10.0)

        val alignedWords = resolveWordTimings(
            rawWordTimings = rawWordTimings,
            trimStartMs = trimmed.trimStartMs,
            trimmedDurationMs = trimmedDurationMs,
            expectedScript = expectedScript,
        )
        val semitoneList = semitones.toList()
        val wordProfiles = computeWordProfiles(
            words = alignedWords,
            semitones = semitoneList,
            relEnergyDb = relEnergyDb,
        )

        val contour64 = resampleSeriesTo64(semitoneList)
        val energy64 = resampleDenseTo64(relEnergyDb.ifEmpty { listOf(0.0) })

        return TargetProsodyFingerprint(
            frameHopMs = 10.0,
            trimmedDurationMs = trimmedDurationMs,
            medianF0Hz = medianF0,
            pitchStdSemitones = pitchStd,
            terminalSlopeSemitonesPerSec = terminalSlope,
            contour64 = contour64,
            energyContour64 = energy64,
            semitoneFrames = semitoneList,
            energyDbFrames = relEnergyDb,
            words = wordProfiles,
        )
    }

    private fun bridgeShortUnvoicedGaps(input: Array<Double?>, maxGapFrames: Int): Array<Double?> {
        val out = input.copyOf()
        var i = 0
        while (i < out.size) {
            if (out[i] == null) {
                val gapStart = i
                while (i < out.size && out[i] == null) i++
                val gapLen = i - gapStart
                if (gapStart > 0 && i < out.size && gapLen <= maxGapFrames) {
                    val left = out[gapStart - 1]
                    val right = out[i]
                    if (left != null && right != null) {
                        for (k in 0 until gapLen) {
                            val t = (k + 1).toDouble() / (gapLen + 1).toDouble()
                            out[gapStart + k] = left + t * (right - left)
                        }
                    }
                }
            } else {
                i++
            }
        }
        return out
    }

    private fun smoothContiguousSemitones(input: Array<Double?>): Array<Double?> {
        if (input.size < 3) return input
        val out = input.copyOf()
        for (i in 1 until input.size - 1) {
            val prev = input[i - 1]
            val curr = input[i]
            val next = input[i + 1]
            if (prev != null && curr != null && next != null) {
                out[i] = 0.25 * prev + 0.50 * curr + 0.25 * next
            }
        }
        return out
    }

    private fun standardDeviation(values: List<Double>): Double {
        if (values.size <= 1) return 0.0
        val mean = values.sum() / values.size
        val variance = values.sumOf { (it - mean) * (it - mean) } / values.size
        return sqrt(variance)
    }

    private fun computeTerminalSlope(semitones: Array<Double?>, frameHopMs: Double): Double {
        val voicedPoints = semitones.mapIndexedNotNull { idx, v ->
            v?.let { (idx * frameHopMs / 1000.0) to it }
        }
        val lastTime = voicedPoints.lastOrNull()?.first ?: return 0.0
        val tail = voicedPoints.filter { it.first >= lastTime - 0.26 }
        return linearSlope(tail)
    }

    internal fun linearSlope(points: List<Pair<Double, Double>>): Double {
        if (points.size < 2) return 0.0
        val n = points.size.toDouble()
        val meanX = points.sumOf { it.first } / n
        val meanY = points.sumOf { it.second } / n
        var num = 0.0
        var den = 0.0
        for ((x, y) in points) {
            num += (x - meanX) * (y - meanY)
            den += (x - meanX) * (x - meanX)
        }
        return if (den > 1e-9) num / den else 0.0
    }

    private fun resolveWordTimings(
        rawWordTimings: List<WordTiming>,
        trimStartMs: Double,
        trimmedDurationMs: Double,
        expectedScript: String,
    ): List<WordTiming> {
        if (rawWordTimings.isNotEmpty()) {
            val firstRaw = rawWordTimings.first().startMs
            val lastRaw = rawWordTimings.last().endMs
            val shift = if (firstRaw >= trimStartMs * 0.6 && lastRaw > trimmedDurationMs * 0.9) trimStartMs else 0.0
            return rawWordTimings.map { item ->
                val s = (item.startMs - shift).coerceIn(0.0, max(0.0, trimmedDurationMs - 20.0))
                val e = (item.endMs - shift).coerceIn(s + 20.0, max(s + 20.0, trimmedDurationMs))
                WordTiming(word = item.word, startMs = s, endMs = e, confidence = item.confidence)
            }
        }
        val tokens = ProsodyTextNormalizer.tokenizeScript(expectedScript)
        if (tokens.isEmpty()) return emptyList()
        val weights = tokens.map { token ->
            val syl = ProsodyTextNormalizer.estimatedSyllableCount(token).toDouble()
            val boost = if (ProsodyTextNormalizer.isContentWord(token)) 1.25 else 0.78
            syl * boost
        }
        val totalWeight = max(1e-6, weights.sum())
        var cursor = 0.0
        return tokens.mapIndexed { idx, token ->
            val dur = trimmedDurationMs * (weights[idx] / totalWeight)
            val end = if (idx == tokens.lastIndex) trimmedDurationMs else min(trimmedDurationMs, cursor + dur)
            val wt = WordTiming(word = token, startMs = cursor, endMs = max(cursor + 20.0, end), confidence = 0.6)
            cursor = end
            wt
        }
    }

    private fun computeWordProfiles(
        words: List<WordTiming>,
        semitones: List<Double?>,
        relEnergyDb: List<Double>,
    ): List<WordProsodyProfile> {
        if (words.isEmpty()) return emptyList()
        val totalSpokenDuration = max(40.0, words.sumOf { it.durationMs })

        data class RawCue(
            val durationPerSylMs: Double,
            val energyPeakDb: Double,
            val pitchExcursion: Double,
            val meanSt: Double,
            val slope: Double,
            val movement: PitchMovement,
            val pauseAfterMs: Double,
        )

        val maxFrameIdx = max(0, relEnergyDb.size - 1)
        val rawCues = words.mapIndexed { idx, w ->
            val fStart = floor(w.startMs / 10.0).toInt().coerceIn(0, maxFrameIdx)
            val fEnd = ceil(w.endMs / 10.0).toInt().coerceIn(fStart, maxFrameIdx)

            val energySlice = if (relEnergyDb.isEmpty()) listOf(0.0) else relEnergyDb.subList(fStart, fEnd + 1)
            val sortedE = energySlice.sorted()
            val energyPeak = if (sortedE.isEmpty()) 0.0 else sortedE[min(sortedE.lastIndex, (sortedE.size * 0.80).toInt())]

            val stPoints = mutableListOf<Pair<Double, Double>>()
            if (semitones.isNotEmpty()) {
                val sEnd = min(semitones.lastIndex, fEnd)
                for (f in fStart..sEnd) {
                    val st = semitones[f]
                    if (st != null) stPoints += ((f - fStart) * 0.01) to st
                }
            }
            val meanSt = if (stPoints.isEmpty()) 0.0 else stPoints.sumOf { it.second } / stPoints.size
            val maxAbsSt = stPoints.maxOfOrNull { abs(it.second) } ?: 0.0
            val minSt = stPoints.minOfOrNull { it.second } ?: 0.0
            val maxSt = stPoints.maxOfOrNull { it.second } ?: 0.0
            val pitchExcursion = max(maxAbsSt, maxSt - minSt)
            val slope = linearSlope(stPoints)

            val movement = when {
                (maxSt - minSt) >= 2.2 && stPoints.size >= 4 -> when {
                    slope > 4.5 -> PitchMovement.RISING
                    slope < -4.5 -> PitchMovement.FALLING
                    else -> PitchMovement.PEAK
                }
                slope > 5.0 -> PitchMovement.RISING
                slope < -5.0 -> PitchMovement.FALLING
                else -> PitchMovement.FLAT
            }

            val pauseAfter = if (idx < words.lastIndex) {
                val nextStart = words[idx + 1].startMs
                val timestampGap = max(0.0, nextStart - w.endMs)
                val bStart = (w.endMs / 10.0).roundToInt().coerceIn(0, relEnergyDb.size)
                val bEnd = (nextStart / 10.0).roundToInt().coerceIn(bStart, relEnergyDb.size)
                var silentFrames = 0
                for (f in bStart until bEnd) {
                    if (relEnergyDb[f] < -11.0) silentFrames++
                }
                max(timestampGap, silentFrames * 10.0)
            } else {
                0.0
            }

            val sylCount = ProsodyTextNormalizer.estimatedSyllableCount(w.word).toDouble()
            RawCue(
                durationPerSylMs = w.durationMs / sylCount,
                energyPeakDb = energyPeak,
                pitchExcursion = pitchExcursion,
                meanSt = meanSt,
                slope = slope,
                movement = movement,
                pauseAfterMs = pauseAfter,
            )
        }

        val maxDurSyl = max(80.0, rawCues.maxOfOrNull { it.durationPerSylMs } ?: 200.0)
        val minE = rawCues.minOfOrNull { it.energyPeakDb } ?: -12.0
        val maxE = max(minE + 3.0, rawCues.maxOfOrNull { it.energyPeakDb } ?: 6.0)
        val maxP = max(1.5, rawCues.maxOfOrNull { it.pitchExcursion } ?: 4.0)

        return words.zip(rawCues) { w, cue ->
            val normE = ((cue.energyPeakDb - minE) / (maxE - minE)).coerceIn(0.0, 1.0)
            val normD = (cue.durationPerSylMs / maxDurSyl).coerceIn(0.0, 1.0)
            val normP = (cue.pitchExcursion / maxP).coerceIn(0.0, 1.0)
            val prominence = 0.40 * normE + 0.35 * normD + 0.25 * normP

            WordProsodyProfile(
                word = w.word,
                normalizedWord = w.normalizedWord,
                startMs = w.startMs,
                endMs = w.endMs,
                relativeDuration = w.durationMs / totalSpokenDuration,
                prominence = prominence,
                meanSemitone = cue.meanSt,
                pitchSlope = cue.slope,
                pitchMovement = cue.movement,
                pauseAfterMs = cue.pauseAfterMs,
                isContentWord = ProsodyTextNormalizer.isContentWord(w.word),
            )
        }
    }

    fun resampleSeriesTo64(semitones: List<Double?>, count: Int = 64): List<Double> {
        if (semitones.isEmpty()) return List(count) { 0.0 }
        val filled = DoubleArray(semitones.size)
        var lastVal = semitones.firstNotNullOfOrNull { it } ?: 0.0
        for (i in semitones.indices) {
            val v = semitones[i]
            if (v != null) {
                filled[i] = v
                lastVal = v
            } else {
                filled[i] = lastVal
            }
        }
        var idx = 0
        while (idx < semitones.size) {
            if (semitones[idx] == null) {
                val start = idx
                while (idx < semitones.size && semitones[idx] == null) idx++
                if (start > 0 && idx < semitones.size) {
                    val l = filled[start - 1]
                    val r = filled[idx]
                    val len = idx - start
                    for (k in 0 until len) {
                        val t = (k + 1).toDouble() / (len + 1).toDouble()
                        filled[start + k] = l + t * (r - l)
                    }
                }
            } else {
                idx++
            }
        }
        return resampleDenseTo64(filled.toList(), count)
    }

    fun resampleDenseTo64(values: List<Double>, count: Int = 64): List<Double> {
        if (values.isEmpty()) return List(count) { 0.0 }
        if (values.size == 1) return List(count) { values[0] }
        val maxIdx = (values.size - 1).toDouble()
        return List(count) { i ->
            val pos = i.toDouble() / max(1, count - 1).toDouble() * maxIdx
            val lo = floor(pos).toInt()
            val hi = min(values.lastIndex, lo + 1)
            val frac = pos - lo
            values[lo] * (1.0 - frac) + values[hi] * frac
        }
    }
}
