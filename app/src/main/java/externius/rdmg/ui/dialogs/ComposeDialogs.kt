package externius.rdmg.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import externius.rdmg.helpers.ThemeHelper
import externius.rdmg.ui.theme.buttonTextColor
import externius.rdmg.ui.theme.primaryAccent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import externius.rdmg.R
import externius.rdmg.database.DungeonSummary

private sealed interface LoadDialogScreen {
    object List : LoadDialogScreen
    object ConfirmDeleteAll : LoadDialogScreen
    data class ConfirmDeleteSingle(val id: Long) : LoadDialogScreen
}

@Composable
fun LoadDungeonsDialog(
    summaries: List<DungeonSummary>,
    onDismiss: () -> Unit,
    onDeleteAllConfirm: () -> Unit,
    onDeleteSingleConfirm: (Long) -> Unit,
    onItemClick: (DungeonSummary) -> Unit,
) {
    var screen by remember { mutableStateOf<LoadDialogScreen>(LoadDialogScreen.List) }

    LoadDungeonsContent(
        summaries = summaries,
        onDismiss = onDismiss,
        onDeleteAll = { screen = LoadDialogScreen.ConfirmDeleteAll },
        onItemClick = onItemClick,
        onItemLongClick = { (id) ->
            screen = LoadDialogScreen.ConfirmDeleteSingle(id)
        },
    )

    when (val currentScreen = screen) {
        is LoadDialogScreen.List -> {}

        is LoadDialogScreen.ConfirmDeleteAll -> {
            Dialog(onDismissRequest = { screen = LoadDialogScreen.List }) {
                ConfirmationDialogContent(
                    message = stringResource(R.string.delete_confirmation_text),
                    onConfirm = {
                        onDeleteAllConfirm()
                        screen = LoadDialogScreen.List
                    },
                    onDismiss = {
                        screen = LoadDialogScreen.List
                    }
                )
            }
        }

        is LoadDialogScreen.ConfirmDeleteSingle -> {
            Dialog(onDismissRequest = { screen = LoadDialogScreen.List }) {
                ConfirmationDialogContent(
                    message = stringResource(R.string.delete_confirmation_single_text),
                    onConfirm = {
                        onDeleteSingleConfirm(currentScreen.id)
                        screen = LoadDialogScreen.List
                    },
                    onDismiss = {
                        screen = LoadDialogScreen.List
                    }
                )
            }
        }
    }
}

