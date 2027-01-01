package externius.rdmg

import externius.rdmg.core.Dungeon
import externius.rdmg.helpers.DungeonHelper
import externius.rdmg.helpers.DungeonHelperTest
import externius.rdmg.models.DungeonParams
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.ItemRarity
import externius.rdmg.models.enums.Textures
import externius.rdmg.models.enums.TreasureValue
import kotlinx.serialization.json.Json
import kotlin.random.Random
import org.hamcrest.MatcherAssert.assertThat
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasProperty
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName

class DungeonTest {

    private lateinit var dungeon: Dungeon
    private lateinit var params: DungeonParams

    @get:Rule
    val name = TestName()

    @Before
    fun setup() {
        val helper = DungeonHelper(
            Json { ignoreUnknownKeys = true; encodeDefaults = true; isLenient = true },
            Random.Default
        )
        params = helper.createParams(
            partyLevel = 1,
            partySize = 4,
            dungeonDifficulty = DungeonDifficulty.Medium,
            treasureValue = TreasureValue.Standard,
            itemsRarity = ItemRarity.Legendary,
            monsterType = "any",
            jsonMonster = DungeonHelperTest.readJSON("monsters.json").orEmpty(),
            jsonTreasure = DungeonHelperTest.readJSON("treasures.json").orEmpty()
        )
        dungeon = Dungeon(800, 800, 15, 10, 15, 15, true, 10, params, helper)
        dungeon.init()
    }

    @Test
    fun testInit() {
        println(name.methodName)
        DrawTestDungeon.draw(dungeon.dungeonTiles)
        assertTrue(dungeon.roomDescription.isEmpty())
    }

    @Test
    fun testGenerateRoom() {
        dungeon.generateRoom()
        println(name.methodName)
        DrawTestDungeon.draw(dungeon.dungeonTiles)
        assertEquals(2, dungeon.roomDescription.size)
    }

    @Test
    fun testAddEntryPoint() {
        dungeon.generateRoom()
        dungeon.addEntryPoint()
        println(name.methodName)
        DrawTestDungeon.draw(dungeon.dungeonTiles)
        val dungeonList = DungeonHelperTest.twoDArrayToList(dungeon.dungeonTiles)
        assertThat(
            dungeonList,
            hasItem(hasProperty<DungeonTile>("texture", equalTo(Textures.ENTRY)))
        )
    }

    @Test
    fun testGenerateCorridors() {
        dungeon.generateRoom()
        dungeon.addEntryPoint()
        dungeon.generateCorridors()
        println(name.methodName)
        DrawTestDungeon.draw(dungeon.dungeonTiles)
        val dungeonList = DungeonHelperTest.twoDArrayToList(dungeon.dungeonTiles)
        assertThat(
            dungeonList,
            hasItem(hasProperty<DungeonTile>("texture", equalTo(Textures.CORRIDOR)))
        )
    }

    @Test
    fun testAddDeadEnds() {
        dungeon.generateRoom()
        dungeon.addEntryPoint()
        dungeon.generateCorridors()
        dungeon.addDeadEnds()
        println(name.methodName)
        DrawTestDungeon.draw(dungeon.dungeonTiles)
        val dungeonList = DungeonHelperTest.twoDArrayToList(dungeon.dungeonTiles)
        assertThat(
            dungeonList,
            hasItem(hasProperty<DungeonTile>("texture", equalTo(Textures.CORRIDOR)))
        )
    }

    @Test
    fun testAddTrap() {
        dungeon.generateRoom()
        dungeon.addEntryPoint()
        dungeon.generateCorridors()
        dungeon.addDeadEnds()
        dungeon.addCorridorItem(2, Dungeon.Item.TRAP)
        println(name.methodName)
        DrawTestDungeon.draw(dungeon.dungeonTiles)
        val dungeonList = DungeonHelperTest.twoDArrayToList(dungeon.dungeonTiles)
        assertThat(
            dungeonList,
            hasItem(hasProperty<DungeonTile>("texture", equalTo(Textures.TRAP)))
        )
    }

    @Test
    fun testAddRoamingMonster() {
        dungeon.generateRoom()
        dungeon.addEntryPoint()
        dungeon.generateCorridors()
        dungeon.addDeadEnds()
        dungeon.addCorridorItem(2, Dungeon.Item.ROAMING_MONSTER)
        println(name.methodName)
        DrawTestDungeon.draw(dungeon.dungeonTiles)
        val dungeonList = DungeonHelperTest.twoDArrayToList(dungeon.dungeonTiles)
        assertThat(
            dungeonList,
            hasItem(hasProperty<DungeonTile>("texture", equalTo(Textures.ROAMING_MONSTER)))
        )
    }
}
