package externius.rdmg.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import externius.rdmg.R
import externius.rdmg.database.DungeonEntity
import externius.rdmg.helpers.IntentExtras
import externius.rdmg.helpers.ThemeHelper
import externius.rdmg.ui.screens.MainFormState
import externius.rdmg.ui.screens.MainScreen
import externius.rdmg.ui.screens.toBundle
import externius.rdmg.ui.theme.DungeonMapTheme
import externius.rdmg.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        if (savedInstanceState != null) {
            val monsterType = savedInstanceState.getString(IntentExtras.EXTRA_MONSTER_TYPE)
            if (monsterType != null) {
                viewModel.updateFormState { it.copy(monsterType = monsterType) }
            }
        }

        setContent {
            DungeonMapTheme {
                val formState by viewModel.formState.collectAsState()
                val summaries by viewModel.dungeonSummaries.collectAsState(initial = emptyList())
                val themeFlow = remember { ThemeHelper.getSavedThemeModeFlow(this@MainActivity) }
                val currentThemeMode by themeFlow.collectAsState(initial = ThemeHelper.MODE_SYSTEM)

                MainScreen(
                    formState = formState,
                    onFormStateChange = viewModel::updateFormState,
                    onGenerateClick = { generateDungeon(viewModel.formState.value) },
                    onAboutClick = {
                        val about = Intent(this@MainActivity, AboutActivity::class.java)
                        startActivity(about)
                    },
                    dungeonSummaries = summaries,
                    currentThemeMode = currentThemeMode,
                    onDeleteAllDungeons = {
                        viewModel.deleteAllDungeons()
                        Toast.makeText(
                            this@MainActivity,
                            getString(R.string.all_deleted),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onDeleteDungeon = { id ->
                        viewModel.deleteDungeon(id)
                        Toast.makeText(
                            this@MainActivity,
                            getString(R.string.selected_deleted),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                    onSelectDungeon = { id -> getSelectedDungeon(id) },
                    onThemeSelected = { newMode ->
                        lifecycleScope.launch {
                            ThemeHelper.setThemeMode(this@MainActivity, newMode)
                        }
                    },
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        val text = viewModel.formState.value.monsterType
        outState.putString(IntentExtras.EXTRA_MONSTER_TYPE, text)
    }

    private fun getSelectedDungeon(id: Long) {
        lifecycleScope.launch {
            viewModel.getDungeonById(id)?.let { entity ->
                loadDungeon(entity)
            }
        }
    }

    private fun loadDungeon(dungeon: DungeonEntity) {
        viewModel.setFromEntity(dungeon)
        val intent = Intent(this, DungeonActivity::class.java).apply {
            putExtras(viewModel.formState.value.toBundle(dungeonId = dungeon.id))
        }
        startActivity(intent)
    }

    private fun generateDungeon(formState: MainFormState) {
        val intent = Intent(this, DungeonActivity::class.java).apply {
            putExtras(formState.toBundle())
        }
        startActivity(intent)
    }
}
