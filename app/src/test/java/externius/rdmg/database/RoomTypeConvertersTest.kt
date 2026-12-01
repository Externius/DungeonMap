package externius.rdmg.database

import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RoomTypeConvertersTest {

    private val converters = RoomTypeConverters()

    @Test
    fun testDungeonTileListConversion() {
        val original: List<List<DungeonTile>> =
            listOf(listOf(DungeonTile(1, 2).apply { description = "test" }))
        val json = converters.fromDungeonTileList(original)
        assertNotNull(json)

        val converted = converters.toDungeonTileList(json)
        assertNotNull(converted)
        assertEquals(1, converted.size)
        assertEquals(1, converted[0][0].x)
        assertEquals(2, converted[0][0].y)
        assertEquals("test", converted[0][0].description)
    }

    @Test
    fun testDungeonTileListInvalidJsonReturnsEmptyList() {
        val result = converters.toDungeonTileList("invalid_json")
        assertEquals(0, result.size)
    }

    @Test
    fun testRoomDescriptionListConversion() {
        val original = listOf(RoomDescription("Room 1", "Gold", "Orc", "Door"))
        val json = converters.fromRoomDescriptionList(original)
        assertNotNull(json)

        val converted = converters.toRoomDescriptionList(json)
        assertEquals(original, converted)
    }

    @Test
    fun testTrapDescriptionListConversion() {
        val original = listOf(TrapDescription("Trap 1", "Arrow"))
        val json = converters.fromTrapDescriptionList(original)
        assertNotNull(json)

        val converted = converters.toTrapDescriptionList(json)
        assertEquals(original, converted)
    }

    @Test
    fun testRoamingMonsterDescriptionListConversion() {
        val original = listOf(RoamingMonsterDescription("Roaming monster 1", "Goblin"))
        val json = converters.fromRoamingMonsterDescriptionList(original)
        assertNotNull(json)

        val converted = converters.toRoamingMonsterDescriptionList(json)
        assertEquals(original, converted)
    }

    @Test
    fun testNullAndBlankStringsReturnNullOrEmpty() {
        assertEquals(0, converters.toDungeonTileList(null).size)
        assertEquals(0, converters.toDungeonTileList("").size)
        assertNull(converters.toRoomDescriptionList(null))
        assertNull(converters.toRoomDescriptionList("   "))
    }
}
