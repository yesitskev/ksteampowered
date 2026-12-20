package io.github.yesitskev.ksteampowered

import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.AfterAll
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.TestInstance
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable

/**
 * Calls the endpoints that need an API key on the real Steam Web API, and is skipped where `STEAM_API_KEY` is not set.
 *
 * Responses are decoded with a serialiser that rejects keys no model maps, so a field missing from a model fails here.
 */
@EnabledIfEnvironmentVariable(named = "STEAM_API_KEY", matches = "\\S+")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class SteamPoweredLiveTest {

    /** The account Valve's own documentation uses in its examples. */
    private val steamId = 76561197960435530L

    private val client =
        SteamPoweredClient(
            allowance = RequestAllowance(apiKey = System.getenv("STEAM_API_KEY")),
            json = Json { ignoreUnknownKeys = false },
        )

    private val steamPowered = client.steamPowered

    @AfterAll
    fun closeClient() {
        client.close()
    }

    @Test
    fun `getMatchHistory and getMatchesFrom decode recent matches`() = runTest {
        val history = steamPowered.getMatchHistory(matchesRequested = 100).result!!
        val startAt = history.matches!!.first().matchSeqNum!!

        val matches = steamPowered.getMatchesFrom(startAtMatchSeqNum = startAt, matchesRequested = 100)

        assertEquals(1, history.status)
        assertTrue(matches.all { it.matchSeqNum!! >= startAt })
    }

    @Test
    fun `getPlayerSummariesByAccountId decodes a profile`() = runTest {
        val accountId = SteamId.toAccountId(steamId)

        val profiles = steamPowered.getPlayerSummariesByAccountId(listOf(accountId))

        assertEquals(steamId, profiles.getValue(accountId).steamId)
    }

    @Test
    fun `getPlayerBans decodes a ban record`() = runTest {
        assertEquals(steamId, steamPowered.getPlayerBans("$steamId").players!!.single().steamId)
    }

    @Test
    fun `getFriendList decodes a friend list`() = runTest {
        assertNotNull(steamPowered.getFriendList(steamId).friendsList)
    }

    @Test
    fun `resolveVanityUrl decodes a steam id`() = runTest {
        assertEquals(1, steamPowered.resolveVanityUrl("gabelogannewell").response!!.success)
    }

    @Test
    fun `getOwnedGames decodes a library`() = runTest {
        val response =
            steamPowered.getOwnedGames(steamId, includeAppInfo = true, includePlayedFreeGames = true)

        assertNotNull(response.response)
    }

    @Test
    fun `getRecentlyPlayedGames decodes the games`() = runTest {
        assertNotNull(steamPowered.getRecentlyPlayedGames(steamId).response)
    }

    @Test
    fun `getSteamLevel decodes a level`() = runTest {
        assertNotNull(steamPowered.getSteamLevel(steamId).response)
    }
}
