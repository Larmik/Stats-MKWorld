package fr.harmoniamk.statsmkworld.extension

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import fr.harmoniamk.statsmkworld.model.ScoringConstants
import kotlin.math.roundToLong

/**
 * Couleur d'accent d'une équipe/opposant à partir de son index (1..39) : palette fixe
 * de teintes distinctes pour différencier visuellement les équipes (line-ups, cellules).
 * Index hors plage (ou `null`) → noir.
 */
fun Int?.toTeamColor() = Color(
    when (this) {
        1 -> "#ef5350"
        2 -> "#ffa726"
        3 -> "#d4e157"
        4 -> "#66bb6a"
        5 -> "#26a69a"
        6 -> "#29b6f6"
        7 -> "#5c6bc0"
        8 -> "#7e57c2"
        9 -> "#ec407a"
        10 -> "#888888"
        11 -> "#c62828"
        12 -> "#ef6c00"
        13 -> "#9e9d24"
        14 -> "#2e7d32"
        15 -> "#00897b"
        16 -> "#0277bd"
        17 -> "#283593"
        18 -> "#4527a0"
        19 -> "#ad1457"
        20 -> "#444444"
        21 -> "#d44a48"
        22 -> "#e69422"
        23 -> "#bdc74e"
        24 -> "#4a874c"
        25 -> "#208c81"
        26 -> "#25a5db"
        27 -> "#505ca6"
        28 -> "#6c4ca8"
        29 -> "#d13b6f"
        30 -> "#545454"
        31 -> "#ab2424"
        32 -> "#d45f00"
        33 -> "#82801e"
        34 -> "#205723"
        35 -> "#006e61"
        36 -> "#0369a3"
        37 -> "#222d78"
        38 -> "#382185"
        39 -> "#91114b"
        else -> "#000000"
    }.toColorInt()
)

/** Couleur de chaque position (index = position - 1), précalculée une fois. */
private val POSITION_COLORS_12P = listOf(
    "#D4AF37", "#C0C0C0", "#C49C48", "#F1B04C", "#EE9F27", "#EC9006", "#EC9006",
    "#E88504", "#E27602", "#E27602", "#DC6601", "#D24E01"
).map { Color(it.toColorInt()) }

private val POSITION_COLORS_24P = (
    listOf("#D4AF37", "#C0C0C0", "#C49C48") + List(3) { "#F1B04C" } + List(3) { "#EE9F27" } +
        List(3) { "#EC9006" } + List(4) { "#E88504" } + List(4) { "#E27602" } +
        List(2) { "#DC6601" } + List(2) { "#D24E01" }
    ).map { Color(it.toColorInt()) }

/** Points de chaque position (index = position - 1) ; `pointsToPosition` en est dérivée. */
private val POINTS_12P = listOf(15, 12, 10, 9, 8, 7, 6, 5, 4, 3, 2, 1)

private val POINTS_24P = listOf(15, 12, 10) + List(2) { 9 } + List(2) { 8 } + List(2) { 7 } +
    List(3) { 6 } + List(3) { 5 } + List(3) { 4 } + List(3) { 3 } + List(2) { 2 } + listOf(1)

/**
 * Couleur associée à une position d'arrivée : or/argent/bronze pour le podium puis
 * dégradé chaud décroissant. Deux barèmes selon le mode : 24 joueurs (positions 1..24,
 * regroupées) ou 12 joueurs (1..12). Position hors plage (ou `null`) → noir.
 *
 * @param is24p `true` pour le barème 24 joueurs, `false` (défaut) pour 12 joueurs.
 */
fun Int?.positionColor(is24p: Boolean = false): Color =
    (if (is24p) POSITION_COLORS_24P else POSITION_COLORS_12P).getOrElse((this ?: 0) - 1) { Color.Black }

/**
 * Couleur d'un différentiel de score (du point de vue de l'hôte) : **vert** si positif,
 * **rouge** si négatif, **blanc** si nul. Mutualisé : diff de la carte score
 * `CurrentWar`, diff de la manche dans le résumé d'`AddTrack`.
 */
fun Int.diffColor(): Color = Color(
    when {
        this > 0 -> "#81C995" // vert
        this < 0 -> "#F28B82" // rouge
        else -> "#FFFFFF"     // blanc
    }.toColorInt()
)

/**
 * Convertit une position d'arrivée en points marqués sur la course (barème Mario Kart :
 * 15 pour la 1ʳᵉ, décroissant jusqu'à 1 pour la dernière). Barème distinct 24 j / 12 j.
 * Position invalide (`null` / hors plage) → 0 point.
 *
 * @param is24p `true` pour le barème 24 joueurs, `false` pour 12 joueurs.
 */
fun Int?.positionToPoints(is24p: Boolean): Int =
    (if (is24p) POINTS_24P else POINTS_12P).getOrElse((this ?: 0) - 1) { 0 }




/**
 * Formate l'écart d'une war par rapport au score d'équilibre (`MID_WAR_SCORE`) sous forme
 * signée « +N » / « -N » / « 0 ». L'écart total est le double de la distance au milieu (les
 * points gagnés par l'un sont perdus par l'autre). Barème distinct 24 j / 12 j.
 *
 * @param is24p `true` pour le score d'équilibre 24 joueurs, `false` (défaut) pour 12 joueurs.
 */
fun Int.warScoreToDiff(is24p: Boolean = false): String =
    scoreToDiff(if (is24p) ScoringConstants.MID_WAR_SCORE_24P else ScoringConstants.MID_WAR_SCORE)

/**
 * Formate l'écart d'une COURSE par rapport au score d'équilibre de course (`MID_TRACK_SCORE`)
 * en « +N » / « -N » / « 0 » (double de la distance au milieu). Barème distinct 24 j / 12 j.
 *
 * @param is24p `true` pour le score d'équilibre de course 24 joueurs, `false` (défaut) pour 12 joueurs.
 */
fun Int.trackScoreToDiff(is24p: Boolean = false): String =
    scoreToDiff(if (is24p) ScoringConstants.MID_TRACK_SCORE_24P else ScoringConstants.MID_TRACK_SCORE)

/** Double de la distance au [midpoint], signé « +N » / « -N », « 0 » à l'égalité. */
private fun Int.scoreToDiff(midpoint: Int): String = when {
    this > midpoint -> "+${(this - midpoint) * 2}"
    this < midpoint -> "-${(midpoint - this) * 2}"
    else -> "0"
}

/**
 * Opération inverse de [positionToPoints] : à partir d'un nombre de points, retourne la ou
 * les positions correspondantes (plusieurs positions partagent le même total dans le barème
 * 24 j). Points inconnus → `listOf(0)`.
 *
 * @param is24p `true` pour le barème 24 joueurs, `false` pour 12 joueurs.
 */
fun Int?.pointsToPosition(is24p: Boolean): List<Int> {
    val points = if (is24p) POINTS_24P else POINTS_12P
    return points.indices.filter { points[it] == this }.map { it + 1 }.ifEmpty { listOf(0) }
}

/**
 * Part de [total] représentée par ce nombre, en %, arrondie à 2 décimales (#99) : la valeur
 * stockée = la valeur affichée, donc tris, seuils et deltas se font sur le chiffre lu. 0.0 si
 * [total] == 0. Pourcentage isolé ; parts d'un même total → `List<Int>.percentShares`.
 */
fun Int.percentOf(total: Int): Double = when (total) {
    0 -> 0.0
    else -> (this * 10_000.0 / total).roundToLong() / 100.0
}
