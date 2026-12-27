package fr.harmoniamk.statsmkworld.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.WorkerParameters
import androidx.work.await
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import fr.harmoniamk.statsmkworld.R
import fr.harmoniamk.statsmkworld.extension.mkWorldRoster
import fr.harmoniamk.statsmkworld.extension.sendDebugNotification
import fr.harmoniamk.statsmkworld.repository.DataStoreRepositoryInterface
import fr.harmoniamk.statsmkworld.repository.TournamentRepositoryInterface
import fr.harmoniamk.statsmkworld.usecase.FetchUseCaseInterface
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.onEach

@HiltWorker
class UpdateDataWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted private val workerParams: WorkerParameters,
    private val dataStoreRepository: DataStoreRepositoryInterface,
    private val fetchUseCase: FetchUseCaseInterface,
    private val tournamentRepository: TournamentRepositoryInterface
    ): MKCoroutineWorker(context = context, workerParams = workerParams) {

    override suspend fun task() {
        // Déconnecté, l'id vaut 0 : rien à synchroniser.
        val playerId = dataStoreRepository.mkcPlayer.firstOrNull()?.id?.takeIf { it != 0L }
        val teamId = playerId?.let { fetchUseCase.fetchData(it.toString(), null) }
        // Nouvelle saison d'un tournoi officiel prise en compte sans release.
        tournamentRepository.fetchTournaments()
        if (playerId == null) return
        if (teamId == null) {
            // Sans roster mkworld, rien à reprendre ; sinon l'exception déclenche une nouvelle tentative.
            check(dataStoreRepository.mkcPlayer.firstOrNull()?.mkWorldRoster() == null) { "Synchro en échec" }
            return
        }
        if (dataStoreRepository.notifEnabled.firstOrNull() == true)
            context.sendDebugNotification(context.getString(R.string.worker_data_updated))
    }

    // Sans recalage, WorkManager compte 24 h depuis la fin du passage et l'heure dérive.
    override suspend fun onRunEnd() {
        if (MKWorkerBuilder.ONE_TIME_TAG in tags) return
        MKWorkerBuilder.enqueueUniquePeriodicWork<UpdateDataWorker>(context, ExistingPeriodicWorkPolicy.UPDATE).await()
    }
}
