package externius.rdmg

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.activities.MainActivity
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.DungeonSize
import externius.rdmg.models.enums.ItemRarity
import externius.rdmg.models.enums.RoamingMonsterFrequency
import externius.rdmg.models.enums.RoomDensity
import externius.rdmg.models.enums.RoomSize
import externius.rdmg.models.enums.TrapFrequency
import externius.rdmg.models.enums.TreasureValue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DungeonTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    private fun selectOption(tag: String, option: Enum<*>) {
        val optionText = if (option == ItemRarity.VeryRare) "Very Rare" else option.name
        selectOption(tag, optionText)
    }

    private fun selectOption(tag: String, optionText: String) {
        composeTestRule.onNodeWithTag(tag).performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.waitUntil(timeoutMillis = 3000) {
            composeTestRule
                .onAllNodesWithTag("menu_item_${tag}_$optionText")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("menu_item_${tag}_$optionText").performClick()
    }

    private fun generateDungeon() {
        composeTestRule.onNodeWithTag("generate_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule
                .onAllNodesWithTag("dungeon_activity_save_button")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
    }

    private fun checkDungeonUI() {
        composeTestRule.onNodeWithTag("dungeon_activity_save_button").assertExists()
        composeTestRule.onNodeWithTag("dungeon_activity_generate_button").assertExists()
        composeTestRule.onNodeWithTag("dungeon_activity_export_button").assertExists()

        composeTestRule.onNodeWithTag("dungeon_activity_generate_button").performClick()
        composeTestRule.waitUntil(timeoutMillis = 5000) {
            composeTestRule
                .onAllNodesWithTag("dungeon_activity_save_button")
                .fetchSemanticsNodes()
                .isNotEmpty()
        }

        composeTestRule.runOnUiThread {
            composeTestRule.activity.onBackPressedDispatcher.onBackPressed()
        }
        composeTestRule.waitForIdle()
    }

    @Test
    fun testDefault() {
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testMediumSize() {
        selectOption("dungeon_size", DungeonSize.Medium)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testLargeSize() {
        selectOption("dungeon_size", DungeonSize.Large)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testEasyDifficulty() {
        selectOption("dungeon_difficulty", DungeonDifficulty.Easy)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testHardDifficulty() {
        selectOption("dungeon_difficulty", DungeonDifficulty.Hard)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testDeadlyDifficulty() {
        selectOption("dungeon_difficulty", DungeonDifficulty.Deadly)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testPartyLevel() {
        selectOption("party_level", "7")
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testPartySize() {
        selectOption("party_size", "1")
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testTreasureValue() {
        selectOption("treasure_value", TreasureValue.Low)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testItemsMaxRarity() {
        selectOption("items_rarity", ItemRarity.Common)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testRoomDensity() {
        selectOption("room_density", RoomDensity.Medium)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testRoomSizeMedium() {
        selectOption("room_size", RoomSize.Medium)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testRoomSizeLarge() {
        selectOption("room_size", RoomSize.Large)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testMonsterType() {
        composeTestRule.onNodeWithTag("monster_type").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Construct").performClick()
        composeTestRule.onNodeWithText("OK").performClick()
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testWithOutTraps() {
        selectOption("traps", TrapFrequency.None)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testWithRoamingMonsters() {
        selectOption("roaming_monsters", RoamingMonsterFrequency.Few)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testWithoutDeadEnds() {
        selectOption("dead_end", "No")
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testTheme() {
        selectOption("theme", "Light")
        generateDungeon()
        checkDungeonUI()
    }
}
