package externius.rdmg.helpers

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import externius.rdmg.models.RoomDescription
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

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
        val context = ApplicationProvider.getApplicationContext<Context>()
        val result = ExportManager.isStorageWritableAndHasSpace(context)
        assertTrue(result)
    }

    @Test
    fun generateHTML_withDescriptions_includesRoomData() {
        val rooms = listOf(RoomDescription("Test Room", "Treasure", "Orc", "Door"))
        val html = ExportManager.generateHTML(null, rooms, null, null)
        assertTrue(html.contains("Test Room"))
    }

    @Test
    fun writeDocument_writesDataToUriSuccessfully() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val file = File(context.cacheDir, "test_export.html")
        val uri = Uri.fromFile(file)
        val success = ExportManager.writeDocument(context, uri, "<html><body>Test</body></html>")
        assertTrue(success)
        assertTrue(file.exists())
        assertTrue(file.readText().contains("Test"))
        file.delete()
    }

    @Test
    fun writeDocument_returnsFalseOnInvalidUri() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val invalidUri = Uri.parse("content://invalid/nonexistent")
        val success = ExportManager.writeDocument(context, invalidUri, "<html></html>")
        assertFalse(success)
    }
}
