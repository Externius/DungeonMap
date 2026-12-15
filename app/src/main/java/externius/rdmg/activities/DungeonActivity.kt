package externius.rdmg.activities

import android.content.ActivityNotFoundException
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Point
import android.net.Uri
import android.os.Bundle
import android.os.SystemClock
import android.util.Log
import android.view.WindowInsets
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.core.graphics.createBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import externius.rdmg.R
import externius.rdmg.helpers.ExportManager
import externius.rdmg.helpers.JsonResourceLoader
import externius.rdmg.helpers.RoomPrefixes
import externius.rdmg.models.EditPopupState
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.Textures
import externius.rdmg.ui.dialogs.ComposeDialogHandle
import externius.rdmg.ui.dialogs.RoomDetailsContent
import externius.rdmg.ui.dialogs.RoomEditContent
import externius.rdmg.ui.dialogs.TrapEditContent
import externius.rdmg.ui.dialogs.showComposeDialog
import externius.rdmg.ui.dialogs.stripMonsterPrefix
import externius.rdmg.ui.dialogs.stripTreasurePrefix
import externius.rdmg.ui.screens.DungeonScreen
import externius.rdmg.ui.theme.DungeonMapTheme
import externius.rdmg.viewmodels.DungeonUiEvent
import externius.rdmg.viewmodels.DungeonUiState
import externius.rdmg.viewmodels.DungeonViewModel
import externius.rdmg.views.DungeonMapView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

@AndroidEntryPoint
class DungeonActivity : ComponentActivity() {

    private val viewModel: DungeonViewModel by viewModels()

    private var mLastClickTime: Long = 0
    private var area = 0
    private var composeDialogHandle: ComposeDialogHandle? = null
    private var isRestoringEditPopup = false

    private var lastLoadedDungeon: List<List<externius.rdmg.models.DungeonTile>>? = null
    private var lastRoomDesc: List<RoomDescription>? = null
    private var lastTrapDesc: List<TrapDescription>? = null
    private var lastMonsterDesc: List<RoamingMonsterDescription>? = null

    private lateinit var dungeonMapView: DungeonMapView

    private val exportActivityResultLauncher: ActivityResultLauncher<String> =
        registerForActivityResult(ActivityResultContracts.CreateDocument(ExportManager.MIME_TYPE_HTML)) { uri: Uri? ->
            uri?.let { saveDungeonMap(it) }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) {
            isRestoringEditPopup = true
        }

        dungeonMapView = DungeonMapView(this)

        val screenPoint = getScreenSize()
        setArea(screenPoint)
        dungeonMapView.onSizeChanged(area, area)

        val loadingText = getScreenText()

        Log.d("DungeonActivity", "onCreate: area=$area, extras=${intent.extras}")
        lifecycleScope.launch {
            var jsonMonster: String?
            var jsonTreasure: String?
            withContext(Dispatchers.IO) {
                jsonMonster =
                    JsonResourceLoader.loadFromRawRes(this@DungeonActivity, R.raw.monsters)
                jsonTreasure =
                    JsonResourceLoader.loadFromRawRes(this@DungeonActivity, R.raw.treasures)
            }
            viewModel.initDungeon(
                extras = intent.extras,
                jsonMonster = jsonMonster,
                jsonTreasure = jsonTreasure,
                area = area,
            )
        }

        observeUiState()
        observeUiEvents()

        dungeonMapView.onTileTap = { touchX, touchY, isLongPress ->
            checkTileTap(touchX, touchY, isLongPress)
        }

