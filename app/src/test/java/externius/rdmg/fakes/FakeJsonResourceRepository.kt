package externius.rdmg.fakes

import android.content.Context
import androidx.annotation.RawRes
import externius.rdmg.helpers.JsonResourceLoader
import externius.rdmg.repository.JsonResourceRepository

class FakeJsonResourceRepository(
    private val context: Context? = null,
    private val customResources: Map<Int, String> = emptyMap(),
) : JsonResourceRepository {

    override fun loadFromRawRes(@RawRes resId: Int): String {
        return customResources[resId]
            ?: context?.let { JsonResourceLoader.loadFromRawRes(it, resId) }
            ?: ""
    }
}
