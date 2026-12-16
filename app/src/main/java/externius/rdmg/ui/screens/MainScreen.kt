package externius.rdmg.ui.screens

import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import externius.rdmg.R
import externius.rdmg.database.DungeonSummary
import externius.rdmg.helpers.IntentExtras
import externius.rdmg.helpers.MonsterTypeDefaults
import externius.rdmg.helpers.ThemeHelper
import externius.rdmg.helpers.YesNoOptions
import externius.rdmg.models.enums.DungeonDifficulty
import externius.rdmg.models.enums.DungeonSize
import externius.rdmg.models.enums.ItemRarity
import externius.rdmg.models.enums.RoamingMonsterFrequency
import externius.rdmg.models.enums.RoomDensity
import externius.rdmg.models.enums.RoomSize
import externius.rdmg.models.enums.TrapFrequency
import externius.rdmg.models.enums.TreasureValue
import externius.rdmg.ui.dialogs.LoadDungeonsDialog
import externius.rdmg.ui.dialogs.MonsterTypeContent
import externius.rdmg.ui.dialogs.ThemeSelectionContent
import externius.rdmg.ui.theme.buttonTextColor
import externius.rdmg.ui.theme.isAppInDarkTheme
import externius.rdmg.ui.theme.primaryAccent
import externius.rdmg.ui.theme.primaryDivider

data class MainFormState(
    val dungeonSize: DungeonSize = DungeonSize.Small,
    val dungeonDifficulty: DungeonDifficulty = DungeonDifficulty.Medium,
    val partyLevel: String = "1",
    val partySize: String = "4",
    val treasureValue: TreasureValue = TreasureValue.Standard,
    val itemsRarity: ItemRarity = ItemRarity.Rare,
    val roomDensity: RoomDensity = RoomDensity.Low,
    val roomSize: RoomSize = RoomSize.Small,
    val monsterType: String = MonsterTypeDefaults.ANY,
    val traps: TrapFrequency = TrapFrequency.Few,
    val deadEnds: String = YesNoOptions.YES,
    val corridors: String = YesNoOptions.YES,
    val roamingMonsters: RoamingMonsterFrequency = RoamingMonsterFrequency.None,
    val theme: String = "Dark",
) {
    val isCorridorsYes: Boolean get() = YesNoOptions.parse(corridors)
    val isTrapsEnabled: Boolean get() = isCorridorsYes
    val isRoomDensityEnabled: Boolean get() = isCorridorsYes
    val isDeadEndsEnabled: Boolean get() = isCorridorsYes
    val isRoamingMonstersEnabled: Boolean
        get() = isCorridorsYes && !monsterType.equals(
            MonsterTypeDefaults.NONE,
            ignoreCase = true
        )
}

fun MainFormState.toBundle(dungeonId: Long = -1L): Bundle = Bundle().apply {
    putLong(IntentExtras.EXTRA_DUNGEON_ID, dungeonId)
    putString(IntentExtras.EXTRA_DUNGEON_DIFFICULTY, dungeonDifficulty.name)
    putString(IntentExtras.EXTRA_PARTY_LEVEL, partyLevel)
    putString(IntentExtras.EXTRA_PARTY_SIZE, partySize)
    putString(IntentExtras.EXTRA_TREASURE_VALUE, treasureValue.name)
    putString(IntentExtras.EXTRA_ITEMS_RARITY, itemsRarity.displayName)
    putString(IntentExtras.EXTRA_DUNGEON_SIZE, dungeonSize.name)
    putString(IntentExtras.EXTRA_ROOM_DENSITY, roomDensity.name)
    putString(IntentExtras.EXTRA_ROOM_SIZE, roomSize.name)
    putString(IntentExtras.EXTRA_TRAPS, traps.name)
    putString(IntentExtras.EXTRA_CORRIDORS, corridors)
    putString(IntentExtras.EXTRA_MONSTER_TYPE, monsterType)
    putString(IntentExtras.EXTRA_DEAD_ENDS, deadEnds)
    putString(IntentExtras.EXTRA_ROAMING_MONSTERS, roamingMonsters.name)
    putString(IntentExtras.EXTRA_THEME, theme)
}

