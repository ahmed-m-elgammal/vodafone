# The contract with the server

Two directions. The inbound direction exists in the server already. The outbound direction does not, and the shape below is what it has to take.

## Direction one: the phone posts a message (built)

One HTTPS POST per message, as soon as it is read.

**The body.** The field names are the ones the SMS Gateway for Android uses, because the server's inbound endpoint and its parsers were built against that gateway's payload. A custom app that sends the same names needs no server change.

```json
{
  "deviceId": "stable id for this install",
  "event": "sms:received",
  "payload": {
    "messageId": "content-based id from the gateway",
    "message": "the full text, exactly as received",
    "sender": "+20...",
    "recipient": "+20...",
    "simNumber": 1,
    "receivedAt": "2026-12-21T13:34:02+02:00"
  }
}
```

- `message` is the whole text, untouched. Not trimmed, not reordered, not re-encoded. The Arabic message ends with a marketing line on purpose and that line is part of the evidence.
- `sender` and `receivedAt` go as received. No normalising on the phone.
- `recipient` and `simNumber` are `null` when the device will not say. Never a guess.
- `deviceId` is stable per install and is half the dedupe key, so it must survive app updates.

One thing to check against the server before writing the client: whether it reads this envelope or a flat body. The field names are the same either way and only the wrapper differs, but the client has to match the function.

**The signature.** Every request carries `X-Signature` and `X-Timestamp`, following the gateway's documented scheme: HMAC-SHA256 over the raw body followed by the timestamp, hex encoded. The server refuses anything not signed with the phone's secret. The signing key lives on the phone and never in this repository.

If the server's check ever diverges from the gateway's documented scheme, the server is wrong, because the gateway's scheme is what the world signs with and the app should not grow a second one.

**Dedupe.** The server keys a row on the device and the message id, so a retry cannot double count. The app may retry an unanswered post as often as it likes.

**Responses, and what each one means to the app:**

| Response | What the app does |
| --- | --- |
| 2xx | Done. The message is stored, whether or not it matched an order. |
| 4xx | Do not retry. Something about this request will not change on a retry, and retrying it forever fills the outbox with a poison message. Keep it locally and show it. |
| 5xx, timeout, no network | Retry with backoff, bounded, keeping the message in the outbox. |

The important one is 2xx for a message that matched nothing. A message the server could not parse, or could not attribute, is still stored and still counted, and it is still a success from the app's side. If the app treated "no order matched" as a failure it would retry a real payment forever.

## Direction two: the phone asks for work (not built)

The phone has no inbound address, so the server cannot call it. The app asks on an interval, and every ask is also the heartbeat: the server writes down when it happened, and if the last one is more than the dead threshold old, Vodafone Cash comes off checkout by itself.

The shape it has to take, and the reason each part is there:

- **Request:** the device id, the SIM inventory, the age of the last message read, and the outbox state. Those four are what make a live but deaf phone visible, which the check-in alone cannot do.
- **Response:** zero or more jobs to send, each with an id, the recipient and the exact text. The wording is decided on the server, so a change to the customer's or the shop's text is a deploy rather than a new build on Ali's phone.
- **Report back:** the outcome of each job, so the server knows a text was sent rather than assuming it.

The interval is a latency setting, because the outbound path's delay is bounded by it. See [latency.md](latency.md).

## What the app must never decide

The app does not decide that a message is a payment, that a code is valid, that an amount matches an order, that a wallet is full, or that Vodafone Cash should be offered. It carries messages up and texts down. Every rule about money lives on the server, where it is tested, versioned and changed without touching a phone.
