package externius.rdmg.models.enums

enum class RoamingMonsterFrequency(val percentValue: Int) {
    None(0),
    Few(10),
    More(20);

    companion object {
        fun fromString(value: String?): RoamingMonsterFrequency {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: None
        }
    }
}
