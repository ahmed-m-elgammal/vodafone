# Settings, not constants

Ali asked for an app where changing a wallet number, or adding a route later, is a configuration change rather than a code change. This is the list that follows from it, and what each thing is for.

## What MVVM buys here, in Android's own form

The screen shows the transaction list. It does not decide what is in the list.

The view model holds that screen's state: what is loading, what the filter is, how a matched row looks against an unmatched one. It can be tested without a phone and without Vodafone.

The repository is the only part that touches the outside: the SMS inbox on one side, the server on the other. Changing how messages are read cannot reach the screen or the view model, which is the property that matters when the reader is the part most likely to change.

The practical result: the transaction list and a screen showing only the unmatched rows run off the same view model, and a change to the SMS reader breaks neither.

| Setting | What it does | Lives on | Temporary or permanent |
| --- | --- | --- | --- |
| Wallet numbers, and the order they are tried in | Which number the USSD string carries, and where the money lands | server | permanent, changed by editing a row |
| SIM slot to wallet mapping | Ties a message to a wallet when the text does not name it | server | permanent |
| Daily cap, 60,000 EGP per number | When a number stops taking payments for the day | server | **temporary** |
| Monthly cap, 200,000 EGP per number | When a number stops taking payments for the month | server | **temporary** |
| Margin | How far under the cap the option switches off, so it happens with room left rather than at the instant the wallet is exactly full | server | **temporary** |
| Unpaid order wait | Fifteen minutes today | server | permanent setting |
| USSD template | The string the customer is shown and dials | server | permanent |
| Customer SMS wording | The text that says the money arrived and the order is paid | server | permanent; today it lives in code, so changing the sentence is a deploy |
| Shop SMS wording | The text that tells a shop it has an order | server | permanent, and not built |
| Check-in interval | How often the phone asks for work; also the outbound latency bound | app | permanent |
| Dead threshold | Three minutes without a check-in takes Vodafone Cash off checkout | server | permanent |
| Message templates the readers match | The Arabic and the English Vodafone templates | server | permanent; each new template becomes a test case |
| Device id and signing key | Identifies this install and signs every post | app, on the phone | permanent, and secret: never in this repository |

## What exists to be deleted

Ali called the caps temporary solutions, not the main one: once he is settled in he intends to move to a real payment integration. So the cap is built as a thin guard rather than a subsystem, and it is meant to be cheap to remove.

What the cap actually is: two settings and the two small functions that read them. No table of its own, no scheduler, no abstraction for wallets that do not exist. Deleting it the day a gateway lands means dropping the settings and the functions, and nothing else depends on them.

## What is permanent, and why

The **transaction ledger** is not temporary. Every message row, its outcome, and the order it matched stay, and stay queryable. When a real gateway lands, that ledger is what the gateway's own records get reconciled against, and every order paid by wallet needs a record that outlives the route that fed it.

The app's part in that is one rule: never drop a message, never rewrite one. The ledger is only as good as what the phone sent it.

## Out of scope, and why it is not built

InstaPay as a payment route. Other wallets: Etisalat Cash, Orange Cash. Bank cards, and anything that needs a payment gateway, a merchant account or settlement, since the whole point of this design is that it needs none of them.

The architecture means any of those would be a small change rather than a rewrite: a reader for its messages, an entry in the settings, and a row on the transaction list saying which route the money came in by. That is a statement about the shape of the app, not a request to build for it, and nothing here is built for it.

## The one open question

**When the 200,000 EGP month fills, what happens?**

Cash on delivery until the first of the next month, which is the same rule as the day stretched over days. Or a warning that tells Ali to add a number, so he decides rather than going quiet for eleven days.

He has not answered, and this repository does not decide it. What it does change: how long the wallet is off. Filling the day costs hours, and the customer simply sees cash on delivery. Filling the month on the 20th costs eleven days, which is a different problem wearing the same clothes.

For whoever builds the app: the server currently applies the daily rule to the month as a default, so a full month behaves like a full day, for longer. That is a default and not an answer. If Ali answers the other way, the change is on the server and the app needs nothing.
