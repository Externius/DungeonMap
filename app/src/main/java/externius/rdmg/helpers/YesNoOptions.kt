package externius.rdmg.helpers

object YesNoOptions {
    const val YES = "Yes"
    const val NO = "No"

    fun parse(input: String?): Boolean {
        return !input.isNullOrEmpty() && input.equals(YES, ignoreCase = true)
    }

    fun toDbString(value: Boolean): String = if (value) YES else NO

    fun formatYesNo(value: String?): String = if (parse(value)) YES else NO
}
