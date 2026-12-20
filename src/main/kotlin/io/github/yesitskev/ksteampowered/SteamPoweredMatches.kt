package io.github.yesitskev.ksteampowered

import io.github.yesitskev.ksteampowered.model.Match

/** Status the Dota 2 endpoints carry in the body of a call that succeeded. */
private const val RESULT_SUCCESS = 1

/**
 * Fetches one page of every public match, checking the status Steam puts in the body.
 *
 * The page holds matches of every game mode and region in ascending sequence number, because the endpoint filters
 * nothing. Stream them by asking next for one past the last sequence number returned:
 *
 * ```kotlin
 * var next = startSeqNum
 * while (true) {
 *     val page = steamPowered.getMatchesFrom(next)
 *     next = page.mapNotNull { it.matchSeqNum }.maxOrNull()?.plus(1) ?: break
 * }
 * ```
 *
 * @param startAtMatchSeqNum Sequence number to start at, itself included.
 * @param matchesRequested How many matches to ask for. Steam returns at most 100.
 * @return The matches, or an empty list where there are none yet.
 * @throws SteamPoweredResultException Where the body says the call failed.
 */
suspend fun SteamPowered.getMatchesFrom(startAtMatchSeqNum: Long, matchesRequested: Int = 100): List<Match> {
    val result =
        getMatchHistoryBySequenceNum(
            startAtMatchSeqNum = startAtMatchSeqNum,
            matchesRequested = matchesRequested,
        ).result

    if (result?.status != RESULT_SUCCESS) {
        throw SteamPoweredResultException(status = result?.status, detail = result?.statusDetail)
    }

    return result.matches.orEmpty()
}
