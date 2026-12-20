package io.github.yesitskev.ksteampowered

/**
 * Converts between the 32-bit account IDs Dota 2 matches carry and the 64-bit Steam IDs the rest of the API speaks.
 *
 * The two differ by a constant: a Steam ID is the account ID plus [BASE].
 */
object SteamId {

    /** The 64-bit Steam ID of account `0`, which every individual account's Steam ID is offset from. */
    const val BASE: Long = 76_561_197_960_265_728L

    /** Account ID a match carries for a player whose match history is private. It belongs to nobody. */
    const val ANONYMOUS_ACCOUNT_ID: Long = 4_294_967_295L

    /**
     * Converts an account ID to a Steam ID.
     *
     * @param accountId 32-bit account ID.
     * @return The 64-bit Steam ID of the same account.
     */
    fun toSteamId64(accountId: Long): Long = accountId + BASE

    /**
     * Converts a Steam ID to an account ID.
     *
     * @param steamId64 64-bit Steam ID of an individual account.
     * @return The 32-bit account ID of the same account.
     */
    fun toAccountId(steamId64: Long): Long = steamId64 - BASE
}
