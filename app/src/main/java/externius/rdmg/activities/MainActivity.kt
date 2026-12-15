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
import externius.rdmg.ui.dialogs.ComposeDialogHandle
import externius.rdmg.ui.dialogs.LoadDungeonsDialog
import externius.rdmg.ui.dialogs.ThemeSelectionContent
import externius.rdmg.ui.dialogs.showComposeDialog
import externius.rdmg.ui.screens.MainFormState
import externius.rdmg.ui.screens.MainScreen
import externius.rdmg.ui.screens.toBundle
import externius.rdmg.ui.theme.DungeonMapTheme
import externius.rdmg.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()
    private var composeDialogHandle: ComposeDialogHandle? = null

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
                MainScreen(
                    formState = formState,
                    onFormStateChange = viewModel::updateFormState,
                    onGenerateClick = { generateDungeon(viewModel.formState.value) },
                    onLoadClick = { showLoadDialog() },
                    onThemeToggleClick = { showThemeSelectionDialog() },
                    onAboutClick = {
                        val about = Intent(this@MainActivity, AboutActivity::class.java)
                        startActivity(about)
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

    override fun onDestroy() {
        super.onDestroy()
        dismissLoadDialog()
    }

    private fun dismissLoadDialog() {
        composeDialogHandle?.dismiss()
        composeDialogHandle = null
    }

    private fun showLoadDialog() {
        dismissLoadDialog()
        composeDialogHandle = showComposeDialog(
            onDismissRequest = { dismissLoadDialog() },
        ) {
            val summaries by viewModel.dungeonSummaries.collectAsState(initial = emptyList())
            LoadDungeonsDialog(
                summaries = summaries,
                onDismiss = { dismissLoadDialog() },
                onDeleteAllConfirm = {
                    viewModel.deleteAllDungeons()
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.all_deleted),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onDeleteSingleConfirm = { id ->
                    viewModel.deleteDungeon(id)
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.selected_deleted),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onItemClick = { (id) -> getSelectedDungeon(id) },
            )
        }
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
        dismissLoadDialog()
    }

    private fun generateDungeon(formState: MainFormState) {
        val intent = Intent(this, DungeonActivity::class.java).apply {
            putExtras(formState.toBundle())
        }
        startActivity(intent)
    }

    private fun showThemeSelectionDialog() {
        dismissLoadDialog()
        composeDialogHandle = showComposeDialog(
            onDismissRequest = { dismissLoadDialog() },
        ) {
            val themeFlow =
                remember(this@MainActivity) { ThemeHelper.getSavedThemeModeFlow(this@MainActivity) }
            val themeMode by themeFlow.collectAsState(initial = ThemeHelper.MODE_SYSTEM)
            ThemeSelectionContent(
                currentThemeMode = themeMode,
                onDismiss = { dismissLoadDialog() },
                onThemeSelected = { newMode ->
                    lifecycleScope.launch {
                        ThemeHelper.setThemeMode(this@MainActivity, newMode)
                    }
                    dismissLoadDialog()
                },
            )
        }
    }
}
