# Two wallets on one handset

Ali's phone carries two SIMs, and each carries its own Vodafone Cash wallet. The first number takes payments until it reaches its daily cap, then the second takes over, then cash on delivery until midnight resets both. Both wallets are on the same device.

Which wallet a payment belongs to decides three things: which daily and monthly total it counts against, whether that wallet is still open for business, and which line of the transaction list it appears on. Get it wrong and two wallets feed one pile of money, and neither the totals nor the list can be right.

## What the phone reports

Android reports the SIM a message arrived on as a subscription id on the SMS broadcast. The subscription id is Android's own handle and never leaves the phone: what the server speaks is the **SIM slot index** and, where the device allows it, the **handset's own number**.

So the app maps subscription id to slot index at read time, and sends:

- `simNumber`: the slot index, or `null` when the device will not say.
- `recipient`: the number the message arrived on, or `null` when the device will not say.

Both are nullable on purpose, and the rule is the same one that runs through the whole app: **a field the phone cannot fill is sent as null, never guessed.** A guessed wallet number is invisible; a missing one shows up in the queue.

On start, the app should also report the SIM inventory it can see (slot, number where readable, carrier, ICCID), because that is what makes "the second wallet is not present" visible on the dashboard instead of a heartbeat that looks healthy while one wallet is deaf.

## How the server attributes the money

In this order, first match wins:

1. **The payee wallet named in the message text.** The Arabic message names the receiving wallet in full, so for the common case this is the answer and nothing else is needed.
2. **The `recipient` field.** The handset's own number, when the phone could read it.
3. **The SIM slot, mapped through the slot to wallet setting.** Slot 1 is the overflow number in the current mapping; the mapping is a setting, not a constant, so swapping which SIM carries which wallet is a configuration change.
4. **The main wallet number.** The last resort, for a message that names nothing and arrives with no usable slot or recipient.

A message that none of these attributes is still stored and still counted. It goes to the queue, and Ali attaches it by hand. Nothing is ever dropped for being unattributable, which is the safe direction: a queued payment costs a glance, a dropped one costs a customer their money.

## Why the text comes first

The Arabic template names the wallet in full, so the message carries the truth even when the phone cannot say which SIM it came from. The English template does not: it shows a four digit account number instead of the wallet number, so it attributes nothing on its own and falls through to the recipient or the slot. That is a second reason the raw text must be posted untouched, and a reason the app must not try to normalise anything before sending.

## One device, one failure

Both wallets go dark at the same moment when the phone is off, out of battery or out of network. The heartbeat covers both or neither, and there is no version of this design where the second number keeps taking payments while the first is down. What one device buys is one app to keep alive instead of two; it does not buy two independent routes.

That is worth saying plainly wherever the cap is explained, because the overflow number reads like redundancy and it is not.
