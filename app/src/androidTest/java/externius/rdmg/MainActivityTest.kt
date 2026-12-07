package externius.rdmg

import android.widget.Button
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider.getApplicationContext
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.ViewActions.click
import androidx.test.espresso.action.ViewActions.scrollTo
import androidx.test.espresso.assertion.ViewAssertions.matches
import androidx.test.espresso.matcher.ViewMatchers.isDisplayed
import androidx.test.espresso.matcher.ViewMatchers.withId
import androidx.test.espresso.matcher.ViewMatchers.withText
import org.hamcrest.Matcher
import org.hamcrest.Matchers.allOf
import androidx.test.ext.junit.rules.ActivityScenarioRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import androidx.test.uiautomator.Until
import externius.rdmg.activities.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.Description
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val mainActivityTestRule = ActivityScenarioRule(MainActivity::class.java)

    @Test
    fun testUI() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                val textCheckMap = mapOf(
                    R.id.dungeon_size_text to R.string.dungeon_size,
                    R.id.dungeon_difficulty_text to R.string.dungeon_difficulty,
                    R.id.party_level_text to R.string.party_level,
                    R.id.party_size_text to R.string.party_size,
                    R.id.room_density_text to R.string.room_density,
                    R.id.room_size_text to R.string.room_size,
                    R.id.monster_type_text to R.string.monster_type,
                    R.id.traps_text to R.string.traps,
                    R.id.roaming_monsters_text to R.string.roaming_monsters,
                    R.id.dead_end_text to R.string.dead_ends,
                    R.id.corridors_text to R.string.corridors,
                    R.id.theme_text to R.string.theme_value,
                    R.id.treasure_value_text to R.string.treasure_value,
                    R.id.items_rarity_text to R.string.items_rarity
                )

                textCheckMap.forEach { (viewId, stringId) ->
                    val textView: TextView? = activity.findViewById(viewId)
                    assertNotNull("TextView $viewId should not be null", textView)
                    assertTrue("TextView $viewId should be shown", textView!!.isShown)
                    assertEquals(activity.getString(stringId), textView.text)
                }

                val inputIds = listOf(
                    R.id.dungeon_size, R.id.dungeon_difficulty, R.id.party_level, R.id.party_size,
                    R.id.room_density, R.id.room_size, R.id.monster_type, R.id.traps,
                    R.id.roaming_monsters, R.id.dead_end, R.id.corridors, R.id.theme,
                    R.id.treasure_value, R.id.items_rarity
                )

                inputIds.forEach { viewId ->
                    val view: android.view.View? = activity.findViewById(viewId)
                    assertNotNull("View $viewId should not be null", view)
                    assertTrue("View $viewId should be shown", view!!.isShown)
                }

                val generateButton: Button? = activity.findViewById(R.id.generate_button)
                val loadButton: Button? = activity.findViewById(R.id.load_button)
                assertNotNull(generateButton)
                assertNotNull(loadButton)
                assertTrue(generateButton!!.isShown)
                assertTrue(loadButton!!.isShown)
            }
        }
    }

    companion object {
        private fun <T> first(matcher: Matcher<T>): Matcher<T> {
            return object : org.hamcrest.BaseMatcher<T>() {
                private var isFirst = true
                override fun describeTo(description: org.hamcrest.Description) {
                    description.appendText("is first matching item")
                }

                override fun matches(item: Any?): Boolean {
                    if (isFirst && matcher.matches(item)) {
                        isFirst = false
                        return true
                    }
                    return false
                }
            }
        }

        @JvmStatic
        fun generateDungeon() {
            onView(withId(R.id.generate_button)).perform(click())
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            device.wait(
                Until.hasObject(
                    By.res(
                        "externius.rdmg",
                        "dungeon_activity_generate_button"
                    )
                ), 5000
            )
            onView(withId(R.id.dungeon_activity_generate_button)).perform(scrollTo(), click())
        }

        @JvmStatic
        fun checkDungeonUI(className: String, name: String) {
            onView(withId(R.id.dungeonMap_view)).check(matches(isDisplayed()))
            onView(withId(R.id.dungeon_activity_save_button)).check(matches(isDisplayed()))
            onView(withId(R.id.dungeon_activity_generate_button)).check(matches(isDisplayed()))
            onView(withId(R.id.dungeon_activity_export_button)).perform(scrollTo())
            onView(withId(R.id.dungeon_activity_export_button)).check(matches(isDisplayed()))
            onView(
                first(
                    allOf(
                        withId(R.id.text_room_name),
                        withText("#ROOM1#")
                    )
                )
            ).perform(scrollTo())
            onView(first(allOf(withId(R.id.text_room_name), withText("#ROOM1#")))).check(
                matches(
                    isDisplayed()
                )
            )
            val description = Description.createTestDescription(className, name)
            takeScreenshot(description)
        }

        @JvmStatic
        fun takeScreenshot(description: Description) {
            val context = getApplicationContext<android.content.Context>()
            val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
            val path = File(baseDir, "screenshots/${context.packageName}")
            if (!path.exists()) {
                if (path.mkdirs()) {
                    takeIt(path, description)
                }
            } else {
                takeIt(path, description)
            }
        }

        private fun takeIt(path: File, description: Description) {
            val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
            val filename = "${description.className}_${description.methodName}.png"
            device.takeScreenshot(File(path, filename))
        }
    }
}
