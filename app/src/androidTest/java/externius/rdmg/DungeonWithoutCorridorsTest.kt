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
import externius.rdmg.models.enums.RoomSize
import externius.rdmg.models.enums.TreasureValue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DungeonWithoutCorridorsTest {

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

    private fun setCorridors() {
        selectOption("corridors", "No")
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
        setCorridors()
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testMediumSize() {
        setCorridors()
        selectOption("dungeon_size", DungeonSize.Medium)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testLargeSize() {
        setCorridors()
        selectOption("dungeon_size", DungeonSize.Large)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testEasyDifficulty() {
        setCorridors()
        selectOption("dungeon_difficulty", DungeonDifficulty.Easy)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testHardDifficulty() {
        setCorridors()
        selectOption("dungeon_difficulty", DungeonDifficulty.Hard)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testDeadlyDifficulty() {
        setCorridors()
        selectOption("dungeon_difficulty", DungeonDifficulty.Deadly)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testPartyLevel() {
        setCorridors()
        selectOption("party_level", "4")
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testPartySize() {
        setCorridors()
        selectOption("party_size", "3")
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testTreasureValue() {
        setCorridors()
        selectOption("treasure_value", TreasureValue.High)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testItemsMaxRarity() {
        setCorridors()
        selectOption("items_rarity", ItemRarity.Legendary)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testRoomSizeMedium() {
        setCorridors()
        selectOption("room_size", RoomSize.Medium)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testRoomSizeLarge() {
        setCorridors()
        selectOption("room_size", RoomSize.Large)
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testMonsterType() {
        setCorridors()
        composeTestRule.onNodeWithTag("monster_type").performScrollTo().performClick()
        composeTestRule.onNodeWithText("Beast").performClick()
        composeTestRule.onNodeWithText("OK").performClick()
        generateDungeon()
        checkDungeonUI()
    }

    @Test
    fun testTheme() {
        setCorridors()
        selectOption("theme", "Minimal")
        generateDungeon()
        checkDungeonUI()
    }
}
