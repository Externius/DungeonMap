package externius.rdmg.viewmodels

import android.os.Bundle
import android.util.Log
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import externius.rdmg.R
import externius.rdmg.core.Dungeon
import externius.rdmg.core.DungeonNoCorridor
import externius.rdmg.database.DungeonDao
import externius.rdmg.database.DungeonEntity
import externius.rdmg.di.DefaultDispatcher
import externius.rdmg.helpers.DungeonHelper
import externius.rdmg.helpers.ExportManager
import externius.rdmg.helpers.IntentExtras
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
import externius.rdmg.models.enums.TrapFrequency
import externius.rdmg.models.enums.TreasureValue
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
import android.database.sqlite.SQLiteConstraintException
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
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
    val rawExtras: Map<String, String> = emptyMap(),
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
    private val dungeonDao: DungeonDao,
    private val dungeonHelper: DungeonHelper,
    private val savedStateHandle: SavedStateHandle,
    @DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher = Dispatchers.Default,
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
            savedStateHandle[KEY_EDIT_POPUP_STATE] = value
            _uiState.update { it.copy(editPopupState = value) }
        }

    fun initDungeon(
        extras: Bundle?,
        jsonMonster: String?,
        jsonTreasure: String?,
        area: Int
    ) {
        viewModelScope.launch {
            val config = parseConfig(extras, jsonMonster, jsonTreasure)
            val id = when {
                extras == null -> -1L
                extras.containsKey(IntentExtras.EXTRA_DUNGEON_ID) -> extras.getLong(
                    IntentExtras.EXTRA_DUNGEON_ID,
                    -1L
                )

                else -> -1L
            }

            _uiState.update { it.copy(dungeonConfig = config) }

            if (id != -1L) {
                if (_uiState.value.loadedDungeon == null) {
                    val entity = dungeonDao.getDungeonById(id)
                    if (entity != null) {
                        _uiState.update {
                            it.copy(
                                dungeonId = id,
                                loadedEntity = entity,
                                loadedDungeon = entity.loadedDungeon,
                                loadedRoomDescription = entity.loadedRoomDescription,
                                loadedTrapDescription = entity.loadedTrapDescription,
                                loadedRoamingMonsterDescription = entity.loadedRoamingMonsters,
                            )
                        }
                    }
                }
            } else {
                if (_uiState.value.loadedDungeon == null) {
                    generateDungeonInternal(config, area)
                }
            }
        }
    }

    private fun parseConfig(
        extras: Bundle?,
        jsonMonster: String?,
        jsonTreasure: String?
    ): DungeonConfig {
        if (extras == null) {
            return DungeonConfig(jsonMonster = jsonMonster, jsonTreasure = jsonTreasure)
        }
        val rawMap = mutableMapOf<String, String>()
        for (key in extras.keySet()) {
            @Suppress("DEPRECATION")
            extras[key]?.toString()?.let { rawMap[key] = it }
        }

        val mt = extras.getString(IntentExtras.EXTRA_MONSTER_TYPE)
        val th = extras.getString(IntentExtras.EXTRA_THEME)
        val diffEnum =
            DungeonDifficulty.fromString(extras.getString(IntentExtras.EXTRA_DUNGEON_DIFFICULTY))
        val sizeEnum = DungeonSize.fromString(extras.getString(IntentExtras.EXTRA_DUNGEON_SIZE))
        val densityEnum = RoomDensity.fromString(extras.getString(IntentExtras.EXTRA_ROOM_DENSITY))
        val roomSizeEnum = RoomSize.fromString(extras.getString(IntentExtras.EXTRA_ROOM_SIZE))
        val trapEnum = TrapFrequency.fromString(extras.getString(IntentExtras.EXTRA_TRAPS))
        val deadEnds = setBooleans(extras.getString(IntentExtras.EXTRA_DEAD_ENDS))
        val corridors = setBooleans(extras.getString(IntentExtras.EXTRA_CORRIDORS))
        val pSize = extras.getString(IntentExtras.EXTRA_PARTY_SIZE)?.toIntOrNull() ?: 4
        val pLevel = extras.getString(IntentExtras.EXTRA_PARTY_LEVEL)?.toIntOrNull() ?: 1
        val treasureEnum =
            TreasureValue.fromString(extras.getString(IntentExtras.EXTRA_TREASURE_VALUE))
        val itemRarityEnum =
            ItemRarity.fromString(extras.getString(IntentExtras.EXTRA_ITEMS_RARITY))
        val roamingEnum =
            RoamingMonsterFrequency.fromString(extras.getString(IntentExtras.EXTRA_ROAMING_MONSTERS))

        return DungeonConfig(
            dungeonDifficultyEnum = diffEnum,
            dungeonSizeEnum = sizeEnum,
            roomDensityEnum = densityEnum,
            roomSizeEnum = roomSizeEnum,
            trapFrequencyEnum = trapEnum,
            roamingMonsterFrequencyEnum = roamingEnum,
            treasureValueEnum = treasureEnum,
            itemRarityEnum = itemRarityEnum,
            hasCorridor = corridors,
            hasDeadEnds = deadEnds,
            partyLevel = pLevel,
            partySize = pSize,
            monsterType = mt?.takeIf { it.isNotBlank() }?.lowercase(),
            theme = th?.takeIf { it.isNotBlank() }?.lowercase(),
            jsonMonster = jsonMonster,
            jsonTreasure = jsonTreasure,
            rawExtras = rawMap
        )
    }

    private fun setBooleans(input: String?): Boolean {
        return YesNoOptions.parse(input)
    }

    fun generateDungeon(area: Int) {
        viewModelScope.launch {
            editPopupState = null
            generateDungeonInternal(_uiState.value.dungeonConfig, area)
        }
    }

    private suspend fun generateDungeonInternal(config: DungeonConfig, area: Int) {
        val validArea = area.takeIf { it > 0 } ?: 1000
        _uiState.update { it.copy(isLoading = true) }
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
                val raw = config.rawExtras
                val newEntity = DungeonEntity(
                    dungeonName = "Dungeon_${getFormattedDungeonNameDate()}",
                    loadedDungeon = state.loadedDungeon ?: emptyList(),
                    loadedRoomDescription = state.loadedRoomDescription,
                    loadedTrapDescription = state.loadedTrapDescription,
                    loadedRoamingMonsters = state.loadedRoamingMonsterDescription,
                    dungeonDifficulty = raw[IntentExtras.EXTRA_DUNGEON_DIFFICULTY]
                        ?: config.dungeonDifficultyEnum.name,
                    partyLevel = raw[IntentExtras.EXTRA_PARTY_LEVEL]
                        ?: config.partyLevel.toString(),
                    partySize = raw[IntentExtras.EXTRA_PARTY_SIZE] ?: config.partySize.toString(),
                    treasureValue = raw[IntentExtras.EXTRA_TREASURE_VALUE]
                        ?: config.treasureValueEnum.name,
                    itemsRarity = raw[IntentExtras.EXTRA_ITEMS_RARITY]
                        ?: config.itemRarityEnum.name,
                    dungeonSize = raw[IntentExtras.EXTRA_DUNGEON_SIZE]
                        ?: config.dungeonSizeEnum.name,
                    roomDensity = raw[IntentExtras.EXTRA_ROOM_DENSITY]
                        ?: config.roomDensityEnum.name,
                    roomSize = raw[IntentExtras.EXTRA_ROOM_SIZE] ?: config.roomSizeEnum.name,
                    traps = raw[IntentExtras.EXTRA_TRAPS] ?: config.trapFrequencyEnum.name,
                    corridors = YesNoOptions.toDbString(config.hasCorridor),
                    monsterType = config.monsterType,
                    deadEnds = YesNoOptions.toDbString(config.hasDeadEnds),
                    roamingMonsters = raw[IntentExtras.EXTRA_ROAMING_MONSTERS]
                        ?: config.roamingMonsterFrequencyEnum.name,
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
        return SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
    }

    private fun getFormattedDungeonNameDate(): String {
        val c = Calendar.getInstance()
        val dateFormat = SimpleDateFormat("yyyy_MM_dd HH:mm:ss", Locale.ENGLISH)
        return dateFormat.format(c.time)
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
