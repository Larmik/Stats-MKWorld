package fr.harmoniamk.statsmkworld.model.local

import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.extension.percentOf
import fr.harmoniamk.statsmkworld.extension.toCompactString
import fr.harmoniamk.statsmkworld.extension.toPercentString

sealed interface RankingItem {

    /** Winrate en % (0 si aucune war jouée) — base du tri/insight winrate. */
    val winratePercent: Double

    /** Nombre de matchs de l'entrée (wars / confrontations / fois jouée) — base du seuil. */
    val sampleSize: Int

    /**
     * [participationRate] : % de wars de l'équipe où le joueur a couru
     * au moins une course. Calculé dans le VM, absent de [Stats].
     */
    class PlayerRanking(
        val player: PlayerEntity,
        val stats: Stats,
        val participationRate: Double
    ) : RankingItem {

        override val sampleSize: Int
            get() = stats.warStats.warsPlayed

        override val winratePercent: Double
            get() = stats.warStats.warsWon.percentOf(stats.warStats.warsPlayed)

        val averageLabel: String
            get() = stats.averagePoints.toCompactString()

        val warsPlayedLabel: String
            get() = stats.warStats.warsPlayed.toString()

        val winrateLabel: String
            get() = winratePercent.toPercentString()

        val participationRateLabel: String
            get() = participationRate.toPercentString()
    }

    class OpponentRanking(val team: TeamEntity, val stats: Stats) : RankingItem {

        override val sampleSize: Int
            get() = stats.warStats.warsPlayed

        val averageLabel: String
            get() = stats.averagePointsLabel

        val warsPlayedLabel: String
            get() = stats.warStats.warsPlayed.toString()

        override val winratePercent: Double
            get() = stats.warStats.warsWon.percentOf(stats.warStats.warsPlayed)

        val winrateLabel: String
            get() = winratePercent.toPercentString()
    }

    class TrackRanking(val stats: TrackStats) : RankingItem {
        override val sampleSize: Int
            get() = stats.totalPlayed
        override val winratePercent: Double
            get() = stats.winRate ?: 0.0
    }
}
