package externius.rdmg.models

data class DungeonGenerationResult(
    val tiles: List<List<DungeonTile>>,
    val rooms: List<RoomDescription>,
    val traps: List<TrapDescription>,
    val monsters: List<RoamingMonsterDescription>,
)