@Composable
fun LoadDungeonsContent(
    summaries: List<DungeonSummary>,
    onDismiss: () -> Unit,
    onDeleteAll: () -> Unit,
    onItemClick: (DungeonSummary) -> Unit,
    onItemLongClick: (DungeonSummary) -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = stringResource(R.string.select_saved_dungeon),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 4.dp)
                ) {
                    Text(text = stringResource(R.string.cancel_button_text))
                }
                if (summaries.isNotEmpty()) {
                    Button(
                        onClick = onDeleteAll,
                        modifier = Modifier
                            .weight(1f)
                            .padding(start = 4.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primaryAccent,
                            contentColor = MaterialTheme.colorScheme.buttonTextColor
                        )
                    ) {
                        Text(text = stringResource(R.string.delete_all_button_text))
                    }
                }
            }

            if (summaries.isEmpty()) {
                Text(
                    text = stringResource(R.string.no_saved_dungeons),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(16.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 400.dp)
                ) {
                    items(summaries, key = DungeonSummary::id) { summary ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onItemClick(summary) },
                                    onLongClick = { onItemLongClick(summary) }
                                )
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = summary.dungeonName.orEmpty(),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MonsterTypeContent(
    monsterTypeList: List<String>,
    initialSelection: BooleanArray,
    onDismiss: () -> Unit,
    onConfirm: (BooleanArray) -> Unit
) {
    val selectedState = remember(initialSelection.contentToString()) {
        mutableStateListOf(*initialSelection.toTypedArray())
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.select_monster_type),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 350.dp)
            ) {
                itemsIndexed(monsterTypeList) { index, type ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable {
                                selectedState[index] = !selectedState[index]
                            }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = selectedState.getOrElse(index) { false },
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(
                                checkedColor = MaterialTheme.colorScheme.primaryAccent,
                                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                checkmarkColor = MaterialTheme.colorScheme.buttonTextColor
                            )
                        )
                        Text(
                            text = type,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cancel_button_text),
                        maxLines = 1
                    )
                }
                OutlinedButton(
                    onClick = {
                        for (i in selectedState.indices) {
                            selectedState[i] = !selectedState[i]
                        }
                    },
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.inverse_text),
                        maxLines = 1
                    )
                }
                Button(
                    onClick = {
                        onConfirm(BooleanArray(selectedState.size) { i -> selectedState[i] })
                    },
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.buttonTextColor
                    )
                ) {
                    Text(
                        text = stringResource(R.string.ok_button_text),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
fun RoomEditContent(
    roomName: String,
    initialMonsters: String,
    initialTreasures: String,
    onSave: (monsters: String, treasures: String) -> Unit,
    onCancel: () -> Unit,
    onMonsterChange: (String) -> Unit = {},
    onTreasureChange: (String) -> Unit = {}
) {
    var monsterText by remember(initialMonsters) { mutableStateOf(initialMonsters) }
    var treasureText by remember(initialTreasures) { mutableStateOf(initialTreasures) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = roomName,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            Text(
                text = stringResource(R.string.editMonsters),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = monsterText,
                onValueChange = {
                    monsterText = it
                    onMonsterChange(it)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                placeholder = { Text(stringResource(R.string.edit_monster_hint)) },
                maxLines = 4
            )

            Text(
                text = stringResource(R.string.editTreasures),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedTextField(
                value = treasureText,
                onValueChange = {
                    treasureText = it
                    onTreasureChange(it)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                placeholder = { Text(stringResource(R.string.edit_treasure_hint)) },
                maxLines = 4
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(text = stringResource(R.string.editDialogCancel))
                }
                Button(
                    onClick = { onSave(monsterText, treasureText) },
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.buttonTextColor
                    )
                ) {
                    Text(text = stringResource(R.string.editDialogSave))
                }
            }
        }
    }
}

@Composable
fun TrapEditContent(
    title: String,
    initialDescription: String,
    onSave: (description: String) -> Unit,
    onCancel: () -> Unit,
    onDescriptionChange: (String) -> Unit = {}
) {
    var descText by remember(initialDescription) { mutableStateOf(initialDescription) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            OutlinedTextField(
                value = descText,
                onValueChange = {
                    descText = it
                    onDescriptionChange(it)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                placeholder = { Text(stringResource(R.string.edit_trap_hint)) },
                maxLines = 8
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onCancel,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(text = stringResource(R.string.editDialogCancel))
                }
                Button(
                    onClick = { onSave(descText) },
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.buttonTextColor
                    )
                ) {
                    Text(text = stringResource(R.string.editDialogSave))
                }
            }
        }
    }
}

