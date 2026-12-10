package externius.rdmg.activities

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import externius.rdmg.R
import externius.rdmg.database.DungeonConstants
import externius.rdmg.database.DungeonEntity
import externius.rdmg.database.DungeonSummary
import externius.rdmg.helpers.ThemeHelper
import externius.rdmg.ui.dialogs.ComposeDialogHandle
import externius.rdmg.ui.dialogs.LoadDungeonsContent
import externius.rdmg.ui.dialogs.showComposeDialog
import externius.rdmg.ui.screens.MainFormState
import externius.rdmg.ui.screens.MainScreen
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
            val monsterType = savedInstanceState.getString(DungeonConstants.MONSTER_TYPE)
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
        outState.putString(DungeonConstants.MONSTER_TYPE, text)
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
            LoadDungeonsContent(
                summaries = summaries,
                onDismiss = { dismissLoadDialog() },
                onDeleteAll = { deleteAllData(summaries) },
                onItemClick = { (id) -> getSelectedDungeon(id) },
                onItemLongClick = { (id) -> deleteSingleDungeon(id) },
            )
        }
    }

    private fun deleteAllData(summaries: List<DungeonSummary>) {
        if (summaries.isNotEmpty()) {
            AlertDialog.Builder(this)
                .setMessage(getString(R.string.delete_confirmation_text))
                .setPositiveButton(getString(android.R.string.ok)) { _, _ ->
                    viewModel.deleteAllDungeons()
                    Toast.makeText(
                        this@MainActivity,
                        getString(R.string.all_deleted),
                        Toast.LENGTH_SHORT
                    ).show()
                }
                .setNegativeButton(getString(android.R.string.cancel), null)
                .show()
        }
    }

    private fun deleteSingleDungeon(id: Long) {
        AlertDialog.Builder(this)
            .setMessage(getString(R.string.delete_confirmation_single_text))
            .setPositiveButton(getString(android.R.string.ok)) { _, _ ->
                viewModel.deleteDungeon(id)
                Toast.makeText(
                    this@MainActivity,
                    getString(R.string.selected_deleted),
                    Toast.LENGTH_SHORT
                ).show()
            }
            .setNegativeButton(getString(android.R.string.cancel), null)
            .show()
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
        val formState = viewModel.formState.value
        val intent = Intent(this, DungeonActivity::class.java).apply {
            putExtra("DUNGEON_ID", dungeon.id)
            putExtra("THEME", formState.theme)
            putExtra(DungeonConstants.CORRIDORS, dungeon.corridors)
            putExtra(DungeonConstants.DEAD_ENDS, dungeon.deadEnds)
            putExtra(DungeonConstants.DUNGEON_DIFFICULTY, dungeon.dungeonDifficulty)
            putExtra(DungeonConstants.DUNGEON_SIZE, dungeon.dungeonSize)
            putExtra(DungeonConstants.ITEMS_RARITY, dungeon.itemsRarity)
            putExtra(DungeonConstants.MONSTER_TYPE, dungeon.monsterType)
            putExtra(DungeonConstants.PARTY_LEVEL, dungeon.partyLevel)
            putExtra(DungeonConstants.PARTY_SIZE, dungeon.partySize)
            putExtra(DungeonConstants.ROAMING_MONSTERS, dungeon.roamingMonsters)
            putExtra(DungeonConstants.ROOM_DENSITY, dungeon.roomDensity)
            putExtra(DungeonConstants.ROOM_SIZE, dungeon.roomSize)
            putExtra(DungeonConstants.TRAPS, dungeon.traps)
            putExtra(DungeonConstants.TREASURE_VALUE, dungeon.treasureValue)
        }
        startActivity(intent)
        dismissLoadDialog()
    }

    private fun generateDungeon(formState: MainFormState) {
        val dungeon = Intent(this, DungeonActivity::class.java)
        val extras = Bundle().apply {
            putLong("DUNGEON_ID", -1L)
            putString(DungeonConstants.DUNGEON_DIFFICULTY, formState.dungeonDifficulty.name)
            putString(DungeonConstants.PARTY_LEVEL, formState.partyLevel)
            putString(DungeonConstants.PARTY_SIZE, formState.partySize)
            putString(DungeonConstants.TREASURE_VALUE, formState.treasureValue.name)
            putString(
                DungeonConstants.ITEMS_RARITY,
                if (formState.itemsRarity == externius.rdmg.models.enums.ItemRarity.VeryRare) "Very Rare" else formState.itemsRarity.name
            )
            putString(DungeonConstants.DUNGEON_SIZE, formState.dungeonSize.name)
            putString(DungeonConstants.ROOM_DENSITY, formState.roomDensity.name)
            putString(DungeonConstants.ROOM_SIZE, formState.roomSize.name)
            putString(DungeonConstants.TRAPS, formState.traps.name)
            putString(DungeonConstants.CORRIDORS, formState.corridors)
            putString(DungeonConstants.MONSTER_TYPE, formState.monsterType)
            putString(DungeonConstants.DEAD_ENDS, formState.deadEnds)
            putString(DungeonConstants.ROAMING_MONSTERS, formState.roamingMonsters.name)
            putString("THEME", formState.theme)
        }
        dungeon.putExtras(extras)
        startActivity(dungeon)
    }

    private fun showThemeSelectionDialog() {
        lifecycleScope.launch {
            val currentThemeMode = ThemeHelper.getSavedThemeMode(this@MainActivity)
            val modes = arrayOf(
                getString(R.string.theme_system_default),
                getString(R.string.theme_light),
                getString(R.string.theme_dark)
            )
            val selectedIndex = when (currentThemeMode) {
                ThemeHelper.MODE_LIGHT -> 1
                ThemeHelper.MODE_NIGHT -> 2
                else -> 0
            }

            AlertDialog.Builder(this@MainActivity)
                .setTitle(R.string.select_theme)
                .setSingleChoiceItems(modes, selectedIndex) { dialog, which ->
                    val newMode = when (which) {
                        1 -> ThemeHelper.MODE_LIGHT
                        2 -> ThemeHelper.MODE_NIGHT
                        else -> ThemeHelper.MODE_SYSTEM
                    }
                    lifecycleScope.launch {
                        ThemeHelper.setThemeMode(this@MainActivity, newMode)
                    }
                    dialog.dismiss()
                }
                .show()
        }
    }
}
