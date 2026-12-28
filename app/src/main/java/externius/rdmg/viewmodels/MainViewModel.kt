package externius.rdmg.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import externius.rdmg.database.DungeonDao
import externius.rdmg.database.DungeonEntity
import externius.rdmg.database.DungeonSummary
import externius.rdmg.helpers.ThemeHelper
import externius.rdmg.ui.screens.MainFormState
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

import externius.rdmg.helpers.MonsterTypeDefaults
import externius.rdmg.helpers.YesNoOptions
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.DungeonSize
import externius.rdmg.models.enums.ItemRarity
import externius.rdmg.models.enums.RoamingMonsterFrequency
import externius.rdmg.models.enums.RoomDensity
import externius.rdmg.models.enums.RoomSize
import externius.rdmg.models.enums.TrapFrequency
import externius.rdmg.models.enums.TreasureValue

@HiltViewModel
class MainViewModel @Inject constructor(
    private val dungeonDao: DungeonDao,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val themeMode: StateFlow<Int> = ThemeHelper.getSavedThemeModeFlow(context)
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeHelper.MODE_SYSTEM,
        )

    fun setThemeMode(newMode: Int) {
        viewModelScope.launch {
            ThemeHelper.setThemeMode(context, newMode)
        }
    }

    private val _formState = MutableStateFlow(MainFormState())
    val formState: StateFlow<MainFormState> = _formState.asStateFlow()

    val dungeonSummaries: StateFlow<List<DungeonSummary>> = dungeonDao.getDungeonSummariesFlow()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList(),
        )

    fun updateFormState(state: MainFormState) {
        _formState.value = state
    }

    fun setFromEntity(dungeon: DungeonEntity) {
        _formState.update { current ->
            current.copy(
                dungeonDifficulty = dungeon.dungeonDifficulty?.let { DungeonDifficulty.fromString(it) }
                    ?: current.dungeonDifficulty,
                partyLevel = dungeon.partyLevel ?: current.partyLevel,
                partySize = dungeon.partySize ?: current.partySize,
                treasureValue = dungeon.treasureValue?.let { TreasureValue.fromString(it) }
                    ?: current.treasureValue,
                itemsRarity = dungeon.itemsRarity?.let { ItemRarity.fromString(it) }
                    ?: current.itemsRarity,
                dungeonSize = dungeon.dungeonSize?.let { DungeonSize.fromString(it) }
                    ?: current.dungeonSize,
                roomDensity = dungeon.roomDensity?.let { RoomDensity.fromString(it) }
                    ?: current.roomDensity,
                roomSize = dungeon.roomSize?.let { RoomSize.fromString(it) } ?: current.roomSize,
                traps = dungeon.traps?.let { TrapFrequency.fromString(it) } ?: current.traps,
                corridors = dungeon.corridors?.let { formatYesNo(it) } ?: current.corridors,
                monsterType = dungeon.monsterType?.let { formatMonsterType(it) }
                    ?: current.monsterType,
                deadEnds = dungeon.deadEnds?.let { formatYesNo(it) } ?: current.deadEnds,
                roamingMonsters = dungeon.roamingMonsters?.let {
                    RoamingMonsterFrequency.fromString(
                        it
                    )
                } ?: current.roamingMonsters,
            )
        }
    }

    private fun formatYesNo(value: String): String = YesNoOptions.formatYesNo(value)

    private fun formatMonsterType(value: String): String {
        if (value.isBlank()) return MonsterTypeDefaults.ANY
        if (value.equals(MonsterTypeDefaults.ANY, ignoreCase = true)) return MonsterTypeDefaults.ANY
        if (value.equals(
                MonsterTypeDefaults.NONE,
                ignoreCase = true
            )
        ) return MonsterTypeDefaults.NONE
        return value.split(",")
            .joinToString(", ") { part ->
                part.trim().split(" ").joinToString(" ") { word ->
                    word.lowercase()
                        .replaceFirstChar { if (it.isLowerCase()) it.titlecase() else it.toString() }
                }
            }
    }

    fun deleteDungeon(id: Long) {
        viewModelScope.launch {
            dungeonDao.deleteById(id)
        }
    }

    fun deleteAllDungeons() {
        viewModelScope.launch {
            dungeonDao.deleteAll()
        }
    }

    fun selectDungeon(id: Long, onSelected: () -> Unit = {}): Job =
        viewModelScope.launch {
            getDungeonById(id)?.let { entity ->
                setFromEntity(entity)
                onSelected()
            }
        }

    suspend fun getDungeonById(id: Long): DungeonEntity? = dungeonDao.getDungeonById(id)
}
