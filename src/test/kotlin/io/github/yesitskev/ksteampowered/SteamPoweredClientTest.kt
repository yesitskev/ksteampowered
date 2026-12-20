package io.github.yesitskev.ksteampowered

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Request
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.EnumSource
import retrofit2.HttpException
import java.io.IOException
import java.io.InterruptedIOException
import java.util.concurrent.TimeUnit
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds

class SteamPoweredClientTest {

    private lateinit var server: MockWebServer

    private val clients = mutableListOf<SteamPoweredClient>()

    @BeforeEach
    fun startServer() {
        server = MockWebServer()
        server.start()
    }

    @AfterEach
    fun stopServer() {
        clients.forEach(SteamPoweredClient::close)
        clients.clear()
        server.close()
    }

    private fun client(
        allowance: RequestAllowance = RequestAllowance(apiKey = "secret-key"),
        queueLimit: Int = 0,
        json: Json = SteamPoweredClient.DEFAULT_JSON,
        logging: SteamPoweredLogging = SteamPoweredLogging(),
        timeouts: SteamPoweredTimeouts = SteamPoweredTimeouts(),
    ): SteamPoweredClient = SteamPoweredClient(
        allowance = allowance,
        queueLimit = queueLimit,
        json = json,
        logging = logging,
        timeouts = timeouts,
        baseUrl = server.url("/").toString(),
    ).also(clients::add)

    private fun enqueue(
        body: String = "{}",
        code: Int = 200,
        headersDelay: Duration = Duration.ZERO,
        retryAfter: String? = null,
    ) {
        server.enqueue(
            MockResponse.Builder()
                .code(code)
                .body(body)
                .headersDelay(headersDelay.inWholeMilliseconds, TimeUnit.MILLISECONDS)
                .apply { retryAfter?.let { addHeader("Retry-After", it) } }
                .build(),
        )
    }

    private fun takeRequest(): RecordedRequest = server.takeRequest(5, TimeUnit.SECONDS)!!

    @Nested
    inner class ApiKey {

        @Test
        fun `sends the api key alongside the parameters of the call`() = runTest {
            enqueue()

            client().steamPowered.getSteamLevel(steamId = 76561198036531444L)

            val url = takeRequest().url
            assertEquals("secret-key", url.queryParameter("key"))
            assertEquals("76561198036531444", url.queryParameter("steamid"))
        }

        @Test
        fun `sends no api key where there is none`() = runTest {
            enqueue()

            client(allowance = RequestAllowance()).steamPowered.getServerInfo()

            assertNull(takeRequest().url.queryParameter("key"))
        }

        @ParameterizedTest
        @EnumSource(SteamPoweredLogLevel::class)
        fun `never logs the api key`(level: SteamPoweredLogLevel) = runTest {
            val messages = mutableListOf<String>()
            enqueue()

            client(logging = SteamPoweredLogging(level = level, logger = { messages += it }))
                .steamPowered
                .getServerInfo()

            assertEquals("secret-key", takeRequest().url.queryParameter("key"))
            assertEquals(level == SteamPoweredLogLevel.NONE, messages.isEmpty())
            assertTrue(messages.none { it.contains("secret-key") }, "API key leaked into $messages")
        }
    }

    @Nested
    inner class Serialisation {

        @Test
        fun `ignores keys the models do not know by default`() = runTest {
            enqueue(body = """{"servertime": 1, "surprise": true}""")

            assertEquals(1L, client().steamPowered.getServerInfo().serverTime)
        }

        @Test
        fun `uses the serialiser it was given`() = runTest {
            enqueue(body = """{"servertime": 1, "surprise": true}""")
            val client = client(json = Json { ignoreUnknownKeys = false })

            assertThrows<SerializationException> { client.steamPowered.getServerInfo() }
        }
    }

