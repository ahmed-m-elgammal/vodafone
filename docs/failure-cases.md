# The phone-side cases

Ten ways this app fails, each with what the phone does, what the server sees and what the customer ends up experiencing. The cases that belong to the server and the checkout, including a customer who never sends the code, a wrong amount and a refund, are in the plan page and in the server's own code; they are not repeated here.

One rule holds across all ten, and it is the reason the list can be this short: **the phone never decides whether something is a payment.** It copies a message and posts it. Everything that decides money happens on the server, where the rules are in one place and a change is a deploy rather than a new build on Ali's phone.

## 1. The phone is off, out of battery, or out of network for hours

**The phone does:** nothing, then on waking posts the backlog oldest first.
**The server sees:** no check-ins, so the heartbeat goes stale and Vodafone Cash comes off checkout. Then a burst of messages carrying old `receivedAt` timestamps. The dedupe key means nothing doubles.
**The customer experiences:** while the phone is dark, no wallet option at all, so they pay cash or leave. Someone who had already paid and typed the code waits, then is told their payment has not been seen.
**What this puts on the app:** the backlog survives a reboot, so it is written to disk and not held in memory, and it is bounded, so a phone that was off for a month does not try to post a month of messages in one go.

## 2. The phone is awake but has no data

**The phone does:** keeps reading messages, because SMS does not need data, and queues each one for posting.
**The server sees:** the check-in fails too, because the check-in is the same request, so from the server this looks identical to the phone being off.
**The customer experiences:** no wallet option, and a customer already paying waits.
**What this puts on the app:** the queue and the heartbeat are the same mechanism, and that is deliberate. A phone that can receive but not send is not a healthy phone, and it must not look like one.

## 3. The wallet SIM is removed or moved to the other tray

**The phone does:** posts nothing from that SIM, and keeps checking in from the other one if it is present.
**The server sees:** a healthy heartbeat and no messages for one wallet. The daily total for that number stops moving. This is the dangerous shape: the heartbeat is green while one wallet is deaf.
**The customer experiences:** they pay, they type the code, it matches nothing, and the payment lands in the queue whenever the SIM comes back.
**What this puts on the app:** the app reports the SIM inventory it can see with every check-in, so the server and the dashboard can say "the second wallet is not present" instead of showing a green light. A heartbeat that proves liveness and not hearing is a heartbeat that lies.

## 4. A message arrives while the app was killed

**The phone does:** nothing at that instant, because nothing is reading the inbox. On the next start it reads the inbox forward from its cursor and posts what it missed.
**The server sees:** a burst of messages with older timestamps, then normal traffic.
**The customer experiences:** a delay equal to however long the app was dead, then the order matches if it is still waiting.
**What this puts on the app:** the inbox is the source of truth and the app's cursor is the last message id it posted. The broadcast is a shortcut, not the record. An app that only listens to the broadcast loses everything that arrived while it was dead.

## 5. The same message arrives twice

**The phone does:** posts both. It cannot tell a Vodafone duplicate from a second real transfer, so it does not try.
**The server sees:** two posts with the same message id, so the second is dropped by the dedupe key. A retry of an unanswered post looks the same and is also dropped.
**The customer experiences:** nothing. One payment, one order.
**What this puts on the app:** it may retry freely and should. A genuine second transfer is not a duplicate, because it carries a different transaction number, which makes it a different message with a different id.

## 6. A message for a number this phone no longer carries

**The phone does:** posts it anyway, with whatever `recipient` and `simNumber` it can honestly report, and `null` where it cannot.
**The server sees:** a message it can still store and still count. It attributes the money in the order given in [sim-attribution.md](sim-attribution.md), and when nothing attributes, it stores the row unattributed and puts it in the queue.
**The customer experiences:** they wait, and Ali attaches the payment by hand.
**What this puts on the app:** `null` rather than a guess. A wrong wallet number is worse than a missing one, because a missing one is visible in the queue and a wrong one silently feeds the wrong daily total.

## 7. The message does not parse

**The phone does:** nothing different. It does not parse. It posts the text exactly as received, with the sender and the time exactly as received.
**The server sees:** a row it can store but cannot read. The raw text is kept, the outcome is unmatched, and it goes to the queue where Ali can read it himself.
**The customer experiences:** their code matches nothing, so they retry or wait.
**What this puts on the app:** no filtering, no pre-parsing, no tidying of the text. The moment the phone starts deciding what a message is, there are two parsers to keep in step and one of them is on a device nobody can inspect.

## 8. The server is unreachable when the phone tries to post

**The phone does:** retries with backoff, keeps the message in the outbox, and keeps checking in.
**The server sees:** nothing until it is back.
**The customer experiences:** no wallet orders can be placed at all, because the server sits in the middle of everything. Cash on delivery still works.
**What this puts on the app:** a bounded retry, a clear local state so Ali can see the queue growing, and no silent dropping. From the phone, "the server is down" and "the phone cannot reach it" look identical; only the server's own health tells the two apart.

## 9. RCS is left on in Google Messages

**The phone does:** nothing, because Vodafone's messages arrive as RCS and never as SMS. There is no SMS to read.
**The server sees:** a healthy heartbeat and no messages. This is the failure the heartbeat cannot see, and the one that would waste a day if it were not written down.
**The customer experiences:** they pay, they type the code, and it never matches.
**What this puts on the app:** report the age of the last message read with every check-in, not only the last check-in time, so a phone that is alive but deaf is visible on the dashboard. And put RCS off in the setup checklist, with one real transfer after any change to that phone.

## 10. Android kills the app to save battery

**The phone does:** stops reading and stops sending, until something restarts it.
**The server sees:** a stale heartbeat, then a backlog when it comes back.
**The customer experiences:** no wallet option while it is dead.
**What this puts on the app:** a foreground service with a permanent notification, and battery optimisation off for it. Both are settings a person can turn off by accident, so the app checks both and says which one is missing, in the app and in the check-in it sends.

## The two that are not the app's fault but land on it

**A phone that is lost or stolen** can read every Vodafone message and send SMS from the number. The signature protects the server, not the phone. Nothing here is built for it; the fix is a device list with a revoke button on the dashboard, and then a new SIM and a new wallet PIN. The app's part is that its device id is stable and reported, so a device can be revoked at all.

**A second phone added later** is not a rewrite, because every message is keyed on the device that posted it. What the app must not do is assume it is the only one: no local assumption that it owns the wallet number, and no state that only works when it is the sole sender.
