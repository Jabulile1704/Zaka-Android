# Play Data safety form — the answers for Zaka 1.0.0

Google Play makes you fill in a Data safety declaration before you can publish,
and then prints your answers on the store listing as "Data safety". Getting it
wrong is an enforcement matter, so the answers below are written against what
the code actually does rather than what the app intends.

The short version: **Zaka collects nothing and shares nothing**, because it has
no network access. The form becomes very short once that first answer is given.

---

## Section 1 — Data collection and security

| Question | Answer | Why |
|---|---|---|
| Does your app collect or share any of the required user data types? | **No** | "Collect" in Google's definition means transmitting data off the device. Zaka has no `INTERNET` permission, so it cannot transmit anything. Data the user types stays in the app's private storage. |
| Is all of the user data collected by your app encrypted in transit? | *Not asked* | The form skips this once you answer No above. |
| Do you provide a way for users to request that their data is deleted? | *Not asked* | Same. There is no server-side data to delete; uninstalling removes the database. |

> **The distinction that matters.** Google's definition of "collection" is
> *transmission off the device*. Data a user enters that never leaves their
> phone is **not** collected, and declaring it anyway would be inaccurate in the
> other direction. Zaka stores a great deal on the device and collects none of
> it.

---

## Section 2 — Data types

Not reached. Answering **No** in section 1 ends the data-type questionnaire.

For the record, had it been reached, these are the types the app would have had
to consider, and why each is not collected:

| Type | In the app? | Collected? |
|---|---|---|
| Financial info (purchase history) | Yes — the expenses you log | No. Stored on device only. |
| Photos or videos | No | Camera frames are read in memory to find a barcode and discarded. Nothing is captured or stored. |
| Personal identifiers | No | There is no account, no sign-in, no device or advertising ID read. |
| App activity / analytics | No | No analytics library is present. |
| Crash logs | No | No crash reporting library is present. |
| Location | No | Not requested, not read. |
| Contacts, calendar, messages, files | No | Not requested, not read. |

---

## Section 3 — Permissions

One permission is declared in the shipped manifest:

| Permission | Declared where | Purpose |
|---|---|---|
| `android.permission.CAMERA` | `app/src/main/AndroidManifest.xml` | Reading a barcode when the user opens the card scanner. Requested at that moment, not at launch. |

`android.hardware.camera.any` is declared with `required="false"`, so a device
without a camera can still install the app — typing a card number works
perfectly well.

`ACCESS_NETWORK_STATE` arrives unused inside `androidx.media3`, a transitive
dependency of CameraX, and is **removed** in the manifest with
`tools:node="remove"`. It is worth knowing this was there: the claim "this app
cannot reach the network" should be verifiable from the merged manifest, not
just from the source one.

Verify the shipped list at any time with:

```bash
./gradlew :app:processReleaseMainManifest && grep -o 'android:name="android.permission[^"]*"' app/build/intermediates/merged_manifest/release/processReleaseMainManifest/AndroidManifest.xml | sort -u
```

It should print `android.permission.CAMERA` and nothing else.

---

## Section 4 — Other declarations in the Play Console

These are separate questionnaires from Data safety, and all of them must be
completed before the app can be reviewed.

| Declaration | Answer for Zaka |
|---|---|
| Ads | Contains no ads |
| Content rating | Complete the IARC questionnaire. A finance utility with no user-generated content, no ads and no network access rates **Everyone / PEGI 3**. |
| Target audience | 18+ (an expense tracker is not directed at children). Answer **No** to "appeals to children". |
| News app | No |
| COVID-19 contact tracing | No |
| Data deletion | No account, so no deletion URL is needed. |
| Government app | No |
| Financial features | **Answer carefully: No.** Zaka records what you have already spent. It is not a banking, lending, payments, crypto or investment app, and it moves no money. Answering Yes here pulls in licensing evidence requirements that do not apply. |
| Health apps | No |