@Composable
fun RoomDetailsContent(
    title: String,
    detailsText: String?,
    monstersText: String? = null,
    treasuresText: String? = null,
    doorsText: String? = null,
    sectionLabel: String? = null,
    onDismiss: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(20.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (!monstersText.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.editMonsters),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = monstersText.stripMonsterPrefix(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!treasuresText.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = stringResource(R.string.editTreasures),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = treasuresText.stripTreasurePrefix(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!doorsText.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Doors",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                        Text(
                            text = doorsText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!detailsText.isNullOrEmpty() && monstersText.isNullOrBlank() && treasuresText.isNullOrBlank() && doorsText.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        if (!sectionLabel.isNullOrBlank()) {
                            Text(
                                text = sectionLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        Text(
                            text = detailsText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier.align(Alignment.End),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primaryAccent,
                    contentColor = MaterialTheme.colorScheme.buttonTextColor
                )
            ) {
                Text(
                    text = stringResource(R.string.ok_button_text),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun RoomDetailsContentDarkPreview() {
    externius.rdmg.ui.theme.DungeonMapTheme(darkTheme = true) {
        RoomDetailsContent(
            title = "Room #1",
            detailsText = null,
            monstersText = "Monsters: 3x Noble (CR: 1/8) 75 XP",
            treasuresText = "Treasures: Disguise kit, Dungeoneer's Pack, Chest, 90 gp",
            doorsText = "East Entry #1: Iron Locked Door\nWest Entry #1: Stone Open Door",
            onDismiss = {}
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun MonsterTypeContentDarkPreview() {
    externius.rdmg.ui.theme.DungeonMapTheme(darkTheme = true) {
        MonsterTypeContent(
            monsterTypeList = listOf("Aberration", "Beast", "Celestial", "Construct", "Dragon"),
            initialSelection = booleanArrayOf(true, false, true, false, false),
            onDismiss = {},
            onConfirm = {}
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun MonsterTypeContentLightPreview() {
    externius.rdmg.ui.theme.DungeonMapTheme(darkTheme = false) {
        MonsterTypeContent(
            monsterTypeList = listOf("Aberration", "Beast", "Celestial", "Construct", "Dragon"),
            initialSelection = booleanArrayOf(true, false, true, false, false),
            onDismiss = {},
            onConfirm = {}
        )
    }
}

@Composable
fun ThemeSelectionContent(
    currentThemeMode: Int,
    onDismiss: () -> Unit,
    onThemeSelected: (Int) -> Unit,
) {
    val modes = listOf(
        ThemeHelper.MODE_SYSTEM to stringResource(R.string.theme_system_default),
        ThemeHelper.MODE_LIGHT to stringResource(R.string.theme_light),
        ThemeHelper.MODE_NIGHT to stringResource(R.string.theme_dark),
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.select_theme),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            modes.forEach { (mode, label) ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .selectable(
                            selected = (currentThemeMode == mode),
                            onClick = { onThemeSelected(mode) },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 4.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = (currentThemeMode == mode),
                        onClick = null,
                        colors = RadioButtonDefaults.colors(
                            selectedColor = MaterialTheme.colorScheme.primaryAccent,
                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cancel_button_text),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun ThemeSelectionContentPreview() {
    externius.rdmg.ui.theme.DungeonMapTheme(darkTheme = true) {
        ThemeSelectionContent(
            currentThemeMode = ThemeHelper.MODE_SYSTEM,
            onDismiss = {},
            onThemeSelected = {}
        )
    }
}

@Composable
fun ConfirmationDialogContent(
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface,
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(bottom = 16.dp)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(R.string.cancel_button_text),
                        maxLines = 1
                    )
                }

                Button(
                    onClick = onConfirm,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primaryAccent,
                        contentColor = MaterialTheme.colorScheme.buttonTextColor
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = stringResource(android.R.string.ok),
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun LoadDungeonsDialogDarkPreview() {
    externius.rdmg.ui.theme.DungeonMapTheme(darkTheme = true) {
        LoadDungeonsDialog(
            summaries = listOf(
                DungeonSummary(1, "Dungeon 1", "2025-01-01"),
                DungeonSummary(2, "Dungeon 2", "2025-01-02"),
                DungeonSummary(3, "Dungeon 3", "2025-01-03"),
                DungeonSummary(4, "Dungeon 4", "2025-01-04"),
                DungeonSummary(5, "Dungeon 5", "2025-01-05"),
            ),
            onDismiss = {},
            onDeleteAllConfirm = {},
            onDeleteSingleConfirm = {},
            onItemClick = {}
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun LoadDungeonsDialogLightPreview() {
    externius.rdmg.ui.theme.DungeonMapTheme(darkTheme = false) {
        LoadDungeonsDialog(
            summaries = listOf(
                DungeonSummary(1, "Dungeon 1", "2025-01-01"),
                DungeonSummary(2, "Dungeon 2", "2025-01-02"),
                DungeonSummary(3, "Dungeon 3", "2025-01-03"),
                DungeonSummary(4, "Dungeon 4", "2025-01-04"),
                DungeonSummary(5, "Dungeon 5", "2025-01-05"),
            ),
            onDismiss = {},
            onDeleteAllConfirm = {},
            onDeleteSingleConfirm = {},
            onItemClick = {}
        )
    }
}

@androidx.compose.ui.tooling.preview.Preview(showBackground = true)
@Composable
fun ConfirmationDialogContentPreview() {
    externius.rdmg.ui.theme.DungeonMapTheme(darkTheme = true) {
        ConfirmationDialogContent(
            message = stringResource(R.string.delete_confirmation_single_text),
            onConfirm = {},
            onDismiss = {}
        )
    }
}
