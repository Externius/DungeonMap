package externius.rdmg.repository

import androidx.annotation.RawRes

interface JsonResourceRepository {
    fun loadFromRawRes(@RawRes resId: Int): String
}
