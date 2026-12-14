package app.tinks.tink.zi.english

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class EnglishLettersModule {
    @Binds
    @Singleton
    abstract fun bindEnglishLettersRepository(impl: EnglishLettersProgressStore): EnglishLettersRepository

    @Binds
    @Singleton
    abstract fun bindEnglishVoiceModelProvider(impl: EnglishVoiceModelManager): EnglishVoiceModelProvider

    @Binds
    @Singleton
    abstract fun bindEnglishSpeechEngine(impl: SherpaOnnxEnglishSpeechEngine): EnglishSpeechEngine

    @Binds
    @Singleton
    abstract fun bindEnglishInkRecognizer(impl: MlKitEnglishInkRecognizer): EnglishInkRecognizer
}
