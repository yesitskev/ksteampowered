package io.github.yesitskev.ksteampowered.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Returned by the `GET /IPlayerService/GetOwnedGames/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getOwnedGames
 */
@Serializable
data class OwnedGamesResponse(
    /** The games, empty where they are private. */
    @SerialName("response") val response: OwnedGames? = null,
)

/**
 * The games a player owns.
 *
 * Nested payload of [OwnedGamesResponse].
 */
@Serializable
data class OwnedGames(
    /** Number of games. */
    @SerialName("game_count") val gameCount: Int? = null,
    /** The games. */
    @SerialName("games") val games: List<PlayedGame>? = null,
)

/**
 * Returned by the `GET /IPlayerService/GetRecentlyPlayedGames/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getRecentlyPlayedGames
 */
@Serializable
data class RecentlyPlayedGamesResponse(
    /** The games, empty where they are private. */
    @SerialName("response") val response: RecentlyPlayedGames? = null,
)

/**
 * The games a player has played in the last two weeks.
 *
 * Nested payload of [RecentlyPlayedGamesResponse].
 */
@Serializable
data class RecentlyPlayedGames(
    /** Number of games played, including any beyond the count asked for. */
    @SerialName("total_count") val totalCount: Int? = null,
    /** The games. */
    @SerialName("games") val games: List<PlayedGame>? = null,
)

/**
 * One game, and how long a player has spent in it.
 *
 * Shared by [OwnedGames] and [RecentlyPlayedGames].
 */
@Serializable
data class PlayedGame(
    /** App ID. */
    @SerialName("appid") val appId: Long? = null,
    /** Name of the game. */
    @SerialName("name") val name: String? = null,
    /** Hash the icon URL is built from. */
    @SerialName("img_icon_url") val imgIconUrl: String? = null,
    /** Minutes played in the last two weeks, absent where there were none. */
    @SerialName("playtime_2weeks") val playtimeTwoWeeks: Int? = null,
    /** Minutes played in total. */
    @SerialName("playtime_forever") val playtimeForever: Int? = null,
    /** Minutes played on Windows. */
    @SerialName("playtime_windows_forever") val playtimeWindowsForever: Int? = null,
    /** Minutes played on macOS. */
    @SerialName("playtime_mac_forever") val playtimeMacForever: Int? = null,
    /** Minutes played on Linux. */
    @SerialName("playtime_linux_forever") val playtimeLinuxForever: Int? = null,
    /** Minutes played on Steam Deck. */
    @SerialName("playtime_deck_forever") val playtimeDeckForever: Int? = null,
    /** Minutes played offline. */
    @SerialName("playtime_disconnected") val playtimeDisconnected: Int? = null,
    /** Unix time the game was last played. */
    @SerialName("rtime_last_played") val rtimeLastPlayed: Long? = null,
    /** Whether the game has stats or achievements to show. */
    @SerialName("has_community_visible_stats") val hasCommunityVisibleStats: Boolean? = null,
    /** IDs of the content warnings on the game. */
    @SerialName("content_descriptorids") val contentDescriptorIds: List<Int>? = null,
)

/**
 * Returned by the `GET /ISteamUserStats/GetNumberOfCurrentPlayers/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getNumberOfCurrentPlayers
 */
@Serializable
data class CurrentPlayersResponse(
    /** The player count. */
    @SerialName("response") val response: CurrentPlayers? = null,
)

/**
 * How many people are playing a game.
 *
 * Nested payload of [CurrentPlayersResponse].
 */
@Serializable
data class CurrentPlayers(
    /** Number of players. */
    @SerialName("player_count") val playerCount: Long? = null,
    /** 1 where the count was found, 42 for an unknown app. */
    @SerialName("result") val result: Int? = null,
)

/**
 * Returned by the `GET /ISteamUserStats/GetGlobalAchievementPercentagesForApp/v2` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getGlobalAchievementPercentages
 */
@Serializable
data class GlobalAchievementPercentagesResponse(
    /** The percentages. */
    @SerialName("achievementpercentages") val achievementPercentages: GlobalAchievementPercentages? = null,
)

/**
 * How much of the player base has each achievement.
 *
 * Nested payload of [GlobalAchievementPercentagesResponse].
 */
@Serializable
data class GlobalAchievementPercentages(
    /** The achievements, most common first. */
    @SerialName("achievements") val achievements: List<GlobalAchievementPercentage>? = null,
)

/**
 * How much of the player base has one achievement.
 *
 * Nested payload of [GlobalAchievementPercentages].
 */
@Serializable
data class GlobalAchievementPercentage(
    /** API name of the achievement. */
    @SerialName("name") val name: String? = null,
    /** Share of players who have unlocked it, from 0 to 100. */
    @SerialName("percent") val percent: Double? = null,
)
