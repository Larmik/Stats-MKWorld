package fr.harmoniamk.statsmkworld.database

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import fr.harmoniamk.statsmkworld.database.dao.PlayerDao
import fr.harmoniamk.statsmkworld.database.dao.SeasonDao
import fr.harmoniamk.statsmkworld.database.dao.TeamDao
import fr.harmoniamk.statsmkworld.database.dao.TournamentDao
import fr.harmoniamk.statsmkworld.database.dao.WarDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    // Même nom "mk_db" : les données locales existantes sont conservées.
    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): MKDatabase =
        Room.databaseBuilder(context, MKDatabase::class.java, "mk_db")
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides fun providePlayerDao(db: MKDatabase): PlayerDao = db.playerDao()
    @Provides fun provideTeamDao(db: MKDatabase): TeamDao = db.teamDao()
    @Provides fun provideWarDao(db: MKDatabase): WarDao = db.warDao()
    @Provides fun provideSeasonDao(db: MKDatabase): SeasonDao = db.seasonDao()
    @Provides fun provideTournamentDao(db: MKDatabase): TournamentDao = db.tournamentDao()
}
