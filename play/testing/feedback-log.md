# Closed test — feedback log

Everything a tester said, with the date. This is the raw material for question 3
of the production access application, which is the question that decides it.

Record things as they are said, including the vague ones ("it's fine I guess")
and the ones you disagree with. Editing at this stage loses the detail that
makes the application read as real.

---

## Dates

| | |
|---|---|
| Track created | |
| Twelfth tester opted in | |
| Earliest apply date (+14 days) | |
| Applied | |
| Outcome | |

---

## Entries

Copy this block per piece of feedback.

```
### <date> — <tester>

What they said:
>

What I decided:

Changed anything? (commit or issue, or "no — because …")
```

---

### Example of the shape to aim for

Delete this once you have real entries. It is here so the format is obvious,
not as something to copy into the application.

```
### 4 December — Thandi

What they said:
> I kept trying to tap the amount on the list to fix a typo and nothing
> happened, I didn't realise you open the whole row.

What I decided:
Real friction, and the second person to hit it. The row does open on tap,
but nothing signals that the amount itself is editable.

Changed anything?
No code change during the test — I did not want to ship a build mid-test
and reset anyone's experience. Logged as issue #NN for 1.0.1.
```

---

## Testers who did not respond

Worth recording too. "Four of twelve never replied" is a finding about how
much a casual tester will give you, and it is a more honest answer than
implying all twelve were engaged.

| Tester | Opted in | Opened the app | Replied |
|---|---|---|---|
| | | | |
