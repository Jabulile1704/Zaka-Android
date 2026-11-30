# Applying for production access — the four answers

After fourteen unbroken days with twelve testers, the Play Console lets you
apply for production access. The application is four free-text questions, and
**they are read by a person.** Short, specific answers from someone who clearly
ran a real test are what gets approved; generic ones get sent back.

Below is a draft of each. The parts in **`<angle brackets>`** are the parts only
you can fill in, and they are the parts that matter — they are the evidence that
the test happened. Do not submit this with the brackets still in it.

> **Write what actually happened.** If three testers never opened the app, say
> three testers never opened the app and say what you concluded from it. An
> honest account of a small test reads far better than a polished account of one
> that did not take place, and Google has seen a great deal of both.

---

## 1. How did you recruit your testers?

```
I recruited <N> testers directly: <e.g. family, friends and
classmates — people who track their spending by hand or not at all,
which is the audience the app is for>. I approached each of them
personally over WhatsApp and email, explained what the app does and
what taking part involved, and added their Google accounts to the
closed testing track individually.

I deliberately chose people in South Africa who shop where the app's
loyalty card feature is useful — Clicks, Checkers, Pick n Pay,
Woolworths and Dis-Chem — since testing a card wallet with people who
carry none of those cards would not have told me anything.
```

---

## 2. How did you gather feedback from your testers?

```
I asked each tester the same three questions directly, over WhatsApp
and email, about ten days into the test: what they tried to do that
was harder than it should have been, what they expected the app to do
that it does not, and whether they would keep using it.

<Add any other channel you actually used — a WhatsApp group, in
person, the GitHub issue tracker. Only list channels you really used.>

I recorded every reply with the date. <N of the N> testers replied.
```

---

## 3. What feedback did you receive, and what did you change?

This is the question that decides the application, and it is the one that cannot
be drafted in advance. Fill it in from `feedback-log.md`.

```
<For each substantial piece of feedback:

  - what the tester said, in their words or close to them
  - what you decided and why
  - if you changed something, what the change was>

<If a piece of feedback did not lead to a change, say so and say why.
"Two testers wanted budget limits. I decided that is a 1.1 feature
rather than something to rush into a first release" is a perfectly
good answer — it shows judgement rather than a list of promises.>

<If testers found no bugs, say that, and say what they did report:
how often they opened it, whether they kept using it past the first
day, what they found confusing. A test that surfaced no crashes is a
believable outcome for an app with 144 automated tests and no network
code. A test that surfaced nothing at all is not.>
```

---

## 4. Why do you believe your app is ready for production?

```
Zaka has been tested at three levels, not just by the closed test.

144 automated tests run on every push and every pull request, covering
the arithmetic, the database, the barcode encoding and decoding, the
state holders and the accessibility semantics. All pass. There is also
an instrumented suite that runs on an emulator in CI.

The app has been run and used by hand on a device throughout
development, not only tested automatically. That found two layout
defects the automated suite could not see, and both were fixed before
release.

The closed test then ran for fourteen days with <N> testers.
<One sentence on the outcome.>

The app's scope is deliberately small and its risk surface is close to
nothing. It has no account, no server and no INTERNET permission, so
there is no data to breach, no outage to cause and no backend to
maintain. The only permission it requests is the camera, only when the
user opens the barcode scanner. Everything a user enters stays in the
app's private storage on their device, and can be exported as CSV at
any time.

The source is public at github.com/Jabulile1704/Zaka-Android, so every
claim here — including the permission list — can be checked.
```

---

## Before you press submit

- [ ] Every `<angle bracket>` replaced with something true
- [ ] The tester count in the answers matches what the Console shows
- [ ] Question 3 names at least one real thing a real person said
- [ ] Nothing promised that is not already built
- [ ] Read it once more as if you were the reviewer: does this sound like
      someone who ran a test, or like someone who waited fourteen days?

Expect a reply in anything from a day to a week. If it is rejected, the response
says why, and you may apply again — almost always because question 3 was thin.
