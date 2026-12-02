package externius.rdmg.models.enums

enum class RoomSize(val percentValue: Int) {
    Small(20),
    Medium(25),
    Large(30);

    companion object {
        fun fromString(value: String?): RoomSize {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: Medium
        }
    }
}
