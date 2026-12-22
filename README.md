# Vodafone Cash gateway phone app

The Android app on Ali's own phone. It reads the Vodafone Cash messages that arrive on the handset, posts each one to the Marketak server, and sends the texts the server asks it to send. It is installed by sideloading, outside the Play Store.

Money never passes through this app or through the server. The customer dials a USSD string, and the money moves wallet to wallet into Ali's Vodafone Cash number. The app's only job is to report that the message arrived, so the server can match it to an order.

This repository holds the app and the contract it shares with the server. The server half is not here: the inbound endpoint, both message readers, the transaction ledger, the admin screen and the wallet cap are written in the delivery repository, in pull request 789, green and unmerged.

**Status: the app is adopted and rebranded, and it builds.** Instead of writing the app from scratch, it is the open-source SMS Gateway for Android, brought into [`android/`](android) and changed to fit the work described here. It now carries the Marketak name, icon and colours, and it has a Transactions screen: every payment text in and every confirmation text out, with the ones that did not reach the server counted at the top. [docs/app-adaptations.md](docs/app-adaptations.md) carries the licence and what it asks of us, every change with its reason, and what was deliberately left alone. It is compiled now: CI builds the debug APK and runs its unit tests on every push and pull request, without the private Firebase file. Nothing is released or deployed.

## Building it for test or for production

One choice at the top of a CI run, and the APK it hands back already points at
that server. Nobody types an address on the handset.

- Run the workflow by hand (**Actions**, then **Android CI**, then **Run
  workflow**) and pick `test` or `production`. Leave it alone and it is `test`:
  a push or a pull request always builds the test one, and a production build
  also asks for the word `production` typed in, so it cannot happen by accident.
- The two builds install side by side. Production keeps the application id
  `me.capcom.smsgateway`; the test build is `me.capcom.smsgateway.test`, and its
  launcher name reads "Marketak test".
- Both builds run the unit tests, whichever one you picked to package.

The addresses are written in one place, [`android/gateway-endpoints.properties`](android/gateway-endpoints.properties):
one line for the test server, one for the production server, and the gateway
they register with. The build bakes them in, the settings screen shows the
address and cannot edit it, and a build whose address line is blank stops
instead of producing an APK that points nowhere.

## The two things Ali named as number one

**Latency.** A payment terminal is judged by how fast the order reads paid after the message lands. Proposed target: 2.5 seconds p95 from the message landing on the phone to the order reading paid, and 10 seconds including Vodafone's own delivery. The budget hop by hop, and what the app must not do on that path, is in [docs/latency.md](docs/latency.md).

**Cases.** A payment that arrives and is not handled is a customer's money sitting in Ali's wallet with nothing to show for it. Ten phone-side cases, each with what the phone does, what the server sees and what the customer ends up experiencing, are in [docs/failure-cases.md](docs/failure-cases.md).

## Language: Kotlin, native Android

The app is written in Kotlin, as a native Android app. Not Flutter.

It is a system integration rather than a screen: an SMS receiver, a foreground service that has to survive Android's battery management, and an SMS sender. In Flutter that Kotlin would still have to be written and then reached through a bridge, which puts a layer between the message arriving and it reaching the server, and gives Android one more place to kill it in the background.

Flutter's benefit is one codebase for two platforms. There is no iOS version of this app, because Apple does not let an app read SMS at all, so the benefit does not apply and the cost does.

MVVM still applies, in Android's own form: the screen, the view model, the repository. [docs/settings.md](docs/settings.md) opens with what that buys here.

## The files

| File | One job |
| --- | --- |
| [docs/latency.md](docs/latency.md) | The latency budget hop by hop, and the push versus pull decision. |
| [docs/failure-cases.md](docs/failure-cases.md) | The ten phone-side cases, three columns each. |
| [docs/payment-flow.md](docs/payment-flow.md) | One payment end to end, and which part of it is the phone's job. |
| [docs/sim-attribution.md](docs/sim-attribution.md) | Two wallets on one handset, and how a message is tied to a number. |
| [docs/server-contract.md](docs/server-contract.md) | What the app posts, how it is signed, and what it must never decide. |
| [docs/settings.md](docs/settings.md) | What is a setting rather than a constant, what exists to be deleted, and the one open question. |
| [docs/app-adaptations.md](docs/app-adaptations.md) | The app itself: the licence, every edit and why, and what was left alone. |
| [docs/transactions-screen.md](docs/transactions-screen.md) | The Transactions screen: what a row says, what the states mean, and where the data comes from. |

## What this repository must never contain

The app holds a signing secret and posts to a server. Neither belongs in a public repository: no signing key, no token, no endpoint URL, no wallet number that has not been given to customers, and no real customer number or name.

The message samples in these files are masked. The real ones live with the server's tests, where they are needed and where they are not public.

## One question is still open

When the 200,000 EGP monthly cap fills, does the wallet go to cash on delivery until the first of the month, or does it raise a flag that tells Ali to add a number? He has not answered. It is written as open in [docs/settings.md](docs/settings.md), and nothing in this repository decides it.
