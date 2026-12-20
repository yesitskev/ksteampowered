package io.github.yesitskev.ksteampowered

import io.github.yesitskev.ksteampowered.model.GlobalAchievementPercentage
import io.github.yesitskev.ksteampowered.model.MatchPickBan
import io.github.yesitskev.ksteampowered.model.MatchPlayerAbilityUpgrade
import io.github.yesitskev.ksteampowered.model.MatchPlayerCustomGame
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import retrofit2.HttpException
import java.util.concurrent.TimeUnit

/**
 * Decodes a fixture for every endpoint with a serialiser that rejects keys no model maps.
 *
 * Fixtures under `recorded/` are what the live API sent. Those under `documented/` are written by hand from its
 * documentation, because the endpoints need an API key, so they prove the mapping but not the schema.
 */
class SteamPoweredResponsesTest {

    private lateinit var server: MockWebServer

    private lateinit var client: SteamPoweredClient

    @BeforeEach
    fun start() {
        server = MockWebServer()
        server.start()
        client =
            SteamPoweredClient(json = Json { ignoreUnknownKeys = false }, baseUrl = server.url("/").toString())
    }

    @AfterEach
    fun stop() {
        client.close()
        server.close()
    }

    private fun enqueue(body: String, code: Int = 200) {
        server.enqueue(MockResponse.Builder().code(code).body(body).build())
    }

    private fun fixture(name: String): String =
        checkNotNull(javaClass.getResource("/$name.json")) { "No fixture $name" }.readText()

    private fun requestedUrl(): HttpUrl = server.takeRequest(5, TimeUnit.SECONDS)!!.url

    /** Answers one call with a fixture, checking that it was made to the path and with the query expected. */
    private suspend fun <T> respond(
        fixture: String,
        path: String,
        query: Map<String, String> = emptyMap(),
        call: suspend SteamPowered.() -> T,
    ): T {
        enqueue(fixture(fixture))

        val response = client.steamPowered.call()

        val url = requestedUrl()
        assertEquals(path, url.encodedPath)
        assertEquals(query, url.queryParameterNames.associateWith { url.queryParameter(it) })

        return response
    }

    @Nested
    inner class Matches {

        private val path = "/IDOTA2Match_570/GetMatchHistoryBySequenceNum/v1/"

        @Test
        fun `getMatchHistoryBySequenceNum maps the match and its players`() = runTest {
            val response =
                respond(
                    fixture = "documented/match-history-by-sequence-num",
                    path = path,
                    query = mapOf("start_at_match_seq_num" to "7634814095", "matches_requested" to "2"),
                ) { getMatchHistoryBySequenceNum(startAtMatchSeqNum = 7634814095L, matchesRequested = 2) }

            val match = response.result!!.matches!!.first()
            assertEquals(9093372798L, match.matchId)
            assertEquals(7634814095L, match.matchSeqNum)
            assertEquals(23, match.gameMode)
            assertEquals(213, match.cluster)
            assertEquals(0L, match.leagueId)
            assertEquals(true, match.radiantWin)
            val player = match.players!!.first()
            assertEquals(76265716L, player.accountId)
            assertEquals(812, player.goldPerMin)
            assertEquals(1588, player.itemNeutral2)
            assertEquals(MatchPlayerAbilityUpgrade(ability = 5003, time = 512, level = 1), player.abilityUpgrades!![0])
        }

        @Test
        fun `decodes a net worth that has wrapped around and an anonymous player`() = runTest {
            val matches =
                respond(
                    fixture = "documented/match-history-by-sequence-num",
                    path = path,
                    query = mapOf("start_at_match_seq_num" to "1", "matches_requested" to "100"),
                ) { getMatchesFrom(startAtMatchSeqNum = 1L) }

            val player = matches.first().players!!.last()
            assertEquals(4_034_335_066L, player.netWorth)
            assertEquals(SteamId.ANONYMOUS_ACCOUNT_ID, player.accountId)
        }

        @Test
        fun `maps the additional units and custom game outcome of a player`() = runTest {
            enqueue(fixture("documented/match-history-by-sequence-num"))

            val player = client.steamPowered.getMatchesFrom(startAtMatchSeqNum = 1L).first().players!!.first()

            assertEquals("spirit_bear", player.additionalUnits!!.single().unitName)
            assertEquals(156, player.additionalUnits.single().item0)
            assertEquals(MatchPlayerCustomGame(team = 2, winner = true), player.customGame)
        }

        @Test
        fun `maps the teams and draft of a league match`() = runTest {
            enqueue(fixture("documented/match-history-by-sequence-num"))

            val match = client.steamPowered.getMatchesFrom(startAtMatchSeqNum = 1L).last()

            assertEquals("Team Liquid", match.radiantName)
            assertEquals(1699280962711168420L, match.direLogo)
            assertEquals(MatchPickBan(isPick = false, heroId = 89, team = 1, order = 0), match.picksBans!!.first())
        }

        @Test
        fun `getMatchesFrom raises a failure reported in the body`() = runTest {
            enqueue(fixture("documented/match-history-by-sequence-num-failure"))

            val failure =
                assertThrows<SteamPoweredResultException> {
                    client.steamPowered.getMatchesFrom(startAtMatchSeqNum = 1L)
                }

            assertEquals(8, failure.status)
            assertEquals("Match sequence number must be specified.", failure.detail)
        }

        @Test
        fun `getMatchesFrom raises a body without a result`() = runTest {
            enqueue("{}")

            val failure =
                assertThrows<SteamPoweredResultException> {
                    client.steamPowered.getMatchesFrom(startAtMatchSeqNum = 1L)
                }

            assertNull(failure.status)
        }

        @Test
        fun `getMatchesFrom returns nothing for an empty page`() = runTest {
            enqueue("""{"result": {"status": 1}}""")

            assertTrue(client.steamPowered.getMatchesFrom(startAtMatchSeqNum = 1L).isEmpty())
        }

        @Test
        fun `getMatchHistory maps the page`() = runTest {
            val result =
                respond(
                    fixture = "documented/match-history",
                    path = "/IDOTA2Match_570/GetMatchHistory/v1/",
                    query = mapOf("account_id" to "76265716", "hero_id" to "1"),
                ) { getMatchHistory(accountId = 76265716L, heroId = 1) }.result!!

            assertEquals(499, result.resultsRemaining)
            assertEquals(9093372798L, result.matches!!.single().matchId)
            assertEquals(1, result.matches.single().players!!.single().heroId)
        }
    }

