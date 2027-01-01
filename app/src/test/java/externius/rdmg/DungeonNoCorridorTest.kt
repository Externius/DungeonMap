package externius.rdmg

import externius.rdmg.core.DungeonNoCorridor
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
import org.hamcrest.Matchers.allOf
import org.hamcrest.Matchers.equalTo
import org.hamcrest.Matchers.greaterThan
import org.hamcrest.Matchers.hasItem
import org.hamcrest.Matchers.hasProperty
import org.hamcrest.Matchers.hasSize
import org.hamcrest.Matchers.lessThan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName

class DungeonNoCorridorTest {

    private lateinit var dungeonNoCorridor: DungeonNoCorridor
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
        dungeonNoCorridor = DungeonNoCorridor(800, 800, 15, 15, params, helper)
        dungeonNoCorridor.init()
    }

    @Test
    fun testInit() {
        println(name.methodName)
        DrawTestDungeon.draw(dungeonNoCorridor.dungeonTiles)
        assertTrue(dungeonNoCorridor.roomDescription.isEmpty())
    }

    @Test
    fun testAddFirstRoom() {
        dungeonNoCorridor.addFirstRoom()
        println(name.methodName)
        DrawTestDungeon.draw(dungeonNoCorridor.dungeonTiles)
        assertTrue(dungeonNoCorridor.roomDescription.isEmpty())
        assertEquals(2, dungeonNoCorridor.openDoorList.size)
    }

    @Test
    fun testFillRoomToDoor() {
        dungeonNoCorridor.addFirstRoom()
        dungeonNoCorridor.fillRoomToDoor()
        println(name.methodName)
        DrawTestDungeon.draw(dungeonNoCorridor.dungeonTiles)
        assertEquals(0, dungeonNoCorridor.openDoorList.size)
    }

    @Test
    fun testAddDescription() {
        dungeonNoCorridor.addFirstRoom()
        dungeonNoCorridor.fillRoomToDoor()
        dungeonNoCorridor.addDescription()
        println(name.methodName)
        DrawTestDungeon.draw(dungeonNoCorridor.dungeonTiles)
        assertThat(
            dungeonNoCorridor.roomDescription,
            allOf(hasSize(greaterThan(1)), hasSize(lessThan(30)))
        )
    }

    @Test
    fun testAddEntryPoint() {
        dungeonNoCorridor.addFirstRoom()
        dungeonNoCorridor.fillRoomToDoor()
        dungeonNoCorridor.addDescription()
        dungeonNoCorridor.addEntryPoint()
        println(name.methodName)
        DrawTestDungeon.draw(dungeonNoCorridor.dungeonTiles)
        val dungeonList = DungeonHelperTest.twoDArrayToList(dungeonNoCorridor.dungeonTiles)
        assertThat(
            dungeonList,
            hasItem(hasProperty<DungeonTile>("texture", equalTo(Textures.ENTRY)))
        )
    }
}
