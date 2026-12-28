package fr.harmoniamk.statsmkworld.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.WorkerParameters
import androidx.work.await
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.enqueueUniquePeriodicWork
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.sendNotification
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.TournamentRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.FetchUseCaseInterface
import kotlinx.coroutines.flow.firstOrNull

@HiltWorker
class UpdateDataWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val fetchUseCase: FetchUseCaseInterface,
    private val tournamentRepository: TournamentRepositoryInterface
    ): MKCoroutineWorker(context = context, workerParams = workerParams) {

    override suspend fun task() {
        // Déconnecté, aucun joueur : rien à synchroniser.
        val playerId = dataStoreRepository.mkcPlayer.firstOrNull()?.id
        val teamId = playerId?.let { fetchUseCase.fetchData(it.toString(), null) }
        // Nouvelle saison d'un tournoi officiel prise en compte sans release.
        val tournamentsRead = tournamentRepository.fetchTournaments()
        if (playerId == null) {
            if (!tournamentsRead) throw NetworkReadException("Lecture des tournois en échec")
            return
        }
        if (teamId == null) {
            // Sans roster mkworld, rien à reprendre ; sinon l'exception déclenche une nouvelle tentative.
            if (dataStoreRepository.mkcPlayer.firstOrNull()?.mkWorldRoster() != null) throw NetworkReadException("Synchro en échec")
            return
        }
        if (!tournamentsRead) throw NetworkReadException("Lecture des tournois en échec")
        if (dataStoreRepository.notifEnabled.firstOrNull() == true)
            context.sendNotification(context.getString(R.string.worker_data_updated))
    }

    // Sans recalage, WorkManager compte 24 h depuis la fin du passage et l'heure dérive.
    override suspend fun onRunEnd() {
        if (MKWorkerBuilder.ONE_TIME_TAG in tags) return
        context.enqueueUniquePeriodicWork<UpdateDataWorker>(ExistingPeriodicWorkPolicy.UPDATE).await()
    }
}
