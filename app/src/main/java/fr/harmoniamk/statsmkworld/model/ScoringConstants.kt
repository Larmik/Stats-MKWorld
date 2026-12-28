package fr.harmoniamk.statsmkworld.model

object ScoringConstants {
    const val MAX_POINTS_PER_TRACK_12P = 82   // somme des points positions 1-12
    const val MAX_POINTS_PER_TRACK_24P = 144  // somme des points positions 1-24 (= 1728 / 12 manches)
    const val PLAYERS_12P = 12                // joueurs d'une course, donc dernière position
    const val PLAYERS_24P = 24
    const val MID_TRACK_SCORE = 41            // 82 / 2 : milieu d'une manche 12p
    const val MID_WAR_SCORE = 492             // 6 × 82 : milieu d'une war 12p
    const val TRACKS_PER_WAR = 12             // nombre de courses par war
    const val LINEUP_SIZE = 6                 // joueurs alignés par équipe (6v6)
    const val MAX_SHOCKS = 3                  // plafond de shocks par joueur et par course
    val PENALTY_AMOUNTS = listOf(10, 15, 20)  // montants de pénalité proposés
}
