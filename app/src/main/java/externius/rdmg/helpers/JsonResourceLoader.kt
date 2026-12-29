package externius.rdmg.helpers

import android.content.Context
import android.content.res.Resources
import androidx.annotation.RawRes
import java.io.InputStream

object JsonResourceLoader {

    fun loadFromRawRes(context: Context, @RawRes resId: Int): String {
        return loadFromRawRes(context.resources, resId)
    }

    fun loadFromRawRes(resources: Resources, @RawRes resId: Int): String {
        return resources.openRawResource(resId).use { loadFromStream(it) }
    }

    fun loadFromStream(inputStream: InputStream): String {
        return inputStream.bufferedReader().use { it.readText() }
    }
}
