package io.github.yesitskev.ksteampowered

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Hands every call Retrofit makes to a [RateLimitedCall], so that each one is held to the rate limits before it is sent.
 *
 * This sits where the OkHttp client would, rather than in an interceptor, because a request may have to wait for a
 * rate limit and an interceptor can only wait by blocking a dispatcher thread. A queued request here is a suspended
 * coroutine and holds no thread at all.
 *
 * @param delegate What actually sends a request once it has been admitted.
 * @param rateLimiter Limiter each request is admitted by.
 */
internal class RateLimitedCallFactory(private val delegate: Call.Factory, private val rateLimiter: RateLimiter) :
    Call.Factory {

    override fun newCall(request: Request): Call =
        RateLimitedCall(original = request, delegate = delegate, rateLimiter = rateLimiter)
}

/**
 * One call, queued until the rate limits have room for it and then sent with the API key on it.
 *
 * Everything but sending and cancelling is delegated to [unsent], a call the delegate builds from the request as it
 * arrived and that is never sent. That covers the timeout, the tags and the event listeners of a call OkHttp has not
 * created yet, and it keeps this class honest as OkHttp adds members to [Call]. Nothing outside the library holds a
 * [RateLimitedCall], so the tags and listeners of the sent call being out of reach costs a caller nothing.
 *
 * @param original Request as Retrofit built it, before the API key is put on it.
 * @param delegate What actually sends a request once it has been admitted.
 * @param rateLimiter Limiter this call is admitted by.
 * @param unsent Call standing in for the one that will be sent, for everything other than sending it.
 */
internal class RateLimitedCall(
    private val original: Request,
    private val delegate: Call.Factory,
    private val rateLimiter: RateLimiter,
    private val unsent: Call = delegate.newCall(original),
) : Call by unsent {

    /** Whether the call has been handed to [enqueue] or [execute], neither of which may be called twice. */
    private val enqueued = AtomicBoolean(false)

    /** Whether the call has been cancelled, which it may be before it has been sent or even admitted. */
    private val canceled = AtomicBoolean(false)

    /**
     * Whether the caller has been told the outcome.
     *
     * A response and a failure can reach the callback from either the coroutine doing the work or the end of the job
     * that was running it, so this makes sure the caller hears exactly one of them.
     */
    private val answered = AtomicBoolean(false)

    /** The call now out at the API, so that cancelling this one cancels that too. */
    private val sending = AtomicReference<Call?>(null)

    /** The coroutine waiting for room and sending the request, so that cancelling this one cancels that too. */
    private val waiting = AtomicReference<Job?>(null)

    override fun request(): Request = original

    override fun enqueue(responseCallback: Callback) {
        check(enqueued.compareAndSet(false, true)) { "Already Executed" }

        val job =
            rateLimiter.scope.launch {
                try {
                    val response = send()
                    if (answered.compareAndSet(false, true)) {
                        responseCallback.onResponse(this@RateLimitedCall, response)
                    } else {
                        response.closeQuietly()
                    }
                } catch (cancellation: CancellationException) {
                    fail(responseCallback, IOException("Canceled", cancellation))
                } catch (failure: IOException) {
                    fail(responseCallback, failure)
                } catch (failure: Throwable) {
                    fail(responseCallback, IOException(failure))
                }
            }

        // A scope that is already cancelled — a closed client — never runs the block above, so the end of the job
        // is what answers the caller rather than leaving it waiting on a call that will never be made.
        job.invokeOnCompletion { cause -> if (cause != null) fail(responseCallback, IOException("Canceled", cause)) }

        waiting.set(job)
        if (canceled.get()) job.cancel()
    }

    override fun execute(): Response {
        check(enqueued.compareAndSet(false, true)) { "Already Executed" }

        return runBlocking { send() }
    }

    override fun cancel() {
        canceled.set(true)
        sending.get()?.cancel()
        waiting.get()?.cancel()
    }

    override fun isExecuted(): Boolean = enqueued.get()

    override fun isCanceled(): Boolean = canceled.get()

    override fun clone(): Call = RateLimitedCall(original = original, delegate = delegate, rateLimiter = rateLimiter)

    /**
     * Reports a failure to the caller, but only where nothing has been reported yet.
     *
     * @param responseCallback Callback awaiting this call.
     * @param failure What went wrong.
     */
    private fun fail(responseCallback: Callback, failure: IOException) {
        if (answered.compareAndSet(false, true)) responseCallback.onFailure(this, failure)
    }

    /**
     * Waits for room and sends the request, handing the slot back whether or not it gets a response.
     *
     * @return The response the API gave, whatever its status code.
     */
    private suspend fun send(): Response {
        rateLimiter.acquire()

        val response =
            try {
                if (canceled.get()) throw IOException("Canceled")

                val call = delegate.newCall(rateLimiter.allowance.authorise(original))
                sending.set(call)
                if (canceled.get()) call.cancel()

                call.await()
            } catch (failure: Throwable) {
                rateLimiter.release(statusCode = null)
                throw failure
            }

        rateLimiter.release(statusCode = response.code, retryAfter = response.retryAfter())

        return response
    }
}

/**
 * Awaits an OkHttp call without holding a thread, cancelling it where the coroutine awaiting it is cancelled.
 *
 * @return The response the call gave.
 */
private suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
    enqueue(
        object : Callback {
            override fun onResponse(call: Call, response: Response) {
                continuation.resume(response) { _, undelivered, _ -> undelivered.closeQuietly() }
            }

            override fun onFailure(call: Call, e: IOException) {
                continuation.resumeWithException(e)
            }
        },
    )

    continuation.invokeOnCancellation { cancel() }
}

/**
 * How long a response asked the caller to wait, from its `Retry-After` header.
 *
 * Only the delta-seconds form is read; an HTTP date is treated as no header at all.
 *
 * @return The wait the response asked for, or `null` where it asked for none.
 */
private fun Response.retryAfter(): Duration? = header("Retry-After")?.trim()?.toLongOrNull()?.seconds

/** Closes a response body that is being thrown away, without letting the close hide the reason it was discarded. */
private fun Response.closeQuietly() {
    try {
        close()
    } catch (_: IOException) {
        // A response that is already being discarded has nothing left to report.
    }
}
