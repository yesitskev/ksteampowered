package io.github.yesitskev.ksteampowered

import io.github.yesitskev.ksteampowered.model.PlayerSummary

/** The most Steam IDs [SteamPowered.getPlayerSummaries] and [SteamPowered.getPlayerBans] accept in one call. */
const val MAX_STEAM_IDS_PER_REQUEST: Int = 100

/**
 * Looks up the profiles of any number of accounts by the 32-bit account IDs Dota 2 matches carry.
 *
 * Duplicates and [SteamId.ANONYMOUS_ACCOUNT_ID] are dropped, and the rest are requested
 * [MAX_STEAM_IDS_PER_REQUEST] at a time, so this makes one call per hundred accounts and none for an empty
 * collection.
 *
 * @param accountIds 32-bit account IDs to look up.
 * @return Profiles keyed by account ID. An account Steam returned nothing for is absent.
 */
suspend fun SteamPowered.getPlayerSummariesByAccountId(accountIds: Collection<Long>): Map<Long, PlayerSummary> =
    accountIds
        .distinct()
        .filter { it != SteamId.ANONYMOUS_ACCOUNT_ID }
        .chunked(MAX_STEAM_IDS_PER_REQUEST)
        .flatMap { chunk ->
            val steamIds = chunk.joinToString(",") { SteamId.toSteamId64(it).toString() }
            getPlayerSummaries(steamIds).response?.players.orEmpty()
        }
        .mapNotNull { summary -> summary.steamId?.let { SteamId.toAccountId(it) to summary } }
        .toMap()