@Composable
fun MainScreen(
    formState: MainFormState,
    modifier: Modifier = Modifier,
    onFormStateChange: (MainFormState) -> Unit,
    onGenerateClick: () -> Unit,
    onAboutClick: () -> Unit,
    dungeonSummaries: List<DungeonSummary> = emptyList(),
    currentThemeMode: Int = ThemeHelper.MODE_SYSTEM,
    onDeleteAllDungeons: () -> Unit = {},
    onDeleteDungeon: (Long) -> Unit = {},
    onSelectDungeon: (Long) -> Unit = {},
    onThemeSelected: (Int) -> Unit = {},
    onLoadClick: (() -> Unit)? = null,
    onThemeToggleClick: (() -> Unit)? = null,
) {
    val monsterTypeArray = stringArrayResource(R.array.monster_type_array)
    val monsterTypeList = remember(monsterTypeArray) { monsterTypeArray.toList() }
    val dungeonSizeArray = stringArrayResource(R.array.dungeon_size_array)
    val dungeonSizeOptions = remember(dungeonSizeArray) { dungeonSizeArray.toList() }
    val dungeonDifficultyArray = stringArrayResource(R.array.dungeon_difficulty_array)
    val dungeonDifficultyOptions =
        remember(dungeonDifficultyArray) { dungeonDifficultyArray.toList() }
    val partyLevelArray = stringArrayResource(R.array.party_level_array)
    val partyLevelOptions = remember(partyLevelArray) { partyLevelArray.toList() }
    val partySizeArray = stringArrayResource(R.array.party_size_array)
    val partySizeOptions = remember(partySizeArray) { partySizeArray.toList() }
    val treasureValueArray = stringArrayResource(R.array.treasure_value_array)
    val treasureValueOptions = remember(treasureValueArray) { treasureValueArray.toList() }
    val itemsRarityArray = stringArrayResource(R.array.items_rarity_array)
    val itemsRarityOptions = remember(itemsRarityArray) { itemsRarityArray.toList() }
    val roomDensityArray = stringArrayResource(R.array.room_density_array)
    val roomDensityOptions = remember(roomDensityArray) { roomDensityArray.toList() }
    val roomSizeArray = stringArrayResource(R.array.room_size_array)
    val roomSizeOptions = remember(roomSizeArray) { roomSizeArray.toList() }
    val trapsArray = stringArrayResource(R.array.traps_array)
    val trapsOptions = remember(trapsArray) { trapsArray.toList() }
    val deadEndsArray = stringArrayResource(R.array.dead_ends_array)
    val deadEndsOptions = remember(deadEndsArray) { deadEndsArray.toList() }
    val corridorsArray = stringArrayResource(R.array.corridors_array)
    val corridorsOptions = remember(corridorsArray) { corridorsArray.toList() }
    val roamingMonstersArray = stringArrayResource(R.array.roaming_monsters_array)
    val roamingMonstersOptions = remember(roamingMonstersArray) { roamingMonstersArray.toList() }
    val themeArray = stringArrayResource(R.array.theme_value_array)
    val themeOptions = remember(themeArray) { themeArray.toList() }

    var showMonsterDialog by remember { mutableStateOf(false) }
    var showLoadDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }

    if (showLoadDialog) {
        Dialog(onDismissRequest = { showLoadDialog = false }) {
            LoadDungeonsDialog(
                summaries = dungeonSummaries,
                onDismiss = { showLoadDialog = false },
                onDeleteAllConfirm = onDeleteAllDungeons,
                onDeleteSingleConfirm = onDeleteDungeon,
                onItemClick = { summary ->
                    showLoadDialog = false
                    onSelectDungeon(summary.id)
                }
            )
        }
    }

    if (showThemeDialog) {
        Dialog(onDismissRequest = { showThemeDialog = false }) {
            ThemeSelectionContent(
                currentThemeMode = currentThemeMode,
                onDismiss = { showThemeDialog = false },
                onThemeSelected = { mode ->
                    showThemeDialog = false
                    onThemeSelected(mode)
                }
            )
        }
    }

    if (showMonsterDialog) {
        val initialSelected = remember(formState.monsterType) {
            BooleanArray(monsterTypeList.size) { idx ->
                val monsterName = monsterTypeList[idx]
                when {
                    formState.monsterType.equals(MonsterTypeDefaults.ANY, ignoreCase = true) -> true
                    formState.monsterType.equals(
                        MonsterTypeDefaults.NONE,
                        ignoreCase = true
                    ) -> false

                    else -> formState.monsterType.split(",")
                        .any { monsterName.contains(it.trim(), ignoreCase = true) }
                }
            }
        }
        Dialog(onDismissRequest = { showMonsterDialog = false }) {
            MonsterTypeContent(
                monsterTypeList = monsterTypeList,
                initialSelection = initialSelected,
                onDismiss = { showMonsterDialog = false },
                onConfirm = { newSelection ->
                    val selectedNames =
                        monsterTypeList.filterIndexed { index, _ -> newSelection[index] }
                    val newText = when {
                        selectedNames.size == monsterTypeList.size -> MonsterTypeDefaults.ANY
                        selectedNames.isEmpty() -> MonsterTypeDefaults.NONE
                        else -> selectedNames.joinToString(", ")
                    }
                    val nextState = formState.copy(monsterType = newText)
                    val updatedState =
                        if (newText.equals(MonsterTypeDefaults.NONE, ignoreCase = true)) {
                            nextState.copy(roamingMonsters = RoamingMonsterFrequency.None)
                        } else {
                            nextState
                        }
                    onFormStateChange(updatedState)
                    showMonsterDialog = false
                }
            )
        }
    }

    val aboutDescription = stringResource(R.string.title_activity_about)
    val isDarkTheme = isAppInDarkTheme()
    val themeIconRes = if (isDarkTheme) R.drawable.ic_light_mode else R.drawable.ic_night_mode

    Scaffold(
        modifier = modifier.semantics { testTagsAsResourceId = true },
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.app_name)) },
                actions = {
                    IconButton(onClick = {
                        showThemeDialog = true
                        onThemeToggleClick?.invoke()
                    }) {
                        Icon(
                            painter = painterResource(themeIconRes),
                            contentDescription = stringResource(R.string.select_theme),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                    IconButton(onClick = onAboutClick) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = aboutDescription,
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.primaryDivider,
                modifier = Modifier.navigationBarsPadding()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Button(
                        onClick = onGenerateClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("generate_button"),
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
                        onClick = {
                            showLoadDialog = true
                            onLoadClick?.invoke()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("load_button"),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.buttonTextColor
                        ),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.load_button_text),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SelectorRow(
                label = stringResource(R.string.dungeon_size),
                labelTag = "dungeon_size_text",
                fieldTag = "dungeon_size",
                selectedValue = formState.dungeonSize.name,
                options = dungeonSizeOptions,
                onValueSelected = {
                    onFormStateChange(
                        formState.copy(
                            dungeonSize = DungeonSize.fromString(
                                it
                            )
                        )
                    )
                }
            )

            SelectorRow(
                label = stringResource(R.string.dungeon_difficulty),
                labelTag = "dungeon_difficulty_text",
                fieldTag = "dungeon_difficulty",
                selectedValue = formState.dungeonDifficulty.name,
                options = dungeonDifficultyOptions,
                onValueSelected = {
                    onFormStateChange(
                        formState.copy(
                            dungeonDifficulty = DungeonDifficulty.fromString(
                                it
                            )
                        )
                    )
                }
            )

            SelectorRow(
                label = stringResource(R.string.party_level),
                labelTag = "party_level_text",
                fieldTag = "party_level",
                selectedValue = formState.partyLevel,
                options = partyLevelOptions,
                onValueSelected = { onFormStateChange(formState.copy(partyLevel = it)) }
            )

            SelectorRow(
                label = stringResource(R.string.party_size),
                labelTag = "party_size_text",
                fieldTag = "party_size",
                selectedValue = formState.partySize,
                options = partySizeOptions,
                onValueSelected = { onFormStateChange(formState.copy(partySize = it)) }
            )

            SelectorRow(
                label = stringResource(R.string.treasure_value),
                labelTag = "treasure_value_text",
                fieldTag = "treasure_value",
                selectedValue = formState.treasureValue.name,
                options = treasureValueOptions,
                onValueSelected = {
                    onFormStateChange(
                        formState.copy(
                            treasureValue = TreasureValue.fromString(
                                it
                            )
                        )
                    )
                }
            )

            SelectorRow(
                label = stringResource(R.string.items_rarity),
                labelTag = "items_rarity_text",
                fieldTag = "items_rarity",
                selectedValue = formState.itemsRarity.displayName,
                options = itemsRarityOptions,
                onValueSelected = {
                    onFormStateChange(
                        formState.copy(
                            itemsRarity = ItemRarity.fromString(
                                it
                            )
                        )
                    )
                }
            )

            SelectorRow(
                label = stringResource(R.string.room_density),
                labelTag = "room_density_text",
                fieldTag = "room_density",
                selectedValue = formState.roomDensity.name,
                enabled = formState.isRoomDensityEnabled,
                options = roomDensityOptions,
                onValueSelected = {
                    onFormStateChange(
                        formState.copy(
                            roomDensity = RoomDensity.fromString(
                                it
                            )
                        )
                    )
                }
            )

            SelectorRow(
                label = stringResource(R.string.room_size),
                labelTag = "room_size_text",
                fieldTag = "room_size",
                selectedValue = formState.roomSize.name,
                options = roomSizeOptions,
                onValueSelected = {
                    onFormStateChange(
                        formState.copy(
                            roomSize = RoomSize.fromString(
                                it
                            )
                        )
                    )
                }
            )

            CustomFieldRow(
                label = stringResource(R.string.monster_type),
                labelTag = "monster_type_text",
                fieldTag = "monster_type",
                displayValue = formState.monsterType,
                onClick = { showMonsterDialog = true }
            )

            SelectorRow(
                label = stringResource(R.string.traps),
                labelTag = "traps_text",
                fieldTag = "traps",
                selectedValue = formState.traps.name,
                enabled = formState.isTrapsEnabled,
                options = trapsOptions,
                onValueSelected = {
                    onFormStateChange(
                        formState.copy(
                            traps = TrapFrequency.fromString(
                                it
                            )
                        )
                    )
                }
            )

            SelectorRow(
                label = stringResource(R.string.dead_ends),
                labelTag = "dead_end_text",
                fieldTag = "dead_end",
                selectedValue = formState.deadEnds,
                enabled = formState.isDeadEndsEnabled,
                options = deadEndsOptions,
                onValueSelected = { onFormStateChange(formState.copy(deadEnds = it)) }
            )

            SelectorRow(
                label = stringResource(R.string.corridors),
                labelTag = "corridors_text",
                fieldTag = "corridors",
                selectedValue = formState.corridors,
                options = corridorsOptions,
                onValueSelected = { selectedCorridors ->
                    val isNo = !YesNoOptions.parse(selectedCorridors)
                    val nextState = if (isNo) {
                        formState.copy(
                            corridors = selectedCorridors,
                            traps = TrapFrequency.None,
                            roamingMonsters = RoamingMonsterFrequency.None
                        )
                    } else {
                        formState.copy(corridors = selectedCorridors)
                    }
                    onFormStateChange(nextState)
                }
            )

            SelectorRow(
                label = stringResource(R.string.roaming_monsters),
                labelTag = "roaming_monsters_text",
                fieldTag = "roaming_monsters",
                selectedValue = formState.roamingMonsters.name,
                enabled = formState.isRoamingMonstersEnabled,
                options = roamingMonstersOptions,
                onValueSelected = {
                    onFormStateChange(
                        formState.copy(
                            roamingMonsters = RoamingMonsterFrequency.fromString(
                                it
                            )
                        )
                    )
                }
            )

            SelectorRow(
                label = stringResource(R.string.theme_value),
                labelTag = "theme_text",
                fieldTag = "theme",
                selectedValue = formState.theme,
                options = themeOptions,
                onValueSelected = { onFormStateChange(formState.copy(theme = it)) }
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun SelectorRow(
    label: String,
    labelTag: String,
    fieldTag: String,
    selectedValue: String,
    options: List<String>,
    onValueSelected: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(
                alpha = 0.38f
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(labelTag)
        )

        Box(modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag(fieldTag)
                    .clickable(enabled = enabled) { expanded = true }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selectedValue,
                        fontSize = 14.sp,
                        color = if (enabled) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurface.copy(
                            alpha = 0.38f
                        )
                    )
                    Icon(
                        imageVector = Icons.Default.ArrowDropDown,
                        contentDescription = null,
                        tint = if (enabled) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurfaceVariant.copy(
                            alpha = 0.38f
                        )
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier
                    .heightIn(max = 280.dp)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                options.forEach { option ->
                    DropdownMenuItem(
                        modifier = Modifier.testTag("menu_item_${fieldTag}_$option"),
                        text = { Text(text = option) },
                        onClick = {
                            onValueSelected(option)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun CustomFieldRow(
    label: String,
    labelTag: String,
    fieldTag: String,
    displayValue: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .weight(1f)
                .testTag(labelTag)
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .testTag(fieldTag)
                .clickable { onClick() }
                .padding(horizontal = 8.dp, vertical = 6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = displayValue,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun MainScreenPreview() {
    MainScreen(
        formState = MainFormState(),
        onFormStateChange = {},
        onGenerateClick = {},
        onLoadClick = {},
        onThemeToggleClick = {},
        onAboutClick = {},
    )
}
