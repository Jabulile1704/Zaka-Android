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
Open the app, type the amount, tap a category, save. Sixteen categories cover
ordinary South African spending — groceries, transport, rent, airtime, WiFi,
takeaways, haircut and the rest. A note is optional.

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
| Privacy policy URL | `https://jabulile1704.github.io/Zaka-Android/privacy-policy.html` — live only once you enable GitHub Pages; see the release checklist. |

---

## Graphics

| Asset | Requirement | State |
|---|---|---|
| App icon | 512 × 512 PNG, 32-bit | **To be exported.** `tools/generate_icon.py` draws the source; the Play icon is a flat 512 PNG, not the adaptive pair the app ships. |
| Feature graphic | 1024 × 500 PNG or JPEG | **To be made.** Required for every listing. |
| Phone screenshots | 2–8, min 320 px, max 3840 px | **Done** — five at 1080 × 2400 in `play/listing/screenshots/`. |
| Tablet screenshots | Optional | Not supplied. Only affects tablet-store placement. |

The five screenshots, in the order they should be uploaded:

| File | Shows |
|---|---|
| `01-expenses.png` | The list, grouped by day, with the month total pinned at the bottom |
| `02-insights.png` | November broken down by category, donut and legend |
| `03-cards.png` | Four loyalty cards, each by name and last four digits |
| `04-card-barcode.png` | A card open at the till, EAN-13 with the barcode/QR toggle |
| `05-add-expense.png` | Adding an expense, with the comma decimal point visible |

They were captured on a Pixel emulator running the real debug build against
seeded data. No mock-ups and no retouching: what is in the picture is what the
app does.

---

## A note on the screenshot data

The expenses and card numbers in the screenshots are invented. The card numbers
carry valid EAN-13 check digits, because the app refuses to draw a barcode for a
number whose check digit is wrong — which is how the first set of screenshots
came out as QR codes and had to be redone.
