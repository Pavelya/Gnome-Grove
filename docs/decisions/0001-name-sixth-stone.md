# 0001: The game is called Sixth Stone

**Date:** 2026-12-01 · **Status:** accepted

## Context

"Six Stones" was a working title. The game needs a name that nobody else uses for a game. Task
X-01 listed 12 candidates and checked each in Google Play, the App Store, Steam, USPTO and EUIPO
TMview ([`docs/design/names.md`](../design/names.md)). The owner chose Sixth Stone: on 5 stones
careful play can end in a draw, and the sixth stone is the one that makes every game end in a
triangle.

## Decision

- The game's name is **Sixth Stone**.
- Store titles may add a descriptive part, for example "Sixth Stone: the triangle game". "Sim"
  may appear in the description as the name of the pencil game, never in the title.
- The permanent app ID is chosen when the app is created in the series repository. Following
  Pinfold's pattern it would be `io.github.pavelya.sixthstone`.

## Consequences

- No game and no trademark was found for "Sixth Stone", "The Sixth Stone", "6th Stone" or
  "Sixthstone" (checks of 2026-12-01 in `names.md`).
- These checks only look for obvious clashes. Before buying a domain or starting logo work, the
  owner searches the official registers once (USPTO, EUIPO, WIPO) for "sixth stone" in classes 9,
  28 and 41. A conflicting registration there reopens this decision.
- Domains were not checked.
- The World 8 boss is also called the Sixth Stone, and the tutorial's fourth lesson is "The sixth
  stone". The boss can keep its name as the title character, or get a new one; task F-04 asks.
- The docs, the code packages (`sixstones`), the series folder (`games/sixstones/`) and the tag
  prefix (`sixstones-v`) still say Six Stones. Task F-04 renames them.
