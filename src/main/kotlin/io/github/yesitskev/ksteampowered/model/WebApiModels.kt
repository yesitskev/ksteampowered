package io.github.yesitskev.ksteampowered.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Returned by the `GET /ISteamWebAPIUtil/GetServerInfo/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getServerInfo
 */
@Serializable
data class ServerInfoResponse(
    /** Unix time on the server. */
    @SerialName("servertime") val serverTime: Long? = null,
    /** The same time written out, in the server's own zone. */
    @SerialName("servertimestring") val serverTimeString: String? = null,
)

/**
 * Returned by the `GET /ISteamWebAPIUtil/GetSupportedAPIList/v1` endpoint.
 *
 * @see io.github.yesitskev.ksteampowered.SteamPowered.getSupportedApiList
 */
@Serializable
data class SupportedApiListResponse(
    /** The endpoints. */
    @SerialName("apilist") val apiList: SupportedApiList? = null,
)

/**
 * The endpoints on offer.
 *
 * Nested payload of [SupportedApiListResponse].
 */
@Serializable
data class SupportedApiList(
    /** The interfaces. */
    @SerialName("interfaces") val interfaces: List<ApiInterface>? = null,
)

/**
 * A group of related methods.
 *
 * Nested payload of [SupportedApiList].
 */
@Serializable
data class ApiInterface(
    /** Name of the interface, such as `ISteamUser`. */
    @SerialName("name") val name: String? = null,
    /** Its methods. */
    @SerialName("methods") val methods: List<ApiMethod>? = null,
)

/**
 * One version of one method.
 *
 * Nested payload of [ApiInterface].
 */
@Serializable
data class ApiMethod(
    /** Name of the method. */
    @SerialName("name") val name: String? = null,
    /** Version of the method. */
    @SerialName("version") val version: Int? = null,
    /** HTTP method it is called with. */
    @SerialName("httpmethod") val httpMethod: String? = null,
    /** What it does, where Valve says. */
    @SerialName("description") val description: String? = null,
    /** Its parameters. */
    @SerialName("parameters") val parameters: List<ApiParameter>? = null,
)

/**
 * One parameter of a method.
 *
 * Nested payload of [ApiMethod].
 */
@Serializable
data class ApiParameter(
    /** Name of the parameter. */
    @SerialName("name") val name: String? = null,
    /** Type, such as `uint64`. */
    @SerialName("type") val type: String? = null,
    /** Whether it may be left out. */
    @SerialName("optional") val optional: Boolean? = null,
    /** What it does, where Valve says. */
    @SerialName("description") val description: String? = null,
)
