package com.ugocalc.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // URL base del backend opzionale su Cloudflare Workers + D1.
    // Impostare a "" per disabilitare completamente il backend e far funzionare l'app
    // al 100% in modalità Local-First senza errori né retry.
    private const val AWS_BASE_URL = "https://ugocalc-api.circolareclass.workers.dev"

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    // Client con AuthInterceptor — usato per le chiamate autenticate al backend Cloudflare.
    @Provides
    @Singleton
    fun provideOkHttpClient(authInterceptor: com.ugocalc.app.data.auth.AuthInterceptor): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    // Client senza AuthInterceptor — usato dai client AI esterni, OpenFoodFacts e GitHub Releases.
    @Provides
    @Singleton
    @Named("no_auth")
    fun provideOkHttpClientNoAuth(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BASIC
        }
        return OkHttpClient.Builder()
            .addInterceptor(logging)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(90, TimeUnit.SECONDS)
            .writeTimeout(90, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Named("aws_base_url")
    fun provideAwsBaseUrl(): String = AWS_BASE_URL
}