    @Nested
    inner class Players {

        private val steamId = 76561198036531444L

        @Test
        fun `getPlayerSummaries maps a public and a private profile`() = runTest {
            val players =
                respond(
                    fixture = "documented/player-summaries",
                    path = "/ISteamUser/GetPlayerSummaries/v2/",
                    query = mapOf("steamids" to "76561198036531444,76561198087633444"),
                ) { getPlayerSummaries(steamIds = "76561198036531444,76561198087633444") }.response!!.players!!

            assertEquals(steamId, players[0].steamId)
            assertEquals("Example Player", players[0].personaName)
            assertTrue(players[0].avatarFull!!.endsWith("_full.jpg"))
            assertEquals("570", players[0].gameId)
            assertEquals("Private Player", players[1].personaName)
            assertNull(players[1].avatarFull)
        }

        @Test
        fun `getPlayerSummariesByAccountId keys the profiles by account id`() = runTest {
            enqueue(fixture("documented/player-summaries"))

            val accountIds = listOf(76265716L, 76265716L, SteamId.ANONYMOUS_ACCOUNT_ID, 5L)
            val profiles = client.steamPowered.getPlayerSummariesByAccountId(accountIds)

            assertEquals("Example Player", profiles.getValue(76265716L).personaName)
            assertNull(profiles[5L])
            assertEquals("76561198036531444,76561197960265733", requestedUrl().queryParameter("steamids"))
        }

        @Test
        fun `getPlayerSummariesByAccountId asks for a hundred accounts at a time`() = runTest {
            repeat(3) { enqueue("""{"response": {"players": []}}""") }

            client.steamPowered.getPlayerSummariesByAccountId((1L..250L).toList())

            val sizes = List(3) { requestedUrl().queryParameter("steamids")!!.split(",").size }
            assertEquals(listOf(100, 100, 50), sizes)
        }

        @Test
        fun `getPlayerSummariesByAccountId makes no call for no accounts`() = runTest {
            val profiles = client.steamPowered.getPlayerSummariesByAccountId(listOf(SteamId.ANONYMOUS_ACCOUNT_ID))

            assertTrue(profiles.isEmpty())
            assertEquals(0, server.requestCount)
        }

        @Test
        fun `getPlayerBans maps the ban record`() = runTest {
            val bans =
                respond("documented/player-bans", "/ISteamUser/GetPlayerBans/v1/", mapOf("steamids" to "$steamId")) {
                    getPlayerBans(steamIds = "$steamId")
                }.players!!.single()

            assertEquals(steamId, bans.steamId)
            assertEquals(true, bans.vacBanned)
            assertEquals(2500, bans.daysSinceLastBan)
            assertEquals("none", bans.economyBan)
        }

        @Test
        fun `getFriendList maps each friend`() = runTest {
            val friend =
                respond("documented/friend-list", "/ISteamUser/GetFriendList/v1/", mapOf("steamid" to "$steamId")) {
                    getFriendList(steamId)
                }.friendsList!!.friends!!.single()

            assertEquals(76561198087633444L, friend.steamId)
            assertEquals(1400000000L, friend.friendSince)
        }

        @Test
        fun `resolveVanityUrl maps the steam id`() = runTest {
            val resolved =
                respond("documented/vanity-url", "/ISteamUser/ResolveVanityURL/v1/", mapOf("vanityurl" to "example")) {
                    resolveVanityUrl("example")
                }.response!!

            assertEquals(1, resolved.success)
            assertEquals(steamId, resolved.steamId)
        }

        @Test
        fun `resolveVanityUrl maps a url nothing matched`() = runTest {
            enqueue(fixture("documented/vanity-url-no-match"))

            val resolved = client.steamPowered.resolveVanityUrl("nobody").response!!

            assertEquals(42, resolved.success)
            assertNull(resolved.steamId)
        }

        @Test
        fun `getSteamLevel maps the level`() = runTest {
            val response =
                respond("documented/steam-level", "/IPlayerService/GetSteamLevel/v1/", mapOf("steamid" to "$steamId")) {
                    getSteamLevel(steamId)
                }

            assertEquals(42, response.response?.playerLevel)
        }
    }

