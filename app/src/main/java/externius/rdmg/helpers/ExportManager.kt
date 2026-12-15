package externius.rdmg.helpers

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.os.Environment
import android.util.Log
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import java.io.FileOutputStream
import java.io.IOException

object ExportManager {
    const val MIME_TYPE_HTML = "text/html"
    const val DEFAULT_FILE_NAME = "dungeon.html"

    fun generateHTML(
        bmp: Bitmap?,
        roomDescription: List<RoomDescription>?,
        trapDescription: List<TrapDescription>?,
        roamingMonsterDescription: List<RoamingMonsterDescription>?,
    ): String =
        Export.generateHTML(bmp, roomDescription, trapDescription, roamingMonsterDescription)

    fun writeDocument(context: Context, uri: Uri, html: String): Boolean {
        return try {
            context.contentResolver.openFileDescriptor(uri, "w")?.use { pfd ->
                FileOutputStream(pfd.fileDescriptor).use { fileOutputStream ->
                    fileOutputStream.write(html.toByteArray())
                }
            }
            true
        } catch (e: IOException) {
            Log.e("ExportManager", "File write failed: $e")
            false
        }
    }

    fun isStorageWritableAndHasSpace(context: Context): Boolean {
        val state = Environment.getExternalStorageState()
        val isMounted = Environment.MEDIA_MOUNTED == state
        val storageDir = context.getExternalFilesDir(null) ?: context.filesDir
        val freeBytes = storageDir.freeSpace.takeIf { it > 0 } ?: context.filesDir.freeSpace
        val spaceMb = freeBytes / 1024 / 1024
        return isMounted && storageDir.canWrite() && spaceMb > 1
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
