package externius.rdmg.helpers

import externius.rdmg.models.DungeonTile
import externius.rdmg.models.enums.Textures

data class RoomPositions(
    val isUp: Boolean = false,
    val isDown: Boolean = false,
    val isLeft: Boolean = false,
    val isRight: Boolean = false,
)

object RoomPosition {
    fun checkRoomPosition(dungeon: Array<Array<DungeonTile>>, x: Int, y: Int): RoomPositions {
        return RoomPositions(
            isUp = dungeon[x - 1][y].texture == Textures.ROOM,
            isDown = dungeon[x + 1][y].texture == Textures.ROOM,
            isLeft = dungeon[x][y - 1].texture == Textures.ROOM,
            isRight = dungeon[x][y + 1].texture == Textures.ROOM,
        )
    }
}
