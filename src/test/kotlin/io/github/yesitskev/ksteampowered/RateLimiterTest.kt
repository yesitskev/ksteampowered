package io.github.yesitskev.ksteampowered

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import kotlin.time.Duration
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class)
class RateLimiterTest {

    private val clock = MutableClock(MutableClock.START)

    private fun limiter(perDay: Long? = null, perMinute: Long? = null, queueLimit: Int = 0): RateLimiter = RateLimiter(
        allowance =
        RequestAllowance(
            cache = InMemoryRequestCountCache(clock),
            limits = RequestLimits(perDay = perDay, perMinute = perMinute),
            clock = clock,
        ),
        queueLimit = queueLimit,
    )

    private suspend fun RateLimiter.spend(statusCode: Int? = 200, retryAfter: Duration? = null) {
        acquire()
        release(statusCode = statusCode, retryAfter = retryAfter)
    }

    /** Moves the allowance's clock and the coroutines' virtual time on together. */
    private fun TestScope.advance(duration: Duration) {
        clock.advance(duration)
        advanceTimeBy(duration)
        runCurrent()
    }

    @Nested
    inner class Admission {

        @Test
        fun `holds a request until the minute has slid past`() = runTest {
            val limiter = limiter(perMinute = 1)
            limiter.spend()
            val waiting = launch { limiter.acquire() }

            advance(59.seconds)
            assertEquals(1, limiter.statistics().queuedRequests)
            advance(2.seconds)

            assertEquals(true, waiting.isCompleted)
            assertEquals(0, limiter.statistics().queuedRequests)
        }

        @Test
        fun `holds a request until the next day once the day is spent`() = runTest {
            val limiter = limiter(perDay = 1)
            limiter.spend()
            val waiting = launch { limiter.acquire() }

            advance(11.hours)
            assertEquals(false, waiting.isCompleted)
            advance(1.hours + 1.seconds)

            assertEquals(true, waiting.isCompleted)
        }

        @Test
        fun `counts a request in flight as spent`() = runTest {
            val limiter = limiter(perMinute = 1)
            limiter.acquire()

            val waiting = launch { limiter.acquire() }
            runCurrent()

            assertEquals(1, limiter.statistics().inFlightRequests)
            assertEquals(1, limiter.statistics().queuedRequests)
            waiting.cancelAndJoin()
        }

        @Test
        fun `gives up its place in the queue when cancelled`() = runTest {
            val limiter = limiter(perMinute = 1)
            limiter.spend()
            val waiting = launch { limiter.acquire() }
            runCurrent()

            waiting.cancelAndJoin()

            assertEquals(0, limiter.statistics().queuedRequests)
        }
    }

    @Nested
    inner class Counting {

        @ParameterizedTest
        @ValueSource(ints = [200, 403, 404, 429, 500])
        fun `counts every response whatever its status`(statusCode: Int) = runTest {
            val limiter = limiter()

            limiter.spend(statusCode = statusCode)

            assertEquals(1L, limiter.statistics().day.used)
            assertEquals(0, limiter.statistics().inFlightRequests)
        }

        @Test
        fun `counts nothing for a request that got no response`() = runTest {
            val limiter = limiter()

            limiter.spend(statusCode = null)

            assertEquals(0L, limiter.statistics().day.used)
            assertEquals(0, limiter.statistics().inFlightRequests)
        }
    }

    @Nested
    inner class BackingOff {

        @Test
        fun `waits out the retry after of a rate limited response`() = runTest {
            val limiter = limiter()
            limiter.spend(statusCode = 429, retryAfter = 5.seconds)
            val waiting = launch { limiter.acquire() }

            advance(4.seconds)
            assertEquals(false, waiting.isCompleted)
            advance(1.seconds + 10.milliseconds)

            assertEquals(true, waiting.isCompleted)
        }

        @Test
        fun `waits a minute where a rate limited response names no wait`() = runTest {
            val limiter = limiter()
            limiter.spend(statusCode = 429)
            val waiting = launch { limiter.acquire() }

            advance(59.seconds)
            assertEquals(false, waiting.isCompleted)
            advance(2.seconds)

            assertEquals(true, waiting.isCompleted)
        }
    }

    @Nested
    inner class QueueLimit {

        @Test
        fun `refuses a request beyond the queue limit`() = runTest {
            val limiter = limiter(perMinute = 1, queueLimit = 1)
            limiter.spend()
            val waiting = launch { limiter.acquire() }
            runCurrent()

            val failure = assertThrows<SteamPoweredQueueLimitExceeded> { limiter.acquire() }

            assertEquals(1, failure.queueLimit)
            assertEquals(2, failure.queueDepth)
            assertEquals(1, limiter.statistics().queuedRequests)
            waiting.cancelAndJoin()
        }

        @Test
        fun `does not count a request that need not wait towards the limit`() = runTest {
            val limiter = limiter(queueLimit = 1)

            repeat(10) { limiter.acquire() }

            assertEquals(10, limiter.statistics().inFlightRequests)
        }
    }
}
