package externius.rdmg.ui.dialogs

import externius.rdmg.helpers.RoomPrefixes

fun String.stripMonsterPrefix(): String {
    var text = this.trim()
    while (text.startsWith(RoomPrefixes.PREFIX_MONSTERS, ignoreCase = true)) {
        text = text.substring(RoomPrefixes.PREFIX_MONSTERS.length).trim()
    }
    return text
}

fun String.stripTreasurePrefix(): String {
    var text = this.trim()
    while (text.startsWith(RoomPrefixes.PREFIX_TREASURES, ignoreCase = true)) {
        text = text.substring(RoomPrefixes.PREFIX_TREASURES.length).trim()
    }
    return text
}
