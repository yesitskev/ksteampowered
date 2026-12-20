package io.github.yesitskev.ksteampowered

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.Request
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/**
 * How many requests may be made in a period. A `null` limit is unlimited.
 *
 * @property perDay Requests allowed per UTC day, or `null` for an unlimited day.
 * @property perMinute Requests allowed in any sliding minute, or `null` for an unlimited minute.
 */
data class RequestLimits(val perDay: Long?, val perMinute: Long?) {

    init {
        require(perDay == null || perDay > 0) { "perDay must be null or positive, but was $perDay" }
        require(perMinute == null || perMinute > 0) { "perMinute must be null or positive, but was $perMinute" }
    }

    companion object {

        /**
         * What the [Steam Web API terms](https://steamcommunity.com/dev/apiterms) permit: 100,000 requests a day. They
         * name no shorter limit, though Steam does answer bursts with an HTTP 429.
         */
        val DEFAULT: RequestLimits = RequestLimits(perDay = 100_000, perMinute = null)
    }
}

/**
 * Where a [RequestAllowance] keeps its request counts.
 *
 * One count is stored per key, and [RequestAllowance] owns the keys: a count per UTC day, and a count per second that
 * the sliding minute is summed from. Implement this over a shared store — Redis, Memcached, a database table — to hold
 * one allowance across several processes, or leave it at [InMemoryRequestCountCache] to count within a single client.
 *
 * Implementations are called from several coroutines at once and must be safe to share. They may drop a key once its
 * `ttl` has passed, and a dropped or missing key reads as no requests at all.
 */
interface RequestCountCache {

    /**
     * Reads the count stored for [key].
     *
     * @param key Key to read.
     * @return Count stored for the key, or `null` where nothing is stored or the entry has expired.
     */
    suspend fun get(key: String): Long?

    /**
     * Stores [count] against [key], replacing whatever was there.
     *
     * @param key Key to write.
     * @param count Count to store.
     * @param ttl How long the entry stays useful. An implementation may drop it once the ttl has passed.
     */
    suspend fun put(key: String, count: Long, ttl: Duration)

    /**
     * Reads the counts stored for [keys] in one go.
     *
     * The sliding minute is summed from sixty per-second keys, so a cache reached over a network should override this
     * with a batch read — a Redis `MGET`, say — rather than leave it to call [get] sixty times.
     *
     * @param keys Keys to read.
     * @return Counts of the keys that hold one. A key with nothing stored may be left out or mapped to `null`.
     */
    suspend fun getAll(keys: Collection<String>): Map<String, Long?> = keys.associateWith { get(it) }
}

/**
 * A [RequestCountCache] holding its counts in this process, in a map that forgets an entry once its ttl passes.
 *
 * This is the default, and it counts one client's requests only. Share a networked cache instead where several
 * processes draw on one API key.
 *
 * @param clock Clock the entry expiry is measured against.
 */
class InMemoryRequestCountCache(private val clock: Clock = Clock.systemUTC()) : RequestCountCache {

    private data class Entry(val count: Long, val expiresAt: Instant)

    /** Counts held against their keys, each with the instant it stops being worth reading. */
    private val entries = ConcurrentHashMap<String, Entry>()

    override suspend fun get(key: String): Long? = entries[key]?.takeUnless { it.hasExpired() }?.count

    override suspend fun put(key: String, count: Long, ttl: Duration) {
        if (entries.size >= SWEEP_THRESHOLD) entries.values.removeIf { it.hasExpired() }
        entries[key] = Entry(count = count, expiresAt = clock.instant().plusMillis(ttl.inWholeMilliseconds))
    }

    /**
     * Whether an entry has outlived the ttl it was written with.
     *
     * @return `true` where the entry is no longer worth reading.
     */
    private fun Entry.hasExpired(): Boolean = !clock.instant().isBefore(expiresAt)

    private companion object {

        /** Entry count that a write sweeps the expired entries out at, so per-second keys cannot pile up. */
        private const val SWEEP_THRESHOLD = 256
    }
}

