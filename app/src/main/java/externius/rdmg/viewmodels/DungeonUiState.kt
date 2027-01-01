package externius.rdmg.viewmodels

import externius.rdmg.database.DungeonEntity
import externius.rdmg.models.DungeonConfig
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.EditPopupState
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription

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
