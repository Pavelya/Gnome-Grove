# Sixth Stone

**Sixth Stone** is a future Android game built on the paper-and-pencil game *Sim*:
two players take turns drawing lines between six points, and whoever closes a triangle in their
own colour loses. It is the second game in a series of paper games, after
[Pinfold](https://github.com/Pavelya/dots).

This repository is Sixth Stone's workspace until the series repository exists. It holds the game's
rules, solver and computer opponent as plain Kotlin, a terminal version, and the design pages.
The Android app comes later, built on the series' shared core.

- [`docs/start-here.md`](docs/start-here.md): the plan. Start here.
- [`docs/engine.md`](docs/engine.md): the solver and the 6-point table.
- [GitHub Issues](https://github.com/Pavelya/Gnome-Grove/issues): every task and its status, one
  pull request per issue. How a task is picked up and finished: [`CLAUDE.md`](CLAUDE.md).

## Layout

| Module   | What it is |
|----------|------------|
| `engine` | Pure Kotlin/JVM library (JVM 17 bytecode, standard library only): rules, solver, computer opponent. |
| `cli`    | Terminal game and tools, built on `engine`. |

## Build

Needs JDK 21.

```sh
./gradlew :engine:test :cli:test :cli:installDist
cli/build/install/cli/bin/cli version
cli/build/install/cli/bin/cli solve 6   # who wins 6 points, and how long the solver takes
```
