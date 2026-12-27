package fr.harmoniamk.statsmkworld.usecase

/**
 * Callback de progression pour la chaîne de synchro unifiée.
 * Chaque étape est signalée une fois, dans l'ordre d'exécution.
 */
interface SyncProgressCallback {
    fun onStep(step: SyncStep)
    /**
     * Échec de la synchro à l'étape [step] : sortie immédiate (joueur, roster ou équipe introuvable,
     * délai global dépassé) ou, en fin de chaîne, première étape dont la lecture a échoué.
     */
    fun onError(step: SyncStep)
}

enum class SyncStep {
    FETCH_PLAYER,
    FETCH_TEAM,
    FETCH_ALLIES,
    FETCH_TEAMS,
    FETCH_WARS,
    FETCH_SEASONS,
    DONE
}