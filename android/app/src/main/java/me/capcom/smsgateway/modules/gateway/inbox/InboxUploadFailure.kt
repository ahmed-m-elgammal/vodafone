package me.capcom.smsgateway.modules.gateway.inbox

import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import java.io.IOException

/**
 * What a failed inbox upload means for the queue row, taken from the contract
 * in docs/server-contract.md:
 *
 * | response | what the app does |
 * | 2xx | done |
 * | 4xx | do not retry: nothing about this request will change, and retrying it
 * |     | forever fills the outbox with a poison message |
 * | 5xx, timeout, no network | retry with backoff, bounded, keeping the message
 * |     | in the outbox |
 *
 * The gateway client is built with `expectSuccess = true`, so a non-2xx answer
 * arrives as an exception: 4xx as [ClientRequestException], 5xx as
 * [ServerResponseException]. Anything this cannot classify is treated as
 * permanent, because a message that fails for an unknown reason belongs in the
 * ledger where a person can see it, not in a retry loop nobody watches.
 */
internal object InboxUploadFailure {

    /** True when sending the same batch again could succeed. */
    fun isRetryable(error: Throwable): Boolean = when (error) {
        // 4xx first: ClientRequestException is a ResponseException too.
        is ClientRequestException -> false
        is ServerResponseException -> true
        is HttpRequestTimeoutException -> true
        is IOException -> true
        else -> false
    }
}

/**
 * Thrown when a batch failed for a reason a retry could fix. It carries the
 * original error so the worker can log it, and it unwinds the batch without
 * touching the queue rows: they stay pending, which is what "kept in the
 * outbox" means.
 */
internal class RetryableUploadFailure(
    cause: Throwable,
) : Exception(cause.message, cause)
