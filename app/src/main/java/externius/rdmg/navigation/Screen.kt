package externius.rdmg.navigation

import kotlinx.serialization.Serializable

sealed interface Screen {
    @Serializable
    data object Main : Screen

    @Serializable
    data class Dungeon(val dungeonId: Long = -1L) : Screen

    @Serializable
    data object About : Screen
}
