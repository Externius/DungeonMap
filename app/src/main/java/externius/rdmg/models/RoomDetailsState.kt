package externius.rdmg.models

data class RoomDetailsState(
    val title: String,
    val detailsText: String? = null,
    val monstersText: String? = null,
    val treasuresText: String? = null,
    val doorsText: String? = null,
    val sectionLabel: String? = null,
)
