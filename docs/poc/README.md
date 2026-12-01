# Sixth Stone POC: charter

The POC asks four questions about people playing Sim. Campaign work went ahead without a test
with people ([decision 0004](../decisions/0004-poc-go-without-a-human-test.md)). So the closed
test before launch measures the questions instead, with this page's log, survey and pass marks.
The closed test task fits the week and the tester numbers below to the closed test (12 testers
or more for 14 days). At the closed test, "go" means launch as planned; "change and test again"
and "stop" hold the launch until the fix is tested.

This page sets each question's pass mark before anyone plays, says how each is measured, and
what the build must record so the numbers can be counted. The test is kept light on purpose:
testers only play and, at the end, tap one button and answer six questions. Every number comes
from the app's own log, so nothing depends on a call or an outside form.

## What we already know (from the solver only)

- On 6 points without pebbles, the second player wins with perfect play. A draw is impossible.
- Two careful random players draw 12.6 lines in a 6-point game on average, so a game takes one
  to two minutes.
- A careful beginner wins about half the time against the computer at k = 0, and about 1 in 10
  at k = 90% ([the dial table](../start-here.md#the-difficulty-dial)).

None of this has been tried by a person yet.

## The four questions

| # | Question | Measured by | Passes when |
|---|---|---|---|
| Q1 | Do people come back for another game? | Log | Both: (a) for the median tester, at least half of their finished games against the computer are followed by a new game within 2 minutes; (b) at least half the testers play on 3 or more of days 1 to 6 |
| Q2 | After a loss, can they say why they lost? | Log (in-app question), survey | At least 60% of the in-app answers are "Yes", and at least half the testers name a real cause in survey question 2 |
| Q3 | Is the 6-point board deep enough, or do players want 7 points sooner? | Log, survey | Both: at least 60% of games against the computer on days 4 to 6 are on 6 points; at most a third of testers answer "Yes" to survey question 3 |
| Q4 | Does the danger warning help or spoil the game? | Survey, log | At least half the testers answer "It helped" or "It helped at first"; at most 1 in 5 answer "It spoiled the game" |

How each is counted:

- **Q1.** Only games against the computer count toward (a); two-player games are social and
  follow their own rhythm. Any game counts toward (b). Day 0 is the day the app is first opened.
  Testers get no reminders, so a return is their own choice.
- **Q2.** After every third loss against the computer (the 3rd, 6th, 9th …), the result screen
  asks one question **before** the turning-point replay: "Do you know why you lost?" with "Yes, I
  can see the move", "Not really" and "Skip". Skips don't count. Survey question 2 checks the
  "Yes" answers are real: the owner marks an answer as a real cause if it names something on the
  board (a move, a line, being left with no safe line because of earlier moves), and not a real
  cause if it says luck, "don't know" or "the computer is too good".
- **Q3.** Testers can switch freely between 5, 6 and 7 points; 6 is the default. Days 4 to 6 show
  where players settle once the novelty is gone.
- **Q4.** The warning is on by default and can be switched off in Settings. The log records every
  switch, so "helped at first" can be checked against when testers turned it off.

"Close" below means a pass mark missed by one tester, or by 10 percentage points or less.

## The decision

After the week, the owner records one of these in `docs/decisions/`:

- **Go:** Q1 and Q2 pass. Campaign work starts. Q3 and Q4 don't block "go"; they change the plan,
  and the go record says how:
  - Q3 fails: 7 points comes earlier than World 6 (this answers [X-03](../start-here.md#open-decisions)).
  - Q4: "It helped" from most testers keeps the warning on through World 1 as planned. "It helped
    at first" from most turns it off by default after World 1. "It spoiled the game" from more than
    1 in 5 makes it off by default everywhere, with a setting to turn it on.
- **Change and test again:** Q1 is close, or Q2 fails, or Q1 clearly fails while Q2 also fails
  (losses that feel random can drive people away; fix that first). Fix what failed, then run one
  more week with at least half new testers.
- **Stop:** Q1 clearly fails (fewer than a third of testers play on 3 or more days, and the median
  tester starts a new game after fewer than 30% of games) while Q2 passes: people understand the
  game and still don't want more of it. Pictures and a campaign won't fix that. Also stop if Q1
  clearly fails again after one round of change and test again.

**No decision without numbers.** The decision needs logs from at least 5 testers. If fewer
arrive, the week is extended or more testers are found; the decision is not made on impressions
from play.

**Pass marks are fixed before the first tester plays.** If one turns out to be wrong, it is changed
on this page before the test starts. After that, a changed mark is reported in the results next to
the original.

## Testers

- 5 to 10 people with Android phones, in the game's audience: casual adults and teens
  ([decision 0002](../decisions/0002-audience-teens-and-adults.md)).
- At least 2 who play strategy or board games often, and at least 2 who rarely do.
- Nobody who worked on the game.

## The week

| Day | Tester | Owner |
|---|---|---|
| 0 | Installs the app from a link and plays one game against the computer | Sends the link and one line: "Play whenever you feel like it. On day 7 the app asks you to finish" |
| 1 to 6 | Plays whenever they like, or not at all | Nothing. No reminders: whether they come back is what Q1 measures |
| 7 | Opens the app, taps "Finish the test", answers six questions, taps "Send" | One reminder to anyone who hasn't sent by day 8 |

The tester's whole effort beyond playing is about 5 minutes. The build is an APK attached to a
GitHub Release, as for Pinfold's POC.

## The survey (inside the app)

From day 7, the menu shows "Finish the test". It asks:

1. "I want to keep playing this game." 1 (not at all) to 5 (very much)
2. "Think of the last game you lost. Why did you lose it?" (free text)
3. "After a few days, did games on 6 points start to feel the same?" Yes / A bit / No
4. "Which board did you enjoy most?" 5 / 6 / 7 points / No favourite / Only played one
5. "The danger warning (the dashed line when you touch a risky line):" It helped / It helped at
   first, then got in the way / It spoiled the game / I didn't notice it
6. "What would you change first?" (free text)

Then "Send" opens Android's share sheet with the log file, answers included. The tester sends it
to the owner by any app they like.

## What the build must record

One log file on the phone, one line per event, with no names in it. Nothing leaves the phone
unless the tester shares the file.

| Event | Fields |
|---|---|
| First open | A random tester ID made on first open, app version, date and time |
| App opened | Time |
| Game started | Time, board size (5, 6 or 7), opponent (computer with its k, or two players), who moves first, danger warning on or off |
| Move | Time, side, line index, or the charm used and its target |
| Game ended | Time, result (won, lost, draw, or left unfinished), who closed a triangle |
| "Why did you lose?" asked | The answer, or skipped |
| Turning-point replay | Opened or not |
| Setting changed | Time, setting, new value |
| Survey | The six answers |

A CLI command reads all the logs, replays every game through the engine to check the log is
consistent, and prints each question's numbers per tester and overall.

## Scope

**In the POC:** free play on 5, 6 and 7 points against the computer, with the k dial as a
difficulty setting; two players on one phone; Snip; the turning-point replay after a loss; the
danger warning with a setting; the core's rules page with Sim's text; the log, the in-app survey
and "Send". The board in Sixth Stone's look as A-01 builds it; no pictures.

**Not in the POC:** campaign, worlds, bosses, charms other than Snip, the tutorial, pictures,
music, the daily puzzle, the shop, the store release.

## Results

P-03 writes the results in `docs/poc/results.md`: each question with its numbers and pass or fail,
the most common answers to survey questions 2 and 6, and the decision record it led to.
