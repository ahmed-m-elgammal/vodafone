package me.capcom.smsgateway.modules.incoming.db

/**
 * Whether a message that arrived on the phone reached the Marketak server.
 *
 * The upload queue deletes a row as soon as it is done with it, so the outcome
 * is written back onto the message itself. That is the only way a payment text
 * that arrived and never uploaded can still be found by a person later.
 */
enum class IncomingMessageUploadState {
    /** Written before this column existed, or by a path that never got as far
     *  as the queue. Shown as "not recorded", never as success. */
    Unknown,

    /** In the upload queue: waiting for the network, or waiting for a retry. */
    Queued,

    /** The server answered 2xx for this message. */
    Sent,

    /** It will not be retried: the upload was refused, or it was given up on. */
    Failed,
}
