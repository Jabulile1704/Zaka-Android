# Play Store listing — Zaka for Android 1.0.0

Copy each field below into the matching box in the Play Console. Character
limits are Google's and the counts are current as written.

---

## App name

> Limit 30 characters · 22 used

```
Zaka: Expenses & Cards
```

The name alone does not say what the app is, so the short description has to
carry that weight. "Zaka" is Soweto slang for money.

---

## Short description

> Limit 80 characters · 73 used. This is the line under the icon in search
> results, and for most people it is the only sentence they will read.

```
Track what you spend in rands and keep your loyalty cards in one place.
```

---

## Full description

> Limit 4000 characters · about 2100 used.

```
Zaka is a private expense tracker for South Africa. Log what you spend in
seconds, see where your money actually went this month, and stop carrying a
wallet full of loyalty cards.

It does not ask you to sign up, and it cannot send your data anywhere.

LOG AN EXPENSE IN SECONDS
Open the app, type the amount, tap a category, save. Eighteen categories cover
ordinary South African spending — groceries, transport, rent, airtime, WiFi,
takeaways, gym and the rest. A note is optional.

Both a comma and a full stop work as the decimal point, because a keypad that
argues with you about R45,50 is a keypad you stop using.

SEE WHERE IT WENT
A donut chart or horizontal bars break the month down by category, with the
total and the average per day above it. Step back through previous months to
compare. Categories too small to read are gathered into one slice rather than
shaved into slivers.

YOUR LOYALTY CARDS, WITHOUT THE WALLET
Store your ClubCard, WRewards, Smart Shopper and the rest, and show the
barcode at the till straight from your phone. Scan a card with the camera or
type the number in. Cards are listed by name and the last four digits, never
the whole number.

NOTHING LEAVES YOUR PHONE
Zaka has no internet permission. Not "we promise not to look" — the app is
technically unable to open a network connection. There is no account, no sign
in, no analytics, no advertising and no tracking. Your expenses live in the
app's private storage on your device and nowhere else.

The only permission it asks for is the camera, only when you open the card
scanner, and only to read a barcode. No photograph is taken and no image is
stored.

TAKE YOUR DATA WITH YOU
Export everything as a CSV file whenever you like, and open it in any
spreadsheet. It is your data, in a format nothing can lock you out of.

BUILT TO BE READ
Zaka is open source. Every claim on this page can be checked against the code
at github.com/Jabulile1704/Zaka-Android, including the permission list.

Designed for Android with Material 3, including dynamic colour that follows
your wallpaper, dark mode, and full support for screen readers and larger text
sizes.
```

---

## Category and tags

| Field | Value |
|---|---|
| App or game | App |
| Category | Finance |
| Tags | Budgeting, Personal finance, Expense tracker |
| Contact email | **You must supply this.** Play shows it publicly on the listing, so use an address you are willing to publish. |
| Website | `https://github.com/Jabulile1704/Zaka-Android` |
| Privacy policy URL | `https://jabulile1704.github.io/Zaka-Android/docs/privacy-policy.html` — live. |

---

## Graphics

| Asset | Requirement | State |
|---|---|---|
| App icon | 512 × 512 PNG, 32-bit | **Done** — `icon-512.png` |
| Feature graphic | 1024 × 500 PNG or JPEG | **Done** — `feature-graphic.png` |
| Horizontal banner | 800 × 200, not a Play requirement | **Done** — `banner-800x200.png`, for anywhere wanting a 4:1 lockup |
| Phone screenshots | 2–8, min 320 px, max 3840 px, 16:9 or 9:16 | **Done** — five at 1080 × 1920 in `play/listing/screenshots/` |
| 7-inch tablet screenshots | Up to 8, min 320 px, max 3840 px, 16:9 or 9:16 | **Done** — five at 1080 × 1920 in `play/listing/screenshots-7in/` |
| 10-inch tablet screenshots | Up to 8, min 1080 px, max 7680 px, 16:9 or 9:16 | **Done** — five at 1440 × 2560 in `play/listing/screenshots-10in/` |

The five screenshots, in the order they should be uploaded:

| File | Shows |
|---|---|
| `01-expenses.png` | The month, the rate, six months of trend, and the list grouped by day |
| `02-budget.png` | What is left of the month, and five categories against their limits |
| `03-insights.png` | November by category, donut and legend |
| `04-cards.png` | Four loyalty cards, each by name and last four digits |
| `05-card-barcode.png` | A card open at the till, EAN-13 with the barcode/QR toggle |

Captured on a Pixel emulator running the real debug build against seeded data,
at exactly 1080 × 1920 — 9:16, which is what Play asks for. A 20:9 phone screen
is 1080 × 2400 and Play rejects it.

### The tablet sets

The same five screens, captured again at two tablet widths. The file names match
the phone set, so the upload order is the same in all three slots.

| Set | Pixels | Density | Layout width | Folder |
|---|---|---|---|---|
| 7-inch | **1080 × 1920** | 280 dpi | 617 dp | `screenshots-7in/` |
| 10-inch | **1440 × 2560** | 280 dpi | 823 dp | `screenshots-10in/` |

Both are 9:16 exactly. The 10-inch set has to clear a 1080 px floor on *each*
side, which 1080 × 1920 would only just meet on the short edge, so it is shot at
1440 × 2560 instead.

These are the real layout at those widths, not the phone pictures stretched. Zaka
has no separate tablet layout yet: the lists and the nav bar simply grow wider,
which is why the cards and budget screens show more empty space below the content
than the phone ones do. That is what a tablet owner would actually see, and a
screenshot that promised a two-pane layout the app does not have would be worse
than an honest empty half.

Reproducing them: set `wm size` and `wm density` on the emulator, install the
debug build, and walk the tabs. The clock is pinned to 30 November 2026 for the
capture and reverted immediately afterwards — November is the month with seeded
data in it.

No mock-ups and no retouching: what is in the picture is what the app does. The
data is invented and the clock was pinned to the end of November, for the same
reason the card numbers are invented — a screenshot of a month that has just
begun shows an empty app and a daily average equal to the whole month.

Both are generated by `tools/generate_play_graphics.py`, which imports the
launcher icon's own script rather than copying its drawing. There is one
definition of the coin in this repository; change it in `tools/generate_icon.py`
and re-run both scripts, and the launcher, the store icon and the feature
graphic stay in agreement.

The Play icon is the same coin as the launcher's, scaled up by an eighth. The
launcher version keeps the coin well inside the adaptive-icon safe zone because
a launcher may crop anything outside the middle 72 of 108dp; Play applies
nothing worse than rounded corners, so that caution would read on the store as a
small coin adrift in a big square.

---

## A note on the screenshot data

The expenses and card numbers in the screenshots are invented. The card numbers
carry valid EAN-13 check digits, because the app refuses to draw a barcode for a
number whose check digit is wrong — which is how the first set of screenshots
came out as QR codes and had to be redone.
