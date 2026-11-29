package com.example.notas.di

import android.content.Context
import com.example.notas.infrastructure.local.NoteDatabase
import com.example.notas.infrastructure.local.dao.NoteDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/**
 * MÓDULO DE HILT: BASE DE DATOS ROOM
 *
 * NoteDatabase no es una clase que podamos anotar con @Inject: se construye con
 * Room.databaseBuilder(...). Para estos casos se usa @Provides: una función que le
 * explica a Hilt CÓMO fabricar el objeto.
 *
 * @InstallIn(SingletonComponent::class): lo que se crea aquí vive mientras viva la app.
 *
 * Es lo que antes hacía AppContainer a mano:
 *   private val database by lazy { NoteDatabase.create(appContext) }
 */
@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // @Singleton: una sola base de datos para toda la app (abrirla varias veces es un error).
    // @ApplicationContext: Hilt nos da el Context de la app (ya no hace falta AppContainer.init).
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): NoteDatabase =
        NoteDatabase.create(context)

    // El DAO se obtiene de la base de datos. Hilt ya sabe crear NoteDatabase (función de arriba)
    // y nos la pasa como parámetro.
    @Provides
    fun provideNoteDao(database: NoteDatabase): NoteDao = database.noteDao()
}
