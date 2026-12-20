package externius.rdmg.activities

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import dagger.hilt.android.AndroidEntryPoint
import externius.rdmg.R
import externius.rdmg.helpers.ThemeHelper
import externius.rdmg.navigation.Screen
import externius.rdmg.ui.screens.AboutScreen
import externius.rdmg.ui.screens.DungeonDestination
import externius.rdmg.ui.screens.MainScreen
import externius.rdmg.ui.theme.DungeonMapTheme
import externius.rdmg.viewmodels.DungeonViewModel
import externius.rdmg.viewmodels.MainViewModel
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val mainViewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            val themeFlow = remember { ThemeHelper.getSavedThemeModeFlow(this@MainActivity) }
            val currentThemeMode by themeFlow.collectAsState(initial = ThemeHelper.MODE_SYSTEM)

            DungeonMapTheme(themeMode = currentThemeMode) {
                val navController = rememberNavController()
                val formState by mainViewModel.formState.collectAsState()
                val summaries by mainViewModel.dungeonSummaries.collectAsState(initial = emptyList())

                NavHost(
                    navController = navController,
                    startDestination = Screen.Main,
                    enterTransition = { EnterTransition.None },
                    exitTransition = { ExitTransition.None },
                    popEnterTransition = { EnterTransition.None },
                    popExitTransition = { ExitTransition.None },
                ) {
                    composable<Screen.Main> {
                        MainScreen(
                            formState = formState,
                            onFormStateChange = mainViewModel::updateFormState,
                            onGenerateClick = {
                                navController.navigate(Screen.Dungeon(dungeonId = -1L))
                            },
                            onAboutClick = {
                                navController.navigate(Screen.About)
                            },
                            dungeonSummaries = summaries,
                            currentThemeMode = currentThemeMode,
                            onDeleteAllDungeons = {
                                mainViewModel.deleteAllDungeons()
                                Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.all_deleted),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onDeleteDungeon = { id ->
                                mainViewModel.deleteDungeon(id)
                                Toast.makeText(
                                    this@MainActivity,
                                    getString(R.string.selected_deleted),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            onSelectDungeon = { id ->
                                mainViewModel.selectDungeon(id) {
                                    navController.navigate(Screen.Dungeon(dungeonId = id)) {
                                        launchSingleTop = true
                                    }
                                }
                            },
                            onThemeSelected = { newMode ->
                                lifecycleScope.launch {
                                    ThemeHelper.setThemeMode(this@MainActivity, newMode)
                                }
                            }
                        )
                    }

                    composable<Screen.Dungeon> { backStackEntry ->
                        val (dungeonId) = backStackEntry.toRoute<Screen.Dungeon>()
                        val dungeonViewModel: DungeonViewModel = hiltViewModel()
                        DungeonDestination(
                            dungeonId = dungeonId,
                            mainFormState = formState,
                            viewModel = dungeonViewModel,
                            onBackClick = { navController.popBackStack() },
                        )
                    }

                    composable<Screen.About> {
                        AboutScreen(
                            onBackClick = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
    }


}
