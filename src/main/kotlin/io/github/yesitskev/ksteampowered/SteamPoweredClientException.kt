package io.github.yesitskev.ksteampowered

import java.io.IOException

/**
 * Base failure type raised when a call to the Steam Web API cannot be completed.
 *
 * It extends [IOException] because that is the only failure OkHttp will carry from a call back to whoever made it, so
 * anything else would reach a caller wrapped in one.
 *
 * An HTTP error is not one of these: it surfaces as the [retrofit2.HttpException] Retrofit raises itself.
 *
 * @param message What went wrong.
 * @param cause What this failure followed from, where it followed from another.
 */
open class SteamPoweredClientException(message: String, cause: Throwable? = null) : IOException(message, cause)

/**
 * Raised when a request cannot be queued because [RateLimiter.queueLimit] requests are already waiting for a rate
 * limit to let them through.
 *
 * A queue limit of `0` or less is unlimited, so a client configured that way never raises this.
 *
 * @property queueLimit How many requests the limiter allows to wait at once.
 * @property queueDepth How many were waiting when this request arrived, itself included.
 */
class SteamPoweredQueueLimitExceeded(val queueLimit: Int, val queueDepth: Int) :
    SteamPoweredClientException(
        "Cannot queue the request: $queueDepth requests are waiting for a rate limit, " +
            "which is beyond the queue limit of $queueLimit",
    )

/**
 * Raised when Steam answers with an HTTP 200 whose body says the call failed.
 *
 * The Dota 2 endpoints report a failure this way, so one that went unchecked would read as an empty page — and a
 * caller streaming matches would take it for the end of the data. [getMatchesFrom] checks it for you.
 *
 * @property status Status the body carried, or `null` where it carried none. Success is `1`.
 * @property detail Explanation the body carried, where there was one.
 */
class SteamPoweredResultException(val status: Int?, val detail: String?) :
    SteamPoweredClientException("Steam answered with status=$status, detail=$detail")
