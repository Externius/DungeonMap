package externius.rdmg.viewmodels

import android.content.Context
import android.database.sqlite.SQLiteConstraintException
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import externius.rdmg.R
import externius.rdmg.core.Dungeon
import externius.rdmg.core.DungeonNoCorridor
import externius.rdmg.database.DungeonDao
import externius.rdmg.database.DungeonEntity
import externius.rdmg.di.DefaultDispatcher
import externius.rdmg.di.IoDispatcher
import externius.rdmg.helpers.DungeonHelper
import externius.rdmg.helpers.ExportManager
import externius.rdmg.helpers.JsonResourceLoader
import externius.rdmg.helpers.YesNoOptions
import externius.rdmg.models.DungeonGenerationResult
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.EditPopupState
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.DungeonSize
import externius.rdmg.models.enums.ItemRarity
import externius.rdmg.models.enums.RoamingMonsterFrequency
import externius.rdmg.models.enums.RoomDensity
import externius.rdmg.models.enums.RoomSize
import externius.rdmg.models.enums.Textures
import externius.rdmg.models.enums.TrapFrequency
import externius.rdmg.models.enums.TreasureValue
import externius.rdmg.ui.dialogs.stripMonsterPrefix
import externius.rdmg.ui.dialogs.stripTreasurePrefix
import externius.rdmg.ui.screens.MainFormState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

data class DungeonConfig(
    val dungeonDifficultyEnum: DungeonDifficulty = DungeonDifficulty.Medium,
    val dungeonSizeEnum: DungeonSize = DungeonSize.Small,
    val roomDensityEnum: RoomDensity = RoomDensity.Low,
    val roomSizeEnum: RoomSize = RoomSize.Small,
    val trapFrequencyEnum: TrapFrequency = TrapFrequency.None,
    val roamingMonsterFrequencyEnum: RoamingMonsterFrequency = RoamingMonsterFrequency.None,
    val treasureValueEnum: TreasureValue = TreasureValue.Standard,
    val itemRarityEnum: ItemRarity = ItemRarity.Rare,
    val hasCorridor: Boolean = false,
    val hasDeadEnds: Boolean = false,
    val partyLevel: Int = 1,
    val partySize: Int = 4,
    val monsterType: String? = null,
    val theme: String? = null,
    val jsonMonster: String? = null,
    val jsonTreasure: String? = null,
) {
    val dungeonDifficulty: Int get() = dungeonDifficultyEnum.index
    val dungeonSize: Int get() = dungeonSizeEnum.gridValue
    val roomDensity: Int get() = roomDensityEnum.percentValue
    val roomSize: Int get() = roomSizeEnum.percentValue
    val traps: Int get() = trapFrequencyEnum.percentValue
    val roamingMonsters: Int get() = roamingMonsterFrequencyEnum.percentValue
    val treasureValue: Double get() = treasureValueEnum.multiplier
    val itemsRarity: Int get() = itemRarityEnum.level
}

fun MainFormState.toDungeonConfig(
    jsonMonster: String? = null,
    jsonTreasure: String? = null,
): DungeonConfig {
    return DungeonConfig(
        dungeonDifficultyEnum = dungeonDifficulty,
        dungeonSizeEnum = dungeonSize,
        roomDensityEnum = roomDensity,
        roomSizeEnum = roomSize,
        trapFrequencyEnum = traps,
        roamingMonsterFrequencyEnum = roamingMonsters,
        treasureValueEnum = treasureValue,
        itemRarityEnum = itemsRarity,
        hasCorridor = isCorridorsYes,
        hasDeadEnds = YesNoOptions.parse(deadEnds),
        partyLevel = partyLevel.toIntOrNull() ?: 1,
        partySize = partySize.toIntOrNull() ?: 4,
        monsterType = monsterType.takeIf { it.isNotBlank() }?.lowercase(),
        theme = theme.takeIf { it.isNotBlank() }?.lowercase(),
        jsonMonster = jsonMonster,
        jsonTreasure = jsonTreasure,
    )
}

