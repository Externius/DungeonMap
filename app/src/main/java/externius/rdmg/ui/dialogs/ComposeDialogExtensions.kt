package externius.rdmg.ui.dialogs

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import externius.rdmg.helpers.RoomPrefixes
import externius.rdmg.ui.theme.DungeonMapTheme

tailrec fun Context.findComponentActivity(): ComponentActivity? = when (this) {
    is ComponentActivity -> this
    is ContextWrapper -> baseContext.findComponentActivity()
    else -> null
}

fun View.initViewTreeOwners(activity: ComponentActivity? = context.findComponentActivity()) {
    activity?.let {
        this.setViewTreeLifecycleOwner(it)
        this.setViewTreeViewModelStoreOwner(it)
        this.setViewTreeSavedStateRegistryOwner(it)
    }
}

class ComposeDialogHandle(
    private val dialog: android.app.Dialog,
) {
    internal var isProgrammaticDismiss = false

    fun dismiss() {
        if (dialog.isShowing) {
            isProgrammaticDismiss = true
            dialog.dismiss()
        }
    }
}

fun Activity.showComposeDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
): ComposeDialogHandle {
    lateinit var handle: ComposeDialogHandle
    val composeView = ComposeView(this@showComposeDialog)
    val dialog = android.app.Dialog(this, externius.rdmg.R.style.Dialog).apply {
        window?.setBackgroundDrawableResource(android.R.color.transparent)
        composeView.apply {
            initViewTreeOwners()
            setContent {
                DungeonMapTheme {
                    content()
                }
            }
        }
        setContentView(composeView)
        setOnDismissListener {
            composeView.disposeComposition()
            if (!handle.isProgrammaticDismiss) {
                onDismissRequest()
            }
        }
    }
    handle = ComposeDialogHandle(dialog)
    dialog.show()
    return handle
}

fun String.stripMonsterPrefix(): String {
    var text = this.trim()
    while (text.startsWith(RoomPrefixes.PREFIX_MONSTERS, ignoreCase = true)) {
        text = text.substring(RoomPrefixes.PREFIX_MONSTERS.length).trim()
    }
    return text
}

fun String.stripTreasurePrefix(): String {
    var text = this.trim()
    while (text.startsWith(RoomPrefixes.PREFIX_TREASURES, ignoreCase = true)) {
        text = text.substring(RoomPrefixes.PREFIX_TREASURES.length).trim()
    }
    return text
}
