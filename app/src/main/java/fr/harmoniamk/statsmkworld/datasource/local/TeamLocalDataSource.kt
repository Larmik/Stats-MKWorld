package fr.harmoniamk.statsmkworld.datasource.local

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.dao.TeamDao
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface TeamLocalDataSourceInterface {
    fun getAll(): Flow<List<TeamEntity>>
    suspend fun bulkInsert(teams: List<TeamEntity>)
    suspend fun clear()
}

@FlowPreview
@ExperimentalCoroutinesApi
@Module
@InstallIn(SingletonComponent::class)
interface TeamLocalDataSourceModule {
    @Singleton
    @Binds
    fun bind(impl: TeamLocalDataSource): TeamLocalDataSourceInterface
}

@FlowPreview
@ExperimentalCoroutinesApi
class TeamLocalDataSource @Inject constructor(private val dao: TeamDao) : TeamLocalDataSourceInterface {

    override fun getAll(): Flow<List<TeamEntity>> = dao.getAll()
    override suspend fun bulkInsert(teams: List<TeamEntity>) = dao.bulkInsert(teams)
    override suspend fun clear() = dao.clear()

}