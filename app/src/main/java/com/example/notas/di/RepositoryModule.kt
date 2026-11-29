package com.example.notas.di

import com.example.notas.domain.repository.NoteRepository
import com.example.notas.infrastructure.memory.repository.InMemoryRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * MÓDULO DE HILT: QUÉ REPOSITORIO USA LA APP
 *
 * Los ViewModels piden un NoteRepository (la INTERFAZ). @Binds le dice a Hilt
 * qué implementación entregar cuando alguien lo pida.
 *
 * Para cambiar de dónde salen las notas, cambia el tipo del parámetro "impl":
 *    InMemoryRepository   -> lista en memoria
 *    NoteRepositoryRoom   -> base de datos Room del móvil
 *    NoteRepositoryRemote -> API publicada en Render
 * Ni los ViewModels ni las pantallas se enteran del cambio.
 *
 * Es una clase abstracta porque @Binds no tiene cuerpo: Hilt genera el código.
 */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    abstract fun bindNoteRepository(impl: InMemoryRepository): NoteRepository
}
