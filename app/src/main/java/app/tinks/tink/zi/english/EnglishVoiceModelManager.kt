package app.tinks.tink.zi.english

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class EnglishVoiceModelFiles(
    val encoderPath: String,
    val decoderPath: String,
    val joinerPath: String,
    val tokensPath: String,
    val hotwordsPath: String? = null,
)

interface EnglishVoiceModelProvider {
    fun isModelReady(): Boolean
    fun modelFilesOrNull(): EnglishVoiceModelFiles?
    fun ensureModelReady(): Flow<EnglishVoiceModelState>
}

@Singleton
class EnglishVoiceModelManager @Inject constructor(
    @ApplicationContext private val context: Context,
) : EnglishVoiceModelProvider {

    private data class ModelArtifact(
        val fileName: String,
        val expectedMinBytes: Long,
        val approxBytes: Long,
    )

    // csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17 (INT8, ~42 MB total)
    private val artifacts = listOf(
        ModelArtifact("encoder-epoch-99-avg-1.int8.onnx", expectedMinBytes = 20_000_000L, approxBytes = 42_850_000L),
        ModelArtifact("decoder-epoch-99-avg-1.int8.onnx", expectedMinBytes = 200_000L, approxBytes = 540_000L),
        ModelArtifact("joiner-epoch-99-avg-1.int8.onnx", expectedMinBytes = 100_000L, approxBytes = 260_000L),
        ModelArtifact("tokens.txt", expectedMinBytes = 2_000L, approxBytes = 5_100L),
    )

    private val mirrorBases = listOf(
        "https://hf-mirror.com/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main",
        "https://huggingface.co/csukuangfj/sherpa-onnx-streaming-zipformer-en-20M-2023-02-17/resolve/main",
    )

    private val downloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private fun modelDir(): File = File(context.filesDir, "zi-voice-model/zipformer-en-20m-int8")

    override fun isModelReady(): Boolean = modelFilesOrNull() != null

    override fun modelFilesOrNull(): EnglishVoiceModelFiles? {
        val dir = modelDir()
        val files = artifacts.map { artifact ->
            val file = File(dir, artifact.fileName)
            if (!file.isFile || file.length() < artifact.expectedMinBytes) return null
            file
        }
        val hotwordsFile = ensureHotwordsFile(dir, files[3])
        return EnglishVoiceModelFiles(
            encoderPath = files[0].absolutePath,
            decoderPath = files[1].absolutePath,
            joinerPath = files[2].absolutePath,
            tokensPath = files[3].absolutePath,
            hotwordsPath = hotwordsFile?.absolutePath,
        )
    }

    override fun ensureModelReady(): Flow<EnglishVoiceModelState> = flow {
        if (isModelReady()) {
            emit(EnglishVoiceModelState.Ready)
            return@flow
        }

        val dir = modelDir()
        if (!dir.exists() && !dir.mkdirs()) {
            emit(EnglishVoiceModelState.Error("无法创建离线英文语音模型目录"))
            return@flow
        }

        val totalApproxBytes = artifacts.sumOf { it.approxBytes }.toFloat()
        val totalMb = totalApproxBytes / BYTES_PER_MB
        var completedBytes = 0L

        for (artifact in artifacts) {
            val target = File(dir, artifact.fileName)
            if (target.isFile && target.length() >= artifact.expectedMinBytes) {
                completedBytes += target.length()
                continue
            }

            try {
                downloadArtifactWithFallback(
                    artifact = artifact,
                    targetFile = target,
                    onBytesDelta = { bytesSoFar ->
                        val totalDownloaded = (completedBytes + bytesSoFar).toFloat()
                        val progress = (totalDownloaded / totalApproxBytes).coerceIn(0f, 0.99f)
                        emit(
                            EnglishVoiceModelState.Downloading(
                                progress = progress,
                                downloadedMb = totalDownloaded / BYTES_PER_MB,
                                totalMb = totalMb,
                            ),
                        )
                    },
                )
                completedBytes += target.length()
            } catch (e: Exception) {
                emit(EnglishVoiceModelState.Error("离线英文语音包下载失败：${e.message ?: "请检查网络后重试"}"))
                return@flow
            }
        }

        if (isModelReady()) {
            emit(EnglishVoiceModelState.Ready)
        } else {
            emit(EnglishVoiceModelState.Error("英文语音模型校验未通过，请重新下载"))
        }
    }.flowOn(Dispatchers.IO)

    private fun ensureHotwordsFile(dir: File, tokensFile: File): File? = runCatching {
        val hotwordsFile = File(dir, HOTWORDS_FILE_NAME)
        if (hotwordsFile.isFile && hotwordsFile.length() > 0L) {
            return@runCatching hotwordsFile
        }
        val lines = EnglishLetterVoiceMatcher.buildHotwordsLines(tokensFile.readText())
        if (lines.isEmpty()) return@runCatching null
        hotwordsFile.writeText(lines.joinToString("\n") + "\n")
        hotwordsFile
    }.getOrNull()

    private suspend fun downloadArtifactWithFallback(
        artifact: ModelArtifact,
        targetFile: File,
        onBytesDelta: suspend (Long) -> Unit,
    ) {
        var lastError: Exception? = null
        for (baseUrl in mirrorBases) {
            val partFile = File(targetFile.parentFile, "${artifact.fileName}.part")
            try {
                val request = Request.Builder()
                    .url("$baseUrl/${artifact.fileName}")
                    .build()
                downloadClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        throw IOException("HTTP ${response.code}")
                    }
                    val body = response.body ?: throw IOException("Empty response body")
                    body.byteStream().use { input ->
                        partFile.outputStream().use { output ->
                            val buffer = ByteArray(16 * 1024)
                            var fileBytes = 0L
                            var lastReportedBytes = 0L
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                output.write(buffer, 0, read)
                                fileBytes += read
                                if (fileBytes - lastReportedBytes >= 128 * 1024) {
                                    lastReportedBytes = fileBytes
                                    onBytesDelta(fileBytes)
                                }
                            }
                            output.flush()
                            onBytesDelta(fileBytes)
                        }
                    }
                }
                if (partFile.length() < artifact.expectedMinBytes) {
                    throw IOException("Incomplete download (${partFile.length()} bytes)")
                }
                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    throw IOException("Failed to finalize ${artifact.fileName}")
                }
                return
            } catch (e: Exception) {
                partFile.delete()
                lastError = e
            }
        }
        throw lastError ?: IOException("Unable to download ${artifact.fileName}")
    }

    private companion object {
        const val BYTES_PER_MB = 1024f * 1024f
        const val HOTWORDS_FILE_NAME = "letter-hotwords-v1.txt"
    }
}
