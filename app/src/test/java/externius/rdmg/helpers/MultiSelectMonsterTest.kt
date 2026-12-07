package externius.rdmg.helpers

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [35])
class MultiSelectMonsterTest {

    @Test
    fun testSetAllText_caseInsensitiveAny_selectsAll() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val multiSelect = MultiSelectMonster(context)

        multiSelect.setAllText("any")
        assertEquals("Any", multiSelect.allText)

        multiSelect.setAllText("ANY")
        assertEquals("Any", multiSelect.allText)
    }

    @Test
    fun testSetAllText_caseInsensitiveNone_selectsNone() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val multiSelect = MultiSelectMonster(context)

        multiSelect.setAllText("none")
        assertEquals("None", multiSelect.allText)
    }

    @Test
    fun testSetAllText_customTypesCaseInsensitive() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val multiSelect = MultiSelectMonster(context)

        multiSelect.setAllText("humanoid, beast")
        assertNotNull(multiSelect.allText)
    }

    @Test
    fun testSetAllText_None_remainsNoneWhenReopened() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val multiSelect = MultiSelectMonster(context)

        multiSelect.setAllText("None")
        assertEquals("None", multiSelect.allText)

        multiSelect.setAllText(multiSelect.allText ?: "Any")
        assertEquals("None", multiSelect.allText)
    }
}
