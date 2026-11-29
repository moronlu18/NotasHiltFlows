package com.example.notas

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * CLASE APPLICATION
 *
 * @HiltAndroidApp activa Hilt: genera el contenedor de dependencias de toda la app.
 * Sustituye a AppContainer: ya no creamos nada a mano.
 *
 * Para que Android la use hay que declararla en el AndroidManifest:
 *   <application android:name=".NotasApplication" ...>
 */
@HiltAndroidApp
class NotasApplication : Application()
