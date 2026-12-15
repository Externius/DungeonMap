package externius.rdmg.models.enums

enum class ItemRarity(val level: Int) {
    Common(0),
    Uncommon(1),
    Rare(2),
    VeryRare(3),
    Legendary(4);

    val displayName: String
        get() = if (this == VeryRare) "Very Rare" else name

    companion object {
        fun fromString(value: String?): ItemRarity {
            return when {
                value.equals(VeryRare.displayName, ignoreCase = true) -> VeryRare
                else -> entries.find { it.name.equals(value, ignoreCase = true) } ?: Rare
            }
        }
    }
}
