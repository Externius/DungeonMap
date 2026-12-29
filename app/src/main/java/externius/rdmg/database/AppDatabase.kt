package externius.rdmg.database

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DungeonEntity::class],
    version = 4,
    exportSchema = true
)
@TypeConverters(RoomTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dungeonDao(): DungeonDao

    companion object {
        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `dungeons_new` (
                        `_id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `DUNGEON_NAME` TEXT,
                        `LOADED_DUNGEON` TEXT NOT NULL,
                        `LOADED_ROOM_DESCRIPTION` TEXT,
                        `LOADED_TRAP_DESCRIPTION` TEXT,
                        `LOADED_ROAMING_MONSTERS` TEXT,
                        `DUNGEON_DIFFICULTY` TEXT,
                        `PARTY_LEVEL` TEXT,
                        `PARTY_SIZE` TEXT,
                        `TREASURE_VALUE` TEXT,
                        `ITEMS_RARITY` TEXT,
                        `DUNGEON_SIZE` TEXT,
                        `ROOM_DENSITY` TEXT,
                        `ROOM_SIZE` TEXT,
                        `TRAPS` TEXT,
                        `CORRIDORS` TEXT,
                        `MONSTER_TYPE` TEXT,
                        `DEAD_ENDS` TEXT,
                        `ROAMING_MONSTERS` TEXT,
                        `DUNGEON_CREATED` TEXT DEFAULT CURRENT_TIMESTAMP
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO `dungeons_new` (
                        `_id`, `DUNGEON_NAME`, `LOADED_DUNGEON`, `LOADED_ROOM_DESCRIPTION`,
                        `LOADED_TRAP_DESCRIPTION`, `LOADED_ROAMING_MONSTERS`, `DUNGEON_DIFFICULTY`,
                        `PARTY_LEVEL`, `PARTY_SIZE`, `TREASURE_VALUE`, `ITEMS_RARITY`, `DUNGEON_SIZE`,
                        `ROOM_DENSITY`, `ROOM_SIZE`, `TRAPS`, `CORRIDORS`, `MONSTER_TYPE`, `DEAD_ENDS`,
                        `ROAMING_MONSTERS`, `DUNGEON_CREATED`
                    )
                    SELECT 
                        `_id`, `DUNGEON_NAME`, `LOADED_DUNGEON`, `LOADED_ROOM_DESCRIPTION`,
                        `LOADED_TRAP_DESCRIPTION`, `LOADED_ROAMING_MONSTERS`, `DUNGEON_DIFFICULTY`,
                        `PARTY_LEVEL`, `PARTY_SIZE`, `TREASURE_VALUE`, `ITEMS_RARITY`, `DUNGEON_SIZE`,
                        `ROOM_DENSITY`, `ROOM_SIZE`, `TRAPS`, `CORRIDORS`, `MONSTER_TYPE`, `DEAD_ENDS`,
                        `ROAMING_MONSTERS`, COALESCE(`DUNGEON_CREATED`, CURRENT_TIMESTAMP)
                    FROM `dungeons`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `dungeons`")
                db.execSQL("ALTER TABLE `dungeons_new` RENAME TO `dungeons`")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_dungeons_LOADED_DUNGEON` ON `dungeons` (`LOADED_DUNGEON`)")
            }
        }

        private fun hasColumn(
            db: SupportSQLiteDatabase,
            columnName: String,
        ): Boolean {
            db.query("PRAGMA table_info(`${DungeonConstants.TABLE_DUNGEONS}`)").use { cursor ->
                val nameIndex = cursor.getColumnIndex("name")
                if (nameIndex != -1) {
                    while (cursor.moveToNext()) {
                        if (cursor.getString(nameIndex).equals(columnName, ignoreCase = true)) {
                            return true
                        }
                    }
                }
            }
            return false
        }

        val MIGRATION_1_4 = object : Migration(1, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, DungeonConstants.ROAMING_MONSTERS)) {
                    db.execSQL("ALTER TABLE `${DungeonConstants.TABLE_DUNGEONS}` ADD COLUMN `${DungeonConstants.ROAMING_MONSTERS}` TEXT;")
                }
                if (!hasColumn(db, DungeonConstants.LOADED_ROAMING_MONSTERS)) {
                    db.execSQL("ALTER TABLE `${DungeonConstants.TABLE_DUNGEONS}` ADD COLUMN `${DungeonConstants.LOADED_ROAMING_MONSTERS}` TEXT;")
                }
                MIGRATION_3_4.migrate(db)
            }
        }

        val MIGRATION_2_4 = object : Migration(2, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                if (!hasColumn(db, DungeonConstants.LOADED_ROAMING_MONSTERS)) {
                    db.execSQL("ALTER TABLE `${DungeonConstants.TABLE_DUNGEONS}` ADD COLUMN `${DungeonConstants.LOADED_ROAMING_MONSTERS}` TEXT;")
                }
                MIGRATION_3_4.migrate(db)
            }
        }
    }
}
