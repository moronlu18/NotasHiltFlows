package com.example.notas.di

import com.example.notas.domain.validator.NoteValidator
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * MÓDULO DE HILT: CLASES DEL DOMINIO
 *
 * El dominio es Kotlin puro y no debe depender de ninguna librería (tampoco de Hilt).
 * Por eso NoteValidator NO lleva @Inject: le explicamos aquí, fuera del dominio,
 * cómo se crea.
 */
@Module
@InstallIn(SingletonComponent::class)
object DomainModule {

    @Provides
    fun provideNoteValidator(): NoteValidator = NoteValidator()
}
