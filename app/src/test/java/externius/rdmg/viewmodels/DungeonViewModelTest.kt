package externius.rdmg.viewmodels

import android.app.Application
import androidx.lifecycle.SavedStateHandle
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.R
import externius.rdmg.database.AppDatabase
import externius.rdmg.database.DungeonDao
import externius.rdmg.database.DungeonEntity
import externius.rdmg.helpers.DungeonHelper
import externius.rdmg.helpers.YesNoOptions
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.EditPopupState
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.DungeonSize
import externius.rdmg.models.enums.Textures
import externius.rdmg.fakes.FakeJsonResourceRepository
import externius.rdmg.ui.screens.MainFormState
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.time.LocalDate
import kotlin.random.Random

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
            Random.Default,
        )
        viewModel = DungeonViewModel(
            jsonResourceRepository = FakeJsonResourceRepository(application),
            dungeonDao = dungeonDao,
            dungeonHelper = dungeonHelper,
            savedStateHandle = SavedStateHandle(),
            defaultDispatcher = mainDispatcherRule.testDispatcher,
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun testInitDungeonWithExistingIdLoadsFromDatabase() = runTest {
        val entity = createTestEntity()
        val id = dungeonDao.insert(entity)

        viewModel.initDungeon(dungeonId = id, area = 500)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(id, state.dungeonId)
        assertEquals("Database Test Dungeon", state.loadedEntity?.dungeonName)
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
            jsonResourceRepository = FakeJsonResourceRepository(application),
            dungeonDao = dungeonDao,
            dungeonHelper = dungeonHelper,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
            ioDispatcher = mainDispatcherRule.testDispatcher,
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
            jsonResourceRepository = FakeJsonResourceRepository(application),
            dungeonDao = dungeonDao,
            dungeonHelper = dungeonHelper,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
        assertEquals(roomPopupState, recreatedViewModel.editPopupState)

        val trapPopupState = EditPopupState(
            index = 0,
            texture = Textures.TRAP,
            descriptionText = "Updated Trap Description",
        )
        testViewModel.editPopupState = trapPopupState
        recreatedViewModel = DungeonViewModel(
            jsonResourceRepository = FakeJsonResourceRepository(application),
            dungeonDao = dungeonDao,
            dungeonHelper = dungeonHelper,
            savedStateHandle = savedStateHandle,
            defaultDispatcher = mainDispatcherRule.testDispatcher,
            ioDispatcher = mainDispatcherRule.testDispatcher,
        )
        assertEquals(trapPopupState, recreatedViewModel.editPopupState)
    }

    @Test
    fun testInitDungeonParsesFormStateAndGeneratesNewDungeon() = runTest {
        val formState = MainFormState(
            dungeonDifficulty = DungeonDifficulty.Hard,
            dungeonSize = DungeonSize.Medium,
            corridors = YesNoOptions.YES,
        )

        viewModel.initDungeon(formState = formState, area = 500)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(DungeonDifficulty.Hard, state.dungeonConfig.dungeonDifficultyEnum)
        assertEquals(DungeonSize.Medium, state.dungeonConfig.dungeonSizeEnum)
        assertTrue(state.dungeonConfig.hasCorridor)
        assertNotNull(state.loadedDungeon)
    }

    @Test
    fun testSaveDataInsertsNewDungeonAndEmitsSnackbarEvent() = runTest {
        viewModel.loadedDungeon = listOf(listOf(DungeonTile(99999, 88888)))
        viewModel.loadedRoomDescription = emptyList()
        viewModel.loadedTrapDescription = emptyList()
        viewModel.loadedRoamingMonsterDescription = emptyList()

        viewModel.saveData()

        val state = viewModel.uiState.value
        assertTrue("Saved dungeonId should be positive", state.dungeonId > 0)
        assertNotNull(state.loadedEntity)

        val event = viewModel.uiEvent.first()
        assertTrue(event is DungeonUiEvent.ShowSnackbarRes)
        assertEquals(R.string.dungeon_saved, (event as DungeonUiEvent.ShowSnackbarRes).messageResId)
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
        assertTrue(secondEvent is DungeonUiEvent.ShowSnackbarRes)
        assertEquals(
            R.string.dungeon_already_exported,
            (secondEvent as DungeonUiEvent.ShowSnackbarRes).messageResId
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
    fun testOpenEditPopupUpdatesUiStateForRoom() = runTest {
        val room = RoomDescription("Room 1", "Treasures: Gold", "Monsters: Orc", "Doors: N")
        viewModel.loadedRoomDescription = listOf(room)

        viewModel.openEditPopup(0, Textures.ROOM)

        val popupState = viewModel.uiState.value.editPopupState
        assertNotNull(popupState)
        assertEquals(0, popupState?.index)
        assertEquals(Textures.ROOM, popupState?.texture)
        assertEquals("Orc", popupState?.monsterText)
        assertEquals("Gold", popupState?.treasureText)
    }

    @Test
    fun testOpenEditPopupUpdatesUiStateForTrap() = runTest {
        val trap = TrapDescription("Trap #1", "Spike pit")
        viewModel.loadedTrapDescription = listOf(trap)

        viewModel.openEditPopup(0, Textures.TRAP)

        val popupState = viewModel.uiState.value.editPopupState
        assertNotNull(popupState)
        assertEquals(0, popupState?.index)
        assertEquals(Textures.TRAP, popupState?.texture)
        assertEquals("Spike pit", popupState?.descriptionText)
    }

    @Test
    fun testUpdateEditPopupTextFunctionsUpdateState() = runTest {
        val room = RoomDescription("Room 1", "Treasures: Gold", "Monsters: Orc", "Doors: N")
        viewModel.loadedRoomDescription = listOf(room)
        viewModel.openEditPopup(0, Textures.ROOM)

        viewModel.updateEditPopupMonsterText("Goblin")
        viewModel.updateEditPopupTreasureText("Gems")

        val popupState = viewModel.uiState.value.editPopupState
        assertEquals("Goblin", popupState?.monsterText)
        assertEquals("Gems", popupState?.treasureText)

        viewModel.dismissEditPopup()
        assertNull(viewModel.uiState.value.editPopupState)
    }

    @Test
    fun testInitDungeon_setsThemeInDungeonConfig() = runTest {
        val formState = MainFormState(theme = "Light")
        viewModel.initDungeon(formState = formState, area = 100)
        testScheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals("light", state.dungeonConfig.theme)
    }

    @Test
    fun testInitDungeonWithExistingIdPreservesThemeFromFormState() = runTest {
        val entity = createTestEntity()
        val id = dungeonDao.insert(entity)
        val formState = MainFormState(theme = "Light")

        viewModel.initDungeon(dungeonId = id, formState = formState, area = 500)
        testScheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(id, state.dungeonId)
        assertEquals("light", state.dungeonConfig.theme)
    }

    @Test
    fun testInitDungeonRetainsLoadedDungeonOnOrientationChange() = runTest {
        val entity = createTestEntity()
        val id = dungeonDao.insert(entity)

        // 1. Initial load from database
        viewModel.initDungeon(dungeonId = id, area = 500)
        testScheduler.advanceUntilIdle()
        assertEquals(id, viewModel.uiState.value.dungeonId)

        // 2. User generates a new dungeon while viewing saved dungeon
        viewModel.generateDungeon(area = 500)
        testScheduler.advanceUntilIdle()
        val generatedTiles = viewModel.uiState.value.loadedDungeon
        assertEquals(-1L, viewModel.uiState.value.dungeonId)

        // 3. Screen rotates: initDungeon is called again with the original route parameter dungeonId = id
        viewModel.initDungeon(dungeonId = id, area = 500)
        testScheduler.advanceUntilIdle()

        // 4. Verify that the generated dungeon is retained and NOT overwritten by DB reload
        assertEquals(generatedTiles, viewModel.uiState.value.loadedDungeon)
        assertEquals(-1L, viewModel.uiState.value.dungeonId)
    }

    @Test
    fun testInitDungeonRetainsSavedDungeonOnOrientationChange() = runTest {
        // 1. Generate a new dungeon (route dungeonId = -1L)
        viewModel.initDungeon(dungeonId = -1L, area = 500)
        testScheduler.advanceUntilIdle()
        assertEquals(-1L, viewModel.uiState.value.dungeonId)
        val initialTiles = viewModel.uiState.value.loadedDungeon

        // 2. Save the dungeon
        viewModel.saveData()
        testScheduler.advanceUntilIdle()
        val savedId = viewModel.uiState.value.dungeonId
        assertTrue(savedId > 0)

        // 3. Screen rotates: initDungeon is called again with the original route parameter dungeonId = -1L
        viewModel.initDungeon(dungeonId = -1L, area = 500)
        testScheduler.advanceUntilIdle()

        // 4. Verify that the saved dungeon is retained and NOT replaced by a new generated dungeon
        assertEquals(savedId, viewModel.uiState.value.dungeonId)
        assertEquals(initialTiles, viewModel.uiState.value.loadedDungeon)
    }

    private fun createTestEntity(
        name: String = "Database Test Dungeon",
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
