package io.github.yesitskev.ksteampowered.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Returned by the `GET /ISteamNews/GetNewsForApp/v2` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getNewsForApp
 */
@Serializable
data class NewsForAppResponse(
    /** The news. */
    @SerialName("appnews") val appNews: AppNews? = null,
)

/**
 * The news posted about a game.
 *
 * Nested payload of [NewsForAppResponse].
 */
@Serializable
data class AppNews(
    /** App ID. */
    @SerialName("appid") val appId: Long? = null,
    /** The posts, newest first. */
    @SerialName("newsitems") val newsItems: List<NewsItem>? = null,
    /** Number of posts there are in all, not only those returned. */
    @SerialName("count") val count: Int? = null,
)

/**
 * One news post.
 *
 * Nested payload of [AppNews].
 */
@Serializable
data class NewsItem(
    /** ID of the post. */
    @SerialName("gid") val gid: String? = null,
    /** Title. */
    @SerialName("title") val title: String? = null,
    /** URL of the post. */
    @SerialName("url") val url: String? = null,
    /** Whether the post is hosted outside Steam. */
    @SerialName("is_external_url") val isExternalUrl: Boolean? = null,
    /** Author, blank where none is given. */
    @SerialName("author") val author: String? = null,
    /** Text of the post, in BBCode or HTML depending on the feed. */
    @SerialName("contents") val contents: String? = null,
    /** Display name of the feed. */
    @SerialName("feedlabel") val feedLabel: String? = null,
    /** Name of the feed, as the `feeds` filter takes it. */
    @SerialName("feedname") val feedName: String? = null,
    /** 1 for a Steam Community announcement, 0 for an outside feed. */
    @SerialName("feed_type") val feedType: Int? = null,
    /** Unix time the post was made. */
    @SerialName("date") val date: Long? = null,
    /** App ID. */
    @SerialName("appid") val appId: Long? = null,
    /** Tags on the post, such as `patchnotes`. */
    @SerialName("tags") val tags: List<String>? = null,
)
