package externius.rdmg.database

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.helpers.YesNoOptions
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.nullValue
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class AppDatabaseTest {

    private lateinit var database: AppDatabase
    private lateinit var dungeonDao: DungeonDao

    @Before
    fun createDb() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        database = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dungeonDao = database.dungeonDao()
    }

    @After
    fun closeDb() {
        database.close()
    }

    @Test
    fun testInsertAndGetById() = runTest {
        val testTiles = listOf(listOf(DungeonTile(1, 1)))
        val entity = createTestEntity("Dungeon 1", testTiles)
        val id = dungeonDao.insert(entity)
        assertTrue("Inserted Id should be positive", id > 0)

        val retrieved = dungeonDao.getDungeonById(id)
        assertNotNull("Retrieved entity should not be null", retrieved)
        assertEquals("Dungeon 1", retrieved?.dungeonName)
        assertNotNull(retrieved?.loadedDungeon)
        assertEquals(1, retrieved?.loadedDungeon?.size)
        assertEquals("Medium", retrieved?.dungeonDifficulty)
        assertEquals("4", retrieved?.partySize)
    }

    @Test
    fun testGetDungeonSummaries() = runTest {
        val entity1 = createTestEntity("Dungeon_Alpha")
        val entity2 = createTestEntity("Dungeon_Beta")

        val id1 = dungeonDao.insert(entity1)
        val id2 = dungeonDao.insert(entity2)

        val summaries = dungeonDao.getDungeonSummaries()
        assertEquals(2, summaries.size)

        val ids = summaries.map { it.id }
        assertTrue(ids.contains(id1))
        assertTrue(ids.contains(id2))

        val names = summaries.map { it.dungeonName }
        assertTrue(names.contains("Dungeon_Alpha"))
        assertTrue(names.contains("Dungeon_Beta"))
    }

    @Test
    fun testGetDungeonSummariesFlow() = runTest {
        dungeonDao.insert(createTestEntity("Dungeon_Flow"))

        val summaries = dungeonDao.getDungeonSummariesFlow().first()
        assertEquals(1, summaries.size)
        assertEquals("Dungeon_Flow", summaries[0].dungeonName)
    }

    @Test
    fun testUpdateDungeon() = runTest {
        val entity = createTestEntity("Dungeon_Initial")
        val id = dungeonDao.insert(entity)

        val initial = dungeonDao.getDungeonById(id)
        assertNotNull(initial)

        val room1 = RoomDescription("Room 1")
        val trap1 = TrapDescription("Trap 1")
        val updatedEntity = initial!!.copy(
            loadedRoomDescription = listOf(room1),
            loadedTrapDescription = listOf(trap1)
        )
        val updatedRows = dungeonDao.update(updatedEntity)
        assertEquals(1, updatedRows)

        val reFetched = dungeonDao.getDungeonById(id)
        assertEquals(listOf(room1), reFetched?.loadedRoomDescription)
        assertEquals(listOf(trap1), reFetched?.loadedTrapDescription)
    }

    @Test
    fun testDeleteById() = runTest {
        val id = dungeonDao.insert(createTestEntity("Dungeon_To_Delete"))
        assertNotNull(dungeonDao.getDungeonById(id))

        val deletedRows = dungeonDao.deleteById(id)
        assertEquals(1, deletedRows)
        assertThat(dungeonDao.getDungeonById(id), nullValue())
    }

    @Test
    fun testDeleteAll() = runTest {
        dungeonDao.insert(createTestEntity("Test1"))
        dungeonDao.insert(createTestEntity("Test2"))
        assertEquals(2, dungeonDao.getDungeonSummaries().size)

        dungeonDao.deleteAll()
        assertEquals(0, dungeonDao.getDungeonSummaries().size)
    }

    private fun createTestEntity(
        name: String,
        loadedDungeon: List<List<DungeonTile>> = listOf(listOf(DungeonTile(name.hashCode(), 0)))
    ): DungeonEntity {
        return DungeonEntity(
            dungeonName = name,
            loadedDungeon = loadedDungeon,
            loadedRoomDescription = emptyList(),
            loadedTrapDescription = emptyList(),
            loadedRoamingMonsters = emptyList(),
            dungeonDifficulty = "Medium",
            partyLevel = "1",
            partySize = "4",
            treasureValue = "1.0",
            itemsRarity = "3",
            dungeonSize = "15",
            roomDensity = "20",
            roomSize = "20",
            traps = "Few",
            corridors = YesNoOptions.YES,
            monsterType = "any",
            deadEnds = YesNoOptions.NO,
            roamingMonsters = "Few",
            dungeonCreated = LocalDate.now().toString()
        )
    }
}
