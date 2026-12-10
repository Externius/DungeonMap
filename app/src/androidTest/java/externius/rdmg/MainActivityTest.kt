package externius.rdmg

import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.activities.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun testUI() {
        val stringIds = listOf(
            R.string.dungeon_size,
            R.string.dungeon_difficulty,
            R.string.party_level,
            R.string.party_size,
            R.string.room_density,
            R.string.room_size,
            R.string.monster_type,
            R.string.traps,
            R.string.roaming_monsters,
            R.string.dead_ends,
            R.string.corridors,
            R.string.theme_value,
            R.string.treasure_value,
            R.string.items_rarity,
        )

        val context = composeTestRule.activity

        stringIds.forEach { stringId ->
            val text = context.getString(stringId)
            composeTestRule.onNodeWithText(text, substring = true).assertExists()
        }

        composeTestRule.onNodeWithTag("generate_button").assertExists()
        composeTestRule.onNodeWithTag("load_button").assertExists()
    }
}
