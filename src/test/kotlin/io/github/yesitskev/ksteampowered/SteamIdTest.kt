package io.github.yesitskev.ksteampowered

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource

class SteamIdTest {

    @ParameterizedTest
    @CsvSource("0, 76561197960265728", "76265716, 76561198036531444", "151077716, 76561198111343444")
    fun `converts between an account id and its steam id`(accountId: Long, steamId64: Long) {
        assertEquals(steamId64, SteamId.toSteamId64(accountId))
        assertEquals(accountId, SteamId.toAccountId(steamId64))
    }
}
