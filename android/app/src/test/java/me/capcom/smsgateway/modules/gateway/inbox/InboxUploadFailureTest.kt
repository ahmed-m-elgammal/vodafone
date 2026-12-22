package me.capcom.smsgateway.modules.gateway.inbox

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.request.get
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * The contract in docs/server-contract.md, checked against the exception types
 * the real client produces: the gateway client runs with `expectSuccess = true`,
 * so these are what a 4xx and a 5xx actually arrive as.
 */
class InboxUploadFailureTest {

    private fun failureFor(status: HttpStatusCode): Throwable = runBlocking {
        val client = HttpClient(MockEngine) {
            engine {
                addHandler { respond("", status) }
            }
            expectSuccess = true
        }

        try {
            client.get("http://localhost/inbox")
            throw AssertionError("the client did not fail on $status")
        } catch (e: Throwable) {
            e
        } finally {
            client.close()
        }
    }

    @Test
    fun `a 4xx is permanent, so the message leaves the queue where a person can see it`() {
        assertFalse(InboxUploadFailure.isRetryable(failureFor(HttpStatusCode.BadRequest)))
        assertFalse(InboxUploadFailure.isRetryable(failureFor(HttpStatusCode.UnprocessableEntity)))
        assertFalse(InboxUploadFailure.isRetryable(failureFor(HttpStatusCode.Unauthorized)))
    }

    @Test
    fun `a 5xx is retryable, and the message stays in the outbox`() {
        assertTrue(InboxUploadFailure.isRetryable(failureFor(HttpStatusCode.InternalServerError)))
        assertTrue(InboxUploadFailure.isRetryable(failureFor(HttpStatusCode.ServiceUnavailable)))
        assertTrue(InboxUploadFailure.isRetryable(failureFor(HttpStatusCode.GatewayTimeout)))
    }

    @Test
    fun `a timeout or no network is retryable`() {
        assertTrue(
            InboxUploadFailure.isRetryable(
                HttpRequestTimeoutException("http://localhost/inbox", 1_000L)
            )
        )
        assertTrue(InboxUploadFailure.isRetryable(IOException("no network")))
        assertTrue(InboxUploadFailure.isRetryable(SocketTimeoutException("timeout")))
    }

    @Test
    fun `an unclassified failure is permanent rather than an endless retry`() {
        assertFalse(InboxUploadFailure.isRetryable(IllegalStateException("unexpected")))
    }
}
