package externius.rdmg.models.enums

enum class DungeonSize(val gridValue: Int) {
    Small(15),
    Medium(20),
    Large(25);

    companion object {
        fun fromString(value: String?): DungeonSize {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: Small
        }
    }
}
