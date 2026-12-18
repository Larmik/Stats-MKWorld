package fr.harmoniamk.statsmkworld.repository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.model.firebase.Season
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository dédié aux saisons : agrège RTDB (source de vérité `seasons/{teamId}`)
 * et Room (cache).
 * - [fetchSeasons] : synchro RTDB → Room (ne fait rien en cas d'échec lecture) ;
 * - [startNewSeason] : clôt la saison courante et en ouvre une nouvelle (RTDB + Room).
 */
interface SeasonRepositoryInterface {
    suspend fun fetchSeasons(teamId: String)
    suspend fun startNewSeason(teamId: String): Boolean
}

@FlowPreview
@ExperimentalCoroutinesApi
@Module
@InstallIn(SingletonComponent::class)
interface SeasonRepositoryModule {
    @Binds
    @Singleton
    fun bindRepository(impl: SeasonRepository): SeasonRepositoryInterface
}

@FlowPreview
@ExperimentalCoroutinesApi
class SeasonRepository @Inject constructor(
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface
) : SeasonRepositoryInterface {

    override suspend fun fetchSeasons(teamId: String) {
        // échec lecture Firebase → ne touche ni RTDB ni Room
        val remoteSeasons = firebaseRepository.getSeasons(teamId) ?: return
        // Si le nœud n'existe pas (snapshot.exists() == false), on ne touche pas au cache Room
        // pour préserver les données existantes ; on n'écrit non plus en RTDB (pas de seed automatique).
        if (remoteSeasons.isEmpty()) return
        databaseRepository.clearSeasons()
        databaseRepository.writeSeasons(remoteSeasons.map { SeasonEntity(teamId, it) })
    }

    override suspend fun startNewSeason(teamId: String): Boolean {
        // échec lecture Firebase → abandon + toast au VM
        val seasons = firebaseRepository.getSeasons(teamId) ?: return false

        // Bornes autour de minuit dans le fuseau de l'APPAREIL : la saison courante se
        // termine le jour du clic à 23:59, la nouvelle commence le lendemain à 00:01.
        val zone = ZoneId.systemDefault()
        val clickDay = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone).toLocalDate()
        val closeEnd = clickDay.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
        val newStart = clickDay.plusDays(1).atTime(0, 1).atZone(zone).toInstant().toEpochMilli()

        val updated = if (seasons.isEmpty()) {
            // Aucune saison → crée la saison #1
            listOf(Season(number = 1, start = newStart, end = null))
        } else {
            // Clôt la saison en cours (end == null), ouvre une nouvelle (numéro incrémenté).
            val currentNumber = seasons.maxOfOrNull { it.number } ?: 0
            seasons.map { season ->
                if (season.end == null) season.copy(end = closeEnd) else season
            } + Season(number = currentNumber + 1, start = newStart, end = null)
        }

        // writeSeasons attend la Task Firebase (pont suspendCancellableCoroutine) ;
        // on n'écrit en Room qu'en cas de succès Firebase.
        try {
            firebaseRepository.writeSeasons(teamId, updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Échec écriture Firebase → pas de écriture Room, retourner échec
            return false
        }
        // Room réécrit seulement en cas de succès Firebase
        databaseRepository.clearSeasons()
        databaseRepository.writeSeasons(updated.map { SeasonEntity(teamId, it) })
        return true
    }
}
