package externius.rdmg.di

import android.content.Context
import androidx.room.Room
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import externius.rdmg.database.AppDatabase
import externius.rdmg.database.DungeonDao
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context.applicationContext,
            AppDatabase::class.java,
            "dungeons.db"
        )
            .addMigrations(
                AppDatabase.MIGRATION_1_4,
                AppDatabase.MIGRATION_2_4,
                AppDatabase.MIGRATION_3_4
            )
            .build()
    }

    @Provides
    fun provideDungeonDao(database: AppDatabase): DungeonDao {
        return database.dungeonDao()
    }
}
