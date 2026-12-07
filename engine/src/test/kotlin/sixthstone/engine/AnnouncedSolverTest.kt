package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class AnnouncedSolverTest {
    private val six = Board.of(6)

    private fun rank(outcome: Outcome): Int = when (outcome) {
        Outcome.WIN -> 2
        Outcome.DRAW -> 1
        Outcome.LOSS -> 0
    }

    /** [state] with [hands] in place of its charms. */
    private fun withHands(state: GameState, hands: Map<Player, List<Charm>>, toMove: Player = state.toMove): GameState = GameSettings(
        points = state.points,
        first = toMove,
        lines = Player.entries.associateWith(state::linesOf),
        pebbles = state.board.linesIn(state.pebbles),
        charms = hands,
    ).newGame()

    // A test position: random start lines and pebbles, then a few random lines.
    private fun randomPosition(points: Int, random: Random, hands: Map<Player, List<Charm>>, lines: Int): GameState? {
        var state = randomSettings(points, random).copy(charms = hands).newGame()
        repeat(lines) { if (!state.isOver) state = state.apply(Action.Draw(state.freeLines().random(random))).state }
        return state.takeIf { !it.isOver }
    }

    /** G-17's check: with nothing to announce, the search gives what [CharmSolver] gives. */
    @Test
    fun withNothingAnnouncedItAgreesWithTheCharmSolver() {
        for ((points, positions) in listOf(4 to 400, 5 to 300, 6 to 150)) {
            val random = Random(points * 17L)
            val board = Board.of(points)
            val plain = FoldedSolver(board)
            val charmSolver = CharmSolver(board, plain)
            var checked = 0
            var withCharms = 0
            repeat(positions) {
                // One charm a side at most on 6 points: bigger hands take seconds a position.
                val most = if (points == 6) 1 else 2
                val hands = Player.entries.associateWith { Charm.entries.shuffled(random).take(random.nextInt(most + 1)) }
                val state = randomPosition(points, random, hands, random.nextInt(6)) ?: return@repeat
                val boss = Player.entries.random(random)
                val trick = Charm.entries.filter { it != Charm.FIREFLY && it !in hands.getValue(boss) }.random(random)
                val solver = AnnouncedSolver(board, BossScript(trick, uses = 0), plain)
                checked++
                if (hands.values.any { it.isNotEmpty() }) withCharms++
                assertEquals(charmSolver.value(state).outcome, solver.outcome(state, boss), "$state, boss $boss")
            }
            assertTrue(checked > positions / 2, "only $checked of $positions positions checked on $points points")
            assertTrue(withCharms > checked * 2 / 3, "only $withCharms of $checked with charms on $points points")
        }
    }

    /**
     * The search agrees with an announced round played out through [GameState] alone, by its
     * own count of turns, on 4 and 5 points.
     */
    @Test
    fun itAgreesWithPlayingTheRoundOutThroughTheGame() {
        val scripts = listOf(
            BossScript(Charm.SNIP, uses = 1),
            BossScript(Charm.SNIP, uses = 2),
            BossScript(Charm.GNOME, uses = null, every = 2, opponentsLinesOnly = true),
            BossScript(Charm.GNOME, uses = 1),
            BossScript(Charm.MAGPIE, uses = 2),
            BossScript(Charm.MAGPIE, uses = null, every = 3),
            BossScript(Charm.PEBBLE, uses = 1),
            // Snips without a limit make long rounds, so the spacing between uses is tested.
            BossScript(Charm.SNIP, uses = null, every = 3),
            BossScript(Charm.SNIP, uses = null, every = 4),
            BossScript(Charm.GNOME, uses = null, every = 3),
        )
        // Charms the reference can rebuild a game with: no Snooze or Twin Spin, which need its history.
        val ordinary = listOf(Charm.SNIP, Charm.GNOME, Charm.MAGPIE, Charm.PEBBLE)
        // On 5 points the reference is slow from near the start, so its positions start 3 to 5 lines in.
        for ((points, positions, lines) in listOf(Triple(4, 300, 0), Triple(5, 60, 3))) {
            val random = Random(points * 31L)
            val board = Board.of(points)
            val plain = FoldedSolver(board)
            val solvers = scripts.associateWith { AnnouncedSolver(board, it, plain) }
            val references = HashMap<Pair<BossScript, Player>, Reference>()
            var checked = 0
            var differs = 0
            repeat(positions) {
                val script = scripts.random(random)
                val boss = Player.entries.random(random)
                val hands = Player.entries.associateWith { side ->
                    ordinary.filter { side != boss || it != script.charm }.shuffled(random).take(random.nextInt(2))
                }
                val state = randomPosition(points, random, hands, lines + random.nextInt(3)) ?: return@repeat
                checked++
                val reference = references.getOrPut(script to boss) { Reference(script, boss) }
                val expected = reference.outcome(state)
                assertEquals(expected, solvers.getValue(script).outcome(state, boss), "$state, boss $boss, $script")
                if (expected != CharmSolver(board, plain).value(state).outcome) differs++
            }
            // The trick changes the result in a fair share of the positions, so they test it.
            assertTrue(checked > positions / 2, "only $checked of $positions positions checked on $points points")
            assertTrue(differs > checked / 20, "the trick changed only $differs of $checked results on $points points")
        }
    }

    /**
     * The spacing between uses, on 5 points: rounds long enough for the boss to use its trick
     * several times. No charms in hand, so the reference stays small.
     */
    @Test
    fun theSpacingBetweenUsesAgreesWithPlayingTheRoundOut() {
        val board = Board.of(5)
        val plain = FoldedSolver(board)
        val random = Random(53)
        val scripts = listOf(
            BossScript(Charm.SNIP, uses = null, every = 3),
            BossScript(Charm.SNIP, uses = null, every = 4),
            BossScript(Charm.GNOME, uses = null, every = 3, opponentsLinesOnly = true),
            BossScript(Charm.MAGPIE, uses = null, every = 3),
        )
        for (script in scripts) {
            val solver = AnnouncedSolver(board, script, plain)
            for (boss in Player.entries) {
                val reference = Reference(script, boss)
                for (first in Player.entries) {
                    val empty = GameSettings(points = 5, first = first).newGame()
                    assertEquals(reference.outcome(empty), solver.outcome(empty, boss), "empty board, $first first, boss $boss, $script")
                }
                repeat(10) {
                    val state = randomPosition(5, random, emptyMap(), random.nextInt(3)) ?: return@repeat
                    assertEquals(reference.outcome(state), solver.outcome(state, boss), "$state, boss $boss, $script")
                }
            }
        }
    }

    /**
     * A boss round played out through [GameState], with the boss's turns numbered: a check on
     * [AnnouncedSolver] written another way. The boss's trick charm is put in its hand only for
     * the moment it is used. Hands may hold Snip, Gnome, Magpie and Pebble.
     */
    private inner class Reference(val script: BossScript, val boss: Player) {
        private val memo = HashMap<List<Any?>, Outcome>()

        /**
         * [since]: the boss's next turn minus the turn of its last use, at most [BossScript.every];
         * the round starts at 1, and a use is allowed when it reaches [BossScript.every]. 0 on the
         * turn a mark fizzled. [mark]: the announced use, for the boss's next turn.
         */
        private inner class Round(val state: GameState, val uses: Int, val since: Int, val mark: Action.UseCharm?, val mustDraw: Boolean)

        fun outcome(state: GameState): Outcome = search(Round(state, script.uses ?: Int.MAX_VALUE, 1, null, false))

        private fun search(round: Round): Outcome {
            val state = round.state
            val key = listOf(
                state.mask(Player.RED), state.mask(Player.BLUE), state.pebbles, state.toMove,
                state.charmsInHand(Player.RED).sorted(), state.charmsInHand(Player.BLUE).sorted(),
                round.uses, round.since, round.mark, round.mustDraw,
            )
            memo[key]?.let { return it }
            return compute(round).also { memo[key] = it }
        }

        private fun compute(round: Round): Outcome {
            val state = round.state
            val mover = state.toMove
            // The boss with a mark pending: it uses the trick there, or the trick fizzles.
            if (mover == boss && round.mark != null) {
                val armed = withHands(state, handsPlus(state, script.charm))
                val legal = armed.isLegal(round.mark) && fromThePlayer(armed, round.mark)
                val uses = round.uses - 1
                return if (legal) {
                    val after = armed.apply(round.mark).state
                    result(mover, after) { Round(after, uses, 1, null, false) }
                } else {
                    search(Round(state, uses, 0, null, true))
                }
            }
            val choices = ArrayList<Pair<GameState, Round?>>()
            if (mover == boss) {
                val since = minOf(round.since + 1, script.every)
                val announces = round.uses > 0 && since >= script.every
                for (line in state.freeLines()) {
                    val after = state.apply(Action.Draw(line)).state
                    choices.add(after to Round(after, round.uses, since, null, false))
                    if (announces && !after.isOver) {
                        val asIfToMove = withHands(after, handsPlus(after, script.charm), toMove = boss)
                        for (mark in asIfToMove.charmUses(script.charm).filter { fromThePlayer(asIfToMove, it) }) {
                            choices.add(after to Round(after, round.uses, since, mark, false))
                        }
                    }
                }
                if (!round.mustDraw) {
                    for (use in state.charmsInHand(mover).distinct().flatMap(state::charmUses)) {
                        val after = state.apply(use).state
                        choices.add(after to Round(after, round.uses, since, null, false))
                    }
                }
            } else {
                val actions = state.freeLines().map(Action::Draw) + state.charmsInHand(mover).distinct().flatMap(state::charmUses)
                for (action in actions) {
                    val after = state.apply(action).state
                    choices.add(after to Round(after, round.uses, round.since, round.mark, false))
                }
            }
            var best = Outcome.LOSS
            for ((after, next) in choices) {
                val outcome = result(mover, after) { next!! }
                if (rank(outcome) > rank(best)) best = outcome
            }
            return best
        }

        private fun result(mover: Player, after: GameState, next: () -> Round): Outcome {
            if (after.isOver) return when (after.winner) {
                null -> Outcome.DRAW
                mover -> Outcome.WIN
                else -> Outcome.LOSS
            }
            val outcome = search(next())
            return if (after.toMove == mover) outcome else outcome.flipped
        }

        private fun handsPlus(state: GameState, charm: Charm): Map<Player, List<Charm>> =
            Player.entries.associateWith { state.charmsInHand(it) + if (it == boss) listOf(charm) else emptyList() }

        // A Gnome limited to the opponent's lines may move only the player's.
        private fun fromThePlayer(state: GameState, use: Action.UseCharm): Boolean =
            !script.opponentsLinesOnly || state.ownerOf((use as Action.Gnome).from) == boss.opponent
    }

    /**
     * Announcing only ties the boss's hands: against a boss holding the same uses as charms, used
     * whenever it likes and unannounced, the player never does better than against the announced trick.
     */
    @Test
    fun announcingNeverHelpsTheBoss() {
        val random = Random(17)
        val plain = FoldedSolver(six)
        val charmSolver = CharmSolver(six, plain)
        val scripts = listOf(BossScript(Charm.SNIP, uses = 1), BossScript(Charm.GNOME, uses = 1, opponentsLinesOnly = true), BossScript(Charm.MAGPIE, uses = 2))
        var better = 0
        repeat(90) {
            val script = scripts[it % scripts.size]
            val hand = listOf(emptyList(), listOf(Charm.SNIP), listOf(Charm.GNOME)).random(random)
            val state = randomPosition(6, random, mapOf(Player.RED to hand), 2 + random.nextInt(4)) ?: return@repeat
            val announced = AnnouncedSolver(six, script, plain).outcome(state, Player.BLUE)
            val unannounced = charmSolver.value(withHands(state, mapOf(Player.RED to hand, Player.BLUE to List(script.uses!!) { script.charm }))).outcome
            val forRed = { outcome: Outcome -> if (state.toMove == Player.RED) outcome else outcome.flipped }
            assertTrue(rank(forRed(announced)) >= rank(forRed(unannounced)), "$state, $script: $announced against $unannounced")
            if (rank(forRed(announced)) > rank(forRed(unannounced))) better++
        }
        assertTrue(better > 0, "announcing never changed a result")
    }

    @Test
    fun theTrickCantAlsoBeInTheBosssHand() {
        val state = GameSettings(points = 6, charms = mapOf(Player.BLUE to listOf(Charm.SNIP))).newGame()
        assertFailsWith<IllegalArgumentException> { AnnouncedSolver(six, BossScript(Charm.SNIP, uses = 1)).outcome(state, Player.BLUE) }
    }

    @Test
    fun scriptsKeepToTheirLimits() {
        assertFailsWith<IllegalArgumentException> { BossScript(Charm.FIREFLY, uses = 1) }
        assertFailsWith<IllegalArgumentException> { BossScript(Charm.SNIP, uses = 1, opponentsLinesOnly = true) }
        assertFailsWith<IllegalArgumentException> { BossScript(Charm.SNOOZE, uses = 2) }
        assertFailsWith<IllegalArgumentException> { BossScript(Charm.GNOME, uses = null, every = 0) }
    }
}
