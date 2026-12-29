package externius.rdmg.repository

import android.content.Context
import androidx.annotation.RawRes
import dagger.hilt.android.qualifiers.ApplicationContext
import externius.rdmg.helpers.JsonResourceLoader
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class JsonResourceRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : JsonResourceRepository {

    override fun loadFromRawRes(@RawRes resId: Int): String {
        return JsonResourceLoader.loadFromRawRes(context, resId)
    }
}
