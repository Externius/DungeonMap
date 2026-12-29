package externius.rdmg.viewmodels

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.database.AppDatabase
import externius.rdmg.database.DungeonDao
import externius.rdmg.database.DungeonEntity
import externius.rdmg.helpers.YesNoOptions
import externius.rdmg.models.DungeonTile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.time.Duration.Companion.milliseconds

import externius.rdmg.fakes.FakeThemeRepository

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class MainViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var application: Application
    private lateinit var database: AppDatabase
    private lateinit var dungeonDao: DungeonDao
    private lateinit var viewModel: MainViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        dungeonDao = database.dungeonDao()
        viewModel = MainViewModel(dungeonDao, FakeThemeRepository())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testDungeonSummariesFlow() = runTest {
        backgroundScope.launch {
            viewModel.dungeonSummaries.collect {}
        }
        withContext(Dispatchers.IO) {
            dungeonDao.deleteAll()
            dungeonDao.insert(createTestEntity("Dungeon MVM 1"))
        }

        val summaries = viewModel.dungeonSummaries.first { it.isNotEmpty() }
        assertEquals(1, summaries.size)
        assertEquals("Dungeon MVM 1", summaries[0].dungeonName)
    }

    @Test
    fun testGetDungeonById() = runTest {
        val id: Long
        withContext(Dispatchers.IO) {
            dungeonDao.deleteAll()
            id = dungeonDao.insert(createTestEntity("Dungeon MVM 2"))
        }

        val retrieved = viewModel.getDungeonById(id)
        assertNotNull(retrieved)
        assertEquals("Dungeon MVM 2", retrieved?.dungeonName)
    }

    @Test
    fun testDeleteDungeon() = runTest {
        val id: Long
        withContext(Dispatchers.IO) {
            dungeonDao.deleteAll()
            id = dungeonDao.insert(createTestEntity("Dungeon to delete"))
        }

        assertNotNull(viewModel.getDungeonById(id))
        viewModel.deleteDungeon(id)

        var retrieved: DungeonEntity? = null
        var attempts = 0
        while (attempts < 20) {
            retrieved = viewModel.getDungeonById(id)
            if (retrieved == null) break
            kotlinx.coroutines.delay(50.milliseconds)
            attempts++
        }
        assertNull(retrieved)
    }

    @Test
    fun testDeleteAllDungeons() = runTest {
        backgroundScope.launch {
            viewModel.dungeonSummaries.collect {}
        }
        withContext(Dispatchers.IO) {
            dungeonDao.deleteAll()
            dungeonDao.insert(createTestEntity("Dungeon A"))
            dungeonDao.insert(createTestEntity("Dungeon B"))
        }

        viewModel.deleteAllDungeons()

        val summaries = viewModel.dungeonSummaries.first { it.isEmpty() }
        assertTrue(summaries.isEmpty())
    }

    @Test
    fun testSetFromEntity_normalizesCorridorsDeadEndsAndMonsterType() = runTest {
        val entity = createTestEntity("Dungeon Test").copy(
            corridors = YesNoOptions.YES,
            deadEnds = YesNoOptions.NO,
            monsterType = "aberration, beast"
        )
        viewModel.setFromEntity(entity)
        val formState = viewModel.formState.value
        assertEquals(YesNoOptions.YES, formState.corridors)
        assertEquals(YesNoOptions.NO, formState.deadEnds)
        assertEquals("Aberration, Beast", formState.monsterType)
    }

    @Test
    fun testSelectDungeon_loadsEntityAndInvokesCallback() = runTest {
        var id: Long = -1L
        withContext(Dispatchers.IO) {
            dungeonDao.deleteAll()
            id = dungeonDao.insert(
                createTestEntity("Dungeon Select Unique").copy(
                    partyLevel = "10",
                    partySize = "6"
                )
            )
        }
        val entityInDb = dungeonDao.getDungeonById(id)
        assertNotNull("Entity should exist in DB", entityInDb)

        var callbackInvoked = false
        val job = viewModel.selectDungeon(id) {
            callbackInvoked = true
        }
        job.join()

        val formState = viewModel.formState.value
        assertEquals("10", formState.partyLevel)
        assertEquals("6", formState.partySize)
        assertTrue(callbackInvoked)
    }

    @Test
    fun testSelectDungeon_nonExistentId_doesNotInvokeCallback() = runTest {
        withContext(Dispatchers.IO) {
            dungeonDao.deleteAll()
        }

        var callbackInvoked = false
        val job = viewModel.selectDungeon(9999L) {
            callbackInvoked = true
        }
        job.join()

        assertFalse(callbackInvoked)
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
