package cz.offline.prekladac.util

import java.text.Normalizer

private val diacriticsRegex = "\\p{Mn}+".toRegex()

/**
 * Normalizace pro vyhledávání bez ohledu na velikost písmen a diakritiku
 * ("cestina" najde "Čeština").
 */
fun String.normalizedForSearch(): String =
    Normalizer.normalize(trim().lowercase(), Normalizer.Form.NFD).replace(diacriticsRegex, "")
