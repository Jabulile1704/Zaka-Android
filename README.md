# Zaka for Android

<img src="docs/icon.png" alt="The Zaka launcher icon: a two-tone rand coin with a nickel ring, a milled edge and a brass centre carrying an R, shown under a circle mask, a squircle mask, at small sizes and as a themed monochrome icon." width="620">

A personal expense tracker for Android, in Kotlin and Jetpack Compose.
Everything is stored on the device — no account, no network, nothing leaves
the phone.

This is a port of [Zaka for iPhone](https://github.com/Jabulile1704/Zaka).
Same app, same information architecture, Android's own design language.

[![CI](https://github.com/Jabulile1704/Zaka-Android/actions/workflows/ci.yml/badge.svg)](https://github.com/Jabulile1704/Zaka-Android/actions/workflows/ci.yml)

## What it looks like

A warm brass-and-mint glow behind frosted glass panels, a floating tab bar,
and Inter throughout — the same look as Zaka for iPhone, built natively in
Compose.

| Expenses | Insights | Budgets | Cards |
|:--:|:--:|:--:|:--:|
| <img src="docs/screenshots/expenses.png" width="200" alt="Expenses. December 2026 above a large Expenses title. A glass card reads Spent this month, R15,000.00, R3,000 left of your R18,000 income, with a brass progress bar. Below, a Filter button, then expenses grouped by day under Today and Mon 30 Nov, each row a glowing category dot, the category, the note and the amount. A brass add button floats above a glass tab bar."> | <img src="docs/screenshots/insights.png" width="200" alt="Insights. December 2026 with previous and next month buttons. A glass card reads Total spent R15,000 and R1,251 less than November, above six monthly bars from July to December with December in solid brass. Below, a By category panel with Takeaways R15,000 and an orange bar."> | <img src="docs/screenshots/budgets.png" width="200" alt="Budgets. A glass card with a brass ring at 83 percent beside Monthly budget R18,000 and R3,000 left, 3 days in. Below, By category cards for Rent, Groceries and Education, each showing R0 of its limit and what is left, and Takeaways at R15,000 of R600 in red, R14,400 over budget."> | <img src="docs/screenshots/cards.png" width="200" alt="Cards. Loyalty cards stacked like a wallet: Clicks ClubCard, WRewards, Smart Shopper, and Dis-Chem Benefit in front showing its barcode and Tap to show. Below, a tip that the screen brightens automatically when a barcode is shown, and Export cards as CSV."> |
| The month so far against your income, then every expense grouped by day. Tap to edit, swipe to delete, undo if that was a mistake. | Six months at a glance and where this month's money went, by category. | Your monthly income as a ring, and a limit per category that turns red when you go over. | Store cards, stacked like a wallet. Tap one to show its code at the till. |

| Add an expense | At the till |
|:--:|:--:|
| <img src="docs/screenshots/add.png" width="200" alt="The New expense sheet: a large R 0.00 amount, then category pills with coloured dots, Takeaways selected, above the number keypad."> | <img src="docs/screenshots/card-at-till.png" width="200" alt="A loyalty card shown full screen in the card's own red, with its name, the barcode and number on a white panel, Brightness boosted, and a Barcode and QR code switch."> |
| A sheet over the list: a big amount, then one of eighteen categories. A comma and a dot both work as the decimal point. | The card's own colour, the code on white and the screen at full brightness. |

### Dark mode

| Expenses | Insights | Budgets | Cards | Add |
|:--:|:--:|:--:|:--:|:--:|
| <img src="docs/screenshots/expenses-dark.png" width="160" alt="The Expenses tab in dark mode: light text on dark glass over a dim brass glow."> | <img src="docs/screenshots/insights-dark.png" width="160" alt="The Insights tab in dark mode."> | <img src="docs/screenshots/budgets-dark.png" width="160" alt="The Budgets tab in dark mode, the ring in bright brass."> | <img src="docs/screenshots/cards-dark.png" width="160" alt="The Cards tab in dark mode."> | <img src="docs/screenshots/add-dark.png" width="160" alt="The New expense sheet in dark mode."> |

Screenshots are from a seeded emulator, not real spending.

## Where this is

**Version 1.4.1.** All four sprints are done: Expenses, Insights, Budgets and
Cards, the camera scanner, CSV export, the splash and first-run tutorial, and
the Google Play release work. 1.2.0 brought the glass redesign; 1.3.0 adds a
backup you can save and restore (a JSON file, through the system file picker,
so still no network and no storage permission) and an optional app lock that
uses the phone's own fingerprint, face or screen lock, plus visible edit and
delete on cards and more card colours. 1.3.1 animates the Budgets ring and
bars and the month's spending on Expenses, so they fill in as they load.
1.3.2 makes the Settings messages (backup saved, restore refused) visible.
1.3.3 redesigns Add expense and the till card, lets a card be edited more
than once, and hardens restore and amount input after a QA pass.
1.3.4 makes the card scanner read more cards, and asks you to confirm the
number before it fills it in.
1.3.5 adds a tablet layout with a side rail, a bolder tab bar, and keeps the
income and settings when moving to a new phone.
1.3.6 lets a budget be once-off for this month, or every month.
1.3.7 redesigns adding a card (live card preview, scan from a photo, Inter
font) and gives Add expense and Add budget a calmer category icon grid.
1.3.8 lets Add budget offer all 18 categories again.
1.4.0 lets you make your own categories, each with a name and an icon, for
expenses and budgets, and drops exporting loyalty cards as CSV.
1.4.1 lets you swipe between onboarding pages, with a Back button.

| Sprint | What it delivers |
| --- | --- |
| 1 — Foundation | Gradle project, ported logic and its tests, CI, theme, documentation |
| 2 — Data and UI | Room, the Expenses, Add and Insights screens, accessibility |
| 3 — Cards | Loyalty cards, the camera scanner, CSV export, icon and splash |
| 4 — Release | Google Play |
| 1.3.0 | Backup and restore, app lock, card edit and delete, more card colours |
| 1.3.1 | Loading animations on Budgets and Expenses |
| 1.3.2 | Settings messages shown above the sheet |
| 1.3.3 | Add expense and till card redesign, card re-edit fix, QA hardening |
| 1.3.4 | Friendlier, more reliable card scanner with a confirm step |
| 1.3.5 | Tablet layout, bolder tab bar, settings kept on a new phone |
| 1.3.6 | Once-off or every-month budgets |
| 1.3.7 | Add card redesign, Inter font, category icon grid |
| 1.3.8 | All 18 categories in Add budget |
| 1.4.0 | Custom categories with icons; card CSV export removed |
| 1.4.1 | Swipe between onboarding pages |

Work is tracked as [issues](https://github.com/Jabulile1704/Zaka-Android/issues)
on the [board](https://github.com/users/Jabulile1704/projects/12).

## Documentation

| Document | What's in it |
| --- | --- |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | The two modules, the layering, and where a new file goes |
| [docs/SDLC.md](docs/SDLC.md) | Each lifecycle phase, what was done and what was skipped |
| [docs/DEVOPS.md](docs/DEVOPS.md) | Pipeline, toolchain versions, environments, releases |
| [docs/DECISIONS.md](docs/DECISIONS.md) | Why the non-obvious choices are the way they are |
| [docs/WORKFLOW.md](docs/WORKFLOW.md) | Branching, commits and pull requests |

## Running it

Open the project in Android Studio and press Run, or from the terminal:

```bash
./gradlew :app:assembleDebug
```

Tests:

```bash
./gradlew :core:test          # the ported logic: plain JVM, no SDK, no emulator
./gradlew :app:testDebugUnitTest
```

You need **JDK 17 or newer** and an Android SDK with **API 37.1**. Android
Studio installs both. `minSdk` is 26 (Android 8.0).

## Layout

```
tools/
  generate_icon.py          Draws the launcher icon and writes the vector drawables
settings.gradle.kts         The two modules
gradle/libs.versions.toml   Every dependency version, in one place
core/                       Pure Kotlin. No Android, no Compose, no Room.
  Money.kt                  Rand formatting and keypad parsing
  Ean13.kt                  Check digit, validation, the 95 modules
  Expense.kt                The domain record
  ExpenseCategory.kt        The sixteen categories, as data
  DayGroup.kt               Buckets expenses into calendar days
  SpendBreakdown.kt         Ranks and merges a month's categories
  BarcodeSymbology.kt       EAN-13, Code 128 or QR, and what each accepts
  CardDisplayMode.kt        Which form a card offers, and which it opens as
  CardNumber.kt             The last four digits
app/                        The Android app
  MainActivity.kt           Entry point, edge to edge
  ui/expenses, insights,    One package per tab
     budget, cards/
  ui/form/                  The add-expense sheet
  ui/onboarding, splash/    First run
  ui/theme/                 Colour, shape, Inter type, glass, and the theme itself
```

The dependency runs one way: `app` sees `core`, and `core` sees neither
Android nor Compose. That is what lets `./gradlew :core:test` run in seconds
on any machine with a JDK.

## Notes

Amounts accept either separator: on a South African keypad the decimal key is
`,`, so `45,50` and `45.50` both mean 45.50, while `1,234` is read as grouping
and means 1234. Display is always `R1,234.56` regardless of device locale.

Currency is fixed to Rand in `Money.kt`; change `SYMBOL` there to switch it.