fun DungeonEntity.toDungeonConfig(
    jsonMonster: String? = null,
    jsonTreasure: String? = null,
    fallbackTheme: String? = null,
): DungeonConfig {
    return DungeonConfig(
        dungeonDifficultyEnum = dungeonDifficulty?.let { DungeonDifficulty.fromString(it) }
            ?: DungeonDifficulty.Medium,
        dungeonSizeEnum = dungeonSize?.let { DungeonSize.fromString(it) }
            ?: DungeonSize.Small,
        roomDensityEnum = roomDensity?.let { RoomDensity.fromString(it) }
            ?: RoomDensity.Low,
        roomSizeEnum = roomSize?.let { RoomSize.fromString(it) }
            ?: RoomSize.Small,
        trapFrequencyEnum = traps?.let { TrapFrequency.fromString(it) }
            ?: TrapFrequency.None,
        roamingMonsterFrequencyEnum = roamingMonsters?.let { RoamingMonsterFrequency.fromString(it) }
            ?: RoamingMonsterFrequency.None,
        treasureValueEnum = treasureValue?.let { TreasureValue.fromString(it) }
            ?: TreasureValue.Standard,
        itemRarityEnum = itemsRarity?.let { ItemRarity.fromString(it) }
            ?: ItemRarity.Rare,
        hasCorridor = corridors?.let { YesNoOptions.parse(it) } ?: false,
        hasDeadEnds = deadEnds?.let { YesNoOptions.parse(it) } ?: false,
        partyLevel = partyLevel?.toIntOrNull() ?: 1,
        partySize = partySize?.toIntOrNull() ?: 4,
        monsterType = monsterType?.takeIf { it.isNotBlank() }?.lowercase(),
        theme = fallbackTheme?.takeIf { it.isNotBlank() }?.lowercase(),
        jsonMonster = jsonMonster,
        jsonTreasure = jsonTreasure,
    )
}

data class DungeonUiState(
    val dungeonId: Long = -1L,
    val loadedEntity: DungeonEntity? = null,
    val loadedDungeon: List<List<DungeonTile>>? = null,
    val loadedRoomDescription: List<RoomDescription>? = null,
    val loadedTrapDescription: List<TrapDescription>? = null,
    val loadedRoamingMonsterDescription: List<RoamingMonsterDescription>? = null,
    val editPopupState: EditPopupState? = null,
    val dungeonConfig: DungeonConfig = DungeonConfig(),
    val isExported: Boolean = false,
    val isLoading: Boolean = false,
)

sealed interface DungeonUiEvent {
    data class ShowToastRes(val messageResId: Int) : DungeonUiEvent
    data class LaunchExportPicker(val defaultFileName: String = ExportManager.DEFAULT_FILE_NAME) :
        DungeonUiEvent
}

