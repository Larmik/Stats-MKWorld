package fr.harmoniamk.statsmkworld.model

object ScoringConstants {
    const val MAX_POINTS_PER_TRACK_12P = 82   // somme des points positions 1-12
    const val MAX_POINTS_PER_TRACK_24P = 144  // somme des points positions 1-24 (= 1728 / 12 manches)
    const val MID_WAR_SCORE = 492             // 6 × 82 : milieu d'une war 12p (12 manches)
    const val MID_WAR_SCORE_24P = 864         // 1728 / 2 : milieu d'une war 24p
    const val MID_TRACK_SCORE = 41            // 82 / 2 : milieu d'une manche 12p
    const val MID_TRACK_SCORE_24P = 72        // 144 / 2 : milieu d'une manche 24p
    const val TOP6_MIN = 61                   // score de manche 6v6 : 6 premières places (1-6)
    const val BOT6_MAX = 21                   // score de manche 6v6 : 6 dernières places (7-12)
    const val TOTAL_24P_SCORE = 1728          // total de points d'une war 24 joueurs
    const val TRACKS_PER_WAR = 12             // nombre de courses par war
    const val MAX_SHOCKS = 3                  // plafond de shocks par joueur et par course
}
