package externius.rdmg.models.enums

enum class TreasureValue(val multiplier: Double) {
    Low(0.5),
    Standard(1.0),
    High(1.5);

    companion object {
        fun fromString(value: String?): TreasureValue {
            return entries.find { it.name.equals(value, ignoreCase = true) } ?: Standard
        }
    }
}