@HiltViewModel
class DungeonViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dungeonDao: DungeonDao,
    private val dungeonHelper: DungeonHelper,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DungeonUiState(
            editPopupState = savedStateHandle.get<EditPopupState>(KEY_EDIT_POPUP_STATE),
        ),
    )
    val uiState: StateFlow<DungeonUiState> = _uiState.asStateFlow()

    private val _uiEvent = Channel<DungeonUiEvent>(Channel.BUFFERED)
    val uiEvent: Flow<DungeonUiEvent> = _uiEvent.receiveAsFlow()

    var dungeonId: Long
        get() = _uiState.value.dungeonId
        set(value) {
            _uiState.update { it.copy(dungeonId = value) }
        }

    var loadedDungeon: List<List<DungeonTile>>?
        get() = _uiState.value.loadedDungeon
        set(value) {
            _uiState.update { it.copy(loadedDungeon = value) }
        }

    var loadedRoomDescription: List<RoomDescription>?
        get() = _uiState.value.loadedRoomDescription
        set(value) {
            _uiState.update { it.copy(loadedRoomDescription = value?.toList()) }
        }

    var loadedTrapDescription: List<TrapDescription>?
        get() = _uiState.value.loadedTrapDescription
        set(value) {
            _uiState.update { it.copy(loadedTrapDescription = value?.toList()) }
        }

    var loadedRoamingMonsterDescription: List<RoamingMonsterDescription>?
        get() = _uiState.value.loadedRoamingMonsterDescription
        set(value) {
            _uiState.update { it.copy(loadedRoamingMonsterDescription = value?.toList()) }
        }

    var editPopupState: EditPopupState?
        get() = _uiState.value.editPopupState ?: savedStateHandle.get<EditPopupState>(
            KEY_EDIT_POPUP_STATE,
        )
        set(value) {
            setEditPopupStateInternal(value)
        }

    private fun setEditPopupStateInternal(popupState: EditPopupState?) {
        savedStateHandle[KEY_EDIT_POPUP_STATE] = popupState
        _uiState.update { it.copy(editPopupState = popupState) }
    }

    fun openEditPopup(index: Int, texture: Textures) {
        val state = _uiState.value
        val popupState = when (texture) {
            Textures.ROOM -> {
                val roomsList = state.loadedRoomDescription ?: return dismissEditPopup()
                val room = roomsList.getOrNull(index) ?: return dismissEditPopup()
                val initialMonster = (room.monster ?: "").stripMonsterPrefix()
                val initialTreasure = (room.treasure ?: "").stripTreasurePrefix()
                EditPopupState(
                    index = index,
                    texture = texture,
                    monsterText = initialMonster,
                    treasureText = initialTreasure,
                )
            }
            Textures.TRAP -> {
                val trapsList = state.loadedTrapDescription ?: return dismissEditPopup()
                val trap = trapsList.getOrNull(index) ?: return dismissEditPopup()
                val initialDesc = trap.description ?: ""
                EditPopupState(
                    index = index,
                    texture = texture,
                    descriptionText = initialDesc,
                )
            }
            Textures.ROAMING_MONSTER -> {
                val monstersList = state.loadedRoamingMonsterDescription ?: return dismissEditPopup()
                val monster = monstersList.getOrNull(index) ?: return dismissEditPopup()
                val initialDesc = monster.description ?: ""
                EditPopupState(
                    index = index,
                    texture = texture,
                    descriptionText = initialDesc,
                )
            }
            else -> null
        }
        setEditPopupStateInternal(popupState)
    }

    fun dismissEditPopup() {
        setEditPopupStateInternal(null)
    }

    fun updateEditPopupMonsterText(text: String) {
        val current = _uiState.value.editPopupState ?: return
        setEditPopupStateInternal(current.copy(monsterText = text))
    }

    fun updateEditPopupTreasureText(text: String) {
        val current = _uiState.value.editPopupState ?: return
        setEditPopupStateInternal(current.copy(treasureText = text))
    }

    fun updateEditPopupDescriptionText(text: String) {
        val current = _uiState.value.editPopupState ?: return
        setEditPopupStateInternal(current.copy(descriptionText = text))
    }

    fun initDungeon(
        dungeonId: Long = -1L,
        formState: MainFormState? = null,
        area: Int = 1000,
    ) {
        if (_uiState.value.loadedDungeon != null) {
            return
        }
        if (dungeonId == -1L) {
            val syncConfig = formState?.toDungeonConfig() ?: DungeonConfig()
            _uiState.update { it.copy(dungeonConfig = syncConfig, isLoading = true) }
        }
        viewModelScope.launch {
            val jsonMonster = withContext(ioDispatcher) {
                JsonResourceLoader.loadFromRawRes(context, R.raw.monsters)
            }
            val jsonTreasure = withContext(ioDispatcher) {
                JsonResourceLoader.loadFromRawRes(context, R.raw.treasures)
            }
            if (dungeonId != -1L) {
                val entity = dungeonDao.getDungeonById(dungeonId)
                if (entity != null) {
                    val config = entity.toDungeonConfig(
                        jsonMonster,
                        jsonTreasure,
                        fallbackTheme = formState?.theme
                    )
                    _uiState.update {
                        it.copy(
                            dungeonId = dungeonId,
                            loadedEntity = entity,
                            loadedDungeon = entity.loadedDungeon,
                            loadedRoomDescription = entity.loadedRoomDescription,
                            loadedTrapDescription = entity.loadedTrapDescription,
                            loadedRoamingMonsterDescription = entity.loadedRoamingMonsters,
                            dungeonConfig = config,
                            isLoading = false,
                        )
                    }
                } else {
                    _uiState.update { it.copy(isLoading = false) }
                    _uiEvent.send(DungeonUiEvent.ShowToastRes(R.string.selected_deleted))
                }
            } else {
                val config = formState?.toDungeonConfig(jsonMonster, jsonTreasure)
                    ?: DungeonConfig(jsonMonster = jsonMonster, jsonTreasure = jsonTreasure)
                _uiState.update { it.copy(dungeonConfig = config) }
                generateDungeonInternal(config, area, showLoading = true)
            }
        }
    }

    fun generateDungeon(area: Int) {
        viewModelScope.launch {
            dismissEditPopup()
            generateDungeonInternal(_uiState.value.dungeonConfig, area, showLoading = false)
        }
    }

    private suspend fun generateDungeonInternal(
        config: DungeonConfig,
        area: Int,
        showLoading: Boolean = true,
    ) {
        val validArea = area.takeIf { it > 0 } ?: 1000
        if (showLoading) {
            _uiState.update { it.copy(isLoading = true) }
        }
        try {
            withContext(defaultDispatcher) {
                val params = dungeonHelper.createParams(
                    partyLevel = config.partyLevel,
                    partySize = config.partySize,
                    dungeonDifficulty = config.dungeonDifficultyEnum,
                    treasureValue = config.treasureValueEnum,
                    itemsRarity = config.itemRarityEnum,
                    monsterType = config.monsterType ?: "",
                    jsonMonster = config.jsonMonster ?: "",
                    jsonTreasure = config.jsonTreasure ?: ""
                )
                val (tiles, rooms, traps, monsters) = if (config.hasCorridor) {
                    val dungeon = Dungeon(
                        validArea, validArea, config.dungeonSize, config.roomDensity,
                        config.roomSize, config.traps, config.hasDeadEnds, config.roamingMonsters,
                        params, dungeonHelper
                    )
                    dungeon.generate()
                    DungeonGenerationResult(
                        tiles = dungeon.dungeonTiles.map { row -> row.toList() },
                        rooms = dungeon.roomDescription,
                        traps = dungeon.trapDescription,
                        monsters = dungeon.roamingMonsterDescriptions
                    )
                } else {
                    val dungeonNoCorridor = DungeonNoCorridor(
                        validArea, validArea, config.dungeonSize, config.roomSize,
                        params, dungeonHelper
                    )
                    dungeonNoCorridor.generate()
                    DungeonGenerationResult(
                        tiles = dungeonNoCorridor.dungeonTiles.map { row -> row.toList() },
                        rooms = dungeonNoCorridor.roomDescription,
                        traps = emptyList(),
                        monsters = emptyList()
                    )
                }
                _uiState.update {
                    it.copy(
                        dungeonId = -1L,
                        loadedEntity = null,
                        loadedDungeon = tiles,
                        loadedRoomDescription = rooms,
                        loadedTrapDescription = traps,
                        loadedRoamingMonsterDescription = monsters,
                        isExported = false,
                        isLoading = false
                    )
                }
            }
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("DungeonViewModel", "Error generating dungeon", e)
            _uiState.update { it.copy(isLoading = false) }
            _uiEvent.send(DungeonUiEvent.ShowToastRes(R.string.dungeon_generation_error))
        }
    }

    fun saveData() {
        viewModelScope.launch {
            val state = _uiState.value
            val id = state.dungeonId
            val currentEntity = state.loadedEntity

            if ((id != -1L) && (currentEntity != null)) {
                val updatedEntity = currentEntity.copy(
                    loadedRoomDescription = state.loadedRoomDescription,
                    loadedTrapDescription = state.loadedTrapDescription,
                    loadedRoamingMonsters = state.loadedRoamingMonsterDescription
                )
                try {
                    val count = dungeonDao.update(updatedEntity)
                    if (count > 0) {
                        _uiState.update { it.copy(loadedEntity = updatedEntity) }
                        _uiEvent.send(DungeonUiEvent.ShowToastRes(R.string.dungeon_updated))
                    }
                } catch (e: Exception) {
                    if (e is CancellationException) {
                        throw e
                    }
                    Log.e("DungeonViewModel", "Error updating dungeon", e)
                    _uiEvent.send(DungeonUiEvent.ShowToastRes(R.string.dungeon_update_error))
                }
            } else {
                val createdTime = getFormattedUtcCreatedTime()
                val config = state.dungeonConfig
                val newEntity = DungeonEntity(
                    dungeonName = "Dungeon_${getFormattedDungeonNameDate()}",
                    loadedDungeon = state.loadedDungeon ?: emptyList(),
                    loadedRoomDescription = state.loadedRoomDescription,
                    loadedTrapDescription = state.loadedTrapDescription,
                    loadedRoamingMonsters = state.loadedRoamingMonsterDescription,
                    dungeonDifficulty = config.dungeonDifficultyEnum.name,
                    partyLevel = config.partyLevel.toString(),
                    partySize = config.partySize.toString(),
                    treasureValue = config.treasureValueEnum.name,
                    itemsRarity = config.itemRarityEnum.name,
                    dungeonSize = config.dungeonSizeEnum.name,
                    roomDensity = config.roomDensityEnum.name,
                    roomSize = config.roomSizeEnum.name,
                    traps = config.trapFrequencyEnum.name,
                    corridors = YesNoOptions.toDbString(config.hasCorridor),
                    monsterType = config.monsterType,
                    deadEnds = YesNoOptions.toDbString(config.hasDeadEnds),
                    roamingMonsters = config.roamingMonsterFrequencyEnum.name,
                    dungeonCreated = createdTime
                )
                try {
                    val newId = dungeonDao.insert(newEntity)
                    if (newId > 0) {
                        val insertedEntity = newEntity.copy(id = newId)
                        _uiState.update {
                            it.copy(dungeonId = newId, loadedEntity = insertedEntity)
                        }
                        _uiEvent.send(DungeonUiEvent.ShowToastRes(R.string.dungeon_saved))
                    }
                } catch (_: SQLiteConstraintException) {
                    _uiEvent.send(DungeonUiEvent.ShowToastRes(R.string.dungeon_already_saved))
                } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    Log.e("DungeonViewModel", "Error saving dungeon", e)
                    _uiEvent.send(DungeonUiEvent.ShowToastRes(R.string.dungeon_save_error))
                }
            }
        }
    }

    fun onExportClicked(isStorageWritable: Boolean) {
        val state = _uiState.value
        if (state.isExported) {
            _uiEvent.trySend(DungeonUiEvent.ShowToastRes(R.string.dungeon_already_exported))
            return
        }
        if (isStorageWritable) {
            _uiEvent.trySend(DungeonUiEvent.LaunchExportPicker(ExportManager.DEFAULT_FILE_NAME))
        } else {
            _uiEvent.trySend(DungeonUiEvent.ShowToastRes(R.string.dungeon_save_error))
        }
    }

    fun onExportCompleted(success: Boolean) {
        if (success) {
            _uiState.update { it.copy(isExported = true) }
        } else {
            _uiEvent.trySend(DungeonUiEvent.ShowToastRes(R.string.dungeon_save_error))
        }
    }

    private fun getFormattedUtcCreatedTime(): String {
        return DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss", Locale.US)
            .withZone(ZoneOffset.UTC)
            .format(Instant.now())
    }

    private fun getFormattedDungeonNameDate(): String {
        return DateTimeFormatter.ofPattern("yyyy_MM_dd HH:mm:ss", Locale.ENGLISH)
            .withZone(ZoneId.systemDefault())
            .format(Instant.now())
    }

    fun updateRoomDescriptionAt(index: Int, room: RoomDescription) {
        _uiState.update { state ->
            val list = state.loadedRoomDescription?.toMutableList() ?: return@update state
            if (index in list.indices) {
                list[index] = room
                state.copy(
                    loadedRoomDescription = list.toList(),
                    editPopupState = null
                )
            } else {
                state
            }
        }
        savedStateHandle[KEY_EDIT_POPUP_STATE] = null
    }

    fun updateTrapDescriptionAt(index: Int, trap: TrapDescription) {
        _uiState.update { state ->
            val list = state.loadedTrapDescription?.toMutableList() ?: return@update state
            if (index in list.indices) {
                list[index] = trap
                state.copy(
                    loadedTrapDescription = list.toList(),
                    editPopupState = null
                )
            } else {
                state
            }
        }
        savedStateHandle[KEY_EDIT_POPUP_STATE] = null
    }

    fun updateRoamingMonsterDescriptionAt(index: Int, monster: RoamingMonsterDescription) {
        _uiState.update { state ->
            val list = state.loadedRoamingMonsterDescription?.toMutableList() ?: return@update state
            if (index in list.indices) {
                list[index] = monster
                state.copy(
                    loadedRoamingMonsterDescription = list.toList(),
                    editPopupState = null
                )
            } else {
                state
            }
        }
        savedStateHandle[KEY_EDIT_POPUP_STATE] = null
    }

    companion object {
        private const val KEY_EDIT_POPUP_STATE = "edit_popup_state"
    }
}
