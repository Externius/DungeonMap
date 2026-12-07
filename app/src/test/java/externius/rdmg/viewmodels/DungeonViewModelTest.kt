package externius.rdmg.viewmodels

import android.app.Application
import android.os.Bundle
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.R
import externius.rdmg.database.AppDatabase
import externius.rdmg.database.DungeonConstants
import externius.rdmg.database.DungeonDao
import externius.rdmg.database.DungeonEntity
import externius.rdmg.helpers.DungeonHelper
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.EditPopupState
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.DungeonSize
import externius.rdmg.models.enums.Textures
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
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
import java.util.Random

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class DungeonViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private lateinit var application: Application
    private lateinit var database: AppDatabase
    private lateinit var dungeonDao: DungeonDao
    private lateinit var dungeonHelper: DungeonHelper
    private lateinit var viewModel: DungeonViewModel

    @Before
    fun setUp() {
        application = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(application, AppDatabase::class.java)
            .allowMainThreadQueries()
            .setQueryExecutor(mainDispatcherRule.testDispatcher.asExecutor())
            .setTransactionExecutor(mainDispatcherRule.testDispatcher.asExecutor())
            .build()
        dungeonDao = database.dungeonDao()
        dungeonHelper = DungeonHelper(
            Json { ignoreUnknownKeys = true; encodeDefaults = true; isLenient = true },
            Random(),
        )
        viewModel = DungeonViewModel(
            dungeonDao = dungeonDao,
            dungeonHelper = dungeonHelper,
            savedStateHandle = SavedStateHandle(),
            defaultDispatcher = mainDispatcherRule.testDispatcher,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testInitDungeonWithExistingIdLoadsFromDatabase() = runTest {
        val entity = createTestEntity("Database Test Dungeon")
        val id = dungeonDao.insert(entity)
        val bundle = Bundle().apply {
            putLong(DungeonConstants.DUNGEON_ID, id)
        }

        viewModel.initDungeon(bundle, jsonMonster = "", jsonTreasure = "", area = 500)

        val state = viewModel.uiState.value
        assertEquals(id, state.dungeonId)
        assertEquals("Database Test Dungeon", state.loadedEntity?.dungeonName)
    }

    @Test
    fun testInitDungeonWithMainActivityDungeonIdKeyLoadsFromDatabase() = runTest {
        val entity = createTestEntity("MainActivity Extra Key Dungeon")
        val id = dungeonDao.insert(entity)
        val bundle = Bundle().apply {
            putLong("DUNGEON_ID", id)
        }

        viewModel.initDungeon(bundle, jsonMonster = "", jsonTreasure = "", area = 500)

        val state = viewModel.uiState.value
        assertEquals(id, state.dungeonId)
        assertEquals("MainActivity Extra Key Dungeon", state.loadedEntity?.dungeonName)
    }

    @Test
    fun testRetainDungeonDataInViewModel() {
        val tiles = listOf(listOf(DungeonTile(0, 0)))
        val roomDesc = mutableListOf(
            RoomDescription(
                "Room 1",
                "10 Gp",
                "Giant Wolf Spider (CR: 1/4) 50 XP",
                "Door N",
            ),
        )
        val trapDesc = mutableListOf(TrapDescription("Trap 1", "Pit"))
        val monsterDesc =
            mutableListOf(RoamingMonsterDescription("Monster 1", "Orc"))

        viewModel.loadedDungeon = tiles
        viewModel.loadedRoomDescription = roomDesc
        viewModel.loadedTrapDescription = trapDesc
        viewModel.loadedRoamingMonsterDescription = monsterDesc

        assertEquals(tiles, viewModel.loadedDungeon)
        assertEquals(roomDesc, viewModel.loadedRoomDescription)
        assertEquals(trapDesc, viewModel.loadedTrapDescription)
        assertEquals(monsterDesc, viewModel.loadedRoamingMonsterDescription)
    }

    @Test
    fun testDungeonUiStateFlowEmissions() {
        assertEquals(-1L, viewModel.uiState.value.dungeonId)

        viewModel.dungeonId = 42L
        assertEquals(42L, viewModel.uiState.value.dungeonId)

        val roomDesc = listOf(
            RoomDescription("Room 1", "10 Gold", "Goblin", "Door E")
        )
        viewModel.loadedRoomDescription = roomDesc.toMutableList()

        val state = viewModel.uiState.value
        assertEquals(42L, state.dungeonId)
        assertEquals(roomDesc, state.loadedRoomDescription)
    }

    @Test
    fun testRetainEditPopupStateInSavedStateHandle() {
        val savedStateHandle = SavedStateHandle()
        val testViewModel = DungeonViewModel(
            dungeonDao = dungeonDao,
            dungeonHelper = dungeonHelper,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
        )

        val roomPopupState = EditPopupState(
            index = 1,
            texture = Textures.ROOM,
            monsterText = "Updated Monster",
            treasureText = "Updated Treasure",
        )
        testViewModel.editPopupState = roomPopupState

        assertEquals(roomPopupState, testViewModel.editPopupState)

        var recreatedViewModel = DungeonViewModel(
            dungeonDao = dungeonDao,
            dungeonHelper = dungeonHelper,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
        )
        assertEquals(roomPopupState, recreatedViewModel.editPopupState)

        val trapPopupState = EditPopupState(
            index = 0,
            texture = Textures.TRAP,
            descriptionText = "Updated Trap Description",
        )
        testViewModel.editPopupState = trapPopupState
        recreatedViewModel = DungeonViewModel(
            dungeonDao = dungeonDao,
            dungeonHelper = dungeonHelper,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
        )
        assertEquals(trapPopupState, recreatedViewModel.editPopupState)
    }

    @Test
    fun testInitDungeonParsesExtrasAndGeneratesNewDungeon() = runTest {
        val bundle = Bundle().apply {
            putString(DungeonConstants.DUNGEON_DIFFICULTY, "Hard")
            putString(DungeonConstants.DUNGEON_SIZE, "Medium")
            putString(DungeonConstants.CORRIDORS, "YES")
        }

        viewModel.initDungeon(bundle, jsonMonster = "", jsonTreasure = "", area = 500)

        val state = viewModel.uiState.value
        assertEquals(DungeonDifficulty.Hard, state.dungeonConfig.dungeonDifficultyEnum)
        assertEquals(DungeonSize.Medium, state.dungeonConfig.dungeonSizeEnum)
        assertTrue(state.dungeonConfig.hasCorridor)
        assertNotNull(state.loadedDungeon)
    }

    @Test
    fun testInitDungeonHandlesNonStringBundleExtrasWithoutCrashing() = runTest {
        val bundle = Bundle().apply {
            putLong("SOME_LONG_KEY", 12345L)
            putInt("SOME_INT_KEY", 42)
            putBoolean("SOME_BOOL_KEY", true)
            putString(DungeonConstants.DUNGEON_DIFFICULTY, "Hard")
        }

        viewModel.initDungeon(bundle, jsonMonster = "", jsonTreasure = "", area = 500)

        val state = viewModel.uiState.value
        assertEquals("12345", state.dungeonConfig.rawExtras["SOME_LONG_KEY"])
        assertEquals("42", state.dungeonConfig.rawExtras["SOME_INT_KEY"])
        assertEquals("true", state.dungeonConfig.rawExtras["SOME_BOOL_KEY"])
        assertEquals(DungeonDifficulty.Hard, state.dungeonConfig.dungeonDifficultyEnum)
    }

    @Test
    fun testSaveDataInsertsNewDungeonAndEmitsToastEvent() = runTest {
        viewModel.loadedDungeon = listOf(listOf(DungeonTile(99999, 88888)))
        viewModel.loadedRoomDescription = emptyList()
        viewModel.loadedTrapDescription = emptyList()
        viewModel.loadedRoamingMonsterDescription = emptyList()

        viewModel.saveData()

        val state = viewModel.uiState.value
        assertTrue("Saved dungeonId should be positive", state.dungeonId > 0)
        assertNotNull(state.loadedEntity)

        val event = viewModel.uiEvent.first()
        assertTrue(event is DungeonUiEvent.ShowToastRes)
        assertEquals(R.string.dungeon_saved, (event as DungeonUiEvent.ShowToastRes).messageResId)
    }

    @Test
    fun testOnExportClickedEmitsEventsCorrectly() = runTest {
        viewModel.onExportClicked(isStorageWritable = true)

        val event = viewModel.uiEvent.first()
        assertTrue(event is DungeonUiEvent.LaunchExportPicker)

        viewModel.onExportCompleted(success = true)
        assertTrue(viewModel.uiState.value.isExported)

        viewModel.onExportClicked(isStorageWritable = true)
        val secondEvent = viewModel.uiEvent.first()
        assertTrue(secondEvent is DungeonUiEvent.ShowToastRes)
        assertEquals(
            R.string.dungeon_already_exported,
            (secondEvent as DungeonUiEvent.ShowToastRes).messageResId
        )
    }

    @Test
    fun testGenerateDungeonHandlesErrorGracefully() = runTest {
        viewModel.generateDungeon(0)

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        val event = viewModel.uiEvent.first()
        assertTrue(event is DungeonUiEvent.ShowToastRes)
        assertEquals(
            R.string.dungeon_generation_error,
            (event as DungeonUiEvent.ShowToastRes).messageResId
        )
    }

    @Test
    fun testUpdateRoomDescriptionAtUpdatesStateAndClearsEditPopupState() = runTest {
        val initialRoom = RoomDescription("Room 1", "Treasures: Gold", "Monsters: Orc", "Doors: N")
        viewModel.loadedRoomDescription = listOf(initialRoom)
        viewModel.editPopupState =
            EditPopupState(index = 0, texture = Textures.ROOM, monsterText = "Orc")

        val updatedRoom =
            RoomDescription("Room 1", "Treasures: Gold", "Monsters: 5x Goblins", "Doors: N")
        viewModel.updateRoomDescriptionAt(0, updatedRoom)

        val state = viewModel.uiState.value
        assertEquals(updatedRoom, state.loadedRoomDescription?.get(0))
        assertNull(state.editPopupState)
        assertNull(viewModel.editPopupState)
    }

    @Test
    fun testUpdateTrapDescriptionAtUpdatesStateAndClearsEditPopupState() = runTest {
        val initialTrap = TrapDescription("Trap #1", "Spike pit")
        viewModel.loadedTrapDescription = listOf(initialTrap)
        viewModel.editPopupState =
            EditPopupState(index = 0, texture = Textures.TRAP, descriptionText = "Spike pit")

        val updatedTrap = TrapDescription("Trap #1", "Poison dart trap")
        viewModel.updateTrapDescriptionAt(0, updatedTrap)

        val state = viewModel.uiState.value
        assertEquals(updatedTrap, state.loadedTrapDescription?.get(0))
        assertNull(state.editPopupState)
        assertNull(viewModel.editPopupState)
    }

    @Test
    fun testUpdateRoamingMonsterDescriptionAtUpdatesStateAndClearsEditPopupState() = runTest {
        val initialMonster = RoamingMonsterDescription("Monster #1", "1x Bugbear")
        viewModel.loadedRoamingMonsterDescription = listOf(initialMonster)
        viewModel.editPopupState = EditPopupState(
            index = 0,
            texture = Textures.ROAMING_MONSTER,
            descriptionText = "1x Bugbear"
        )

        val updatedMonster = RoamingMonsterDescription("Monster #1", "2x Minotaurs")
        viewModel.updateRoamingMonsterDescriptionAt(0, updatedMonster)

        val state = viewModel.uiState.value
        assertEquals(updatedMonster, state.loadedRoamingMonsterDescription?.get(0))
        assertNull(state.editPopupState)
        assertNull(viewModel.editPopupState)
    }

    @Test
    fun testInitDungeon_setsThemeInDungeonConfig() = runTest {
        val bundle = Bundle().apply {
            putString("THEME", "Light")
        }
        viewModel.initDungeon(bundle, null, null, 100)
        val state = viewModel.uiState.value
        assertEquals("light", state.dungeonConfig.theme)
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
            corridors = "YES",
            monsterType = "any",
            deadEnds = "NO",
            roamingMonsters = "Few",
            dungeonCreated = LocalDate.now().toString()
        )
    }
}
