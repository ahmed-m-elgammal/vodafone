# The app, adopted and adapted

This repository used to be a specification only. It now also holds the app: the open-source **SMS Gateway for Android** by capcom6, brought in whole and changed in eight files to fit our work, instead of being rebuilt.

- Upstream: https://github.com/capcom6/android-sms-gateway
- The copy here is upstream commit `7c56ca2e396c98b0d30fc94a7d1de04dd0ae028e`, its master on 22 December 2026. The newest release in its changelog is v1.80.2.
- It sits in [`android/`](../android), with its own licence, README, changelog and CI files exactly as upstream shipped them.
- Branch `app/adopt-sms-gateway`. Nothing is on the default branch, nothing is compiled, released or deployed.

## The licence, and what it asks of us

**Apache License 2.0.** It is permissive, not copyleft. Nothing here forces Ali's own code open.

What it allows: use the app, change it, keep the changes private, distribute the changed app, and even charge for it, without touching the licence of our own work. Our server, our database, our customer texts and our money rules stay ours and stay closed.

What it requires:

- **Keep the licence and the copyright notices.** `android/LICENSE` is untouched, and `android/NOTICE` says what changed and whose work it is.
- **Say what was changed.** The six edits below, plus the note in each changed file, are that statement.
- **Do not use their name or logo as ours.** Apache 2.0 section 6 grants no trademark rights. This build is called **Marketak**, carries Marketak's own icon and palette, and shows neither their name nor their logo anywhere a user can see. Their copyright notices and the licence text stay where they are, which is what the licence asks for and what this does.
- **No warranty.** If the app loses a message, that is ours to carry, not theirs.

The app's own dependencies are permissive too: Ktor, OkHttp, Room, Koin, libphonenumber, androidx and Firebase are Apache 2.0 or MIT. There is no GPL or AGPL anywhere in the tree, so no obligation reaches our code through a dependency either.

## The edits, each with why

**1. Every send names its SIM.** `SimSelector.select()`, code.

A send that arrives without `simNumber` now fails with `simNumber is required: every send must name the SIM slot (1-3)`. Upstream picked a SIM when the request did not name one: the OS default, round robin, or random. On a handset carrying two Vodafone Cash wallets that is exactly the failure Ali named. A text that goes out on the line nobody chose tells a customer the wrong wallet paid, and it cannot be taken back. The refusal is recorded on the message and reported back to the server, so it shows up in the queue instead of leaving quietly on one of the two lines.

The SIM selection setting is still in the app's Settings screen and still imports and exports. It no longer decides anything on the send path.

**2. The slot is written on the message.** `BaseSmsSendProvider` and `MmsSendProvider`, code.

Upstream recorded the chosen slot on the message row only when it had picked the SIM itself; a send that named its SIM left the row without one. A message resumed after the app was killed, held for work hours or scheduled is rebuilt from that row, so with edit 1 it would have come back with no SIM and failed a send it was queued for. Now the slot is recorded for every send.

**3. Egyptian numbers become E.164.** `PhoneNormalizer`, code.

A national number the way a person dials it, `01025846123` or `010 2584 6123`, is turned into `+201025846123` before anything else runs. The Egyptian mobile prefixes are 010, 011, 012 and 015 followed by eight digits, which is unambiguous inside Egypt.

This is the path our own sends take. When the server's message arrives through the cloud API, the app enqueues it with phone validation skipped, so upstream only stripped punctuation and handed `01025846123` to the radio. The validated path had its own problem: it parsed against the network's country and fell back to Russia when the network named none, which is most of the time on a phone sitting on wifi.

**4. Egyptian default region.** `PhoneNormalizer`, code.

For a number that is not one of those four prefixes and arrives with no country prefix, the fallback region is now `EG` instead of `RU`.

**5. The tests.** Four files.

- `PhoneNormalizerTest`: two tests added, one per Egyptian rule, both running with and without validation. Its five upstream tests are unchanged.
- `SimSelectorTest`: the three tests that asserted a silent pick (OS default returns null, round robin cycles, random stays in range) are replaced by one that asserts a send with no SIM is refused in every selection mode. The two that assert an explicit SIM maps to a zero-based slot are unchanged.
- `BaseSmsSendProviderTest` and `MmsSendProviderTest`: requests now name SIM 1, the round-robin assertions were updated to match, the two tests that existed only for the removed fallback (OS default passing null, "no SIMs found") are replaced by one asserting a refused send sends nothing, and the explicit-SIM tests now assert the slot is recorded on the row.

**None of this was compiled or run.** There is no Android SDK in the environment where it was prepared. It is source, checked by reading, and the first real build is Ali's or his developer's.

## What was checked and deliberately left alone

