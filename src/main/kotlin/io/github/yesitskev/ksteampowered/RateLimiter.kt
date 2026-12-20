package io.github.yesitskev.ksteampowered

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.Instant
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toKotlinDuration

/**
 * Holds requests to what a [RequestAllowance] allows.
 *
 * A request is admitted while there is room for it and waits while there is not, and [queueLimit] bounds how many may
 * wait at once. Requests still in flight count as spent, so a burst of callers cannot all read room for one and
 * overshoot it together.
 *
 * Every response moves the count, whatever its status, because Steam does not say which it leaves out. An HTTP 429
 * says a limit has been reached whatever the counts say, so everything backs off for the `Retry-After` it gave, or for
 * a minute where it gave none. The 429 itself is still the caller's to handle: it is not sent again.
 *
 * A client builds one of these, and [SteamPoweredClient.rateLimiter] reaches it.
 *
 * @property allowance Allowance whose counts and limits the requests are held to.
 * @property queueLimit How many requests may wait for a limit at once. `0` or less is unlimited.
 */
class RateLimiter(val allowance: RequestAllowance, val queueLimit: Int = 0) : AutoCloseable {

    /** Serialises capacity checks, so two callers cannot be admitted into one slot. */
    private val mutex = Mutex()

    /** Requests waiting for a limit to let them through. */
    private val queued = AtomicInteger()

    /** Requests admitted and out at the API, counted as spent until the response arrives. */
    private val inFlight = AtomicInteger()

    /** When requests may go out again after an HTTP 429, or `null` where none has been answered with one. */
    @Volatile private var backOffUntil: Instant? = null

    /** Scope the queued requests wait on, cancelled by [close]. */
    internal val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /**
     * Waits for room and takes a slot.
     *
     * The slot is held until [release] hands it back, so every call that returns from here must be released.
     *
     * @throws SteamPoweredQueueLimitExceeded Where [queueLimit] requests are already waiting.
     */
    suspend fun acquire() {
        if (mutex.withLock { reserve() }) return

        val depth = queued.incrementAndGet()
        try {
            if (queueLimit > 0 && depth > queueLimit) {
                throw SteamPoweredQueueLimitExceeded(queueLimit = queueLimit, queueDepth = depth)
            }

            do delay(waitBeforeRetry()) while (!mutex.withLock { reserve() })
        } finally {
            queued.decrementAndGet()
        }
    }

    /**
     * Hands a slot back, counting the request where it got a response.
     *
     * @param statusCode Status code the API answered with, or `null` where the request never got a response.
     * @param retryAfter How long the response asked the caller to wait, where it carried a `Retry-After`.
     */
    suspend fun release(statusCode: Int?, retryAfter: Duration? = null) {
        try {
            if (statusCode == HTTP_TOO_MANY_REQUESTS) {
                val wait = retryAfter ?: DEFAULT_BACK_OFF
                backOffUntil = allowance.clock.instant().plusMillis(wait.inWholeMilliseconds)
            }
            if (statusCode != null) allowance.record()
        } finally {
            inFlight.decrementAndGet()
        }
    }

    /**
     * A snapshot of what the limiter is doing and what has been spent.
     *
     * @return The current statistics.
     */
    suspend fun statistics(): SteamPoweredStatistics = SteamPoweredStatistics(
        queuedRequests = queued.get(),
        inFlightRequests = inFlight.get(),
        day = allowance.dayUsage(),
        minute = allowance.minuteUsage(),
    )

    /** Cancels the scope queued requests wait on. A client whose limiter is closed sends nothing further. */
    override fun close() {
        scope.cancel()
    }

    /**
     * Takes a slot where there is room for one.
     *
     * @return `true` where a slot was taken.
     */
    private suspend fun reserve(): Boolean {
        val hasRoom = backOffRemaining() == null && hasRoom(allowance.dayUsage()) && hasRoom(allowance.minuteUsage())
        if (hasRoom) inFlight.incrementAndGet()

        return hasRoom
    }

    /**
     * Whether one more request fits in a period, counting those in flight as spent.
     *
     * @param usage What the period has spent.
     * @return `true` where one more request fits.
     */
    private fun hasRoom(usage: SteamPoweredUsage): Boolean =
        usage.limit == null || usage.used + inFlight.get() < usage.limit

    /**
     * How long to wait before looking for room again: a second, which is how often the sliding minute moves, or less
     * where a back-off ends sooner.
     *
     * @return How long to wait.
     */
    private fun waitBeforeRetry(): Duration =
        (backOffRemaining() ?: RETRY_INTERVAL).coerceIn(MINIMUM_RETRY_INTERVAL, RETRY_INTERVAL)

    /**
     * How much of the back-off from an HTTP 429 is left.
     *
     * @return What is left of it, or `null` where nothing is backing off.
     */
    private fun backOffRemaining(): Duration? = backOffUntil
        ?.let { java.time.Duration.between(allowance.clock.instant(), it).toKotlinDuration() }
        ?.takeIf { it.isPositive() }

    companion object {

        /** HTTP 429, which Steam answers with once a rate limit has been reached. */
        const val HTTP_TOO_MANY_REQUESTS: Int = 429

        /** How long to back off after an HTTP 429 that carried no `Retry-After`. */
        private val DEFAULT_BACK_OFF: Duration = 60.seconds

        /** How long a queued request waits between looking for room. */
        private val RETRY_INTERVAL: Duration = 1.seconds

        /** Floor on the wait, so that a back-off ending in a moment cannot spin the queue. */
        private val MINIMUM_RETRY_INTERVAL: Duration = 10.milliseconds
    }
}
