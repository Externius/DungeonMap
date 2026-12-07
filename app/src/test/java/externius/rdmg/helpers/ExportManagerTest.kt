package externius.rdmg.helpers

import android.content.Context
import android.os.Environment
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.models.RoomDescription
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowEnvironment

@RunWith(AndroidJUnit4::class)
@Config(manifest = Config.NONE)
class ExportManagerTest {

    @Test
    fun generateHTML_delegatesToExport() {
        val html = ExportManager.generateHTML(null, null, null, null)
        assertNotNull(html)
        assertTrue(html.contains("<html>"))
        assertTrue(html.contains("</html>"))
    }

    @Test
    fun isStorageWritableAndHasSpace_returnsTrueInTestEnvironment() {
        ShadowEnvironment.setExternalStorageState(Environment.MEDIA_MOUNTED)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val result = ExportManager.isStorageWritableAndHasSpace(context)
        assertTrue(result)
    }

    @Test
    fun isStorageWritableAndHasSpace_returnsFalseWhenUnmounted() {
        ShadowEnvironment.setExternalStorageState(Environment.MEDIA_UNMOUNTED)
        val context = ApplicationProvider.getApplicationContext<Context>()
        val result = ExportManager.isStorageWritableAndHasSpace(context)
        org.junit.Assert.assertFalse(result)
    }

    @Test
    fun generateHTML_withDescriptions_includesRoomData() {
        val rooms = listOf(RoomDescription("Test Room", "Treasure", "Orc", "Door"))
        val html = ExportManager.generateHTML(null, rooms, null, null)
        assertTrue(html.contains("Test Room"))
    }
}
