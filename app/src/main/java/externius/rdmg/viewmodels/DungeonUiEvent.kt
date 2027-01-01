package externius.rdmg.viewmodels

import externius.rdmg.helpers.ExportManager

sealed interface DungeonUiEvent {
    data class ShowSnackbarRes(val messageResId: Int) : DungeonUiEvent
    data class LaunchExportPicker(val defaultFileName: String = ExportManager.DEFAULT_FILE_NAME) :
        DungeonUiEvent
}
