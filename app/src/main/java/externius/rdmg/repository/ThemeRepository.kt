package externius.rdmg.repository

import kotlinx.coroutines.flow.Flow

interface ThemeRepository {
    val themeMode: Flow<Int>
    suspend fun setThemeMode(mode: Int)
}