    @Nested
    inner class Games {

        private val steamId = 76561198036531444L

        @Test
        fun `getOwnedGames maps each game`() = runTest {
            val game =
                respond(
                    fixture = "documented/owned-games",
                    path = "/IPlayerService/GetOwnedGames/v1/",
                    query =
                    mapOf(
                        "steamid" to "$steamId",
                        "include_appinfo" to "true",
                        "include_played_free_games" to "true",
                    ),
                ) { getOwnedGames(steamId, includeAppInfo = true, includePlayedFreeGames = true) }
                    .response!!.games!!.single()

            assertEquals("Dota 2", game.name)
            assertEquals(1200, game.playtimeTwoWeeks)
            assertEquals(250000, game.playtimeForever)
        }

        @Test
        fun `getOwnedGames maps a private library to nothing`() = runTest {
            enqueue("""{"response": {}}""")

            assertNull(client.steamPowered.getOwnedGames(steamId).response!!.games)
        }

        @Test
        fun `getRecentlyPlayedGames maps each game`() = runTest {
            val played =
                respond(
                    fixture = "documented/recently-played-games",
                    path = "/IPlayerService/GetRecentlyPlayedGames/v1/",
                    query = mapOf("steamid" to "$steamId", "count" to "1"),
                ) { getRecentlyPlayedGames(steamId, count = 1) }.response!!

            assertEquals(1, played.totalCount)
            assertEquals(570L, played.games!!.single().appId)
        }

        @Test
        fun `getNumberOfCurrentPlayers maps the count`() = runTest {
            val response =
                respond(
                    fixture = "recorded/current-players",
                    path = "/ISteamUserStats/GetNumberOfCurrentPlayers/v1/",
                    query = mapOf("appid" to "570"),
                ) { getNumberOfCurrentPlayers(570L) }

            assertEquals(422822L, response.response?.playerCount)
        }

        @Test
        fun `getNumberOfCurrentPlayers surfaces an unknown app as a 404`() = runTest {
            enqueue(body = fixture("recorded/current-players-unknown-app"), code = 404)

            val failure = assertThrows<HttpException> { client.steamPowered.getNumberOfCurrentPlayers(999999999L) }

            assertEquals(404, failure.code())
        }

        @Test
        fun `getGlobalAchievementPercentages maps percentages sent as strings`() = runTest {
            val achievements =
                respond(
                    fixture = "recorded/global-achievement-percentages",
                    path = "/ISteamUserStats/GetGlobalAchievementPercentagesForApp/v2/",
                    query = mapOf("gameid" to "440"),
                ) { getGlobalAchievementPercentages(440L) }.achievementPercentages!!.achievements!!

            assertEquals(GlobalAchievementPercentage("TF_SCOUT_LONG_DISTANCE_RUNNER", 49.4), achievements.first())
        }
    }

    @Nested
    inner class NewsAndUtilities {

        @Test
        fun `getNewsForApp maps each post`() = runTest {
            val news =
                respond(
                    fixture = "recorded/news-for-app",
                    path = "/ISteamNews/GetNewsForApp/v2/",
                    query = mapOf("appid" to "570", "count" to "2", "maxlength" to "120"),
                ) { getNewsForApp(appId = 570L, count = 2, maxLength = 120) }.appNews!!

            assertEquals(3263, news.count)
            assertEquals("NEW HERO: BEX & BOGG", news.newsItems!!.last().title)
            assertEquals("steam_community_announcements", news.newsItems.last().feedName)
        }

        @Test
        fun `getServerInfo maps the time`() = runTest {
            val info = respond("recorded/server-info", "/ISteamWebAPIUtil/GetServerInfo/v1/") { getServerInfo() }

            assertEquals(1797743364L, info.serverTime)
        }

        @Test
        fun `getSupportedApiList maps the methods of each interface`() = runTest {
            val interfaces =
                respond("recorded/supported-api-list", "/ISteamWebAPIUtil/GetSupportedAPIList/v1/") {
                    getSupportedApiList()
                }.apiList!!.interfaces!!

            val news = interfaces.single { it.name == "ISteamNews" }.methods!!.first()
            assertEquals("GetNewsForApp", news.name)
            assertEquals("GET", news.httpMethod)
            assertEquals(false, news.parameters!!.first().optional)
        }
    }
}
