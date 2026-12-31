package com.motarjama.app.overlay

internal object Languages {
    fun shortNameFor(code: String): String = when (code.lowercase()) {
        "ar" -> "AR"; "en" -> "EN"; "fa" -> "FA"; "fr" -> "FR"; "de" -> "DE"; "es" -> "ES"; else -> code.uppercase().take(3)
    }
    fun displayNameFor(code: String): String = when (code.lowercase()) {
        "ar" -> "العربية"; "en" -> "English"; "fa" -> "فارسی"; "fr" -> "Français"; "de" -> "Deutsch"; "es" -> "Español"; else -> code
    }
}
