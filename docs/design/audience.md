# Audience: the two choices (task X-02)

**Chosen: A, teens and adults** (decision 0002).

Who is Sixth Stone for? Two choices:

- **A. Teens and adults (13 and over).** The same as Pinfold (its decisions 0005, 0041 and 0044).
- **B. Families: everyone, children included.** The design doc's "10 and up, families". In Play
  Console this means picking an under-13 age group (9–12) as well as the older ones. The game is
  then for a *mixed audience*, and Google Play's Families policy applies.

A third choice, children only, is left out: Sixth Stone is a strategy game that adults play too.

All sources were read on 2026-12-01. Google changes these pages without dates, so a release task
reads them again before launch.

## Side by side

| | A. Teens and adults | B. Families (mixed audience) |
| --- | --- | --- |
| **Play Console target age** | 13–15, 16–17, 18+ [1] | Adds 9–12, which Google treats as children "in most locales" [1] |
| **Families policy** | Does not apply | Applies in full; breaking it can mean removal or suspension [2] |
| **Review** | Normal | Google checks the declared audience; some apps wait 7 days or longer [1] |
| **Age screen** | None (Pinfold's decision 0041) | A neutral age screen on first launch: the player types their birth date freely; the form must not start at 13 or nudge the answer [1][2] |
| **Ads for under-13s and unknown ages** | Not served to known under-13s (Play's age range, Pinfold's decision 0044) | Only from Families self-certified ad SDKs, never personalised, rated G, sent with AdMob's child age treatment [2][4] |
| **Ad fill** | As Pinfold | Child-safe ads are "a subset of the broader ads pool", so fewer ads fill [4] |
| **Ad formats** | AdMob's usual rules, ads rated PG (decision 0041) | Families rules: ads clearly apart from the game, a clear way to close full-screen ads, no ad as the app opens; ads to children must also suit them [2] |
| **Data** | As Pinfold: no advertising ID, no analytics for known under-13s (0044) | No advertising ID or device IDs from children or unknown ages; every SDK (analytics, crash reports) must be allowed for children or sit behind the age screen [2][3] |
| **Purchases** | As Pinfold: Google Play asks a parent for a supervised child [Pinfold 0044] | The same, plus Families rules: no pressure tactics, and real money kept clearly apart from game coins [2] |
| **Store rating** | Set by the IARC questionnaire, separate from the audience; ads must suit the rating [5] | The same. The audience choice does not change the rating |
| **Store benefit** | None | Can apply to the Teacher Approved programme; inclusion not guaranteed [1][2] |
| **US law (COPPA)** | Applies only once the game knows a player is under 13, for example from Play's age range (0044) | Applies to every under-13 player. Contextual ads need no parent's consent, personalised ads do [6] |
| **UK Children's Code** | Applies: it covers any service likely to be used by under-18s, and teens are in A [7] | Applies, the same way |
| **Work in the core** | None: Pinfold's ads, consent and age-range code as it is | An age screen before the tutorial, a child ad path, and an SDK check for each new SDK. The core gains this for Sixth Stone only, and the tutorial gains a screen before its first lesson |

## The risk in choice A: the game may look like it is for children

Sixth Stone has a gnome, a hedgehog, a magpie and a cozy forest. Google warns that if an app is not
for children "but your listing contains marketing elements that suggest otherwise", it "may reject
your app", and names "youthful animation or young characters in the graphic assets" as an
example [1]. Google can review the declared audience itself [2]. The US regulator (FTC) also counts
"animated characters" as one sign that an app is for children, among others such as subject matter,
language and how it is advertised; no one sign decides it [6].

Choice A holds if the store page and the game read as a strategy game for grown-ups:

- The store listing leads with the puzzle (a logic duel, ink on paper), not the cast.
- Characters stay ink doodles around the board, playful but not childish (Pinfold's decision 0005).
- Store text never says "kids", "children" or "for the whole family".
- Ads stay rated PG at most (Pinfold's decision 0041).

If Google rejects the listing anyway, the fix is to change the listing, or to move to choice B.

## What each choice changes in the money plan

The core's model holds either way: cosmetics for sale and to earn, optional rewarded ads, nothing
for sale that helps you win, charms never sold.

- **A:** nothing changes. Pinfold's ads, consent form and age-range rules apply as they are.
- **B:** rewarded ads earn less (no personalised ads for children or unknown ages, a smaller ad
  pool, and every player who skips or fakes the age screen counts as a child). Each ad network in
  mediation must be self-certified. Analytics shrinks for the same players.

## Sources

1. Google Play Console Help, [Manage target audience and app content settings](https://support.google.com/googleplay/android-developer/answer/9867159?hl=en)
2. Google Play Console Help, [Google Play Families policies](https://support.google.com/googleplay/android-developer/answer/9893335?hl=en)
3. Google Play Console Help, [Data practices in Families apps](https://support.google.com/googleplay/android-developer/answer/11043825?hl=en)
4. Google AdMob Help, [Comply with Google Play's Families Policy using AdMob](https://support.google.com/admob/answer/6223431?hl=en)
5. Google Play Console Help, [Content rating requirements for apps, games and the ads served on both](https://support.google.com/googleplay/android-developer/answer/9859655?hl=en)
6. US Federal Trade Commission, [Complying with COPPA: frequently asked questions](https://www.ftc.gov/business-guidance/resources/complying-coppa-frequently-asked-questions) (rule amended 22 April 2025)
7. UK Information Commissioner's Office, [Age appropriate design code](https://ico.org.uk/for-organisations/uk-gdpr-guidance-and-resources/childrens-information/childrens-code-guidance-and-resources/)