- **The webhook contract.** The app already signs the way our server verifies. `PayloadSingingPlugin` computes HMAC-SHA256 over the raw body followed by the timestamp, hex encoded, and sends `X-Signature` and `X-Timestamp`. The queue retries with backoff (15 attempts, minimum 5 seconds), the request times out at 30 seconds, and only a 2xx counts as delivered. Nothing needed to change, so nothing did.
- **The customer text.** It lives in the server, in `wallet-sms`. The app carries no copy of the wording and never decides it.
- **Battery and weight.** No polling, service, worker or permission was added. The app's existing work is untouched: one webhook queue worker, the 15-minute pull worker, its event-triggered pulls, and the optional foreground service. The two code edits are pure functions on the send path and cost nothing at rest.
- **Their name, logo and palette.** Removed from the launcher, the header, the
  notifications and the theme, and replaced with Marketak's own. See "The
  Marketak build" below. Nothing about how the app works moved with them.
- **Everything else in `android/`.** Identical to upstream at that commit, including its own docs, CI workflows (which do nothing inside a subdirectory) and its OpenAPI assets.

## Two things on the server side this app now expects

Both are in the delivery repository, not here, and neither was changed:

1. **The send body needs the SIM.** `supabase/functions/wallet-sms/gateway.ts` posts `{id, textMessage, phoneNumbers}`, plus `deviceId`. It does not send `simNumber`, so with edit 1 every customer text will fail until it does. The slot has to be the one whose wallet took the payment.
2. **The inbound SIM number is off by one.** The app sends `simNumber` as `slotIndex + 1`, so the main SIM reports 1 and the second reports 2. `wallet-webhook` reads it as zero-based: migration 0246 says "Slot 0 is the main wallet, slot 1 the overflow". When attribution falls through to the slot, the two wallets swap. The payee wallet named in the message text hides this most of the time, which is why it has not shown up yet.


## The Marketak build

The app used to be the vendor's, by name and by look. It is now Marketak's, in
the parts a person sees. None of this changes what the app does.

**The name and the mark.** The launcher label is Marketak, the header at the top
of every screen is Marketak's mark and name, and the notification title is
Marketak. The icon is the product's own: the Speed M on the crimson gradient,
from the delivery repository's `docs/design/logo/final`, rasterised at every
density plus an adaptive icon (a gradient background drawable and a foreground
bitmap). Their icon and the word "SMSGate" are gone from every string a user can
reach, in every language the app ships.

**The palette.** `values/colors.xml` now holds the brand tokens from the
product's `docs/design/tokens.json`: crimson `#BE123C` primary, `#9F1239` deep,
`#F43F5E` accent, warm `#FAF6F5` background, `#1C1917` text, and the green,
amber and red status set. The theme is light only, because the brand is. The old
resource names the layouts already used (`purple_500`, `teal_200`, `grey_700`)
were kept and re-pointed at brand colours, so untouched screens picked up the
brand without being rewritten.

**The header.** `activity_main.xml` gained a crimson bar with the mark, the name
and the line "Vodafone Cash gateway". The tabs below it are the same screens the
app had, with the ledger added in front.

**The Transactions screen.** Every payment text in and every confirmation text
out, newest first, with the count of what did not reach the server pinned at the
top. [transactions-screen.md](transactions-screen.md) is the whole of it. It cost
one new screen, one new tab and four columns on a table that already existed: no
polling, no worker, no service, no permission, no third copy of the messages.

**One build per server.** The app used to find its address in a setting
somebody typed on the handset, and fell back to the vendor's cloud when nobody
had. That is two ways to end up pointing at the wrong place, and both of them
are gone. There are now two builds, `testServer` and `productionServer`, and
each bakes its own addresses in from
[`android/gateway-endpoints.properties`](../android/gateway-endpoints.properties),
the one file where they are written: the webhook the phone registers (ours, one
per project) and the gateway it registers with (the same for both). The settings
screen shows the address and cannot edit it, an imported settings file cannot
move it, and a build whose address line is blank stops before an APK exists.
Production keeps `me.capcom.smsgateway`; the test build is
`me.capcom.smsgateway.test`, labelled "Marketak test", so the two install side
by side on one phone.

**What is still the vendor's.** The application id is still
`me.capcom.smsgateway`, so the package name and the install path carry their
domain. Renaming a package is mechanical but it touches every import and every
install, and it cannot be checked without a build; it is worth doing as its own
change, before the first build handed to anyone else. The first-start screen still
links their privacy policy, which stops being the right link the moment the app
registers with our own server rather than theirs.

**None of this was compiled or run.** There is still no Android SDK here. The
schema change is written as a Room auto-migration from 25 to 26; the first real
build writes `app/schemas/.../26.json`, which is why it is not in this commit.

## Building and installing it

- Android SDK 34, JDK 17, and Gradle from the wrapper in `android/`.
- `android/app/google-services.json` is gitignored upstream and injected from a CI secret there, so it is not in this repository. Without a Firebase project of our own the app cannot receive cloud push, and it falls back to its periodic pull worker. The app still registers and still sends.
- A signing keystore for a release build, or the debug variant.
- Which server it talks to: `testServer` or `productionServer`. CI offers it as
  one choice at the top of the run and defaults to test; locally it is
  `./gradlew assembleTestServerDebug` or `assembleProductionServerDebug`.
- The send path the server uses is the gateway's cloud API (`/3rdparty/v1/messages`), so the phone registers with the cloud server and the app runs in Cloud server mode. The webhook is configured in the app, and the signing key it shows is the one the server holds as a secret.
