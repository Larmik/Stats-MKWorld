package fr.harmoniamk.statsmkworld.screen.stats

import fr.harmoniamk.statsmkworld.model.local.WarKindFilter

/**
 * Véhicule de routage des statistiques : décrit la PORTÉE d'une fiche de stats
 * demandée depuis les Classements ([fr.harmoniamk.statsmkworld.screen.stats.ranking.StatsRankingScreen]).
 *
 * Émis par [fr.harmoniamk.statsmkworld.screen.stats.ranking.StatsRankingScreen] via le
 * callback `onStats`, puis traduit par [fr.harmoniamk.statsmkworld.screen.RootScreen] en route de
 * l'écran dédié (`Statsfull/…`, `Opponent/…`, `Map/…`).
 *
 * Chaque portée porte le `kindFilter` Amicaux/Officiels du classement d'origine, propagé
 * en segment de route à la fiche.
 */
sealed class StatsType {

    /**
     * Statistiques individuelles d'un joueur donné.
     * @property userId Identifiant MKCentral du joueur ciblé.
     */
    class PlayerStats(
        val userId: String,
        val kindFilter: WarKindFilter = WarKindFilter()
    ) : StatsType()

    /**
     * Statistiques face à un adversaire donné.
     * @property teamId Identifiant de l'opposant (rosterId).
     * @property seasonNumber Saison à l'origine de la navigation : `null` = tout
     *   l'historique. Propagée à la fiche détail pour la filtrer comme le classement d'origine.
     */
    class OpponentStats(
        val teamId: String,
        val seasonNumber: Int? = null,
        val kindFilter: WarKindFilter = WarKindFilter()
    ) : StatsType()

    /**
     * Statistiques sur un ou plusieurs circuits.
     * @property trackIndex Index(es) de circuit ([fr.harmoniamk.statsmkworld.model.local.Maps]).
     * @property seasonNumber Saison à l'origine de la navigation : `null` = tout l'historique.
     */
    class MapStats(
        val trackIndex: List<Int>? = null,
        val seasonNumber: Int? = null,
        val kindFilter: WarKindFilter = WarKindFilter()
    ) : StatsType()
}
