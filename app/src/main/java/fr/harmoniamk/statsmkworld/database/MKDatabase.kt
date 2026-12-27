package fr.harmoniamk.statsmkworld.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.DeleteColumn
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.AutoMigrationSpec
import fr.harmoniamk.statsmkworld.database.converters.RosterInfoConverter
import fr.harmoniamk.statsmkworld.database.converters.StringConverter
import fr.harmoniamk.statsmkworld.database.converters.WarPenaltyConverter
import fr.harmoniamk.statsmkworld.database.converters.WarScoreConverter
import fr.harmoniamk.statsmkworld.database.converters.WarTrackConverter
import fr.harmoniamk.statsmkworld.database.dao.PlayerDao
import fr.harmoniamk.statsmkworld.database.dao.SeasonDao
import fr.harmoniamk.statsmkworld.database.dao.TeamDao
import fr.harmoniamk.statsmkworld.database.dao.TournamentDao
import fr.harmoniamk.statsmkworld.database.dao.WarDao
import fr.harmoniamk.statsmkworld.database.entities.PlayerEntity
import fr.harmoniamk.statsmkworld.database.entities.SeasonEntity
import fr.harmoniamk.statsmkworld.database.entities.TeamEntity
import fr.harmoniamk.statsmkworld.database.entities.TournamentEntity
import fr.harmoniamk.statsmkworld.database.entities.WarEntity

@TypeConverters(value = [WarTrackConverter::class, WarPenaltyConverter::class, StringConverter::class, WarScoreConverter::class, RosterInfoConverter::class])
// Sans migration déclarée, fallbackToDestructiveMigration efface les données (re-synchro).
@Database(entities = [WarEntity::class, PlayerEntity::class, TeamEntity::class, SeasonEntity::class, TournamentEntity::class], version = 11, autoMigrations = [AutoMigration(from = 10, to = 11, spec = MKDatabase.DeleteWarCreatedDate::class)])
abstract class MKDatabase : RoomDatabase() {

    @DeleteColumn(tableName = "WarEntity", columnName = "createdDate")
    class DeleteWarCreatedDate : AutoMigrationSpec

    abstract fun playerDao(): PlayerDao
    abstract fun teamDao(): TeamDao
    abstract fun warDao(): WarDao
    abstract fun seasonDao(): SeasonDao
    abstract fun tournamentDao(): TournamentDao
}
