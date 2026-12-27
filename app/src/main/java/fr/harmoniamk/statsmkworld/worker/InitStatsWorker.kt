package fr.harmoniamk.statsmkworld.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.WorkerParameters
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import fr.harmoniamk.statsmkworld.model.local.Tournament
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.DatabaseRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.SeasonRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.TournamentRepositoryInterface
import kotlinx.coroutines.flow.firstOrNull

/**
 * Worker one-shot enfilé à chaque démarrage (`MainViewModel`).
 * Rôle : **hydratation eager des saisons** — synchro RTDB → Room sans attendre le worker
 * périodique — et des tournois officiels tant que leur cache est incomplet ou non traduit
 * dans la langue du téléphone.
 *
 * Les stats ne sont pas mises en cache : les VM les recalculent à la demande. Le nom
 * `InitStatsWorker` est référencé par WorkManager : ne pas le renommer.
 */
@HiltWorker
class InitStatsWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted private val workerParams: WorkerParameters,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val seasonRepository: SeasonRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface,
    private val tournamentRepository: TournamentRepositoryInterface
) : MKCoroutineWorker(context = context, workerParams = workerParams) {

    override suspend fun task() {
        // Hydratation eager des saisons : synchro RTDB → Room à chaque onCreate, sans
        // attendre le worker périodique. Idempotent, rattachée à l'équipe (pas au roster).
        val seasonsRead = dataStoreRepository.mkcTeam.firstOrNull()?.id?.let { seasonRepository.fetchSeasons(it.toString()) }
        // Le worker périodique ne passe qu'à 4 h : sans cela, badges et fiches resteraient vides
        // jusqu'à la nuit suivante. Indépendant du joueur (données publiques).
        // Cache complet : seule la traduction est rattrapée (langue changée, modèle absent la veille).
        when (databaseRepository.getTournaments().firstOrNull().orEmpty().size < Tournament.entries.size) {
            true -> tournamentRepository.fetchTournaments()
            else -> tournamentRepository.translateTournaments()
        }
        // Après les tournois, qui ne dépendent pas de cette lecture : l'échec déclenche une nouvelle tentative.
        check(seasonsRead != false) { "Lecture des saisons en échec" }
    }
}
