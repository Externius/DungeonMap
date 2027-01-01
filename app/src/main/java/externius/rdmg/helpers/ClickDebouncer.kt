package externius.rdmg.helpers

import androidx.annotation.MainThread
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.time.Duration.Companion.milliseconds

class ClickDebouncer(
    private val timeoutMs: Long = 400L,
    private val scope: CoroutineScope,
) {
    private val isEnabled = AtomicBoolean(true)

    @MainThread
    fun canProcess(): Boolean {
        if (!isEnabled.compareAndSet(true, false)) return false
        scope.launch {
            try {
                delay(timeoutMs.milliseconds)
            } finally {
                isEnabled.set(true)
            }
        }
        return true
    }

    @MainThread
    fun process(action: () -> Unit) {
        if (canProcess()) {
            action()
        }
    }
}

@Composable
fun rememberClickDebouncer(timeoutMs: Long = 400L): ClickDebouncer {
    val scope = rememberCoroutineScope()
    return remember(scope, timeoutMs) { ClickDebouncer(timeoutMs, scope) }
}
