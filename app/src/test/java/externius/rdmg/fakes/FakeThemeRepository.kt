package externius.rdmg.fakes

import externius.rdmg.repository.ThemeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class FakeThemeRepository(
    initialThemeMode: Int = 0,
) : ThemeRepository {
    private val _themeMode = MutableStateFlow(initialThemeMode)
    override val themeMode: Flow<Int> = _themeMode.asStateFlow()

    override suspend fun setThemeMode(mode: Int) {
        _themeMode.value = mode
    }
}
