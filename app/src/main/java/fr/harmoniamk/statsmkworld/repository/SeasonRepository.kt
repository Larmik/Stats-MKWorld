package fr.harmoniamk.statsmkworld.repository

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.model.firebase.Season
import fr.harmoniamk.statsmkworld.model.local.SeasonFilter
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository dédié aux saisons : agrège RTDB (source de vérité `seasons/{teamId}`)
 * et Room (cache).
 * - [fetchSeasons] : synchro RTDB → Room (`false` et cache intact en cas d'échec lecture) ;
 * - [startNewSeason] : clôt la saison courante et en ouvre une nouvelle (RTDB + Room) ;
 * - [startFirstSeasonIfNone] : saison 1 déclenchée par la première war de l'équipe ;
 * - [seasonFilter] / [select] : saison sélectionnée, globale à l'app (lue par tous les écrans filtrés).
 */
interface SeasonRepositoryInterface {
    val seasonFilter: StateFlow<SeasonFilter>
    fun select(filter: SeasonFilter)

    suspend fun fetchSeasons(teamId: String): Boolean
    suspend fun startNewSeason(teamId: String): Boolean

    /** Sans saison, crée la saison 1 débutant à [warStart] ; `false` si la lecture ou l'écriture échoue. */
    suspend fun startFirstSeasonIfNone(teamId: String, warStart: Long): Boolean
}

@Module
@InstallIn(SingletonComponent::class)
interface SeasonRepositoryModule {
    @Binds
    @Singleton
    fun bindRepository(impl: SeasonRepository): SeasonRepositoryInterface
}

class SeasonRepository @Inject constructor(
    private val firebaseRepository: FirebaseRepositoryInterface,
    private val databaseRepository: DatabaseRepositoryInterface
) : SeasonRepositoryInterface {
    private val _seasonFilter = MutableStateFlow<SeasonFilter>(SeasonFilter.Default)
    override val seasonFilter = _seasonFilter.asStateFlow()

    override fun select(filter: SeasonFilter) {
        _seasonFilter.value = filter
    }

    override suspend fun fetchSeasons(teamId: String): Boolean {
        // échec lecture Firebase → ne touche ni RTDB ni Room
        val remoteSeasons = firebaseRepository.getSeasons(teamId) ?: return false
        // Nœud absent (liste vide) : on vide le cache Room, sans écriture RTDB (pas de seed automatique).
        replaceCache(teamId, remoteSeasons)
        return true
    }

    override suspend fun startNewSeason(teamId: String): Boolean {
        // Lecture en échec ou saison illisible → abandon + toast au VM
        val seasons = firebaseRepository.getSeasons(teamId, strict = true) ?: return false
        // Saison ouverte pas encore commencée : la clore donnerait une fin avant son début.
        if (seasons.any { it.end == null && it.start > System.currentTimeMillis() }) return false

        // Bornes autour de minuit dans le fuseau de l'APPAREIL : la saison courante se
        // termine le jour du clic à 23:59, la nouvelle commence le lendemain à 00:01.
        val zone = ZoneId.systemDefault()
        val clickDay = Instant.ofEpochMilli(System.currentTimeMillis()).atZone(zone).toLocalDate()
        val closeEnd = clickDay.atTime(23, 59).atZone(zone).toInstant().toEpochMilli()
        val newStart = clickDay.plusDays(1).atTime(0, 1).atZone(zone).toInstant().toEpochMilli()

        val updated = if (seasons.isEmpty()) {
            // Aucune saison → crée la saison #1 dès minuit (les wars du jour y sont comptées)
            listOf(Season(number = 1, start = clickDay.atStartOfDay(zone).toInstant().toEpochMilli(), end = null))
        } else {
            // Clôt la saison en cours (end == null), ouvre une nouvelle (numéro incrémenté).
            val currentNumber = seasons.maxOfOrNull { it.number } ?: 0
            seasons.map { season ->
                if (season.end == null) season.copy(end = closeEnd) else season
            } + Season(number = currentNumber + 1, start = newStart, end = null)
        }

        return saveSeasons(teamId, updated)
    }

    override suspend fun startFirstSeasonIfNone(teamId: String, warStart: Long): Boolean {
        // Room d'abord : évite une lecture RTDB (jusqu'à 10 s hors ligne) à chaque création de war.
        if (databaseRepository.getSeasons().firstOrNull().orEmpty().isNotEmpty()) return true
        // Lecture stricte : un historique illisible n'est pas remplacé par la saison 1.
        val seasons = firebaseRepository.getSeasons(teamId, strict = true) ?: return false
        if (seasons.isNotEmpty()) return true
        return saveSeasons(teamId, listOf(Season(number = 1, start = warStart, end = null)))
    }

    // Room n'est réécrit qu'après confirmation de l'écriture Firebase.
    private suspend fun saveSeasons(teamId: String, seasons: List<Season>): Boolean {
        if (!firebaseRepository.writeSeasons(teamId, seasons)) return false
        replaceCache(teamId, seasons)
        return true
    }

    // Non annulable : un délai dépassé entre purge et réécriture laisserait Room sans saison.
    private suspend fun replaceCache(teamId: String, seasons: List<Season>) = withContext(NonCancellable) {
        databaseRepository.clearSeasons()
        databaseRepository.writeSeasons(seasons.map { SeasonEntity(teamId, it) })
    }
}
