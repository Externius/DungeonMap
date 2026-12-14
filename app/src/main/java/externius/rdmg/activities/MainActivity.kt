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
import externius.rdmg.database.DungeonConstants
import externius.rdmg.database.DungeonEntity
import externius.rdmg.helpers.ThemeHelper
import externius.rdmg.ui.dialogs.ComposeDialogHandle
import externius.rdmg.ui.dialogs.LoadDungeonsDialog
import externius.rdmg.ui.dialogs.ThemeSelectionContent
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
