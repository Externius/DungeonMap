package externius.rdmg.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import externius.rdmg.R
import externius.rdmg.models.DescriptionItem
import externius.rdmg.models.RoamingMonsterDescription
import externius.rdmg.models.RoomDescription
import externius.rdmg.models.RoomDetailsState
import externius.rdmg.models.TrapDescription
import externius.rdmg.models.enums.Textures
import externius.rdmg.ui.dialogs.RoomDetailsContent
import externius.rdmg.ui.dialogs.RoomEditContent
import externius.rdmg.ui.dialogs.TrapEditContent
import externius.rdmg.ui.dialogs.stripMonsterPrefix
import externius.rdmg.ui.dialogs.stripTreasurePrefix
import externius.rdmg.ui.theme.buttonTextColor
import externius.rdmg.ui.theme.primaryAccent
import externius.rdmg.ui.theme.primaryDivider
import externius.rdmg.ui.theme.striped
import externius.rdmg.viewmodels.DungeonUiState
import externius.rdmg.views.DungeonMapView
import externius.rdmg.views.DungeonMapViewCanvas
import externius.rdmg.views.rememberDungeonMapState

@Composable
fun DungeonScreen(
    uiState: DungeonUiState,
    dungeonMapView: DungeonMapView,
    loadingText: String,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    onSaveClick: () -> Unit,
    onGenerateClick: () -> Unit,
    onExportClick: () -> Unit,
    onItemClick: (Int, Textures) -> Unit,
    onItemLongClick: (Int, Textures) -> Unit,
    detailsDialogState: RoomDetailsState? = null,
    onDismissDetailsDialog: () -> Unit = {},
    onDismissEditPopup: () -> Unit = {},
    onSaveRoomEdit: (Int, RoomDescription, String, String) -> Unit = { _, _, _, _ -> },
    onSaveTrapEdit: (Int, TrapDescription, String) -> Unit = { _, _, _ -> },
    onSaveRoamingMonsterEdit: (Int, RoamingMonsterDescription, String) -> Unit = { _, _, _ -> },
    onUpdateMonsterText: (String) -> Unit = {},
    onUpdateTreasureText: (String) -> Unit = {},
    onUpdateDescriptionText: (String) -> Unit = {},
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    detailsDialogState?.let { details ->
        Dialog(onDismissRequest = onDismissDetailsDialog) {
            RoomDetailsContent(
                title = details.title,
                detailsText = details.detailsText,
                monstersText = details.monstersText,
                treasuresText = details.treasuresText,
                doorsText = details.doorsText,
                sectionLabel = details.sectionLabel,
                onDismiss = onDismissDetailsDialog
            )
        }
    }

    uiState.editPopupState?.let { popupState ->
        val texture = popupState.texture
        val index = popupState.index
        Dialog(onDismissRequest = onDismissEditPopup) {
            when (texture) {
                Textures.ROOM -> {
                    val room = uiState.loadedRoomDescription?.getOrNull(index)
                    if (room != null) {
                        RoomEditContent(
                            roomName = room.name.orEmpty(),
                            initialMonsters = popupState.monsterText ?: room.monster.orEmpty()
                                .stripMonsterPrefix(),
                            initialTreasures = popupState.treasureText ?: room.treasure.orEmpty()
                                .stripTreasurePrefix(),
                            onSave = { monsters, treasures ->
                                onSaveRoomEdit(index, room, monsters, treasures)
                            },
                            onCancel = onDismissEditPopup,
                            onMonsterChange = onUpdateMonsterText,
                            onTreasureChange = onUpdateTreasureText
                        )
                    }
                }

                Textures.TRAP -> {
                    val trap = uiState.loadedTrapDescription?.getOrNull(index)
                    if (trap != null) {
                        TrapEditContent(
                            title = trap.name.orEmpty(),
                            initialDescription = popupState.descriptionText
                                ?: trap.description.orEmpty(),
                            onSave = { newDesc ->
                                onSaveTrapEdit(index, trap, newDesc)
                            },
                            onCancel = onDismissEditPopup,
                            onDescriptionChange = onUpdateDescriptionText
                        )
                    }
                }

                Textures.ROAMING_MONSTER -> {
                    val monster = uiState.loadedRoamingMonsterDescription?.getOrNull(index)
                    if (monster != null) {
                        TrapEditContent(
                            title = monster.name.orEmpty(),
                            initialDescription = popupState.descriptionText
                                ?: monster.description.orEmpty(),
                            onSave = { newDesc ->
                                onSaveRoamingMonsterEdit(index, monster, newDesc)
                            },
                            onCancel = onDismissEditPopup,
                            onDescriptionChange = onUpdateDescriptionText
                        )
                    }
                }

                else -> {}
            }
        }
    }
    Scaffold(
        modifier = modifier.semantics { testTagsAsResourceId = true },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.app_name)) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back),
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                )
            )
        }
    ) { innerPadding ->
        if (uiState.isLoading && uiState.loadedDungeon == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                Image(
                    painter = painterResource(R.drawable.generating_screen),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Text(
                    text = loadingText,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 32.dp, start = 16.dp, end = 16.dp)
                )
            }
        } else if (uiState.loadedDungeon != null) {
            val descriptionItems = remember(
                uiState.loadedRoomDescription,
                uiState.loadedTrapDescription,
                uiState.loadedRoamingMonsterDescription
            ) {
                buildList {
                    uiState.loadedRoomDescription?.forEachIndexed { index, room ->
                        add(DescriptionItem.Room(index, room))
                    }
                    uiState.loadedTrapDescription?.forEachIndexed { index, trap ->
                        add(DescriptionItem.Trap(index, trap))
                    }
                    uiState.loadedRoamingMonsterDescription?.forEachIndexed { index, monster ->
                        add(DescriptionItem.Monster(index, monster))
                    }
                }
            }

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                val isLandscape = maxWidth > maxHeight

                val buttonsContent: @Composable (Modifier) -> Unit = { modifier ->
                    Surface(
                        color = MaterialTheme.colorScheme.primaryDivider,
                        modifier = modifier,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Button(
                                onClick = onSaveClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dungeon_activity_save_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryAccent,
                                    contentColor = MaterialTheme.colorScheme.buttonTextColor
                                ),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.save_button_text),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = onGenerateClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dungeon_activity_generate_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryAccent,
                                    contentColor = MaterialTheme.colorScheme.buttonTextColor
                                ),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.generate_button_text),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = onExportClick,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dungeon_activity_export_button"),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primaryAccent,
                                    contentColor = MaterialTheme.colorScheme.buttonTextColor
                                ),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.export_button_text),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                val descriptionListContent: LazyListScope.() -> Unit = {
                    itemsIndexed(descriptionItems) { _, item ->
                        when (item) {
                            is DescriptionItem.Room -> {
                                RoomCardItem(
                                    room = item.room,
                                    onClick = { onItemClick(item.index, Textures.ROOM) },
                                    onLongClick = { onItemLongClick(item.index, Textures.ROOM) }
                                )
                            }

                            is DescriptionItem.Trap -> {
                                DescriptionCardItem(
                                    title = item.trap.name.orEmpty(),
                                    description = item.trap.description?.replace("\n", ""),
                                    onClick = { onItemClick(item.index, Textures.TRAP) },
                                    onLongClick = { onItemLongClick(item.index, Textures.TRAP) }
                                )
                            }

                            is DescriptionItem.Monster -> {
                                DescriptionCardItem(
                                    title = item.monster.name.orEmpty(),
                                    description = item.monster.description,
                                    onClick = { onItemClick(item.index, Textures.ROAMING_MONSTER) },
                                    onLongClick = {
                                        onItemLongClick(
                                            item.index,
                                            Textures.ROAMING_MONSTER
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                if (isLandscape) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(0.5f)
                                .fillMaxHeight()
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            DungeonMapViewCanvas(
                                dungeonMapView = dungeonMapView,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .testTag("dungeonMap_view")
                            )
                            buttonsContent(Modifier.fillMaxWidth())
                        }

                        LazyColumn(
                            modifier = Modifier
                                .weight(0.5f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            descriptionListContent()
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            DungeonMapViewCanvas(
                                dungeonMapView = dungeonMapView,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("dungeonMap_view")
                            )
                        }
                        item {
                            buttonsContent(Modifier.fillMaxWidth())
                        }
                        descriptionListContent()
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            )
        }
    }
}

@Composable
fun RoomCardItem(
    room: RoomDescription,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Edit") {
                        onLongClick()
                        true
                    }
                )
            },
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.striped)
                    .padding(8.dp)
            ) {
                Text(
                    text = room.name.orEmpty(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_room_name")
                )
            }

            room.monster?.takeIf { it.isNotBlank() }?.let { rawMonster ->
                Text(
                    text = formatHtmlText(rawMonster),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("text_room_monster")
                )
            }

            room.treasure?.takeIf { it.isNotBlank() }?.let { rawTreasure ->
                Text(
                    text = formatHtmlText(rawTreasure),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("text_room_treasure")
                )
            }

            room.doors?.takeIf { it.isNotBlank() }?.let { rawDoors ->
                Text(
                    text = formatHtmlText(rawDoors),
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                        .testTag("text_room_doors")
                )
            }
        }
    }
}

