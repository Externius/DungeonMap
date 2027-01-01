package externius.rdmg.helpers

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalCoroutinesApi::class)
class ClickDebouncerTest {

    @Test
    fun testCanProcessDebouncesRapidClicks() = runTest {
        val debouncer = ClickDebouncer(timeoutMs = 400L, scope = this)

        assertTrue(debouncer.canProcess())
        assertFalse(debouncer.canProcess())

        advanceTimeBy(200L.milliseconds)
        assertFalse(debouncer.canProcess())

        advanceTimeBy(201L.milliseconds)
        assertTrue(debouncer.canProcess())
    }

    @Test
    fun testProcessExecutesActionWhenCanProcessIsTrue() = runTest {
        val debouncer = ClickDebouncer(timeoutMs = 400L, scope = this)
        var count = 0

        debouncer.process { count++ }
        debouncer.process { count++ }

        assertTrue(count == 1)

        advanceTimeBy(401L.milliseconds)
        debouncer.process { count++ }

        assertTrue(count == 2)
    }
}
