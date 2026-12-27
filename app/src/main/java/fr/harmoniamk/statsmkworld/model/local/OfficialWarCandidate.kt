package fr.harmoniamk.statsmkworld.model.local

import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.model.firebase.War
import java.time.ZonedDateTime

/**
 * War amicale candidate à la migration rétroactive vers un tournoi officiel, produite par
 * `DiagnosticRepository.findOfficialWarCandidates` (debug, lecture seule).
 */
data class OfficialWarCandidate(
    /** Nœud hôte Firebase `wars/{hostRosterId}` de la war. */
    val hostRosterId: String,
    /** War telle que lue sur Firebase (aucune conversion Room : tous les champs préservés). */
    val war: War,
    val tournament: Tournament,
    /** Création de la war (`War.id` = epoch ms) en heure de Paris. */
    val createdAt: ZonedDateTime,
    /** Adversaires résolus via `DatabaseRepository.opponentTeams(war)` (nom/tag du roster, dégradé si inconnu). */
    val opponents: List<TeamEntity>,
)
