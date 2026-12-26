package externius.rdmg.helpers

import externius.rdmg.models.DungeonTile
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.Textures

object Door {
    private class DoorCounters(
        var wCount: Int = 1,
        var sCount: Int = 1,
        var eCount: Int = 1,
        var nCount: Int = 1,
    )

    private val doorTypes = arrayOf(
        "Crystal", "Wooden", "Stone", "Iron", "Steel", "Mithral", "Adamantine"
    )

    private val doorAC = intArrayOf(13, 15, 17, 19, 19, 21, 23)
    private val doorHP = intArrayOf(10, 10, 15, 15, 18, 18, 27)
    private val lockDifficulty = intArrayOf(5, 10, 15, 20, 25, 25, 30)

    private fun getDoorDC(dungeonDifficulty: DungeonDifficulty, dungeonHelper: DungeonHelper): Int {
        return when (dungeonDifficulty) {
            DungeonDifficulty.Easy -> dungeonHelper.getRandomInt(0, 2)
            DungeonDifficulty.Medium -> dungeonHelper.getRandomInt(1, 4)
            DungeonDifficulty.Hard -> dungeonHelper.getRandomInt(1, 6)
            DungeonDifficulty.Deadly -> dungeonHelper.getRandomInt(2, 7)
        }
    }

    private fun getState(
        texture: Textures,
        x: Int,
        dungeonDifficulty: DungeonDifficulty,
        partyLevel: Int,
        dungeonHelper: DungeonHelper
    ): String {
        return when (texture) {
            Textures.NO_CORRIDOR_DOOR_LOCKED, Textures.DOOR_LOCKED ->
                " Locked Door (AC ${doorAC[x]}, HP ${doorHP[x]}, DC ${lockDifficulty[x]} to unlock)"

            Textures.NO_CORRIDOR_DOOR_TRAPPED, Textures.DOOR_TRAPPED ->
                " Trapped Door (AC ${doorAC[x]}, HP ${doorHP[x]}) ${
                    Trap.getCurrentTrap(
                        true,
                        dungeonDifficulty,
                        partyLevel,
                        dungeonHelper
                    )
                }"

            else -> " Open Door (AC ${doorAC[x]}, HP ${doorHP[x]})"
        }
    }

    private fun getDoorText(
        texture: Textures,
        x: Int,
        positions: RoomPositions,
        counters: DoorCounters,
        dungeonDifficulty: DungeonDifficulty,
        partyLevel: Int,
        dungeonHelper: DungeonHelper
    ): String {
        val state = getState(
            texture,
            x,
            dungeonDifficulty,
            partyLevel,
            dungeonHelper
        )
        return if (positions.isUp) {
            "South Entry #${counters.sCount++}: ${doorTypes[x]}${state}\n"
        } else if (positions.isDown) {
            "North Entry #${counters.nCount++}: ${doorTypes[x]}${state}\n"
        } else if (positions.isRight) {
            "West Entry #${counters.wCount++}: ${doorTypes[x]}${state}\n"
        } else {
            "East Entry #${counters.eCount++}: ${doorTypes[x]}${state}\n"
        }
    }

    fun getDoorDescription(
        dungeon: Array<Array<DungeonTile>>,
        doorList: List<DungeonTile>,
        dungeonDifficulty: DungeonDifficulty,
        partyLevel: Int,
        dungeonHelper: DungeonHelper
    ): String {
        val sb = StringBuilder()
        var start: Int
        var end: Int
        val counters = DoorCounters()
        for (door in doorList) {
            start = sb.length
            val positions = RoomPosition.checkRoomPosition(dungeon, door.i, door.j)
            sb.append(
                getDoorText(
                    door.texture,
                    getDoorDC(dungeonDifficulty, dungeonHelper),
                    positions,
                    counters,
                    dungeonDifficulty,
                    partyLevel,
                    dungeonHelper
                )
            )
            end = sb.length
            dungeon[door.i][door.j].description = sb.substring(start, end)
        }
        if (sb.isNotEmpty()) {
            sb.setLength(sb.length - 1)
        }
        return sb.toString()
    }

    fun getNCDoor(
        door: DungeonTile,
        dungeonDifficulty: DungeonDifficulty,
        partyLevel: Int,
        dungeonHelper: DungeonHelper
    ): String {
        val x = getDoorDC(dungeonDifficulty, dungeonHelper)
        return ": ${doorTypes[x]}${
            getState(
                door.texture,
                x,
                dungeonDifficulty,
                partyLevel,
                dungeonHelper
            )
        }\n"
    }

    fun getNCDoorDescription(
        dungeon: Array<Array<DungeonTile>>,
        closedList: List<DungeonTile>
    ): String {
        val counters = DoorCounters()
        val sb = StringBuilder()
        for (tile in closedList) {
            if (checkNCDoor(dungeon, tile.i, tile.j - 1)) {
                sb.append("West Entry #").append(counters.wCount++)
                    .append(dungeon[tile.i][tile.j - 1].description)
            } else if (checkNCDoor(dungeon, tile.i, tile.j + 1)) {
                sb.append("East Entry #").append(counters.eCount++)
                    .append(dungeon[tile.i][tile.j + 1].description)
            } else if (checkNCDoor(dungeon, tile.i + 1, tile.j)) {
                sb.append("South Entry #").append(counters.sCount++)
                    .append(dungeon[tile.i + 1][tile.j].description)
            } else if (checkNCDoor(dungeon, tile.i - 1, tile.j)) {
                sb.append("North Entry #").append(counters.nCount++)
                    .append(dungeon[tile.i - 1][tile.j].description)
            }
        }
        if (sb.isNotEmpty()) {
            sb.setLength(sb.length - 1)
        }
        return sb.toString()
    }

    fun checkNCDoor(dungeon: Array<Array<DungeonTile>>, x: Int, y: Int): Boolean {
        val tex = dungeon[x][y].texture
        return tex == Textures.NO_CORRIDOR_DOOR || tex == Textures.NO_CORRIDOR_DOOR_LOCKED || tex == Textures.NO_CORRIDOR_DOOR_TRAPPED
    }
}
