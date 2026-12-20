package io.github.yesitskev.ksteampowered.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Returned by the `GET /IDOTA2Match_570/GetMatchHistoryBySequenceNum/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getMatchHistoryBySequenceNum
 */
@Serializable
data class MatchHistoryBySequenceNumResponse(
    /** The page of matches, and whether the call succeeded. */
    @SerialName("result") val result: MatchHistoryBySequenceNumResult? = null,
)

/**
 * A page of matches, and whether the call succeeded.
 *
 * Nested payload of [MatchHistoryBySequenceNumResponse].
 */
@Serializable
data class MatchHistoryBySequenceNumResult(
    /** 1 where the call succeeded. Anything else is a failure, despite the HTTP 200. */
    @SerialName("status") val status: Int? = null,
    /** What went wrong, where something did. */
    @SerialName("statusDetail") val statusDetail: String? = null,
    /** The matches, in ascending sequence number. */
    @SerialName("matches") val matches: List<Match>? = null,
)

/**
 * A finished match, with how it went.
 *
 * Nested payload of [MatchHistoryBySequenceNumResult].
 */
@Serializable
data class Match(
    /** Match ID. */
    @SerialName("match_id") val matchId: Long? = null,
    /** Position of the match in the order they were recorded. */
    @SerialName("match_seq_num") val matchSeqNum: Long? = null,
    /** Whether Radiant won. */
    @SerialName("radiant_win") val radiantWin: Boolean? = null,
    /** Unix time the match started. */
    @SerialName("start_time") val startTime: Long? = null,
    /** Length of the match in seconds. */
    @SerialName("duration") val duration: Int? = null,
    /** Length of the stage before the horn, in seconds. */
    @SerialName("pre_game_duration") val preGameDuration: Int? = null,
    /** Seconds into the match that first blood was drawn. */
    @SerialName("first_blood_time") val firstBloodTime: Int? = null,
    /** Server cluster the match was played on, which identifies the region. */
    @SerialName("cluster") val cluster: Int? = null,
    /** Game mode ID. Turbo is 23. */
    @SerialName("game_mode") val gameMode: Int? = null,
    /** Lobby type ID. */
    @SerialName("lobby_type") val lobbyType: Int? = null,
    /** League the match belongs to, or 0 for public matchmaking. */
    @SerialName("leagueid") val leagueId: Long? = null,
    /** Number of human players. */
    @SerialName("human_players") val humanPlayers: Int? = null,
    /** Kills Radiant made. */
    @SerialName("radiant_score") val radiantScore: Int? = null,
    /** Kills Dire made. */
    @SerialName("dire_score") val direScore: Int? = null,
    /** Bitmask of the Radiant towers left standing. */
    @SerialName("tower_status_radiant") val towerStatusRadiant: Int? = null,
    /** Bitmask of the Dire towers left standing. */
    @SerialName("tower_status_dire") val towerStatusDire: Int? = null,
    /** Bitmask of the Radiant barracks left standing. */
    @SerialName("barracks_status_radiant") val barracksStatusRadiant: Int? = null,
    /** Bitmask of the Dire barracks left standing. */
    @SerialName("barracks_status_dire") val barracksStatusDire: Int? = null,
    /** Match flags. Valve does not document their meaning. */
    @SerialName("flags") val flags: Int? = null,
    /** Engine the match was played on. Source 2 is 1. */
    @SerialName("engine") val engine: Int? = null,
    /** Team ID of Radiant, in a match between teams. */
    @SerialName("radiant_team_id") val radiantTeamId: Long? = null,
    /** Team name of Radiant, in a match between teams. */
    @SerialName("radiant_name") val radiantName: String? = null,
    /** Logo ID of Radiant, in a match between teams. */
    @SerialName("radiant_logo") val radiantLogo: Long? = null,
    /** 1 where every Radiant player belonged to the team. */
    @SerialName("radiant_team_complete") val radiantTeamComplete: Int? = null,
    /** 32-bit account ID of the Radiant captain. */
    @SerialName("radiant_captain") val radiantCaptain: Long? = null,
    /** Team ID of Dire, in a match between teams. */
    @SerialName("dire_team_id") val direTeamId: Long? = null,
    /** Team name of Dire, in a match between teams. */
    @SerialName("dire_name") val direName: String? = null,
    /** Logo ID of Dire, in a match between teams. */
    @SerialName("dire_logo") val direLogo: Long? = null,
    /** 1 where every Dire player belonged to the team. */
    @SerialName("dire_team_complete") val direTeamComplete: Int? = null,
    /** 32-bit account ID of the Dire captain. */
    @SerialName("dire_captain") val direCaptain: Long? = null,
    /** The players. */
    @SerialName("players") val players: List<MatchPlayer>? = null,
    /** The draft, in modes that have one. */
    @SerialName("picks_bans") val picksBans: List<MatchPickBan>? = null,
)

/**
 * How one player did in a match.
 *
 * Nested payload of [Match].
 */
@Serializable
data class MatchPlayer(
    /** 32-bit account ID, or [io.github.yesitskev.ksteampowered.SteamId.ANONYMOUS_ACCOUNT_ID] where it is private. */
    @SerialName("account_id") val accountId: Long? = null,
    /** Slot: 0 to 4 for Radiant, 128 to 132 for Dire. */
    @SerialName("player_slot") val playerSlot: Int? = null,
    /** Team: 0 for Radiant, 1 for Dire. */
    @SerialName("team_number") val teamNumber: Int? = null,
    /** Position within the team, from 0 to 4. */
    @SerialName("team_slot") val teamSlot: Int? = null,
    /** ID of the hero played. */
    @SerialName("hero_id") val heroId: Int? = null,
    /** Facet of the hero played. */
    @SerialName("hero_variant") val heroVariant: Int? = null,
    /** Item ID in the first inventory slot. */
    @SerialName("item_0") val item0: Int? = null,
    /** Item ID in the second inventory slot. */
    @SerialName("item_1") val item1: Int? = null,
    /** Item ID in the third inventory slot. */
    @SerialName("item_2") val item2: Int? = null,
    /** Item ID in the fourth inventory slot. */
    @SerialName("item_3") val item3: Int? = null,
    /** Item ID in the fifth inventory slot. */
    @SerialName("item_4") val item4: Int? = null,
    /** Item ID in the sixth inventory slot. */
    @SerialName("item_5") val item5: Int? = null,
    /** Item ID in the first backpack slot. */
    @SerialName("backpack_0") val backpack0: Int? = null,
    /** Item ID in the second backpack slot. */
    @SerialName("backpack_1") val backpack1: Int? = null,
    /** Item ID in the third backpack slot. */
    @SerialName("backpack_2") val backpack2: Int? = null,
    /** Item ID in the neutral item slot. */
    @SerialName("item_neutral") val itemNeutral: Int? = null,
    /** Item ID of the neutral item's enchantment. */
    @SerialName("item_neutral2") val itemNeutral2: Int? = null,
    /** Number of kills. */
    @SerialName("kills") val kills: Int? = null,
    /** Number of deaths. */
    @SerialName("deaths") val deaths: Int? = null,
    /** Number of assists. */
    @SerialName("assists") val assists: Int? = null,
    /** Whether, and how, the player left the match. 0 is someone who stayed. */
    @SerialName("leaver_status") val leaverStatus: Int? = null,
    /** Number of last hits. */
    @SerialName("last_hits") val lastHits: Int? = null,
    /** Number of denies. */
    @SerialName("denies") val denies: Int? = null,
    /** Gold earned per minute. */
    @SerialName("gold_per_min") val goldPerMin: Int? = null,
    /** Experience earned per minute. */
    @SerialName("xp_per_min") val xpPerMin: Int? = null,
    /** Level reached. */
    @SerialName("level") val level: Int? = null,
    /**
     * Net worth when the match ended.
     *
     * Valve sends this as an unsigned 32-bit number, so a negative net worth wraps around to about four billion. Treat
     * a value beyond [Int.MAX_VALUE] as unknown.
     */
    @SerialName("net_worth") val netWorth: Long? = null,
    /** 1 where the player had the Aghanim's Scepter upgrade. */
    @SerialName("aghanims_scepter") val aghanimsScepter: Int? = null,
    /** 1 where the player had the Aghanim's Shard upgrade. */
    @SerialName("aghanims_shard") val aghanimsShard: Int? = null,
    /** 1 where the player had consumed a Moon Shard. */
    @SerialName("moonshard") val moonshard: Int? = null,
    /** Damage dealt to heroes. */
    @SerialName("hero_damage") val heroDamage: Long? = null,
    /** Damage dealt to towers. */
    @SerialName("tower_damage") val towerDamage: Long? = null,
    /** Healing done to heroes. */
    @SerialName("hero_healing") val heroHealing: Long? = null,
    /** Gold held when the match ended. */
    @SerialName("gold") val gold: Long? = null,
    /** Gold spent over the match. */
    @SerialName("gold_spent") val goldSpent: Long? = null,
    /** Damage dealt to heroes, as the scoreboard scales it. */
    @SerialName("scaled_hero_damage") val scaledHeroDamage: Long? = null,
    /** Damage dealt to towers, as the scoreboard scales it. */
    @SerialName("scaled_tower_damage") val scaledTowerDamage: Long? = null,
    /** Healing done to heroes, as the scoreboard scales it. */
    @SerialName("scaled_hero_healing") val scaledHeroHealing: Long? = null,
    /** Abilities in the order they were levelled. */
    @SerialName("ability_upgrades") val abilityUpgrades: List<MatchPlayerAbilityUpgrade>? = null,
    /** Units with an inventory of their own that the player controlled, such as Lone Druid's bear. */
    @SerialName("additional_units") val additionalUnits: List<MatchPlayerAdditionalUnit>? = null,
    /** How the player did in a custom or event game, absent from any other. */
    @SerialName("custom_game") val customGame: MatchPlayerCustomGame? = null,
)

/**
 * One point put into an ability.
 *
 * Nested payload of [MatchPlayer].
 */
@Serializable
data class MatchPlayerAbilityUpgrade(
    /** Ability ID. */
    @SerialName("ability") val ability: Int? = null,
    /** Seconds into the match the point was spent. */
    @SerialName("time") val time: Int? = null,
    /** Hero level the point was spent at. */
    @SerialName("level") val level: Int? = null,
)

/**
 * What a unit with an inventory of its own was carrying.
 *
 * Nested payload of [MatchPlayer].
 */
@Serializable
data class MatchPlayerAdditionalUnit(
    /** Name of the unit, such as `spirit_bear`. Steam often leaves it blank. */
    @SerialName("unitname") val unitName: String? = null,
    /** Item ID in the first inventory slot. */
    @SerialName("item_0") val item0: Int? = null,
    /** Item ID in the second inventory slot. */
    @SerialName("item_1") val item1: Int? = null,
    /** Item ID in the third inventory slot. */
    @SerialName("item_2") val item2: Int? = null,
    /** Item ID in the fourth inventory slot. */
    @SerialName("item_3") val item3: Int? = null,
    /** Item ID in the fifth inventory slot. */
    @SerialName("item_4") val item4: Int? = null,
    /** Item ID in the sixth inventory slot. */
    @SerialName("item_5") val item5: Int? = null,
    /** Item ID in the first backpack slot. */
    @SerialName("backpack_0") val backpack0: Int? = null,
    /** Item ID in the second backpack slot. */
    @SerialName("backpack_1") val backpack1: Int? = null,
    /** Item ID in the third backpack slot. */
    @SerialName("backpack_2") val backpack2: Int? = null,
    /** Item ID in the neutral item slot. */
    @SerialName("item_neutral") val itemNeutral: Int? = null,
    /** Item ID of the neutral item's enchantment. */
    @SerialName("item_neutral2") val itemNeutral2: Int? = null,
)

/**
 * How a player did in a custom or event game.
 *
 * Nested payload of [MatchPlayer].
 */
@Serializable
data class MatchPlayerCustomGame(
    /** Team the player was on, as the custom game numbers them, which is not how [MatchPlayer.teamNumber] does. */
    @SerialName("team") val team: Int? = null,
    /** Whether the player won. */
    @SerialName("winner") val winner: Boolean? = null,
)

/**
 * One pick or ban of a draft.
 *
 * Nested payload of [Match].
 */
@Serializable
data class MatchPickBan(
    /** Whether this was a pick rather than a ban. */
    @SerialName("is_pick") val isPick: Boolean? = null,
    /** ID of the hero picked or banned. */
    @SerialName("hero_id") val heroId: Int? = null,
    /** Team that made it: 0 for Radiant, 1 for Dire. */
    @SerialName("team") val team: Int? = null,
    /** Position in the draft, from 0. */
    @SerialName("order") val order: Int? = null,
)

/**
 * Returned by the `GET /IDOTA2Match_570/GetMatchHistory/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getMatchHistory
 */