@Composable
fun DescriptionCardItem(
    title: String,
    description: String?,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction("Edit") {
                        onLongClick()
                        true
                    }
                )
            },
        shape = RoundedCornerShape(8.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.striped)
                    .padding(8.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("text_card_title")
                )
            }

            description?.takeIf { it.isNotBlank() }?.let { desc ->
                Text(
                    text = desc,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("text_card_description")
                )
            }
        }
    }
}

private fun formatHtmlText(rawText: String): AnnotatedString {
    val lines = rawText.replace(",\n", "").split("\n")
    val formattedHtml = lines
        .asSequence()
        .filter { it.isNotBlank() }
        .joinToString("<br/>") { line ->
            if (!line.contains("<b>")) {
                val colonIndex = line.indexOf(':')
                if (colonIndex != -1) {
                    "<b>" + line.substring(0, colonIndex).uppercase() + ":</b>" + line.substring(
                        colonIndex + 1
                    )
                } else {
                    line
                }
            } else {
                line
            }
        }
    return AnnotatedString.fromHtml(formattedHtml)
}

@Preview(showBackground = true)
@Composable
fun DungeonScreenPreview() {
    val mapView = rememberDungeonMapState()
    DungeonScreen(
        uiState = DungeonUiState(),
        dungeonMapView = mapView,
        loadingText = "Loading...",
        onBackClick = {},
        onSaveClick = {},
        onGenerateClick = {},
        onExportClick = {},
        onItemClick = { _, _ -> },
        onItemLongClick = { _, _ -> }
    )
}

@Preview(showBackground = true)
@Composable
fun DungeonScreenLoadedPreview() {
    val mapView = rememberDungeonMapState()
    val dummyTile = externius.rdmg.models.DungeonTile()
    val state = DungeonUiState(
        isLoading = false,
        loadedDungeon = listOf(listOf(dummyTile, dummyTile), listOf(dummyTile, dummyTile)),
        loadedRoomDescription = listOf(
            RoomDescription(
                name = "Room #1",
                treasure = "100 GP",
                monster = "2 Goblins",
                doors = "North: Wooden door"
            )
        ),
        loadedTrapDescription = listOf(
            TrapDescription("Trap #1", "Poison dart trap")
        )
    )
    DungeonScreen(
        uiState = state,
        dungeonMapView = mapView,
        loadingText = "",
        onBackClick = {},
        onSaveClick = {},
        onGenerateClick = {},
        onExportClick = {},
        onItemClick = { _, _ -> },
        onItemLongClick = { _, _ -> }
    )
}
