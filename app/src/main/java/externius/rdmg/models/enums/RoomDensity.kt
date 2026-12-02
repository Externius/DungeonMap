package externius.rdmg.models.enums

enum class RoomDensity(val percentValue: Int) {
    Low(20),
    Medium(30),
    High(40);

    companion object {
        fun fromString(value: String?): RoomDensity {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: Low
        }
    }
}
