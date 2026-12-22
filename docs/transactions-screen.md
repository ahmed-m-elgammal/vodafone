# The Transactions screen

One list of every payment text that arrived and every confirmation text the app
sent, newest first. It exists for one row: the payment text that arrived on the
phone and never reached the server. That row is a customer's money in Ali's
wallet with nothing on the server to show for it, and until this screen there
was nowhere a person could see it.

## What a row says

| Part | Where it comes from |
| --- | --- |
| Time | The message's own time: when Vodafone sent it, or when the app created the send. |
| Direction | Money in (a text that arrived) or text out (a text the app sent). |
| Amount | Found in the text, shown only when the text carries one. |
| Code | The transaction or order number in the text, shown only when the text carries one. |
| State | Reached server, sent, queued, failed, cancelled, or not recorded. |
| The text | Tapping a row opens the message whole and selectable, exactly as it arrived or left. |

The amount and the code are found for display only. The app still does not decide
that a message is a payment, whether a code is valid or whether an amount matches
an order; that stays on the server, as [payment-flow.md](payment-flow.md) requires.
A text with no amount shows "no amount" rather than a zero, and a text with no
code shows no code rather than the first number in it.

## What the states mean

| State | Money in | Text out |
| --- | --- | --- |
| Reached server / sent | The server answered 2xx for this message. | The radio sent it; delivered or processed counts as sent. |
| Queued | In the upload queue: waiting for the network or for a retry. | Still pending in the send queue. |
| Failed | It will not be retried: the upload was refused, it was given up on, or it was never queued because the gateway is off or the encryption passphrase is not set. | The send failed. |
| Cancelled | - | Cancelled before it went. |
| Not recorded | A row written before the app recorded this. Never shown as delivered. | - |

## How a message remembers whether it got there

The upload queue deletes a row once it is finished with it, which used to leave
no trace of the outcome. Two small additions fix that without adding a service,
a worker or a poll:

1. `incoming_messages` gains `uploadState`, `uploadAttempts`, `uploadError` and
   `uploadUpdatedAt`. Existing rows read `Unknown` and are shown as "not
   recorded", never as delivered.
2. The upload path writes the outcome back: `Queued` when it enters the queue,
   `Sent` on a 2xx, `Failed` with the reason when it is given up on, when the
   gateway is switched off, or when there is no encryption passphrase.

The message is now written to the database before it is queued, so the queue
always has a row to write back to. That is the only change on the receiving
path, and it is an ordering change, not new work.

## What it does not do

- No polling, no new worker, no new service, no new permission. The list is two
  `LiveData` queries over tables the app already keeps, merged in memory; it
  updates when those rows change.
- No new storage for the messages themselves. The inbound text is the row the
  incoming log already kept; the outbound text is the row the send queue already
  kept.
- No filtering of messages. The app is not allowed to drop, filter or rewrite a
  message, so the screen shows every inbound text and every outbound text, and
  the amount and code are decoration on top.

## Two things this screen made visible that are not fixed here

1. **A failed upload is dropped rather than retried.** `InboxUploadWorker` gives
   up on a single message after one exception and deletes its queue row. The
   contract in [server-contract.md](server-contract.md) says a 4xx is permanent
   but a 5xx or a timeout should be retried with backoff. The ledger now shows
   these rows as failed instead of losing them, but the retry split is still to
   be built.
2. **The count is everything, not just today.** A message that failed last week
   still counts. That is deliberate: it is still money that reached Ali's wallet
   and did not reach the server.
