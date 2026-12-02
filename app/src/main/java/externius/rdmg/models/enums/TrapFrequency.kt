package externius.rdmg.models.enums

enum class TrapFrequency(val percentValue: Int) {
    None(0),
    Few(15),
    More(30);

    companion object {
        fun fromString(value: String?): TrapFrequency {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: None
        }
    }
}
