package fr.harmoniamk.statsmkworld.extension

import fr.harmoniamk.statsmkworld.model.ScoringConstants
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

/**
 * Nombre au format compact de la locale : au plus [maxFractionDigits] décimales, zéros finaux
 * retirés, sans séparateur de milliers (`4`, `4,5`). Sert aux pourcentages et aux positions
 * moyennes.
 */
fun Double.toCompactString(maxFractionDigits: Int = 1): String =
    NumberFormat.getNumberInstance(Locale.getDefault()).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = maxFractionDigits
        roundingMode = RoundingMode.HALF_UP
        isGroupingUsed = false
    }.format(this)

/**
 * Format unique des pourcentages : format compact (`50 %`, `33,5 %`, `33,33 %`, au plus
 * 2 décimales, zéros finaux retirés), séparateur de la locale, espace insécable avant `%`
 * (jamais de `%` seul renvoyé à la ligne). [signed] préfixe `+` les valeurs ≥ 0 (deltas).
 */
fun Double.toPercentString(signed: Boolean = false): String =
    "${if (signed && this >= 0) "+" else ""}${toCompactString(maxFractionDigits = 2)} %"

/**
 * Formate l'écart d'une war par rapport au score d'équilibre (492) sous forme
 * signée « +N » / « -N » / « 0 ». L'écart total est le double de la distance au milieu (les
 * points gagnés par l'un sont perdus par l'autre). Barème distinct 24 j / 12 j.
 *
 * @param is24p `true` pour le score d'équilibre 24 joueurs, `false` (défaut) pour 12 joueurs.
 */
fun Double.warScoreToDiff(is24p: Boolean = false): String =
    scoreToDiff(if (is24p) 864 /* 1728 / 2 */ else ScoringConstants.MID_WAR_SCORE)

/**
 * Formate l'écart d'une COURSE par rapport au score d'équilibre de course (41)
 * en « +N » / « -N » / « 0 » (double de la distance au milieu). Barème distinct 24 j / 12 j.
 *
 * @param is24p `true` pour le score d'équilibre de course 24 joueurs, `false` (défaut) pour 12 joueurs.
 */
fun Double.trackScoreToDiff(is24p: Boolean = false): String =
    scoreToDiff(if (is24p) 72 /* 144 / 2 */ else ScoringConstants.MID_TRACK_SCORE)

/** Variation de l'écart au [midpoint] depuis [base], entre valeurs telles qu'affichées. */
fun Double.scoreDiffDelta(base: Double, midpoint: Int): Double =
    roundedDiff(midpoint) - base.roundedDiff(midpoint)

// Même arrondi que l'affichage (une décimale) : arrondir après soustraction peut décaler de 0,1.
private fun Double.roundedDiff(midpoint: Int): Double =
    BigDecimal.valueOf((this - midpoint) * 2).setScale(1, RoundingMode.HALF_UP).toDouble()

/** Double de la distance au [midpoint], signé. */
private fun Double.scoreToDiff(midpoint: Int): String = ((this - midpoint) * 2).toSignedString()

/** Écart signé « +N » / « -N » à une décimale, « 0 » à l'égalité. */
fun Double.toSignedString(): String = when {
    // Écart qui s'arrondit à 0 : pas de signe.
    abs(this) < 0.05 -> "0"
    this > 0 -> "+${toCompactString()}"
    else -> toCompactString()
}
