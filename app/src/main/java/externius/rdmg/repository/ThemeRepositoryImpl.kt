package externius.rdmg.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import externius.rdmg.helpers.ThemeHelper
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ThemeRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : ThemeRepository {

    override val themeMode: Flow<Int>
        get() = ThemeHelper.getSavedThemeModeFlow(context)

    override suspend fun setThemeMode(mode: Int) {
        ThemeHelper.setThemeMode(context, mode)
    }
}