    @Nested
    inner class Timeouts {

        @Test
        fun `fails a call that outlives the read timeout`() = runTest {
            enqueue(headersDelay = 2.seconds)
            val client = client(timeouts = SteamPoweredTimeouts(read = 100.milliseconds))

            assertThrows<InterruptedIOException> { client.steamPowered.getServerInfo() }
            assertEquals(0L, client.statistics().day.used)
        }

        @Test
        fun `applies each configured timeout to the http client`() {
            val timeouts =
                SteamPoweredTimeouts(connect = 1.seconds, read = 2.seconds, write = 3.seconds, call = 4.seconds)

            val httpClient = client(timeouts = timeouts).httpClient

            assertEquals(1_000, httpClient.connectTimeoutMillis)
            assertEquals(2_000, httpClient.readTimeoutMillis)
            assertEquals(3_000, httpClient.writeTimeoutMillis)
            assertEquals(4_000, httpClient.callTimeoutMillis)
        }

        @TestFactory
        fun `rejects a timeout okhttp cannot hold`(): List<DynamicTest> =
            listOf<Pair<String, () -> SteamPoweredTimeouts>>(
                "negative connect" to { SteamPoweredTimeouts(connect = (-1).seconds) },
                "infinite write" to { SteamPoweredTimeouts(write = Duration.INFINITE) },
                "call beyond int milliseconds" to
                    { SteamPoweredTimeouts(call = Int.MAX_VALUE.milliseconds + 1.milliseconds) },
            ).map { (name, create) ->
                DynamicTest.dynamicTest(name) { assertThrows<IllegalArgumentException> { create() } }
            }
    }

    @Nested
    inner class RateLimiting {

        private val oneAMinute =
            RequestAllowance(apiKey = "secret-key", limits = RequestLimits(perDay = null, perMinute = 1))

        @Test
        fun `counts a call against the day`() = runTest {
            enqueue()
            val client = client()

            client.steamPowered.getServerInfo()

            assertEquals(99_999L, client.statistics().day.remaining)
            assertEquals(0, client.statistics().inFlightRequests)
        }

        @Test
        fun `surfaces an http error and counts it`() = runTest {
            enqueue(code = 403, body = "Forbidden")
            val client = client()

            val failure = assertThrows<HttpException> { client.steamPowered.getSteamLevel(steamId = 1L) }

            assertEquals(403, failure.code())
            assertEquals(1L, client.statistics().day.used)
        }

        @Test
        fun `surfaces a rate limited response and holds the next call for its retry after`() = runTest {
            enqueue(code = 429, retryAfter = "1")
            enqueue()
            val client = client()

            val failure = assertThrows<HttpException> { client.steamPowered.getServerInfo() }
            val started = System.nanoTime()
            client.steamPowered.getServerInfo()

            assertEquals(429, failure.code())
            assertTrue(System.nanoTime() - started >= 900_000_000L, "The second call did not wait")
        }

        @Test
        fun `sends nothing for a call cancelled while it was queued`() = runTest {
            enqueue()
            val client = client(allowance = oneAMinute)
            client.steamPowered.getServerInfo()

            withContext(Dispatchers.Default) {
                val waiting = launch { client.steamPowered.getServerInfo() }
                while (client.statistics().queuedRequests == 0) Thread.sleep(5)
                waiting.cancelAndJoin()
                while (client.statistics().queuedRequests != 0) Thread.sleep(5)
            }

            assertEquals(1, server.requestCount)
        }

        @Test
        fun `reaches the caller as itself when the queue is full`() = runTest {
            enqueue()
            val client = client(allowance = oneAMinute, queueLimit = 1)
            client.steamPowered.getServerInfo()

            withContext(Dispatchers.Default) {
                val waiting = launch { client.steamPowered.getServerInfo() }
                while (client.statistics().queuedRequests == 0) Thread.sleep(5)

                assertThrows<SteamPoweredQueueLimitExceeded> { client.steamPowered.getServerInfo() }
                waiting.cancelAndJoin()
            }
        }

        @Test
        fun `holds a blocking call to the limits too`() = runTest {
            enqueue(body = "hello")
            val client = client()
            val factory = RateLimitedCallFactory(delegate = client.httpClient, rateLimiter = client.rateLimiter)
            val call = factory.newCall(Request.Builder().url(server.url("/")).build())

            val body = call.execute().use { it.body.string() }

            assertEquals("hello", body)
            assertEquals(1L, client.statistics().day.used)
            assertThrows<IllegalStateException> { call.execute() }
        }
    }

    @Nested
    inner class Lifecycle {

        @Test
        fun `fails a call made after the client is closed`() = runTest {
            val client = client()

            client.close()

            assertThrows<IOException> { client.steamPowered.getServerInfo() }
        }

        @Test
        fun `fails a call still waiting when the client is closed`() = runTest {
            enqueue(headersDelay = 5.seconds)
            val client = client()

            withContext(Dispatchers.Default) {
                val waiting =
                    async(start = CoroutineStart.UNDISPATCHED) {
                        runCatching { client.steamPowered.getServerInfo() }
                    }
                takeRequest()
                client.close()

                assertTrue(waiting.await().exceptionOrNull() is IOException)
            }
        }

        @Test
        fun `points at the steam web api by default`() {
            assertEquals("https://api.steampowered.com/", SteamPoweredClient.BASE_URL)
        }
    }
}
