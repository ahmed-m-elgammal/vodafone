package me.capcom.smsgateway.modules.gateway.inbox

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.gson.GsonBuilder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import me.capcom.smsgateway.R
import me.capcom.smsgateway.extensions.configure
import me.capcom.smsgateway.modules.gateway.GatewayApi
import me.capcom.smsgateway.modules.gateway.GatewayService
import me.capcom.smsgateway.modules.gateway.MODULE_NAME
import me.capcom.smsgateway.modules.logs.LogsService
import me.capcom.smsgateway.modules.logs.db.LogEntry
import me.capcom.smsgateway.modules.notifications.NotificationsService
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import java.util.Date
import java.util.concurrent.TimeUnit

class InboxUploadWorker(
    appContext: Context,
    params: WorkerParameters,
) : CoroutineWorker(appContext, params), KoinComponent {

    private val notificationsSvc: NotificationsService by inject()
    private val logsSvc: LogsService by inject()
    private val repository: InboxUploadRepository by inject()
    private val gatewayService: GatewayService by inject()
    private val gson = GsonBuilder().configure().create()

    companion object {
        private const val BATCH_SIZE = 100
        private const val MIN_BACKOFF_DELAY_MS = 5000L

        /**
         * How many times one run chain may back off before it stops and leaves
         * the messages in the outbox. The contract asks for a bounded retry, and
         * a phone that cannot reach the server for an hour must not spin: the
         * next message, or the next app start, enqueues the worker again and the
         * queue drains then. Linear backoff from five seconds makes this about
         * four minutes of trying.
         */
        private const val MAX_RETRY_ATTEMPTS = 10
        private const val WORK_NAME = "inbox_upload_processor"

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<InboxUploadWorker>()
                .setBackoffCriteria(
                    BackoffPolicy.LINEAR,
                    MIN_BACKOFF_DELAY_MS,
                    TimeUnit.MILLISECONDS
                )
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                WORK_NAME,
                ExistingWorkPolicy.APPEND_OR_REPLACE,
                request,
            )
        }

        fun stop(context: Context) {
            WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        }
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        try {
            setForeground(getForegroundInfo())
        } catch (_: Exception) {
        }

        return@withContext try {
            processPending()
            Result.success()
        } catch (e: RetryableUploadFailure) {
            val cause = e.cause ?: e
            logsSvc.insert(
                LogEntry.Priority.WARN,
                MODULE_NAME,
                "Inbox upload failed, will retry: ${cause.message}",
                mapOf("error" to cause.toString(), "attempt" to (runAttemptCount + 1)),
            )
            if (runAttemptCount + 1 >= MAX_RETRY_ATTEMPTS) {
                // Bounded: stop trying, keep every message on disk, and let the
                // next arrival or app start pick the queue up again.
                logsSvc.insert(
                    LogEntry.Priority.ERROR,
                    MODULE_NAME,
                    "Inbox upload still failing after $MAX_RETRY_ATTEMPTS attempts; " +
                        "messages stay in the outbox",
                    mapOf("error" to cause.toString()),
                )
                Result.success()
            } else {
                Result.retry()
            }
        } catch (e: Exception) {
            logsSvc.insert(
                LogEntry.Priority.ERROR,
                MODULE_NAME,
                "Inbox upload failed: ${e.message}",
                mapOf("error" to e.toString(), "stackTrace" to e.stackTraceToString()),
            )
            Result.retry()
        }
    }

    private suspend fun processPending() {
        while (true) {
            val pending = repository.getPending(BATCH_SIZE)
            if (pending.isEmpty()) return
            uploadRecursive(pending)
        }
    }

    private suspend fun uploadRecursive(entities: List<InboxUploadEntity>) {
        if (entities.isEmpty()) return

        val messages = entities.map { entity -> buildMessage(entity) }

        try {
            gatewayService.uploadInbox(messages)
            repository.complete(entities)
        } catch (e: Exception) {
            // A 5xx, a timeout or no network says nothing about the messages
            // themselves, so the whole batch stays queued and the worker backs
            // off. Only a 4xx is the message's own fault, and only that is
            // allowed to leave the queue.
            if (InboxUploadFailure.isRetryable(e)) {
                throw RetryableUploadFailure(e)
            }

            if (entities.size == 1) {
                logsSvc.insert(
                    LogEntry.Priority.ERROR,
                    MODULE_NAME,
                    "Inbox upload failed: ${e.message}",
                    mapOf("message" to entities[0], "error" to e.toString()),
                )
                // The queue row goes so the worker does not spin on a message
                // the server refuses, and the failure is kept on the message
                // itself, where the Transactions screen shows it.
                repository.fail(entities, e.message ?: e.toString())
            } else {
                val mid = entities.size / 2
                uploadRecursive(entities.subList(0, mid))
                uploadRecursive(entities.subList(mid, entities.size))
            }
        }
    }

    private fun buildMessage(entity: InboxUploadEntity): GatewayApi.InboxMessage {
        val attachments = entity.attachmentsEncrypted?.let { serializedAttachments ->
            gson.fromJson(serializedAttachments, Array<EncryptedAttachment>::class.java).map {
                GatewayApi.InboxMessageAttachment(
                    it.partId,
                    it.contentType,
                    it.name,
                    it.size,
                    it.data
                )
            }
        }

        return GatewayApi.InboxMessage(
            id = entity.messageId,
            type = entity.type,
            sender = entity.senderEncrypted,
            recipient = entity.recipientEncrypted,
            simNumber = entity.simNumber,
            content = entity.contentEncrypted,
            isEncrypted = true,
            createdAt = Date(entity.messageCreatedAt),
            attachments = attachments,
        )
    }

    override suspend fun getForegroundInfo(): ForegroundInfo {
        val notification = notificationsSvc.makeNotification(
            applicationContext,
            NotificationsService.NOTIFICATION_ID_INBOX_WORKER,
            applicationContext.getString(R.string.processing_inbox_queue),
        )
        return ForegroundInfo(NotificationsService.NOTIFICATION_ID_INBOX_WORKER, notification)
    }
}
