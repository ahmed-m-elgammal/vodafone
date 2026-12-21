# One payment, end to end

The flow, with the phone's job marked at each step. Steps the phone has no part in are here because the app has to fit around them, not because it does anything in them.

1. **The order is placed and its total locked.** The price cannot move while the customer pays. Not the phone.
2. **The customer chooses Vodafone Cash.** The customer app shows the USSD string with the amount and the wallet number already in it, as text. Nothing is dialled for them. Not the phone.
3. **The customer dials and confirms in the Vodafone menu.** The money moves wallet to wallet. It never touches Marketak, the app or the server. Not the phone.
4. **Vodafone texts the handset.** The message carries the amount, the sender's number, the wallet's new balance and the transaction number. Not the phone.
5. **The phone reads it and posts it.** This is the app's whole job: copy the message, post it signed, and get a 2xx back. Everything in [latency.md](latency.md) and [failure-cases.md](failure-cases.md) is about this one step.
6. **The customer types the transaction number**, رقم العملية, from their own copy of the message. The number is identical on both copies, which is what makes this work at all. Not the phone.
7. **The server matches it.** Code first, the amount must equal the order total exactly, a code pays one order only, and the balance chain can veto. The order is paid. Not the phone.
8. **The server asks the phone to text the customer** that the money arrived and the order is paid, and the shop that it has an order. The phone sends and reports the outcome. This is the app's second job, and it is the pulled direction described in [latency.md](latency.md).

## What the phone does not do, at any step

- It does not decide that a message is a payment.
- It does not decide whether a code is valid, or whether an amount matches an order.
- It does not decide whether a wallet is full, or whether Vodafone Cash should be offered.
- It does not build the USSD string. The server builds it from a template, so the wording changes in one place.
- It does not write the customer's or the shop's text. The server decides the wording and hands the phone a message to send.

Every one of those is a decision about money, and money decisions live where they can be tested and changed without touching a phone.

## The money is in the wallet before anyone knows about it

This is the asymmetry that makes the case list long. At step 3 the money has already moved. Everything after it is bookkeeping that can fail. So the app's worst behaviour is not being slow; it is being silent, because a silent app leaves a real payment with nothing to show for it, and the customer finds out before Ali does.

That is why the transaction ledger on the server is permanent and the app is not allowed to drop, filter or rewrite a message: it is the only record of a payment that already happened.
