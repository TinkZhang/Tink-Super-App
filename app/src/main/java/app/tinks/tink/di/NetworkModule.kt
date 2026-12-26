package app.tinks.tink.di

import android.content.Context
import app.tinks.tink.BuildConfig
import app.tinks.tink.book.BookApi
import app.tinks.tink.connect.ConnectApi
import app.tinks.tink.haircut.HaircutApi
import app.tinks.tink.health.HealthApi
import app.tinks.tink.leetkeeper.LeetKeeperApi
import app.tinks.tink.lottery.LotteryApi
import app.tinks.tink.merriam.network.MerriamApi
import app.tinks.tink.plant.NetworkPlantRepository
import app.tinks.tink.plant.PlantApi
import app.tinks.tink.plant.PlantRepository
import app.tinks.tink.salesforce.SalesforceApi
import app.tinks.tink.settings.ApiEnvironment
import app.tinks.tink.settings.AppEnvironmentRepository
import app.tinks.tink.story.StoryApi
import app.tinks.tink.time.TimeApi
import app.tinks.tink.weight.WeightApi
import app.tinks.tink.zi.ZiApi
import com.jakewharton.retrofit2.converter.kotlinx.serialization.asConverterFactory
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {
    private const val DEBUG_API_OVERRIDE_PREFS = "debug_api_base_url_override"
    private const val KEY_DEBUG_API_BASE_URL = "base_url"

    private fun tinkApiBaseUrl(context: Context): String {
        val debugOverride = if (BuildConfig.DEBUG) {
            context.getSharedPreferences(DEBUG_API_OVERRIDE_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_DEBUG_API_BASE_URL, null)
                ?.takeIf { it.isNotBlank() }
        } else {
            null
        }

        return (debugOverride ?: BuildConfig.TINK_API_BASE_URL).ensureTrailingSlash()
    }

    private fun String.ensureTrailingSlash(): String =
        if (endsWith("/")) this else "$this/"

    @Provides
    @Singleton
    fun provideLoggingInterceptor(): HttpLoggingInterceptor =
        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }

    @Provides
    @Singleton
    fun provideOkHttpClient(
        loggingInterceptor: HttpLoggingInterceptor,
        appEnvironmentRepository: AppEnvironmentRepository,
        @Named("tinkApiBaseUrl") tinkApiBaseUrl: String,
    ): OkHttpClient =
        OkHttpClient.Builder()
            .addInterceptor { chain ->
                val request = chain.request()
                val url = request.url
                val environment = if (url.pathSegments.firstOrNull() == "connect") {
                    appEnvironmentRepository.connectEnvironment()
                } else {
                    appEnvironmentRepository.currentEnvironment()
                }
                val shouldUseDevApi =
                    environment == ApiEnvironment.Dev &&
                        url.host == "api.tinks.app" &&
                        tinkApiBaseUrl.contains("api.tinks.app") &&
                        !url.encodedPath.startsWith("/dev/")

                val updatedRequest = if (shouldUseDevApi) {
                    request.newBuilder()
                        .url(
                            url.newBuilder()
                                .encodedPath("/dev${url.encodedPath}")
                                .build()
                        )
                        .build()
                } else {
                    request
                }
                chain.proceed(updatedRequest)
            }
            .addInterceptor(loggingInterceptor)
            .build()

    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        encodeDefaults = false
    }

    @Provides
    @Singleton
    @Named("tinkApiBaseUrl")
    fun provideTinkApiBaseUrl(
        @ApplicationContext context: Context,
    ): String = tinkApiBaseUrl(context)

    @Provides
    @Singleton
    fun provideRetrofit(
        okHttpClient: OkHttpClient,
        @Named("tinkApiBaseUrl") tinkApiBaseUrl: String,
    ): Retrofit =
        Retrofit.Builder()
            .baseUrl(tinkApiBaseUrl)
            .client(okHttpClient)
            .addConverterFactory(
                json.asConverterFactory("application/json".toMediaType())
            )
            .build()

    @Provides
    @Singleton
    fun provideConnectApi(retrofit: Retrofit, okHttpClient: OkHttpClient): ConnectApi {
        val client = okHttpClient.newBuilder().apply {
            interceptors().removeAll { it is HttpLoggingInterceptor }
        }.build()
        return retrofit.newBuilder().client(client).build().create(ConnectApi::class.java)
    }

    @Provides
    @Singleton
    fun provideBookApi(retrofit: Retrofit): BookApi =
        retrofit.create(BookApi::class.java)

    @Provides
    @Singleton
    fun provideMerriamApi(retrofit: Retrofit): MerriamApi =
        retrofit.create(MerriamApi::class.java)

    @Provides
    @Singleton
    fun provideZiApi(retrofit: Retrofit, okHttpClient: OkHttpClient): ZiApi {
        val client = okHttpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build()
        return retrofit.newBuilder().client(client).build().create(ZiApi::class.java)
    }

    @Provides
    @Singleton
    fun provideStoryApi(retrofit: Retrofit): StoryApi =
        retrofit.create(StoryApi::class.java)

    @Provides
    @Singleton
    fun provideHaircutApi(retrofit: Retrofit): HaircutApi =
        retrofit.create(HaircutApi::class.java)

    @Provides
    @Singleton
    fun provideLeetKeeperApi(retrofit: Retrofit): LeetKeeperApi =
        retrofit.create(LeetKeeperApi::class.java)

    @Provides
    @Singleton
    fun provideTimeApi(retrofit: Retrofit): TimeApi =
        retrofit.create(TimeApi::class.java)

    @Provides
    @Singleton
    fun provideWeightApi(retrofit: Retrofit): WeightApi =
        retrofit.create(WeightApi::class.java)

    @Provides
    @Singleton
    fun provideHealthApi(retrofit: Retrofit): HealthApi =
        retrofit.create(HealthApi::class.java)

    @Provides
    @Singleton
    fun provideLotteryApi(retrofit: Retrofit): LotteryApi =
        retrofit.create(LotteryApi::class.java)

    @Provides
    @Singleton
    fun provideSalesforceApi(retrofit: Retrofit): SalesforceApi =
        retrofit.create(SalesforceApi::class.java)

    @Provides
    @Singleton
    fun providePlantApi(retrofit: Retrofit, okHttpClient: OkHttpClient): PlantApi {
        val client = okHttpClient.newBuilder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .apply {
                interceptors().removeAll { it is HttpLoggingInterceptor }
            }
            .build()
        return retrofit.newBuilder().client(client).build().create(PlantApi::class.java)
    }

    @Provides
    @Singleton
    fun providePlantRepository(api: PlantApi): PlantRepository =
        NetworkPlantRepository(api)
}
