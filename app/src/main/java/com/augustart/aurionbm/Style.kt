package com.augustart.aurionbm

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color
import android.graphics.Typeface

object Style {
    const val PREFS = "aurionbm"
    const val PHOTO_COUNT = 19

    class Scheme(val name: String, val bg: Int, val text: Int, val fill: Int, val gold: Int)

    val schemes = listOf(
        Scheme("Bleu doré", Color.parseColor("#06101F"), Color.parseColor("#4A90E2"), Color.parseColor("#0B1B3A"), Color.parseColor("#D4AF37")),
        Scheme("Bleu nuit", Color.parseColor("#02050B"), Color.parseColor("#D4AF37"), Color.parseColor("#1E3A8A"), Color.parseColor("#D4AF37"))
    )

    val fontNames = listOf("Nette", "Fine", "Épaisse", "Condensée", "Arrondie", "Classique", "Serif", "Machine", "Cursive", "Noire")
    private val fontFamilies = listOf(
        "sans-serif", "sans-serif-light", "sans-serif-medium", "sans-serif-condensed",
        "sans-serif-rounded", "serif", "serif-monospace", "monospace", "cursive", "sans-serif-black"
    )

    val animNames = listOf("Poissons", "Nuages", "Nature", "Manettes")

    fun prefs(c: Context): SharedPreferences = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun scheme(c: Context): Scheme = schemes[prefs(c).getInt("scheme", 0).coerceIn(0, schemes.size - 1)]

    fun typeface(c: Context): Typeface {
        val i = prefs(c).getInt("font", 0).coerceIn(0, fontFamilies.size - 1)
        return Typeface.create(fontFamilies[i], Typeface.NORMAL)
    }
}
