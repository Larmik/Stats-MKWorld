package fr.harmoniamk.statsmkworld.extension

import com.google.firebase.database.DataSnapshot
import fr.harmoniamk.statsmkworld.model.firebase.Season
import fr.harmoniamk.statsmkworld.model.firebase.User
import fr.harmoniamk.statsmkworld.model.firebase.War

// Désérialisation typée ; nœud malformé → null. Les champs obligatoires absents gardent leur
// défaut (RTDB omet aussi les listes vides) : on les rejette.
// Écart connu : un champ numérique absent vaut 0 au lieu de rejeter l'élément
// (WarPosition.position, WarScore.score, WarPenalty.amount, Shock.count).
fun DataSnapshot.toUser(): User? = runCatching { getValue(User::class.java) }.getOrNull()
    ?.takeIf { it.id.isNotEmpty() }

fun DataSnapshot.toSeason(): Season? = runCatching { getValue(Season::class.java) }.getOrNull()
    ?.takeIf { it.number != 0 && it.start != 0L }

fun DataSnapshot.toWar(): War? = runCatching { getValue(War::class.java) }.getOrNull()
    ?.takeIf { it.id != 0L && it.teamHost.isNotEmpty() && it.teamOpponent.isNotEmpty() }
    ?.let { war ->
        war.copy(
            tracks = war.tracks.filter { it.id != 0L }.map { track ->
                track.copy(
                    positions = track.positions.filter { it.playerId.isNotEmpty() },
                    shocks = track.shocks?.filter { it.playerId.isNotEmpty() }
                )
            },
            penalties = war.penalties.filter { it.teamId.isNotEmpty() },
            scores = war.scores.filter { it.teamId.isNotEmpty() }
        )
    }
