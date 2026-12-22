package externius.rdmg.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.core.graphics.createBitmap
import externius.rdmg.R
import externius.rdmg.helpers.ExportManager
import externius.rdmg.helpers.RoomPrefixes
import externius.rdmg.models.DungeonTile
import externius.rdmg.models.EditPopupState
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.RoomDetailsState
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.Textures
import externius.rdmg.ui.dialogs.stripMonsterPrefix
import externius.rdmg.ui.dialogs.stripTreasurePrefix
import externius.rdmg.viewmodels.DungeonUiEvent
import externius.rdmg.viewmodels.DungeonViewModel
import externius.rdmg.views.DungeonMapView
import externius.rdmg.views.rememberDungeonMapState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min

@Composable
fun DungeonDestination(
    dungeonId: Long,
    mainFormState: MainFormState,
    viewModel: DungeonViewModel,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val entryTitle = stringResource(R.string.dungeon_entry)
    val loadingScreenText = stringResource(R.string.loading_text)
    val trapDetailsLabel = stringResource(R.string.trap_details_section)
    val doorDetailsLabel = stringResource(R.string.door_details_section)
    val locationDetailsLabel = stringResource(R.string.location_details_section)
    val monsterDetailsLabel = stringResource(R.string.monster_details_section)
    val entryLocationDetails = stringResource(R.string.entry_location_details)

    var lastClickTime by remember { mutableLongStateOf(0L) }
    var detailsDialogState by remember { mutableStateOf<RoomDetailsState?>(null) }

    val dungeonMapView = rememberDungeonMapState()

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val density = LocalDensity.current
        val area = remember(maxWidth, maxHeight, density) {
            val widthPx = with(density) { maxWidth.roundToPx() }
            val heightPx = with(density) { maxHeight.roundToPx() }
            min(widthPx, heightPx).coerceAtLeast(1)
        }

        LaunchedEffect(dungeonId) {
            viewModel.initDungeon(
                dungeonId = dungeonId,
                formState = mainFormState,
                area = area,
            )
        }

        val exportActivityResultLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.CreateDocument(ExportManager.MIME_TYPE_HTML)
        ) { uri: Uri? ->
            if (uri != null) {
                val state = viewModel.uiState.value
                val roomDesc = state.loadedRoomDescription ?: emptyList()
                val trapDesc = state.loadedTrapDescription ?: emptyList()
                val monsterDesc = state.loadedRoamingMonsterDescription ?: emptyList()
                val bitmap = captureBitmapFromMapView(dungeonMapView, area)

                scope.launch(Dispatchers.IO) {
                    val success = ExportManager.exportDungeon(
                        context = context,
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
        }

        LaunchedEffect(viewModel) {
            viewModel.uiEvent.collect { event ->
                when (event) {
                    is DungeonUiEvent.ShowToastRes -> {
                        Toast.makeText(
                            context,
                            event.messageResId,
                            Toast.LENGTH_SHORT
                        ).show()
                    }

                    is DungeonUiEvent.LaunchExportPicker -> {
                        try {
                            exportActivityResultLauncher.launch(event.defaultFileName)
                        } catch (e: Exception) {
                            Log.e("DungeonDestination", "Failed to launch document picker", e)
                            Toast.makeText(
                                context,
                                R.string.export_error_no_app,
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            }
        }

        val uiState by viewModel.uiState.collectAsState()

        var lastLoadedDungeon by remember { mutableStateOf<List<List<DungeonTile>>?>(null) }
        var lastRoomDesc by remember { mutableStateOf<List<RoomDescription>?>(null) }
        var lastTrapDesc by remember { mutableStateOf<List<TrapDescription>?>(null) }
        var lastMonsterDesc by remember { mutableStateOf<List<RoamingMonsterDescription>?>(null) }

        LaunchedEffect(uiState) {
            val tiles = uiState.loadedDungeon ?: return@LaunchedEffect
            val dungeonChanged = lastLoadedDungeon !== tiles
            val themeChanged = dungeonMapView.theme != uiState.dungeonConfig.theme
            val rooms = uiState.loadedRoomDescription ?: emptyList()
            val traps = uiState.loadedTrapDescription ?: emptyList()
            val monsters = uiState.loadedRoamingMonsterDescription ?: emptyList()

            val descChanged =
                (lastRoomDesc != rooms) || (lastTrapDesc != traps) || (lastMonsterDesc != monsters)

            if (dungeonChanged || themeChanged) {
                lastLoadedDungeon = tiles
                if ((dungeonMapView.dungeonWidth <= 0) || (dungeonMapView.dungeonHeight <= 0)) {
                    dungeonMapView.dungeonWidth = area
                    dungeonMapView.dungeonHeight = area
                }
                dungeonMapView.theme = uiState.dungeonConfig.theme
                dungeonMapView.loadDungeon(
                    dungeonTiles = tiles,
                    roomDescription = rooms,
                    trapDescription = traps,
                    hasCorridor = uiState.dungeonConfig.hasCorridor,
                    roamingMonsterDescription = monsters,
                )
            } else if (descChanged) {
                dungeonMapView.updateDescriptions(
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
        }

        fun isFastDoubleClick(): Boolean {
            if (SystemClock.elapsedRealtime() - lastClickTime < 400) {
                return true
            }
            lastClickTime = SystemClock.elapsedRealtime()
            return false
        }

        fun createDialog(
            title: String,
            detailsText: String?,
            monstersText: String? = null,
            treasuresText: String? = null,
            doorsText: String? = null,
            sectionLabel: String? = null
        ) {
            detailsDialogState = RoomDetailsState(
                title = title,
                detailsText = detailsText,
                monstersText = monstersText,
                treasuresText = treasuresText,
                doorsText = doorsText,
                sectionLabel = sectionLabel
            )
        }

        fun formatTitle(rawTitle: String?): String {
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

        fun editPopUp(index: Int, texture: Textures, restoredState: EditPopupState? = null) {
            when (texture) {
                Textures.ROOM -> {
                    val roomsList = uiState.loadedRoomDescription ?: run {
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
                }

                Textures.TRAP -> {
                    val trapsList = uiState.loadedTrapDescription ?: run {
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
                }

                Textures.ROAMING_MONSTER -> {
                    val monstersList = uiState.loadedRoamingMonsterDescription ?: run {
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
                }

                else -> {
                    viewModel.editPopupState = null
                }
            }
        }

        val currentUiState by rememberUpdatedState(uiState)
        val currentArea by rememberUpdatedState(area)
        val currentEntryTitle by rememberUpdatedState(entryTitle)
        val currentTrapDetailsLabel by rememberUpdatedState(trapDetailsLabel)
        val currentDoorDetailsLabel by rememberUpdatedState(doorDetailsLabel)
        val currentLocationDetailsLabel by rememberUpdatedState(locationDetailsLabel)
        val currentMonsterDetailsLabel by rememberUpdatedState(monsterDetailsLabel)
        val currentEntryLocationDetails by rememberUpdatedState(entryLocationDetails)

        DisposableEffect(dungeonMapView) {
            dungeonMapView.onTileTap = { touchX, touchY, isLongPress ->
                if (!isFastDoubleClick()) {
                    val state = currentUiState
                    val dungeon = state.loadedDungeon
                    if (dungeon != null) {
                        val canvasOffset = dungeonMapView.convertTouchToCanvas(touchX, touchY)
                        val dungeonSize = (dungeon.size - 2).takeIf { it > 0 }
                            ?: state.dungeonConfig.dungeonSize
                        val currentWidth =
                            dungeonMapView.dungeonWidth.takeIf { it > 0 } ?: currentArea
                        if (currentWidth > 0 && dungeonSize > 0) {
                            val yIndex = ((canvasOffset.x / currentWidth * dungeonSize).toInt() + 1)
                                .coerceIn(1, dungeonSize)
                            val xIndex = ((canvasOffset.y / currentWidth * dungeonSize).toInt() + 1)
                                .coerceIn(1, dungeonSize)
                            if ((xIndex in dungeon.indices) && (yIndex in dungeon[0].indices)) {
                                val texture = dungeon[xIndex][yIndex].texture
                                val index = dungeon[xIndex][yIndex].index
                                val desc = dungeon[xIndex][yIndex].description ?: ""

                                if (isLongPress) {
                                    when (texture) {
                                        Textures.ROOM, Textures.TRAP, Textures.ROAMING_MONSTER -> editPopUp(
                                            index,
                                            texture
                                        )

                                        else -> {}
                                    }
                                } else {
                                    when (texture) {
                                        Textures.ROOM -> {
                                            val roomsList = state.loadedRoomDescription
                                            if (roomsList != null && index in roomsList.indices) {
                                                val room = roomsList[index]
                                                createDialog(
                                                    title = formatTitle(room.name),
                                                    detailsText = null,
                                                    monstersText = room.monster,
                                                    treasuresText = room.treasure,
                                                    doorsText = room.doors
                                                )
                                            }
                                        }

                                        Textures.TRAP -> {
                                            val trapsList = state.loadedTrapDescription
                                            if (trapsList != null && index in trapsList.indices) {
                                                val trap = trapsList[index]
                                                createDialog(
                                                    title = formatTitle(trap.name),
                                                    detailsText = trap.description,
                                                    sectionLabel = currentTrapDetailsLabel
                                                )
                                            }
                                        }

                                        Textures.DOOR, Textures.DOOR_LOCKED, Textures.DOOR_TRAPPED,
                                        Textures.NO_CORRIDOR_DOOR, Textures.NO_CORRIDOR_DOOR_LOCKED,
                                        Textures.NO_CORRIDOR_DOOR_TRAPPED -> {
                                            val start = desc.indexOf(':')
                                            val end = desc.indexOf('(')
                                            if (start >= 0 && end >= 0) {
                                                val doorTitle =
                                                    desc.substring(start + 1, end).trim()
                                                val details = desc.substring(end).trim()
                                                createDialog(
                                                    title = doorTitle,
                                                    detailsText = details,
                                                    sectionLabel = currentDoorDetailsLabel
                                                )
                                            }
                                        }

                                        Textures.ENTRY -> {
                                            createDialog(
                                                title = currentEntryTitle,
                                                detailsText = currentEntryLocationDetails,
                                                sectionLabel = currentLocationDetailsLabel
                                            )
                                        }

                                        Textures.ROAMING_MONSTER -> {
                                            val monstersList = state.loadedRoamingMonsterDescription
                                            if (monstersList != null && index in monstersList.indices) {
                                                val monster = monstersList[index]
                                                createDialog(
                                                    title = formatTitle(monster.name),
                                                    detailsText = monster.description,
                                                    sectionLabel = currentMonsterDetailsLabel
                                                )
                                            }
                                        }

                                        else -> {}
                                    }
                                }
                            }
                        }
                    }
                }
            }
            onDispose {
                dungeonMapView.onTileTap = null
            }
        }

        val loadingTextArray = stringArrayResource(R.array.loading_screen_gen_array)
        val loadingText = remember(uiState.dungeonId, loadingTextArray, loadingScreenText) {
            if (uiState.dungeonId != -1L) {
                loadingScreenText
            } else {
                loadingTextArray.random()
            }
        }

        DungeonScreen(
            uiState = uiState,
            dungeonMapView = dungeonMapView,
            loadingText = loadingText,
            modifier = modifier,
            onBackClick = onBackClick,
            onSaveClick = {
                if (!isFastDoubleClick()) viewModel.saveData()
            },
            onGenerateClick = {
                if (!isFastDoubleClick()) viewModel.generateDungeon(area)
            },
            onExportClick = {
                if (!isFastDoubleClick()) {
                    viewModel.onExportClicked(
                        ExportManager.isStorageWritableAndHasSpace(context)
                    )
                }
            },
            onItemClick = { index, texture ->
                when (texture) {
                    Textures.ROOM -> {
                        val roomsList = uiState.loadedRoomDescription
                        if (roomsList != null && index in roomsList.indices) {
                            val room = roomsList[index]
                            createDialog(
                                title = formatTitle(room.name),
                                detailsText = null,
                                monstersText = room.monster,
                                treasuresText = room.treasure,
                                doorsText = room.doors
                            )
                        }
                    }

                    Textures.TRAP -> {
                        val trapsList = uiState.loadedTrapDescription
                        if (trapsList != null && index in trapsList.indices) {
                            val trap = trapsList[index]
                            createDialog(
                                title = formatTitle(trap.name),
                                detailsText = trap.description,
                                sectionLabel = trapDetailsLabel
                            )
                        }
                    }

                    Textures.ROAMING_MONSTER -> {
                        val monstersList = uiState.loadedRoamingMonsterDescription
                        if (monstersList != null && index in monstersList.indices) {
                            val monster = monstersList[index]
                            createDialog(
                                title = formatTitle(monster.name),
                                detailsText = monster.description,
                                sectionLabel = monsterDetailsLabel
                            )
                        }
                    }

                    else -> {}
                }
            },
            onItemLongClick = { index, texture ->
                editPopUp(index, texture)
            },
            detailsDialogState = detailsDialogState,
            onDismissDetailsDialog = { detailsDialogState = null },
            onDismissEditPopup = { viewModel.editPopupState = null },
            onSaveRoomEdit = { index, room, monsters, treasures ->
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
            },
            onSaveTrapEdit = { index, trap, newDesc ->
                val newTrap = TrapDescription(trap.name, newDesc)
                viewModel.editPopupState = null
                viewModel.updateTrapDescriptionAt(index, newTrap)
            },
            onSaveRoamingMonsterEdit = { index, monster, newDesc ->
                val newMonster = RoamingMonsterDescription(monster.name, newDesc)
                viewModel.editPopupState = null
                viewModel.updateRoamingMonsterDescriptionAt(index, newMonster)
            },
            onUpdateMonsterText = { text ->
                viewModel.editPopupState =
                    viewModel.editPopupState?.copy(monsterText = text)
            },
            onUpdateTreasureText = { text ->
                viewModel.editPopupState =
                    viewModel.editPopupState?.copy(treasureText = text)
            },
            onUpdateDescriptionText = { text ->
                viewModel.editPopupState =
                    viewModel.editPopupState?.copy(descriptionText = text)
            },
        )
    }
}

private fun captureBitmapFromMapView(dungeonMapView: DungeonMapView, area: Int): Bitmap? {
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
