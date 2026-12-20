package io.github.yesitskev.ksteampowered

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.runTest
import okhttp3.Request
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.NullSource
import org.junit.jupiter.params.provider.ValueSource
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class RequestAllowanceTest {

    private val clock = MutableClock(MutableClock.START)

    private val cache = InMemoryRequestCountCache(clock)

    private fun allowance(apiKey: String? = null): RequestAllowance =
        RequestAllowance(apiKey = apiKey, cache = cache, clock = clock)

    @Nested
    inner class Limits {

        @Test
        fun `allows a hundred thousand requests a day by default`() {
            assertEquals(RequestLimits(perDay = 100_000, perMinute = null), RequestAllowance().limits)
        }

        @ParameterizedTest
        @ValueSource(longs = [0, -1])
        fun `rejects a limit that could never admit a request`(limit: Long) {
            assertThrows<IllegalArgumentException> { RequestLimits(perDay = limit, perMinute = null) }
            assertThrows<IllegalArgumentException> { RequestLimits(perDay = null, perMinute = limit) }
        }
    }

    @Nested
    inner class Counting {

        @Test
        fun `counts a request against the day and the minute`() = runTest {
            val allowance = allowance()

            repeat(3) { allowance.record() }

            assertEquals(3L, allowance.dayUsage().used)
            assertEquals(3L, allowance.minuteUsage().used)
        }

        @Test
        fun `forgets a request once the minute has slid past it`() = runTest {
            val allowance = allowance()
            allowance.record()

            clock.advance(59.seconds)
            assertEquals(1L, allowance.minuteUsage().used)
            clock.advance(1.seconds)

            assertEquals(0L, allowance.minuteUsage().used)
            assertEquals(1L, allowance.dayUsage().used)
        }

        @Test
        fun `starts a new count each day`() = runTest {
            val allowance = allowance()
            allowance.record()

            clock.advance(1.days)

            assertEquals(0L, allowance.dayUsage().used)
        }

        @Test
        fun `shares its counts with an allowance on the same cache`() = runTest {
            allowance().record()

            assertEquals(1L, allowance().dayUsage().used)
        }

        @Test
        fun `loses no count to requests made at once`() = runTest {
            val allowance = allowance()

            List(50) { async { allowance.record() } }.awaitAll()

            assertEquals(50L, allowance.dayUsage().used)
        }
    }

    @Nested
    inner class InMemoryCache {

        @Test
        fun `forgets an entry once its ttl has passed`() = runTest {
            cache.put(key = "key", count = 7, ttl = 5.seconds)

            assertEquals(7L, cache.get("key"))
            clock.advance(5.seconds)

            assertNull(cache.get("key"))
        }

        @Test
        fun `keeps live entries when it sweeps the expired ones`() = runTest {
            cache.put(key = "live", count = 1, ttl = 1.days)
            repeat(300) { cache.put(key = "stale-$it", count = 1, ttl = 1.milliseconds) }
            clock.advance(1.seconds)

            cache.put(key = "new", count = 2, ttl = 1.days)

            assertEquals(1L, cache.get("live"))
            assertEquals(2L, cache.get("new"))
        }
    }

    @Nested
    inner class Authorising {

        private val request = Request.Builder().url("https://example.com/path?key=old&appid=570").build()

        @Test
        fun `replaces a key already on the request and leaves the rest alone`() {
            val url = allowance(apiKey = "new").authorise(request).url

            assertEquals(listOf("new"), url.queryParameterValues("key"))
            assertEquals("570", url.queryParameter("appid"))
        }

        @ParameterizedTest
        @NullSource
        @ValueSource(strings = ["", " ", "\t"])
        fun `leaves the request as is without a key`(apiKey: String?) {
            assertEquals(request.url, allowance(apiKey = apiKey).authorise(request).url)
        }
    }

    @Nested
    inner class Usage {

        @Test
        fun `measures what is spent against the limit`() {
            val usage = SteamPoweredUsage(used = 25, limit = 100)

            assertEquals(75L, usage.remaining)
            assertEquals(0.25, usage.fractionUsed)
            assertFalse(usage.isExhausted)
        }

        @Test
        fun `reports nothing left once the limit is passed`() {
            val usage = SteamPoweredUsage(used = 101, limit = 100)

            assertEquals(0L, usage.remaining)
            assertTrue(usage.isExhausted)
        }

        @Test
        fun `has nothing to measure against without a limit`() {
            val usage = SteamPoweredUsage(used = 1_000_000, limit = null)

            assertNull(usage.remaining)
            assertNull(usage.fractionUsed)
            assertFalse(usage.isExhausted)
        }
    }
}
