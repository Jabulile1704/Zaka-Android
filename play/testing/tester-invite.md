# Recruiting the twelve testers

Google requires **at least 12 testers opted in for 14 unbroken days** before a
personal developer account may apply for production access. This page has the
messages to send, what to ask people for, and a sheet for keeping count.

---

## Before you send anything

1. In the Play Console, create a **Closed testing** track and upload the signed
   `.aab`.
2. Add your testers. The easiest way is an **email list** pasted straight into
   the track — a Google Group also works and is easier to change later.
3. Copy the **opt-in URL** the Console gives you. It looks like
   `https://play.google.com/apps/testing/com.jabulile.zaka`.
4. Only then send the messages below, with that link pasted in.

**What counts.** A tester counts once they have *opted in* through that link
with the Google account you listed. They do not have to install the app for the
count, but a tester who never opens it gives you nothing to write about later —
and you will be asked what you learned. Aim for fourteen or fifteen people so a
couple going quiet does not drop you under twelve.

---

## WhatsApp — the first message

Short, because long messages do not get read on WhatsApp.

```
Hey! I built an app and I need 12 people to test it before Google
will let me publish it properly. Takes 2 minutes and it's free.

Zaka is an expense tracker for SA — you log what you spend, it shows
you where your money went, and it holds your Clicks/Checkers/Pick n
Pay cards so you can scan them at the till from your phone.

Two things:
1. Tap this and press "Become a tester": <OPT-IN LINK>
2. Then install it from the Play Store link on that same page.

I need you to stay a tester for 2 weeks — that's Google's rule, not
mine. Please don't opt out before then or my clock restarts.

Which Gmail address should I add? I need it before the link works
for you.
```

> Ask for the Gmail address **first** if you have not already added them: the
> opt-in link only works for accounts listed on the track, and "it says I don't
> have access" is the message you will otherwise get twelve times.

---

## Email — for people who will want more context

```
Subject: Can you test my app for two weeks?

Hi <name>,

I've built an Android app called Zaka and I need twelve testers before
Google will let me publish it to the Play Store. I'd really appreciate
it if you were one of them.

It's an expense tracker made for South Africa. You log what you spend,
it breaks the month down by category, and it stores your loyalty cards
so you can show the barcode at the till instead of carrying them. It
has no account and no internet permission at all — nothing you type
leaves your phone.

What I need:

  1. Reply with the Gmail address you use on your phone, so I can add
     you to the test.
  2. Once I confirm, open this link and press "Become a tester":
     <OPT-IN LINK>
  3. Install it from the Play Store link on that page.
  4. Stay opted in for two weeks. Google requires twelve testers for
     fourteen unbroken days, and if the number drops below twelve the
     fourteen days start again.

Using it is optional but it's the useful part. If you do log a few
expenses, tell me anything that annoyed you — that's exactly what I
have to report back to Google at the end.

Thanks,
Jabulile
```

---

## The reminder, around day 3

Most people mean to and forget. Send this to anyone who has not opted in:

```
Hey, just checking — did the tester link work for you?
<OPT-IN LINK>
I need 12 people opted in before the two weeks can start counting,
and I'm at <N> so far. Shout if it gives you an error.
```

---

## Asking for feedback, around day 10

You will be asked what feedback you gathered and what you did about it, so
gather some. Keep it to three questions people will actually answer:

```
Quick favour — three questions about Zaka, one line each is fine:

1. What did you try to do that was harder than it should have been?
2. Is there anything you expected it to do that it doesn't?
3. Would you keep using it? Honest answer is more useful than a kind one.
```

Anything that comes back goes in `feedback-log.md` next to this file, with the
date. That log is what you will summarise for Google — and "no feedback
received" is a poor answer to a question they ask every applicant.

---

## Keeping count

Fill this in as people opt in. The Console shows the current tester count, but
it does not tell you who is missing.

| # | Name | Gmail address | Added to track | Opted in | Notes |
|---|---|---|---|---|---|
| 1 | | | | | |
| 2 | | | | | |
| 3 | | | | | |
| 4 | | | | | |
| 5 | | | | | |
| 6 | | | | | |
| 7 | | | | | |
| 8 | | | | | |
| 9 | | | | | |
| 10 | | | | | |
| 11 | | | | | |
| 12 | | | | | |
| 13 | | | | | *spare* |
| 14 | | | | | *spare* |

**Day 14 is counted from the day the twelfth person opts in, not from the day
you created the track.** Write that date here once you know it:

```
Twelfth tester opted in:  ____________
Earliest apply date:      ____________  (+14 days)
```
