package externius.rdmg.helpers

import android.os.SystemClock

class ClickDebouncer(private val timeoutMs: Long = 400L) {
    private var lastClickTime = 0L

    fun canProcess(): Boolean {
        val currentTime = SystemClock.elapsedRealtime()
        if (currentTime - lastClickTime < timeoutMs) {
            return false
        }
        lastClickTime = currentTime
        return true
    }
}
