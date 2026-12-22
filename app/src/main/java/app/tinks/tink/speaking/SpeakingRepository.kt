package app.tinks.tink.speaking

import android.content.Context
import com.google.gson.Gson
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

interface SpeakingDataSource {
    suspend fun loadCorpus(): SpeakingCorpusManifest
    suspend fun loadProgress(): PersistedSpeakingState
    suspend fun saveProgress(state: PersistedSpeakingState)
}

@Singleton
class AssetSpeakingRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) : SpeakingDataSource {
    private val gson = Gson()
    private val mutex = Mutex()
    private var cachedManifest: SpeakingCorpusManifest? = null

    private val progressFile: File
        get() = File(context.filesDir, "speaking_progress.json")

    override suspend fun loadCorpus(): SpeakingCorpusManifest = mutex.withLock {
        cachedManifest?.let { return@withLock it }
        withContext(Dispatchers.IO) {
            val loaded = runCatching {
                context.assets.open(CORPUS_ASSET_PATH).bufferedReader(Charsets.UTF_8).use { reader ->
                    gson.fromJson(reader, SpeakingCorpusManifest::class.java)
                }
            }.getOrNull() ?: SpeakingCorpusManifest()
            cachedManifest = loaded
            loaded
        }
    }

    override suspend fun loadProgress(): PersistedSpeakingState = withContext(Dispatchers.IO) {
        if (!progressFile.exists()) return@withContext PersistedSpeakingState()
        runCatching {
            progressFile.bufferedReader(Charsets.UTF_8).use { reader ->
                gson.fromJson(reader, PersistedSpeakingState::class.java)
            }
        }.getOrNull() ?: PersistedSpeakingState()
    }

    override suspend fun saveProgress(state: PersistedSpeakingState) {
        withContext(Dispatchers.IO) {
            runCatching {
                val tmp = File(context.filesDir, "speaking_progress.json.tmp")
                tmp.writeText(gson.toJson(state), Charsets.UTF_8)
                tmp.renameTo(progressFile)
            }
        }
    }

    companion object {
        const val CORPUS_ASSET_PATH = "speaking/bundled_corpus.json"
        const val AUDIO_ASSET_PREFIX = "speaking/audio/"
        const val CUES_ASSET_PREFIX = "speaking/cues/"
    }
}

@Module
@InstallIn(SingletonComponent::class)
abstract class SpeakingDataModule {
    @Binds
    @Singleton
    abstract fun bindSpeakingDataSource(impl: AssetSpeakingRepository): SpeakingDataSource

    @Binds
    @Singleton
    abstract fun bindSpeakingAudioEngine(impl: AndroidSpeakingAudioEngine): SpeakingAudioEngine
}
