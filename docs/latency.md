# Latency

Every number on this page is a **proposed target**. Ali has not given figures. These are the numbers to build against, to measure against, and to argue with; the first real measurement replaces them.

## The target

From the Vodafone message landing in the handset's SMS inbox, to the order reading paid on the server:

| Path | p50 | p95 | p99 |
| --- | --- | --- | --- |
| Phone and server, message to order paid | 1.0 s | 2.5 s | 5 s |
| The same, plus Vodafone's own delivery | 3 s | 10 s | 20 s |

The second row is the one a customer feels. The first row is the one this app controls.

## Why the phone's share is the one to hold down

The customer can type the transaction code before the message has been posted. The server keeps re-checking for a couple of minutes after the first attempt, which absorbs the usual lag. Inside that window the customer's screen is waiting on the phone, not on Vodafone: if the app takes eight seconds to post, they sit in front of "not seen yet" for eight seconds and blame the shop.

## The budget, hop by hop

| Hop | What happens | Proposed p95 | Whose it is |
| --- | --- | --- | --- |
| 1 | Vodafone sends, the carrier delivers to the handset | 1 to 5 s | Vodafone and the carrier, not ours |
| 2 | The SMS broadcast reaches the app: fields copied, row written locally, post in flight | 300 ms | the app |
| 3 | One signed HTTPS request over mobile data, response received | 1.5 s | the app and the network |
| 4 | The server verifies the signature, parses, matches, flips the order | 500 ms | the server |
| 5 | The order state reaches the customer's app | 1 s | the server and the customer app |

The phone's own share is hops 2 and 3: 1.8 s p95, 3 s p99. The server's share is hop 4: 500 ms p95. Phone plus server lands at 2.3 s p95, which is where the 2.5 s target comes from, with the rest as room.

Not in this budget, and it should not be: the customer's own typing, 15 to 40 seconds and the largest single term in the whole journey; the outbound shop text, which waits on the server's one-minute sweep or on the phone's fifteen-minute pull as described below; and the fifteen minutes an unpaid order waits.

## What the phone must not do on this path

1. **No second attempt before the first resolves.** One request in flight per message. Two copies double the server's work, and when the first is slow the second overtakes it.
2. **No holding a message for a batch window.** Batching saves battery and costs seconds, and the seconds are the product.
3. **No work on the receive path except the post.** No inbox rescan, no database tidy-up, no screen refresh before the request is in flight.
4. **No network call inside the SMS broadcast receiver.** Android gives that receiver a few seconds and then kills it. Copy the message, hand it to a foreground service, let the service post.
5. **No dependency on the screen.** It must post with the screen off and the app never opened.
6. **No timed retry while a request is unanswered.** Bounded backoff, and stop at a deadline rather than spinning.
7. **No re-reading the inbox to find one message.** Keep a cursor of the last message id posted, and read forward from it.

## Push for inbound, pull for outbound

**Decision: inbound messages are pushed by the phone the moment they arrive. Outbound texts are pulled by the phone on an interval.**

The reason is structural rather than a preference. The phone sits behind a mobile network with no inbound address, so the server cannot call it. For inbound, the phone holds the message and the server has nothing to ask for, so pushing is both the fastest route and the only one. For outbound, the only way for a server to reach a phone it cannot dial is for the phone to ask.

The consequence belongs in the design rather than in a footnote, and it is not the one this page first claimed: **outbound delay is not bounded by the check-in interval.** The check-in says the phone is alive. It is not what carries a job to it. What bounds the outbound text is the path the confirmation takes once the server has written the row:

| The phone's live connection | How the job reaches it | Worst case |
| --- | --- | --- |
| up, the push lands | the server sends the moment the row is written | a few seconds |
| up, the push is missed | the server's one-minute sweep | about a minute |
| down | the fifteen-minute periodic pull, then the sweep | about sixteen minutes |

The check-in does ask for work on each beat, so a job is normally fetched on the next one. But the fifteen-minute pull is the floor when the live connection is down, and no check-in interval shortens it: a five second interval does not buy a five second shop text, and a phone whose connection has dropped costs about sixteen minutes whatever the interval is.

So the interval is a health setting and a battery setting, not the outbound latency setting. It is still the number the dead-phone threshold is measured against, which is why the two are chosen together.

The threshold has to be several intervals long, or one missed check-in takes Vodafone Cash off at checkout. At a five second interval, three minutes is thirty-six missed check-ins, which is a generous margin. At a sixty second interval, the same three minutes is three misses, which is not.

The alternative, a connection the server can push down, would take the interval out of the outbound path and cost a much bigger build: a persistent connection, its own reconnect logic and its own failure modes. Not worth it while the outbound traffic is one or two texts per order.

## Battery is the other side of it

Every check-in is a request. A five second interval on a phone that stays awake all day is real battery, and a phone that dies is a phone that stops taking payments. The trade is explicit: shorter interval, faster dead-phone detection and a quicker next ask for work; longer interval, less battery. Whichever number is chosen, the app must reuse one long-lived connection instead of opening a fresh one per check-in, or the handshake costs more than the request.

## How this gets measured, with no new field

The message carries the phone's own `receivedAt`, the server records when it wrote the row and when it paid the order, and the difference between those is hops 2 to 4 on real traffic. Two caveats: it is only as good as the phone's clock, and the server should take `receivedAt` as the phone's word rather than correcting it.

Hop 1 can be estimated because the Arabic message carries the transaction time, تاريخ العملية, to the minute: the phone's `receivedAt` minus that field is the delivery time, to the minute. The English template carries its own timestamp in the same way.

Hop 5 needs the customer app's own timestamps, which it has.

One honest gap: nobody has measured any of this against a real Vodafone transfer yet, because the app does not exist. The first real transfer is the first measurement, and it should be run before the numbers on this page are treated as anything more than a target.
