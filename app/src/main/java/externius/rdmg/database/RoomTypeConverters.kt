package externius.rdmg.database

import android.util.Log
import androidx.room.TypeConverter
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import kotlinx.serialization.json.Json

class RoomTypeConverters(
    private val json: Json = defaultJson,
) {
    companion object {
        val defaultJson: Json = Json {
            ignoreUnknownKeys = true
            encodeDefaults = true
            isLenient = true
        }
    }

    @TypeConverter
    fun fromDungeonTileList(tiles: List<List<DungeonTile>>?): String? {
        return tiles?.let { json.encodeToString(it) }
    }

    @TypeConverter
    fun toDungeonTileList(jsonString: String?): List<List<DungeonTile>> {
        if (jsonString.isNullOrBlank()) return emptyList()
        return runCatching { json.decodeFromString<List<List<DungeonTile>>>(jsonString) }
            .onFailure { Log.e("RoomTypeConverters", "Failed to deserialize dungeon tiles", it) }
            .getOrDefault(emptyList())
    }

    @TypeConverter
    fun fromRoomDescriptionList(list: List<RoomDescription>?): String? {
        return list?.let { json.encodeToString(it) }
    }

    @TypeConverter
    fun toRoomDescriptionList(jsonString: String?): List<RoomDescription>? {
        if (jsonString.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<List<RoomDescription>>(jsonString) }
            .onFailure {
                Log.e(
                    "RoomTypeConverters",
                    "Failed to deserialize room descriptions",
                    it,
                )
            }
            .getOrNull()
    }

    @TypeConverter
    fun fromTrapDescriptionList(list: List<TrapDescription>?): String? {
        return list?.let { json.encodeToString(it) }
    }

    @TypeConverter
    fun toTrapDescriptionList(jsonString: String?): List<TrapDescription>? {
        if (jsonString.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<List<TrapDescription>>(jsonString) }
            .onFailure {
                Log.e(
                    "RoomTypeConverters",
                    "Failed to deserialize trap descriptions",
                    it,
                )
            }
            .getOrNull()
    }

    @TypeConverter
    fun fromRoamingMonsterDescriptionList(list: List<RoamingMonsterDescription>?): String? {
        return list?.let { json.encodeToString(it) }
    }

    @TypeConverter
    fun toRoamingMonsterDescriptionList(jsonString: String?): List<RoamingMonsterDescription>? {
        if (jsonString.isNullOrBlank()) return null
        return runCatching { json.decodeFromString<List<RoamingMonsterDescription>>(jsonString) }
            .onFailure { Log.e("RoomTypeConverters", "Failed to deserialize roaming monsters", it) }
            .getOrNull()
    }
}