        setContent {
            DungeonMapTheme {
                val uiState by viewModel.uiState.collectAsState()
                val mv = remember { dungeonMapView }
                DungeonScreen(
                    uiState = uiState,
                    dungeonMapView = mv,
                    loadingText = loadingText,
                    onBackClick = { finish() },
                    onSaveClick = {
                        if (!isFastDoubleClick()) viewModel.saveData()
                    },
                    onGenerateClick = {
                        if (!isFastDoubleClick()) viewModel.generateDungeon(area)
                    },
                    onExportClick = {
                        if (!isFastDoubleClick()) {
                            viewModel.onExportClicked(
                                ExportManager.isStorageWritableAndHasSpace(
                                    this
                                )
                            )
                        }
                    },
                    onItemClick = { index, texture ->
                        when (texture) {
                            Textures.ROOM -> showRoomPopUp(index)
                            Textures.TRAP -> showTrapPopUp(index)
                            Textures.ROAMING_MONSTER -> showRoamingMonsterPopUp(index)
                            else -> {}
                        }
                    },
                    onItemLongClick = { index, texture ->
                        editPopUp(index, texture)
                    },
                )
            }
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    renderState(state)
                }
            }
        }
    }

    private fun observeUiEvents() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiEvent.collect { event ->
                    when (event) {
                        is DungeonUiEvent.ShowToastRes -> {
                            Toast.makeText(
                                this@DungeonActivity,
                                getString(event.messageResId),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }

                        is DungeonUiEvent.LaunchExportPicker -> {
                            popUpForExport(event.defaultFileName)
                        }
                    }
                }
            }
        }
    }

    private fun renderState(state: DungeonUiState) {
        val tiles = state.loadedDungeon ?: return
        val dv = dungeonMapView

        val dungeonChanged = lastLoadedDungeon !== tiles
        val themeChanged = dv.theme != state.dungeonConfig.theme
        val rooms = state.loadedRoomDescription ?: emptyList()
        val traps = state.loadedTrapDescription ?: emptyList()
        val monsters = state.loadedRoamingMonsterDescription ?: emptyList()

        val descChanged =
            (lastRoomDesc != rooms) || (lastTrapDesc != traps) || (lastMonsterDesc != monsters)

        if (dungeonChanged || themeChanged) {
            lastLoadedDungeon = tiles
            if ((dv.dungeonWidth <= 0) || (dv.dungeonHeight <= 0)) {
                dv.dungeonWidth = area
                dv.dungeonHeight = area
            }
            dv.theme = state.dungeonConfig.theme
            dv.loadDungeon(
                dungeonTiles = tiles,
                roomDescription = rooms,
                trapDescription = traps,
                hasCorridor = state.dungeonConfig.hasCorridor,
                roamingMonsterDescription = monsters,
            )
        } else if (descChanged) {
            dv.updateDescriptions(
                roomDescription = rooms,
                trapDescription = traps,
                roamingMonsterDescription = monsters,
            )
        }

        if (dungeonChanged || descChanged) {
            lastRoomDesc = rooms
            lastTrapDesc = traps
            lastMonsterDesc = monsters
        }

        if (isRestoringEditPopup) {
            state.editPopupState?.let { popupState ->
                if (composeDialogHandle == null) {
                    editPopUp(popupState.index, popupState.texture, popupState)
                }
            }
            isRestoringEditPopup = false
        }
    }

    private fun getScreenSize(): Point {
        val metrics = windowManager.currentWindowMetrics
        val windowInsets = metrics.windowInsets
        val insets = windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.navigationBars() or WindowInsets.Type.displayCutout()
        )
        val insetsWidth = insets.right + insets.left
        val insetsHeight = insets.top + insets.bottom
        val bounds = metrics.bounds
        return Point(bounds.width() - insetsWidth, bounds.height() - insetsHeight)
    }

    private fun setArea(size: Point) {
        area = min(size.x, size.y)
    }

    private fun getScreenText(): String {
        val text = resources.getStringArray(R.array.loading_screen_gen_array)
        return if (viewModel.uiState.value.dungeonId != -1L) {
            getString(R.string.loading_text)
        } else {
            text.random()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        dismissDialog()
        if (::dungeonMapView.isInitialized) {
            dungeonMapView.recycle()
        }
    }

    private fun dismissDialog() {
        composeDialogHandle?.dismiss()
        composeDialogHandle = null
    }

    private fun checkTileTap(touchX: Float, touchY: Float, isLongPress: Boolean) {
        if (isFastDoubleClick()) return
        val dungeon = viewModel.uiState.value.loadedDungeon ?: return
        val dv = dungeonMapView
        val canvasOffset = dv.convertTouchToCanvas(touchX, touchY)
        val dungeonSize = (dungeon.size - 2).takeIf { it > 0 }
            ?: viewModel.uiState.value.dungeonConfig.dungeonSize
        val currentWidth = dv.dungeonWidth.takeIf { it > 0 } ?: area
        val imgSize = currentWidth / dungeonSize
        if (imgSize <= 0) return
        val xIndex = (canvasOffset.y.toInt() / imgSize) + 1
        val yIndex = (canvasOffset.x.toInt() / imgSize) + 1
        if ((xIndex !in dungeon.indices) || (yIndex !in dungeon[0].indices)) {
            return
        }
        val texture = dungeon[xIndex][yIndex].texture
        val index = dungeon[xIndex][yIndex].index
        val desc = dungeon[xIndex][yIndex].description ?: ""

        if (isLongPress) {
            when (texture) {
                Textures.ROOM, Textures.TRAP, Textures.ROAMING_MONSTER -> editPopUp(index, texture)
                else -> {}
            }
        } else {
            when (texture) {
                Textures.ROOM -> showRoomPopUp(index)
                Textures.TRAP -> showTrapPopUp(index)
                Textures.DOOR, Textures.DOOR_LOCKED, Textures.DOOR_TRAPPED,
                Textures.NO_CORRIDOR_DOOR, Textures.NO_CORRIDOR_DOOR_LOCKED,
                Textures.NO_CORRIDOR_DOOR_TRAPPED ->
                    showDoorPopUp(desc)

                Textures.ENTRY -> showEntryPopUp()
                Textures.ROAMING_MONSTER -> showRoamingMonsterPopUp(index)
                else -> {}
            }
        }
    }

    private fun editPopUp(index: Int, texture: Textures, restoredState: EditPopupState? = null) {
        if ((composeDialogHandle != null) && (restoredState == null)) return
        dismissDialog()

        when (texture) {
            Textures.ROOM -> {
                val roomsList = viewModel.uiState.value.loadedRoomDescription ?: run {
                    viewModel.editPopupState = null
                    return
                }
                if ((index < 0) || (index >= roomsList.size)) {
                    viewModel.editPopupState = null
                    return
                }
                val room = roomsList[index]
                val initialMonster =
                    restoredState?.monsterText ?: (room.monster ?: "").stripMonsterPrefix()
                val initialTreasure =
                    restoredState?.treasureText ?: (room.treasure ?: "").stripTreasurePrefix()

                viewModel.editPopupState = EditPopupState(
                    index = index,
                    texture = texture,
                    monsterText = initialMonster,
                    treasureText = initialTreasure
                )

                composeDialogHandle = showComposeDialog(
                    onDismissRequest = {
                        if (!isChangingConfigurations) {
                            viewModel.editPopupState = null
                        }
                        dismissDialog()
                    }
                ) {
                    RoomEditContent(
                        roomName = room.name ?: "",
                        initialMonsters = initialMonster,
                        initialTreasures = initialTreasure,
                        onSave = { monsters, treasures ->
                            val cleanMonsters = monsters.stripMonsterPrefix()
                            val cleanTreasures = treasures.stripTreasurePrefix()
                            val newRoom = RoomDescription(
                                room.name,
                                "${RoomPrefixes.PREFIX_TREASURES} $cleanTreasures",
                                "${RoomPrefixes.PREFIX_MONSTERS} $cleanMonsters",
                                room.doors
                            )
                            viewModel.editPopupState = null
                            viewModel.updateRoomDescriptionAt(index, newRoom)
                            dismissDialog()
                        },
                        onCancel = {
                            viewModel.editPopupState = null
                            dismissDialog()
                        },
                        onMonsterChange = { monsters ->
                            viewModel.editPopupState =
                                viewModel.editPopupState?.copy(monsterText = monsters)
                        },
                        onTreasureChange = { treasures ->
                            viewModel.editPopupState =
                                viewModel.editPopupState?.copy(treasureText = treasures)
                        }
                    )
                }
            }

            Textures.TRAP -> {
                val trapsList = viewModel.uiState.value.loadedTrapDescription ?: run {
                    viewModel.editPopupState = null
                    return
                }
                if ((index < 0) || (index >= trapsList.size)) {
                    viewModel.editPopupState = null
                    return
                }
                val trap = trapsList[index]
                val initialDesc = restoredState?.descriptionText ?: (trap.description ?: "")

                viewModel.editPopupState = EditPopupState(
                    index = index,
                    texture = texture,
                    descriptionText = initialDesc
                )

                composeDialogHandle = showComposeDialog(
                    onDismissRequest = {
                        if (!isChangingConfigurations) {
                            viewModel.editPopupState = null
                        }
                        dismissDialog()
                    }
                ) {
                    TrapEditContent(
                        title = trap.name ?: "",
                        initialDescription = initialDesc,
                        onSave = { newDesc ->
                            val newTrap = TrapDescription(trap.name, newDesc)
                            viewModel.editPopupState = null
                            viewModel.updateTrapDescriptionAt(index, newTrap)
                            dismissDialog()
                        },
                        onCancel = {
                            viewModel.editPopupState = null
                            dismissDialog()
                        },
                        onDescriptionChange = { newDesc ->
                            viewModel.editPopupState =
                                viewModel.editPopupState?.copy(descriptionText = newDesc)
                        }
                    )
                }
            }

            Textures.ROAMING_MONSTER -> {
                val monstersList = viewModel.uiState.value.loadedRoamingMonsterDescription ?: run {
                    viewModel.editPopupState = null
                    return
                }
                if ((index < 0) || (index >= monstersList.size)) {
                    viewModel.editPopupState = null
                    return
                }
                val monster = monstersList[index]
                val initialDesc = restoredState?.descriptionText ?: (monster.description ?: "")

                viewModel.editPopupState = EditPopupState(
                    index = index,
                    texture = texture,
                    descriptionText = initialDesc
                )

                composeDialogHandle = showComposeDialog(
                    onDismissRequest = {
                        if (!isChangingConfigurations) {
                            viewModel.editPopupState = null
                        }
                        dismissDialog()
                    }
                ) {
                    TrapEditContent(
                        title = monster.name ?: "",
                        initialDescription = initialDesc,
                        onSave = { newDesc ->
                            val newMonster = RoamingMonsterDescription(monster.name, newDesc)
                            viewModel.editPopupState = null
                            viewModel.updateRoamingMonsterDescriptionAt(index, newMonster)
                            dismissDialog()
                        },
                        onCancel = {
                            viewModel.editPopupState = null
                            dismissDialog()
                        },
                        onDescriptionChange = { newDesc ->
                            viewModel.editPopupState =
                                viewModel.editPopupState?.copy(descriptionText = newDesc)
                        }
                    )
                }
            }

            else -> {
                viewModel.editPopupState = null
            }
        }
    }

    private fun formatTitle(rawTitle: String?): String {
        if (rawTitle.isNullOrBlank()) return ""
        val cleaned = rawTitle.replace("\n", " ").replace("#", " ").trim()
        val upper = cleaned.uppercase()
        val roamingPrefix = when {
            upper.startsWith("ROAMING_MONSTER") -> "ROAMING_MONSTER"
            upper.startsWith("ROAMING MONSTER") -> "ROAMING MONSTER"
            else -> null
        }
        return when {
            roamingPrefix != null -> {
                val num = cleaned.substring(roamingPrefix.length).trim()
                if (num.endsWith("S", ignoreCase = true)) {
                    "Roaming Monster #" + num.dropLast(1).trim()
                } else if (num.startsWith("S", ignoreCase = true)) {
                    "Roaming Monster #" + num.substring(1).trim()
                } else {
                    "Roaming Monster $num"
                }
            }

            upper.startsWith("TRAP") -> {
                "Trap #" + cleaned.substring(4).trim()
            }

            upper.startsWith("ROOM") -> {
                "Room #" + cleaned.substring(4).trim()
            }

            else -> cleaned
        }
    }

    private fun showEntryPopUp() {
        createDialog(
            title = getString(R.string.dungeon_entry),
            detailsText = "Starting entry point of the dungeon.",
            sectionLabel = "Location"
        )
    }

    private fun showDoorPopUp(description: String) {
        val start = description.indexOf(':')
        val end = description.indexOf('(')
        if (start < 0 || end < 0) return
        val doorTitle = description.substring(start + 1, end).trim()
        val details = description.substring(end).trim()
        createDialog(
            title = doorTitle,
            detailsText = details,
            sectionLabel = "Door Details"
        )
    }

    private fun showTrapPopUp(index: Int) {
        val trapsList = viewModel.uiState.value.loadedTrapDescription ?: return
        if (index < 0 || index >= trapsList.size) return
        val trap = trapsList[index]
        createDialog(
            title = formatTitle(trap.name),
            detailsText = trap.description,
            sectionLabel = "Trap Details"
        )
    }

    private fun showRoamingMonsterPopUp(index: Int) {
        val monstersList = viewModel.uiState.value.loadedRoamingMonsterDescription ?: return
        if (index < 0 || index >= monstersList.size) return
        val monster = monstersList[index]
        createDialog(
            title = formatTitle(monster.name),
            detailsText = monster.description,
            sectionLabel = "Monster Details"
        )
    }

    private fun showRoomPopUp(index: Int) {
        val roomsList = viewModel.uiState.value.loadedRoomDescription ?: return
        if (index < 0 || index >= roomsList.size) return
        val room = roomsList[index]
        createDialog(
            title = formatTitle(room.name),
            detailsText = null,
            monstersText = room.monster,
            treasuresText = room.treasure,
            doorsText = room.doors
        )
    }

    private fun createDialog(
        title: String,
        detailsText: String?,
        monstersText: String? = null,
        treasuresText: String? = null,
        doorsText: String? = null,
        sectionLabel: String? = null
    ) {
        dismissDialog()
        composeDialogHandle = showComposeDialog(
            onDismissRequest = { dismissDialog() }
        ) {
            RoomDetailsContent(
                title = title,
                detailsText = detailsText,
                monstersText = monstersText,
                treasuresText = treasuresText,
                doorsText = doorsText,
                sectionLabel = sectionLabel,
                onDismiss = { dismissDialog() }
            )
        }
    }

    private fun isFastDoubleClick(): Boolean {
        if (SystemClock.elapsedRealtime() - mLastClickTime < 400) {
            return true
        }
        mLastClickTime = SystemClock.elapsedRealtime()
        return false
    }

    private fun popUpForExport(fileName: String = ExportManager.DEFAULT_FILE_NAME) {
        try {
            exportActivityResultLauncher.launch(fileName)
        } catch (e: ActivityNotFoundException) {
            Log.e("DungeonActivity", "No activity found to handle document export", e)
            Toast.makeText(this, getString(R.string.export_error_no_app), Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Log.e("DungeonActivity", "Failed to launch document picker", e)
            Toast.makeText(this, getString(R.string.dungeon_save_error), Toast.LENGTH_SHORT).show()
        }
    }

    private fun saveDungeonMap(uri: Uri) {
        val state = viewModel.uiState.value
        val roomDesc = state.loadedRoomDescription ?: emptyList()
        val trapDesc = state.loadedTrapDescription ?: emptyList()
        val monsterDesc = state.loadedRoamingMonsterDescription ?: emptyList()
        val bitmap = captureBitmapFromMapView()

        lifecycleScope.launch(Dispatchers.IO) {
            val success = ExportManager.exportDungeon(
                context = this@DungeonActivity,
                uri = uri,
                bitmap = bitmap,
                roomDesc = roomDesc,
                trapDesc = trapDesc,
                monsterDesc = monsterDesc
            )
            withContext(Dispatchers.Main) {
                viewModel.onExportCompleted(success)
            }
        }
    }

    private fun captureBitmapFromMapView(): Bitmap? {
        val exportSize = dungeonMapView.dungeonWidth.takeIf { it > 0 } ?: area
        if (exportSize <= 0) return null
        return runCatching {
            val returnedBitmap = createBitmap(exportSize, exportSize)
            val canvas = Canvas(returnedBitmap)
            canvas.drawColor(Color.WHITE)
            dungeonMapView.drawTiles(canvas)
            returnedBitmap
        }.getOrNull()
    }
}