@Serializable
data class MatchHistoryResponse(
    /** The page of matches, and whether the call succeeded. */
    @SerialName("result") val result: MatchHistoryResult? = null,
)

/**
 * A page of match history, and whether the call succeeded.
 *
 * Nested payload of [MatchHistoryResponse].
 */
@Serializable
data class MatchHistoryResult(
    /** 1 where the call succeeded, 15 where the player's match history is private. */
    @SerialName("status") val status: Int? = null,
    /** What went wrong, where something did. */
    @SerialName("statusDetail") val statusDetail: String? = null,
    /** Number of matches on this page. */
    @SerialName("num_results") val numResults: Int? = null,
    /** Number of matches the filters found. */
    @SerialName("total_results") val totalResults: Int? = null,
    /** Number of matches left after this page. */
    @SerialName("results_remaining") val resultsRemaining: Int? = null,
    /** The matches, newest first. */
    @SerialName("matches") val matches: List<MatchHistoryMatch>? = null,
)

/**
 * Who played in a match, without how it went.
 *
 * Nested payload of [MatchHistoryResult].
 */
@Serializable
data class MatchHistoryMatch(
    /** Match ID. */
    @SerialName("match_id") val matchId: Long? = null,
    /** Position of the match in the order they were recorded. */
    @SerialName("match_seq_num") val matchSeqNum: Long? = null,
    /** Unix time the match started. */
    @SerialName("start_time") val startTime: Long? = null,
    /** Lobby type ID. */
    @SerialName("lobby_type") val lobbyType: Int? = null,
    /** Team ID of Radiant, or 0. */
    @SerialName("radiant_team_id") val radiantTeamId: Long? = null,
    /** Team ID of Dire, or 0. */
    @SerialName("dire_team_id") val direTeamId: Long? = null,
    /** The players. */
    @SerialName("players") val players: List<MatchHistoryPlayer>? = null,
)

/**
 * One player of a match in the match history.
 *
 * Nested payload of [MatchHistoryMatch].
 */
@Serializable
data class MatchHistoryPlayer(
    /** 32-bit account ID, or [io.github.yesitskev.ksteampowered.SteamId.ANONYMOUS_ACCOUNT_ID] where it is private. */
    @SerialName("account_id") val accountId: Long? = null,
    /** Slot: 0 to 4 for Radiant, 128 to 132 for Dire. */
    @SerialName("player_slot") val playerSlot: Int? = null,
    /** Team: 0 for Radiant, 1 for Dire. */
    @SerialName("team_number") val teamNumber: Int? = null,
    /** Position within the team, from 0 to 4. */
    @SerialName("team_slot") val teamSlot: Int? = null,
    /** ID of the hero played. */
    @SerialName("hero_id") val heroId: Int? = null,
    /** Facet of the hero played. */
    @SerialName("hero_variant") val heroVariant: Int? = null,
)
