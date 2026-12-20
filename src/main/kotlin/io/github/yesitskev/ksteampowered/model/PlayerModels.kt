package io.github.yesitskev.ksteampowered.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Returned by the `GET /ISteamUser/GetPlayerSummaries/v2` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getPlayerSummaries
 */
@Serializable
data class PlayerSummariesResponse(
    /** The profiles. */
    @SerialName("response") val response: PlayerSummariesResult? = null,
)

/**
 * The profiles that were found.
 *
 * Nested payload of [PlayerSummariesResponse].
 */
@Serializable
data class PlayerSummariesResult(
    /** The profiles, in no particular order. */
    @SerialName("players") val players: List<PlayerSummary>? = null,
)

/**
 * A player's profile. A private one carries little beyond the name and avatar.
 *
 * Nested payload of [PlayerSummariesResult].
 */
@Serializable
data class PlayerSummary(
    /** 64-bit Steam ID. */
    @SerialName("steamid") val steamId: Long? = null,
    /** Display name. */
    @SerialName("personaname") val personaName: String? = null,
    /** URL of the Steam Community profile. */
    @SerialName("profileurl") val profileUrl: String? = null,
    /** URL of the 32x32 avatar. */
    @SerialName("avatar") val avatar: String? = null,
    /** URL of the 64x64 avatar. */
    @SerialName("avatarmedium") val avatarMedium: String? = null,
    /** URL of the 184x184 avatar. */
    @SerialName("avatarfull") val avatarFull: String? = null,
    /** Hash the avatar URLs are built from. */
    @SerialName("avatarhash") val avatarHash: String? = null,
    /** 3 where the profile is public, 1 where it is not visible to you. */
    @SerialName("communityvisibilitystate") val communityVisibilityState: Int? = null,
    /** 1 where the player has set up a community profile. */
    @SerialName("profilestate") val profileState: Int? = null,
    /** 1 where the profile accepts public comments. */
    @SerialName("commentpermission") val commentPermission: Int? = null,
    /** 0 offline, 1 online, 2 busy, 3 away, 4 snooze, 5 looking to trade, 6 looking to play. */
    @SerialName("personastate") val personaState: Int? = null,
    /** Bitmask describing the state further, such as the kind of device in use. */
    @SerialName("personastateflags") val personaStateFlags: Int? = null,
    /** Unix time the player was last online. */
    @SerialName("lastlogoff") val lastLogoff: Long? = null,
    /** Real name, where the player has given one. */
    @SerialName("realname") val realName: String? = null,
    /** 64-bit ID of the player's primary group. */
    @SerialName("primaryclanid") val primaryClanId: Long? = null,
    /** Unix time the account was created. */
    @SerialName("timecreated") val timeCreated: Long? = null,
    /** ID of the game being played now. */
    @SerialName("gameid") val gameId: String? = null,
    /** Name of the game being played now. */
    @SerialName("gameextrainfo") val gameExtraInfo: String? = null,
    /** Address of the game server being played on now. */
    @SerialName("gameserverip") val gameServerIp: String? = null,
    /** Two letter code of the country on the profile. */
    @SerialName("loccountrycode") val locCountryCode: String? = null,
    /** Code of the state or region on the profile. */
    @SerialName("locstatecode") val locStateCode: String? = null,
    /** Steam's own ID of the city on the profile. */
    @SerialName("loccityid") val locCityId: Int? = null,
)

/**
 * Returned by the `GET /ISteamUser/GetPlayerBans/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getPlayerBans
 */
@Serializable
data class PlayerBansResponse(
    /** The ban record of each player. */
    @SerialName("players") val players: List<PlayerBans>? = null,
)

/**
 * The bans on one account.
 *
 * Nested payload of [PlayerBansResponse].
 */
@Serializable
data class PlayerBans(
    /** 64-bit Steam ID. */
    @SerialName("SteamId") val steamId: Long? = null,
    /** Whether the player is banned from the Steam Community. */
    @SerialName("CommunityBanned") val communityBanned: Boolean? = null,
    /** Whether the player has a VAC ban on record. */
    @SerialName("VACBanned") val vacBanned: Boolean? = null,
    /** Number of VAC bans on record. */
    @SerialName("NumberOfVACBans") val numberOfVacBans: Int? = null,
    /** Days since the last ban. */
    @SerialName("DaysSinceLastBan") val daysSinceLastBan: Int? = null,
    /** Number of bans from individual games. */
    @SerialName("NumberOfGameBans") val numberOfGameBans: Int? = null,
    /** Trading status: `none`, `probation` or `banned`. */
    @SerialName("EconomyBan") val economyBan: String? = null,
)

/**
 * Returned by the `GET /ISteamUser/GetFriendList/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getFriendList
 */
@Serializable
data class FriendListResponse(
    /** The friend list. */
    @SerialName("friendslist") val friendsList: FriendList? = null,
)

/**
 * A player's friend list.
 *
 * Nested payload of [FriendListResponse].
 */
@Serializable
data class FriendList(
    /** The friends. */
    @SerialName("friends") val friends: List<Friend>? = null,
)

/**
 * One friend of a player.
 *
 * Nested payload of [FriendList].
 */
@Serializable
data class Friend(
    /** 64-bit Steam ID of the friend. */
    @SerialName("steamid") val steamId: Long? = null,
    /** Relationship to the player, such as `friend`. */
    @SerialName("relationship") val relationship: String? = null,
    /** Unix time the two became friends. */
    @SerialName("friend_since") val friendSince: Long? = null,
)

/**
 * Returned by the `GET /ISteamUser/ResolveVanityURL/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.resolveVanityUrl
 */
@Serializable
data class VanityUrlResponse(
    /** What the URL resolved to. */
    @SerialName("response") val response: VanityUrl? = null,
)

/**
 * What a custom profile URL resolved to.
 *
 * Nested payload of [VanityUrlResponse].
 */
@Serializable
data class VanityUrl(
    /** 1 where the URL was resolved, 42 where nothing matched it. */
    @SerialName("success") val success: Int? = null,
    /** 64-bit Steam ID the URL belongs to. */
    @SerialName("steamid") val steamId: Long? = null,
    /** Why nothing was resolved, where nothing was. */
    @SerialName("message") val message: String? = null,
)

/**
 * Returned by the `GET /IPlayerService/GetSteamLevel/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getSteamLevel
 */
@Serializable
data class SteamLevelResponse(
    /** The player's level. */
    @SerialName("response") val response: SteamLevel? = null,
)

/**
 * A player's Steam level.
 *
 * Nested payload of [SteamLevelResponse].
 */
@Serializable
data class SteamLevel(
    /** Level, absent where the profile is private. */
    @SerialName("player_level") val playerLevel: Int? = null,
)
