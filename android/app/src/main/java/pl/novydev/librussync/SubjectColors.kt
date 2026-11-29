package pl.novydev.librussync

import androidx.compose.ui.graphics.Color
import java.text.Normalizer
import java.util.Locale

/**
 * Pastel backgrounds and colored accents based on the two supplied school timetables.
 * Colors can differ by profile where the timetables use a different color for the same subject.
 */
object SubjectColors {
    private data class Palette(val accent: Long, val background: Long)

    fun accent(subject: String, profile: String = "janek"): Color =
        Color(palette(subject, profile).accent)

    fun background(subject: String, profile: String = "janek"): Color =
        Color(palette(subject, profile).background)

    fun widgetAccent(subject: String, profile: String): Int =
        palette(subject, profile).accent.toInt()

    fun widgetBackground(subject: String, profile: String): Int =
        palette(subject, profile).background.toInt()

    private fun palette(subject: String, profile: String): Palette {
        val normalized = Normalizer.normalize(subject.lowercase(Locale.ROOT), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
        val isFranek = profile.equals("franek", ignoreCase = true)

        return when {
            "biofeedback" in normalized -> Palette(0xFF496783, 0xFFEAF0F5)
            "basen" in normalized || "plywanie" in normalized -> Palette(0xFF279DBE, 0xFFE8F6FA)
            "trening" in normalized -> Palette(0xFF7953A5, 0xFFF0EBF8)
            "zajecia dodatkowe" in normalized -> Palette(0xFF8B6958, 0xFFF4ECE7)
            "edukacja w" in normalized -> Palette(0xFF5B985F, 0xFFEDF5ED)
            "biologia" in normalized -> Palette(0xFFD34E83, 0xFFFBEAF1)
            "historia" in normalized -> Palette(0xFF765D7D, 0xFFF1EDF4)
            "matematyka" in normalized -> Palette(0xFF4F9FC5, 0xFFEAF4F9)
            "polski" in normalized -> Palette(0xFFDD6255, 0xFFFFEFEC)
            "chemia" in normalized -> Palette(0xFFD4A044, 0xFFFBF3E3)
            "fizyka" in normalized -> Palette(0xFFD68C42, 0xFFFAF0E3)
            "niemiecki" in normalized -> Palette(0xFFB48CAF, 0xFFF6EFF6)
            "angielski" in normalized -> if (isFranek)
                Palette(0xFF64B7C7, 0xFFEAF6F8)
            else
                Palette(0xFF85827C, 0xFFF1F0ED)
            "plastyka" in normalized -> Palette(0xFFBFAF74, 0xFFF7F3E5)
            "geografia" in normalized -> Palette(0xFFB7A052, 0xFFF7F3E5)
            "religia" in normalized -> if (isFranek)
                Palette(0xFFCA565B, 0xFFF9EBEB)
            else
                Palette(0xFF969B83, 0xFFF0F2EA)
            "muzyka" in normalized -> Palette(0xFFBD94A5, 0xFFF7EEF2)
            "informatyka" in normalized || "programowanie" in normalized ->
                Palette(0xFF589A73, 0xFFEBF5EF)
            "wf" == normalized || "wychowanie fizyczne" in normalized ->
                Palette(0xFFD5A13C, 0xFFFBF3E2)
            "edukacja zdrowotna" in normalized ->
                Palette(0xFF8EA9A7, 0xFFEEF4F3)
            else -> Palette(0xFF817C94, 0xFFF1EFF5)
        }
    }
}
