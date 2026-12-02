package externius.rdmg.models.enums

enum class DungeonDifficulty(val index: Int) {
    Easy(0),
    Medium(1),
    Hard(2),
    Deadly(3);

    companion object {
        fun fromString(value: String?): DungeonDifficulty {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: Medium
        }
    }
}
