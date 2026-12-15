package fr.harmoniamk.statsmkworld.usecase

import androidx.annotation.StringRes
import fr.harmoniamk.statsmkworld.R

/**
 * Callback de progression pour la chaîne de synchro unifiée.
 * Chaque étape est signalée une fois, dans l'ordre d'exécution.
 */
interface SyncProgressCallback {
    fun onStep(step: SyncStep)
    fun onError(message: String)
}

enum class SyncStep(
    @StringRes val labelRes: Int
) {
    FETCH_PLAYER(R.string.fetch_player),
    FETCH_TEAM(R.string.fetch_team),
    FETCH_ALLIES(R.string.fetch_allies),
    FETCH_TEAMS(R.string.fetch_opponents),
    FETCH_WARS(R.string.fetch_Wars),
    FETCH_SEASONS(R.string.fetch_seasons),
    DONE(R.string.fetch_done)
}
