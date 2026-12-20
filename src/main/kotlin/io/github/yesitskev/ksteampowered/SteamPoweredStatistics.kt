package io.github.yesitskev.ksteampowered

/**
 * What has been spent of one period, against the ceiling that period allows.
 *
 * A `null` [limit] is an unlimited period, which leaves [remaining] and [fractionUsed] `null` too — there is no
 * ceiling to measure against.
 *
 * @property used Requests counted against the period so far.
 * @property limit Requests the period allows, or `null` where it is unlimited.
 */
data class SteamPoweredUsage(val used: Long, val limit: Long?) {

    /** Requests still to be spent in the period, or `null` where it is unlimited. Never negative. */
    val remaining: Long?
        get() = limit?.let { (it - used).coerceAtLeast(0L) }

    /** Share of the ceiling spent, where `1.0` is the ceiling exactly, or `null` where the period is unlimited. */
    val fractionUsed: Double?
        get() = limit?.let { if (it == 0L) 1.0 else used.toDouble() / it.toDouble() }

    /** Whether the ceiling has been reached, which an unlimited period never is. */
    val isExhausted: Boolean
        get() = limit != null && used >= limit
}

/**
 * A snapshot of what a client is doing and what it has spent. Read it with [SteamPoweredClient.statistics].
 *
 * The counts are read one after another rather than under a single lock, so this is for reporting on a client, not
 * for deciding whether the next call will be admitted.
 *
 * @property queuedRequests Requests waiting for a rate limit to let them through.
 * @property inFlightRequests Requests that have been admitted and are out at the API.
 * @property day What has been spent of the current UTC day.
 * @property minute What has been spent of the sliding minute that ends now.
 */
data class SteamPoweredStatistics(
    val queuedRequests: Int,
    val inFlightRequests: Int,
    val day: SteamPoweredUsage,
    val minute: SteamPoweredUsage,
)
