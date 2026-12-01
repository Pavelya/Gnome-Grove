# 0002: Audience: teens and adults, as Pinfold

**Date:** 2026-12-01 · **Status:** accepted

## Context

The design doc aimed Sixth Stone at "10 and up, families". On Google Play an audience under 13
brings in the Families policy. Task X-02 compared two choices, with sources
([`docs/design/audience.md`](../design/audience.md)):

- **Teens and adults**, the same as Pinfold.
- **Families**: everyone, children included. This needs a neutral age screen on first launch,
  child-safe ads from self-certified ad networks only, an SDK check for children, and a longer
  review. Rewarded ads earn less. The gain is a chance at Google's Teacher Approved programme.

The owner chose teens and adults.

## Decision

- Sixth Stone is made for **casual teens and adults**. In Play Console its target age groups are
  13–15, 16–17 and 18 and over. It is not "Designed for Families".
- **It follows Pinfold's decisions** for the audience (0005), ads and consent (0041) and US state
  age laws (0044): no age question, ads rated PG at most, no advertising ID, and Google Play's age
  range read on every launch. A player under 13 can still play, with no ads and no analytics.
- **The store page reads as a strategy game for grown-ups**, because the gnome, the animals and
  the forest could make it look like a children's game:
  - It leads with the puzzle (a logic duel, ink on paper), not the cast.
  - Its text never says "kids", "children" or "for the whole family".
  - The characters stay ink doodles around the board, playful but not childish.

## Consequences

- The core needs nothing new for the audience: Sixth Stone uses Pinfold's ads, consent and
  age-range code as they come out of G-30.
- If Pinfold changes decision 0005, 0041 or 0044, Sixth Stone's audience is checked again.
- Google can review the declared audience itself and may reject a listing that looks made for
  children. If it does, the first fix is the listing; moving to Families needs a new decision.
- The store listing task and the launch task read the sources in `audience.md` again, since
  Google changes those pages without notice.
- Teacher Approved and marketing to families are out.
