package externius.rdmg.models

sealed class DescriptionItem {
    data class Room(val index: Int, val room: RoomDescription) : DescriptionItem()
    data class Trap(val index: Int, val trap: TrapDescription) : DescriptionItem()
    data class Monster(val index: Int, val monster: RoamingMonsterDescription) : DescriptionItem()
}