/**
 * A Steam Web API key, what it is allowed to spend and the counts of what it has.
 *
 * ```kotlin
 * // Held to the 100,000 requests a day Steam allows, counted within this process.
 * val allowance = RequestAllowance(apiKey = System.getenv("STEAM_API_KEY"))
 *
 * // The same, smoothed to 200 a minute, with the counts shared by every process that reaches the same Redis.
 * val shared = RequestAllowance(
 *     apiKey = key,
 *     cache = RedisRequestCountCache(redis),
 *     limits = RequestLimits(perDay = 100_000, perMinute = 200),
 * )
 * ```
 *
 * @property apiKey [API key](https://steamcommunity.com/dev/apikey) every request carries, or `null` to reach only the
 *   endpoints that need none. A blank key counts as no key at all.
 * @property cache Where the request counts are kept. Counts within this process by default.
 * @property limits What the key is allowed to spend. [RequestLimits.DEFAULT] by default.
 * @property clock Clock the day and second the counts are keyed by are read from.
 */
class RequestAllowance(
    val apiKey: String? = null,
    val cache: RequestCountCache = InMemoryRequestCountCache(),
    val limits: RequestLimits = RequestLimits.DEFAULT,
    internal val clock: Clock = Clock.systemUTC(),
) {

    /** Serialises the read-modify-write of a count, so two requests in one process cannot lose an increment. */
    private val mutex = Mutex()

    /** Counts one request, in the UTC day and in the second it was made in. */
    internal suspend fun record() {
        val now = clock.instant()

        mutex.withLock {
            increment(key = dayKey(now), ttl = DAY_TTL)
            increment(key = secondKey(now), ttl = SECOND_TTL)
        }
    }

    /**
     * Requests counted against the current UTC day.
     *
     * @return What has been spent of the day, against its limit.
     */
    internal suspend fun dayUsage(): SteamPoweredUsage =
        SteamPoweredUsage(used = cache.get(dayKey(clock.instant())) ?: 0L, limit = limits.perDay)

    /**
     * Requests counted against the sliding minute that ends now.
     *
     * @return What has been spent of the minute, against its limit.
     */
    internal suspend fun minuteUsage(): SteamPoweredUsage {
        val now = clock.instant()
        val keys = (0 until SLIDING_MINUTE_SECONDS).map { secondKey(now.minusSeconds(it.toLong())) }
        val counts = cache.getAll(keys)

        return SteamPoweredUsage(used = keys.sumOf { counts[it] ?: 0L }, limit = limits.perMinute)
    }

    /**
     * Puts the API key on a request, replacing any it already carries. Where there is no key the request is left as is.
     *
     * @param request Request as Retrofit built it.
     * @return The request to send.
     */
    internal fun authorise(request: Request): Request {
        val key = apiKey?.takeIf(String::isNotBlank) ?: return request
        val url = request.url.newBuilder().setQueryParameter(SteamPoweredClient.API_KEY_QUERY_PARAMETER, key).build()

        return request.newBuilder().url(url).build()
    }

    /**
     * Adds one to the count held against a key.
     *
     * The cache stores counts rather than offering an atomic increment, so this reads and writes it back. [mutex]
     * holds the two halves together within a process; across processes two clients writing the same key in the same
     * moment can still lose a count, which leaves an allowance read as very slightly under-spent.
     *
     * @param key Key to add to.
     * @param ttl How long the count stays worth reading.
     */
    private suspend fun increment(key: String, ttl: Duration) {
        cache.put(key = key, count = (cache.get(key) ?: 0L) + 1, ttl = ttl)
    }

    /**
     * The key the count for a UTC day is held against.
     *
     * @param now Instant whose UTC date names the day.
     * @return Cache key for the day, such as `ksteampowered:day:2026-12-20`.
     */
    private fun dayKey(now: Instant): String = "$KEY_PREFIX:day:${LocalDate.ofInstant(now, ZoneOffset.UTC)}"

    /**
     * The key the count for a single second is held against, sixty of which make the sliding minute.
     *
     * @param now Instant whose second names the key.
     * @return Cache key for the second, such as `ksteampowered:second:1797743364`.
     */
    private fun secondKey(now: Instant): String = "$KEY_PREFIX:second:${now.epochSecond}"

    private companion object {

        /** Prefix every cache key carries, so a shared cache can hold other things beside these counts. */
        private const val KEY_PREFIX = "ksteampowered"

        /** How many per-second counts the sliding minute is summed from. */
        private const val SLIDING_MINUTE_SECONDS = 60

        /** How long a daily count stays useful, with a day's slack so that a clock skew cannot drop a live count. */
        private val DAY_TTL: Duration = 2.days

        /** How long a per-second count stays useful, which is the sliding minute plus slack. */
        private val SECOND_TTL: Duration = 90.seconds
    }
}
