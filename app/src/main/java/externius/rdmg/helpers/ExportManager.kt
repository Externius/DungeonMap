package externius.rdmg.helpers

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.storage.StorageManager
import android.util.Log
import androidx.annotation.WorkerThread
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import java.io.IOException

object ExportManager {
    const val MIME_TYPE_HTML = "text/html"
    const val DEFAULT_FILE_NAME = "dungeon"

    fun generateHTML(
        bmp: Bitmap?,
        roomDescription: List<RoomDescription>?,
        trapDescription: List<TrapDescription>?,
        roamingMonsterDescription: List<RoamingMonsterDescription>?,
    ): String =
        Export.generateHTML(bmp, roomDescription, trapDescription, roamingMonsterDescription)

    fun writeDocument(context: Context, uri: Uri, html: String): Boolean {
        return try {
            val outputStream = context.contentResolver.openOutputStream(uri) ?: return false
            outputStream.use { stream ->
                stream.write(html.toByteArray())
            }
            true
        } catch (e: IOException) {
            Log.e("ExportManager", "File write failed: $e")
            false
        }
    }

    @WorkerThread
    fun isStorageWritableAndHasSpace(context: Context): Boolean {
        val storageDir = context.getExternalFilesDir(null) ?: context.filesDir
        val usableBytes = try {
            val storageManager = context.getSystemService(StorageManager::class.java)
            val uuid = storageManager?.getUuidForPath(storageDir)
            if (storageManager != null && uuid != null) {
                storageManager.getAllocatableBytes(uuid)
            } else {
                storageDir.usableSpace.takeIf { it > 0 } ?: context.filesDir.usableSpace
            }
        } catch (_: Exception) {
            storageDir.usableSpace.takeIf { it > 0 } ?: context.filesDir.usableSpace
        }
        return usableBytes >= 1_048_576L
    }

    fun exportDungeon(
        context: Context,
        uri: Uri,
        bitmap: Bitmap?,
        roomDesc: List<RoomDescription>,
        trapDesc: List<TrapDescription>,
        monsterDesc: List<RoamingMonsterDescription>,
    ): Boolean {
        return try {
            val html = generateHTML(bitmap, roomDesc, trapDesc, monsterDesc)
            writeDocument(context, uri, html)
        } finally {
            bitmap?.takeIf { !it.isRecycled }?.recycle()
        }
    }
}
