package externius.rdmg.models.enums

enum class MapTheme(val value: String) {
    Light("Light"),
    Minimal("Minimal"),
    Dark("Dark");

    companion object {
        fun fromString(value: String?): MapTheme {
            return entries.find {
                it.value.equals(value, ignoreCase = true) || it.name.equals(
                    value,
                    ignoreCase = true
                )
            } ?: Dark
        }
    }
}
