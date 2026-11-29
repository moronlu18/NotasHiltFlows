package com.example.notas.di

import com.example.notas.infrastructure.remote.service.NoteApiService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

/**
 * MÓDULO DE HILT: RETROFIT
 *
 * Retrofit, OkHttp y NoteApiService tampoco son clases nuestras, así que también
 * se crean con @Provides. Cada función recibe como parámetro lo que necesita y Hilt
 * se lo pasa: OkHttpClient -> Retrofit -> NoteApiService.
 *
 * (Sustituye al antiguo RetrofitClient + AppContainer.)
 */
@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    // URL del servicio publicado en Render. ¡Debe terminar en "/"!
    private const val BASE_URL = "https://notas-api-deint.onrender.com/"

    // El plan gratuito de Render "duerme" el servidor si no se usa:
    // la primera petición puede tardar ~50 s, por eso ampliamos los tiempos de espera.
    private const val TIMEOUT_SECONDS = 60L

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient =
        OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .build()

    @Provides
    @Singleton
    fun provideRetrofit(okHttpClient: OkHttpClient): Retrofit =
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create()) // JSON <-> objetos Kotlin
            .build()

    @Provides
    @Singleton
    fun provideNoteApiService(retrofit: Retrofit): NoteApiService =
        retrofit.create(NoteApiService::class.java)
}
