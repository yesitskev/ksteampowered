package io.github.yesitskev.ksteampowered

import io.github.yesitskev.ksteampowered.model.CurrentPlayersResponse
import io.github.yesitskev.ksteampowered.model.FriendListResponse
import io.github.yesitskev.ksteampowered.model.GlobalAchievementPercentagesResponse
import io.github.yesitskev.ksteampowered.model.MatchHistoryBySequenceNumResponse
import io.github.yesitskev.ksteampowered.model.MatchHistoryResponse
import io.github.yesitskev.ksteampowered.model.NewsForAppResponse
import io.github.yesitskev.ksteampowered.model.OwnedGamesResponse
import io.github.yesitskev.ksteampowered.model.PlayerBansResponse
import io.github.yesitskev.ksteampowered.model.PlayerSummariesResponse
import io.github.yesitskev.ksteampowered.model.RecentlyPlayedGamesResponse
import io.github.yesitskev.ksteampowered.model.ServerInfoResponse
import io.github.yesitskev.ksteampowered.model.SteamLevelResponse
import io.github.yesitskev.ksteampowered.model.SupportedApiListResponse
import io.github.yesitskev.ksteampowered.model.VanityUrlResponse
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * Retrofit service definition for the [Steam Web API](https://steamcommunity.com/dev).
 *
 * Each function maps to a single endpoint and suspends until the response has been deserialised into the matching
 * model from [io.github.yesitskev.ksteampowered.model]. Build it with [SteamPoweredClient], which puts the API key on
 * each request and holds it to the rate limits.
 *
 * Every model property is nullable because the API omits fields it has no data for, and nullable query parameters are
 * left out of the request when they keep their `null` default.
 *
 * Steam IDs are the 64-bit kind except where a parameter is called `accountId`; [SteamId] converts between the two.
 * Endpoints marked as needing an [API key](https://steamcommunity.com/dev/apikey) answer an HTTP 400, 401 or 403
 * without one, which surfaces as a [retrofit2.HttpException].
 */
interface SteamPowered {

    /**
     * Every public Dota 2 match, in the order they were recorded. Needs an API key.
     *
     * `GET /IDOTA2Match_570/GetMatchHistoryBySequenceNum/v1`
     *
     * Nothing is filtered on the server: the matches of every game mode and region are returned, so filter them
     * yourself. A failure is reported in the body, which [getMatchesFrom] checks for you.
     *
     * @param startAtMatchSeqNum Match sequence number to start at, itself included.
     * @param matchesRequested Number of matches to return, at most 100.
     * @return A page of matches in ascending sequence number.
     */
    @GET("IDOTA2Match_570/GetMatchHistoryBySequenceNum/v1/")
    suspend fun getMatchHistoryBySequenceNum(
        @Query("start_at_match_seq_num") startAtMatchSeqNum: Long? = null,
        @Query("matches_requested") matchesRequested: Int? = null,
    ): MatchHistoryBySequenceNumResponse

    /**
     * Recent Dota 2 matches, filtered, with who played in them but not how it went. Needs an API key.
     *
     * `GET /IDOTA2Match_570/GetMatchHistory/v1`
     *
     * @param heroId Hero that must have been played.
     * @param gameMode Game mode ID.
     * @param skill Skill bracket: 0 any, 1 normal, 2 high, 3 very high.
     * @param minPlayers Fewest human players a match may have had.
     * @param accountId 32-bit account ID of a player who must have taken part.
     * @param leagueId League the matches belong to.
     * @param startAtMatchId Match ID to page back from, itself included.
     * @param matchesRequested Number of matches to return, at most 100.
     * @return A page of matches, newest first.
     */
    @GET("IDOTA2Match_570/GetMatchHistory/v1/")
    suspend fun getMatchHistory(
        @Query("hero_id") heroId: Int? = null,
        @Query("game_mode") gameMode: Int? = null,
        @Query("skill") skill: Int? = null,
        @Query("min_players") minPlayers: Int? = null,
        @Query("account_id") accountId: Long? = null,
        @Query("league_id") leagueId: Long? = null,
        @Query("start_at_match_id") startAtMatchId: Long? = null,
        @Query("matches_requested") matchesRequested: Int? = null,
    ): MatchHistoryResponse

    /**
     * Profiles of up to 100 players. Needs an API key.
     *
     * `GET /ISteamUser/GetPlayerSummaries/v2`
     *
     * An account Steam has no profile for is left out, so fewer players can come back than were asked for, in any
     * order. [getPlayerSummariesByAccountId] takes any number of 32-bit account IDs instead.
     *
     * @param steamIds Comma-separated 64-bit Steam IDs, at most [MAX_STEAM_IDS_PER_REQUEST].
     * @return The profiles.
     */
    @GET("ISteamUser/GetPlayerSummaries/v2/")
    suspend fun getPlayerSummaries(@Query("steamids") steamIds: String): PlayerSummariesResponse

    /**
     * VAC, game and community bans of up to 100 players. Needs an API key.
     *
     * `GET /ISteamUser/GetPlayerBans/v1`
     *
     * @param steamIds Comma-separated 64-bit Steam IDs, at most [MAX_STEAM_IDS_PER_REQUEST].
     * @return The ban record of each player.
     */
    @GET("ISteamUser/GetPlayerBans/v1/")
    suspend fun getPlayerBans(@Query("steamids") steamIds: String): PlayerBansResponse

    /**
     * A player's friends. Needs an API key, and answers an HTTP 401 where the friend list is private.
     *
     * `GET /ISteamUser/GetFriendList/v1`
     *
     * @param steamId 64-bit Steam ID.
     * @param relationship Relationship to filter by, `all` or `friend`.
     * @return The friend list.
     */
    @GET("ISteamUser/GetFriendList/v1/")
    suspend fun getFriendList(
        @Query("steamid") steamId: Long,
        @Query("relationship") relationship: String? = null,
    ): FriendListResponse

    /**
     * The Steam ID behind a custom profile URL. Needs an API key.
     *
     * `GET /ISteamUser/ResolveVanityURL/v1`
     *
     * @param vanityUrl Last segment of the custom URL: `name` in `https://steamcommunity.com/id/name`.
     * @param urlType Kind of URL: 1 an individual profile, which is the default, 2 a group, 3 an official game group.
     * @return The Steam ID, or a `success` other than `1` where nothing matched.
     */
    @GET("ISteamUser/ResolveVanityURL/v1/")
    suspend fun resolveVanityUrl(
        @Query("vanityurl") vanityUrl: String,
        @Query("url_type") urlType: Int? = null,
    ): VanityUrlResponse

    /**
     * The games a player owns. Needs an API key, and returns nothing where the player's game details are private.
     *
     * `GET /IPlayerService/GetOwnedGames/v1`
     *
     * @param steamId 64-bit Steam ID.
     * @param includeAppInfo Whether to include the name and icon of each game.
     * @param includePlayedFreeGames Whether to include free games the player has played, such as Dota 2.
     * @return The games, with how long each has been played.
     */
    @GET("IPlayerService/GetOwnedGames/v1/")
    suspend fun getOwnedGames(
        @Query("steamid") steamId: Long,
        @Query("include_appinfo") includeAppInfo: Boolean? = null,
        @Query("include_played_free_games") includePlayedFreeGames: Boolean? = null,
    ): OwnedGamesResponse

    /**
     * The games a player has played in the last two weeks. Needs an API key.
     *
     * `GET /IPlayerService/GetRecentlyPlayedGames/v1`
     *
     * @param steamId 64-bit Steam ID.
     * @param count Number of games to return, or all of them where left out.
     * @return The games, with how long each has been played.
     */
    @GET("IPlayerService/GetRecentlyPlayedGames/v1/")
    suspend fun getRecentlyPlayedGames(
        @Query("steamid") steamId: Long,
        @Query("count") count: Int? = null,
    ): RecentlyPlayedGamesResponse

    /**
     * A player's Steam level. Needs an API key.
     *
     * `GET /IPlayerService/GetSteamLevel/v1`
     *
     * @param steamId 64-bit Steam ID.
     * @return The level.
     */
    @GET("IPlayerService/GetSteamLevel/v1/")
    suspend fun getSteamLevel(@Query("steamid") steamId: Long): SteamLevelResponse

    /**
     * How many people are playing a game right now. Answers an HTTP 404 for an unknown app.
     *
     * `GET /ISteamUserStats/GetNumberOfCurrentPlayers/v1`
     *
     * @param appId App ID. Dota 2 is 570.
     * @return The player count.
     */
    @GET("ISteamUserStats/GetNumberOfCurrentPlayers/v1/")
    suspend fun getNumberOfCurrentPlayers(@Query("appid") appId: Long): CurrentPlayersResponse

    /**
     * How much of a game's player base has unlocked each of its achievements.
     *
     * `GET /ISteamUserStats/GetGlobalAchievementPercentagesForApp/v2`
     *
     * @param gameId App ID of the game.
     * @return The percentage for each achievement.
     */
    @GET("ISteamUserStats/GetGlobalAchievementPercentagesForApp/v2/")
    suspend fun getGlobalAchievementPercentages(@Query("gameid") gameId: Long): GlobalAchievementPercentagesResponse

    /**
     * News posted about a game.
     *
     * `GET /ISteamNews/GetNewsForApp/v2`
     *
     * @param appId App ID. Dota 2 is 570.
     * @param maxLength Longest the contents of a post may be before they are cut to a blurb. `0` returns them whole.
     * @param endDate Unix time that posts must be older than.
     * @param count Number of posts to return. Steam defaults to 20.
     * @param feeds Comma-separated feed names to return posts from.
     * @param tags Comma-separated tags to filter by, such as `patchnotes`.
     * @return The posts, newest first.
     */
    @GET("ISteamNews/GetNewsForApp/v2/")
    suspend fun getNewsForApp(
        @Query("appid") appId: Long,
        @Query("maxlength") maxLength: Int? = null,
        @Query("enddate") endDate: Long? = null,
        @Query("count") count: Int? = null,
        @Query("feeds") feeds: String? = null,
        @Query("tags") tags: String? = null,
    ): NewsForAppResponse

    /**
     * The time on Steam's servers, which makes a cheap check that the API is up.
     *
     * `GET /ISteamWebAPIUtil/GetServerInfo/v1`
     *
     * @return The server time.
     */
    @GET("ISteamWebAPIUtil/GetServerInfo/v1/")
    suspend fun getServerInfo(): ServerInfoResponse

    /**
     * Every endpoint the API offers: the public ones without an API key, and the ones the key unlocks as well with one.
     *
     * `GET /ISteamWebAPIUtil/GetSupportedAPIList/v1`
     *
     * @return The interfaces, with their methods and parameters.
     */
    @GET("ISteamWebAPIUtil/GetSupportedAPIList/v1/")
    suspend fun getSupportedApiList(): SupportedApiListResponse
}
