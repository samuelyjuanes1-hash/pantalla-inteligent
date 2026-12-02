package com.samuel.pantalla.voice

import kotlinx.coroutines.flow.MutableStateFlow

/** Peticiones de navegación dentro de la app (por voz o desde otras pantallas). */
object AppNav {
    /** "work", "car", "notifications" o null cuando no hay petición pendiente. */
    val request = MutableStateFlow<String?>(null)
}
