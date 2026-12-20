package io.github.yesitskev.ksteampowered

import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

/**
 * Assembles a ready-to-use [SteamPowered] service, owning the Retrofit, OkHttp, JSON and rate limiting wiring that
 * goes with it.
 *
 * ```kotlin
 * val client = SteamPoweredClient(allowance = RequestAllowance(apiKey = System.getenv("STEAM_API_KEY")))
 *
 * val matches = client.steamPowered.getMatchesFrom(startAtMatchSeqNum = 7634814095L)
 * val players = client.steamPowered.getPlayerSummariesByAccountId(listOf(88367253L))
 *
 * println(client.statistics().day.remaining)
 * ```
 *
 * A client owns an OkHttp connection pool, the threads that serve it, and the coroutine scope queued requests wait
 * on, so build one and share it rather than creating one per call. [close] releases all three.
 *
 * Every call is held to what [allowance] permits, and carries its API key. The key is redacted from the HTTP log at
 * every [SteamPoweredLogLevel].
 *
 * @param allowance API key every call carries, and the limits it is held to. No key by default, which reaches only the
 *   endpoints that need none.
 * @param queueLimit How many calls may wait for a rate limit at once, beyond which a call raises
 *   [SteamPoweredQueueLimitExceeded]. `0`, the default, is unlimited — and a call made once the day is spent waits for
 *   the next one, so set a limit where that is not what you want.
 * @param json Serialiser the responses are deserialised with. Defaults to [DEFAULT_JSON].
 * @param logging How much of each request and response is logged, and where. Logs nothing by default.
 * @param timeouts Timeouts applied to the underlying OkHttp client.
 * @param baseUrl Base URL every endpoint path is resolved against. Must end with `/`, as Retrofit requires.
 */
class SteamPoweredClient(
    allowance: RequestAllowance = RequestAllowance(),
    queueLimit: Int = 0,
    json: Json = DEFAULT_JSON,
    logging: SteamPoweredLogging = SteamPoweredLogging(),
    timeouts: SteamPoweredTimeouts = SteamPoweredTimeouts(),
    baseUrl: String = BASE_URL,
) : AutoCloseable {

    /** Holds every call to what the allowance permits. */
    val rateLimiter: RateLimiter = RateLimiter(allowance = allowance, queueLimit = queueLimit)

    /** OkHttp client carrying the configured timeouts and the log interceptor. */
    internal val httpClient: OkHttpClient = httpClient(logging = logging, timeouts = timeouts)

    /** The Steam Web API, as a service every call is made through. */
    val steamPowered: SteamPowered =
        Retrofit.Builder()
            .baseUrl(baseUrl)
            .callFactory(RateLimitedCallFactory(delegate = httpClient, rateLimiter = rateLimiter))
            .addConverterFactory(json.asConverterFactory(JSON_MEDIA_TYPE))
            .build()
            .create(SteamPowered::class.java)

    /**
     * A snapshot of what the client is doing and what it has spent.
     *
     * @return Requests queued and in flight, and the day and sliding minute usage.
     */
    suspend fun statistics(): SteamPoweredStatistics = rateLimiter.statistics()

    /** Releases the connection pool, the threads serving it and the scope queued calls wait on. */
    override fun close() {
        rateLimiter.close()
        httpClient.dispatcher.executorService.shutdown()
        httpClient.connectionPool.evictAll()
    }

    companion object {

        /** Base URL of the Steam Web API, used when no other base URL is given. */
        const val BASE_URL: String = "https://api.steampowered.com/"

        /**
         * Serialiser used when none is supplied.
         *
         * Unknown keys are ignored, because Valve adds fields without notice while the models here track a single
         * snapshot of the schema. Pass `Json(from = DEFAULT_JSON) { … }` to keep that and configure the rest.
         */
        val DEFAULT_JSON: Json = Json { ignoreUnknownKeys = true }

        /** Query parameter the API key travels in. */
        internal const val API_KEY_QUERY_PARAMETER: String = "key"

        private val JSON_MEDIA_TYPE = "application/json".toMediaType()
    }
}

/**
 * Builds the OkHttp client the service runs on.
 *
 * The API key is put on a request before it reaches OkHttp, so the log interceptor sees it and redacts it.
 *
 * @param logging Logging configuration.
 * @param timeouts Timeout configuration.
 * @return Configured OkHttp client.
 */
private fun httpClient(logging: SteamPoweredLogging, timeouts: SteamPoweredTimeouts): OkHttpClient =
    OkHttpClient.Builder()
        .connectTimeout(timeouts.connect.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        .readTimeout(timeouts.read.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        .writeTimeout(timeouts.write.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        .callTimeout(timeouts.call.inWholeMilliseconds, TimeUnit.MILLISECONDS)
        .apply { if (logging.level != SteamPoweredLogLevel.NONE) addInterceptor(loggingInterceptor(logging)) }
        .build()

/**
 * Builds the log interceptor for a logging configuration, with the API key redacted from every line.
 *
 * @param logging Logging configuration.
 * @return Configured logging interceptor.
 */
private fun loggingInterceptor(logging: SteamPoweredLogging): HttpLoggingInterceptor =
    HttpLoggingInterceptor { message -> logging.logger(message) }.apply {
        setLevel(logging.level.toHttpLoggingLevel())
        redactQueryParams(SteamPoweredClient.API_KEY_QUERY_PARAMETER)
    }

/**
 * Maps a library log level onto the OkHttp level it mirrors.
 *
 * @return Matching OkHttp log level.
 */
private fun SteamPoweredLogLevel.toHttpLoggingLevel(): HttpLoggingInterceptor.Level = when (this) {
    SteamPoweredLogLevel.NONE -> HttpLoggingInterceptor.Level.NONE
    SteamPoweredLogLevel.BASIC -> HttpLoggingInterceptor.Level.BASIC
    SteamPoweredLogLevel.HEADERS -> HttpLoggingInterceptor.Level.HEADERS
    SteamPoweredLogLevel.BODY -> HttpLoggingInterceptor.Level.BODY
}
