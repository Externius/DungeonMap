package externius.rdmg.ui.dialogs

import android.content.Context
import android.content.ContextWrapper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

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
