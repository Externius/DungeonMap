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
    private var isDismissed = false

    fun dismiss() {
        if (!isDismissed) {
            isDismissed = true
            if (dialog.isShowing) {
                dialog.dismiss()
            }
        }
    }
}

fun Activity.showComposeDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
): ComposeDialogHandle {
    var handle: ComposeDialogHandle? = null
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
            handle?.dismiss()
            onDismissRequest()
        }
    }
    handle = ComposeDialogHandle(dialog)
    dialog.show()
    return handle
}

fun View.showComposeDialog(
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit,
): ComposeDialogHandle? {
    val activity = context.findComponentActivity() ?: return null
    return activity.showComposeDialog(onDismissRequest, content)
}

fun String.stripMonsterPrefix(): String {
    var text = this.trim()
    while (text.startsWith("Monsters:", ignoreCase = true)) {
        text = text.substring("Monsters:".length).trim()
    }
    return text
}

fun String.stripTreasurePrefix(): String {
    var text = this.trim()
    while (text.startsWith("Treasures:", ignoreCase = true)) {
        text = text.substring("Treasures:".length).trim()
    }
    return text
}
