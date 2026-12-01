# Publishing Zaka — what is done, and what only you can do

Issue #13. The app is finished and the pipeline is built. Everything left is
tied to your identity, your money or your Google account, and none of it can be
done on your behalf.

Read §1 first. Two things in it have waiting periods, and starting them late is
the only way this slips.

---

## 1. Start these today, because they have clocks on them

| | Wait | Why it blocks you |
|---|---|---|
| **Identity verification** | days to a couple of weeks | Google verifies every new personal developer account. Nothing can be published until it clears. |
| **12 testers for 14 continuous days** | **14 days minimum** | A personal account created after November 2023 must run a closed test with **at least 12 testers opted in for 14 unbroken days** before it may apply for production access. If a tester drops out and the count falls below 12, the clock restarts. |

So: create the account, start verification, and line up your twelve people
before you polish anything. Everything else in this document takes an afternoon.

**On finding twelve people.** They each need a Google account, and each must
actually opt in through the link you send — installing the app is not required,
but opting in is. Family, classmates and colleagues all count. A Google Group or
an email list is the easiest way to manage them.

The messages to send them are written and waiting in
[`play/testing/tester-invite.md`](testing/tester-invite.md): a WhatsApp version,
an email version, a day-3 reminder, the three feedback questions to ask around
day 10, and a sheet for keeping count. Aim for fourteen people, not twelve, so
that one or two going quiet does not drop you under the line.

---

## 2. Create the developer account

1. Go to <https://play.google.com/console/signup>.
2. Choose a **personal** account.
3. Pay the **$25 one-off** registration fee (about R460, and that is once, not
   yearly — Apple charges $99 every year).
4. Complete identity verification: legal name, address, and a government ID.
   The name must match the ID.

---

## 3. Publish the privacy policy

The policy is written and sits at `docs/privacy-policy.html`. Play requires it
at a public URL, and GitHub Pages serves it free from this repository.

1. Repository **Settings → Pages**.
2. **Source:** Deploy from a branch. **Branch:** `main`, **folder:** `/ (root)`.
   Leave **Custom domain** empty — the github.io address needs none, and
   setting one changes the URL Play has on file.
3. Save, and wait a minute or two.
4. Confirm it loads:

```
https://jabulile1704.github.io/Zaka-Android/docs/privacy-policy.html
```

That is the URL to paste into the Play Console. Check it in a browser before you
paste it — a privacy policy URL that 404s is a rejection.

---

## 4. Generate the upload key

**This key is yours alone. If you lose it you cannot update the app** — you
would have to publish a new listing under a new package name and your users
would not be upgraded. Back it up somewhere you will still have in five years.

```bash
keytool -genkeypair -v -keystore upload.jks -alias zaka-upload -keyalg RSA -keysize 4096 -validity 10000
```

Answer the prompts and choose a strong password. Keep `upload.jks` **out of the
repository** — it is already covered by `.gitignore`, and committing it would
mean anyone who cloned the repo could sign releases as you.

Then add four repository secrets under **Settings → Secrets and variables →
Actions**, exactly these names, which `release.yml` and `app/build.gradle.kts`
already read:

| Secret | Value |
|---|---|
| `ZAKA_KEYSTORE_BASE64` | `base64 -i upload.jks \| pbcopy` and paste |
| `ZAKA_KEYSTORE_PASSWORD` | the keystore password |
| `ZAKA_KEY_ALIAS` | `zaka-upload` |
| `ZAKA_KEY_PASSWORD` | the key password |

Until those exist the release workflow still runs and still produces a bundle —
it is just unsigned, and Play will not accept it. **Every release on the
releases page so far is unsigned for this reason**, v1.1.0 included.

Once the four secrets are in place, cut the next version rather than re-cutting
an old one — the tag is checked against `versionName`, and a tag that has
already been published is a tag somebody may have downloaded:

```bash
# bump versionName and versionCode in app/build.gradle.kts first
git tag v1.1.1 && git push origin v1.1.1
```

The signed `.aab` is then on the workflow run and the release page. Confirm the
run says "Signed with the upload key" and not the unsigned warning.

---

## 5. Graphics — done

Every asset the listing needs is in `play/listing/`:

| Asset | Size | File |
|---|---|---|
| App icon | 512 × 512 | `icon-512.png` |
| Feature graphic | 1024 × 500 | `feature-graphic.png` |
| Phone screenshots | 1080 × 2400 | `screenshots/01` … `05` |

Regenerate the first two at any time with:

```bash
python3 tools/generate_play_graphics.py
```

---

## 6. Create the app and upload

1. Play Console → **Create app**. Name `Zaka: Expenses & Cards`, English (South
   Africa), **App**, **Free**.
2. **Store listing** — paste from `play/listing/store-listing.md` and upload the
   five screenshots in `play/listing/screenshots/`.
3. **Data safety** — answer from `play/data-safety.md`. The first answer is
   **No**, and that ends most of the form.
4. **Content rating** — complete the IARC questionnaire. It should come back
   Everyone / PEGI 3.
5. Complete the remaining declarations in the dashboard: ads (none), target
   audience (18+), news (no), financial features (**no** — read the note in the
   data safety document before answering this one), health (no).
6. **Testing → Closed testing** → create a track, add your twelve testers,
   upload the signed `.aab`, and send them the opt-in link.

Then the 14 days start, and you wait.

---

## 7. After the 14 days

1. Confirm the Console shows 12 testers opted in for 14 continuous days.
2. **Apply for production access.** Four free-text questions, read by a person.
   Drafts for all four are in
   [`play/testing/production-access-answers.md`](testing/production-access-answers.md),
   with the parts only you can fill in marked. Question 3 — what feedback you
   got and what you did about it — is the one that decides the application, and
   it is why you should keep
   [`play/testing/feedback-log.md`](testing/feedback-log.md) as the test runs
   rather than trying to remember on day 14.
3. On approval, promote the release to production.
4. Expect review to take anything from a few hours to a few days for a first
   app.

---

## Where things stand

| | |
|---|---|
| App built, tested and run on a device | **Done** |
| Release pipeline, tag-driven, version-checked | **Done** |
| v1.1.0 tagged | **Done**, but unsigned |
| Privacy policy written | **Done** — `docs/privacy-policy.html` |
| Store listing copy | **Done** — `play/listing/store-listing.md` |
| Data safety answers | **Done** — `play/data-safety.md` |
| Five phone screenshots | **Done** — `play/listing/screenshots/` |
| 512 icon and feature graphic | **Done** — `play/listing/` |
| Developer account and $25 | **Done** — 30 November 2026 |
| Identity verification | **Yours** |
| Upload key and the four secrets | **Yours** |
| GitHub Pages switched on | **Yours** — one toggle |
| Contact email on the listing | **Yours** — it is shown publicly |
| 12 testers × 14 days | **Yours** — invites drafted in `play/testing/` |
| Production access application | **Yours** — answers drafted in `play/testing/` |
