package fr.harmoniamk.statsmkworld.screen.stats

import fr.harmoniamk.statsmkworld.model.local.WarKindFilter
import java.io.Serializable

/**
 * Véhicule de routage des statistiques : décrit la PORTÉE d'une fiche de stats
 * demandée depuis les Classements ([fr.harmoniamk.statsmkworld.screen.stats.ranking.StatsRankingScreen]).
 *
 * Émis par [fr.harmoniamk.statsmkworld.screen.stats.ranking.StatsRankingScreen] via le
 * callback `onStats`, puis routé par [fr.harmoniamk.statsmkworld.screen.RootScreen] vers
 * l'écran dédié correspondant (`Statsfull/…`, `Opponent/…`, `Map/…`).
 *
 * `Serializable` car transporté via `savedStateHandle` de la navigation Compose.
 *
 * Chaque portée porte le `kindFilter` Amicaux/Officiels du classement d'origine, propagé
 * en segment de route à la fiche.
 */
sealed class StatsType : Serializable {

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
     * @property userId Optionnel : restreint au point de vue de ce joueur (`null` = équipe).
     * @property seasonNumber Saison à l'origine de la navigation : `null` = tout
     *   l'historique. Propagée à la fiche détail pour la filtrer comme le classement d'origine.
     */
    class OpponentStats(
        val teamId: String,
        val userId: String? = null,
        val seasonNumber: Int? = null,
        val kindFilter: WarKindFilter = WarKindFilter()
    ) : StatsType()

    /**
     * Statistiques sur un ou plusieurs circuits.
     * @property userId Optionnel : point de vue d'un joueur (`null` = équipe).
     * @property teamId Optionnel : restreint à un adversaire.
     * @property trackIndex Index(es) de circuit ([fr.harmoniamk.statsmkworld.model.local.Maps]).
     * @property seasonNumber Saison à l'origine de la navigation : `null` = tout l'historique.
     */
    class MapStats(
        val userId: String? = null,
        val teamId: String? = null,
        val trackIndex: List<Int>? = null,
        val seasonNumber: Int? = null,
        val kindFilter: WarKindFilter = WarKindFilter()
    ) : StatsType()
}
