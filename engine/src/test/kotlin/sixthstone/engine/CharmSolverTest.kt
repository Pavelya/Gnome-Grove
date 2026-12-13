package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class CharmSolverTest {
    private val six = Board.of(6)

    /** Win, loss or draw for the side to move, by trying every action through [GameState] alone. */
    private fun bruteForce(state: GameState, memo: MutableMap<List<Any>, Outcome> = HashMap()): Outcome {
        // Everything the rules look at, and nothing else (not the history's order).
        val key = listOf(
            state.mask(Player.RED), state.mask(Player.BLUE), state.pebbles, state.toMove, state.twinSpinLines,
        ) + Player.entries.flatMap { listOf(state.charmsInHand(it).sorted(), state.hasSnoozed(it)) }
        memo[key]?.let { return it }
        return bruteForceUncached(state, memo).also { memo[key] = it }
    }

    private fun bruteForceUncached(state: GameState, memo: MutableMap<List<Any>, Outcome>): Outcome {
        var best = Outcome.LOSS
        val actions = state.freeLines().map(Action::Draw) +
            state.charmsInHand(state.toMove).distinct().filter { it != Charm.FIREFLY }.flatMap(state::charmUses)
        for (action in actions) {
            val after = state.apply(action).state
            val outcome = when (val ending = after.ending) {
                is Ending.TriangleClosed -> if (ending.loser == state.toMove) Outcome.LOSS else Outcome.WIN
                Ending.Draw -> Outcome.DRAW
                null -> bruteForce(after, memo).let { if (after.toMove == state.toMove) it else it.flipped }
            }
            if (outcome == Outcome.WIN) return Outcome.WIN
            if (outcome == Outcome.DRAW) best = Outcome.DRAW
        }
        return best
    }

    /** The search follows the same rules as the game: on 4 and 5 points it agrees with trying everything. */
    @Test
    fun theSearchAgreesWithTryingEveryAction() {
        theSearchAgreesWithTryingEveryAction(points = 4, positions = 1500)
        theSearchAgreesWithTryingEveryAction(points = 5, positions = 150)
    }

    private fun theSearchAgreesWithTryingEveryAction(points: Int, positions: Int) {
        val random = Random(points.toLong())
        val solver = CharmSolver(Board.of(points))
        // A second solver, so the outcome search can't read what the value search found.
        val outcomes = CharmSolver(Board.of(points))
        var withCharms = 0
        repeat(positions) {
            var state = randomCharmSettings(points, random).newGame()
            if (state.isOver) return@repeat
            // Start some positions in the middle of a Twin Spin.
            if (random.nextInt(4) == 0 && state.freeLines().size >= 2) {
                state = GameSettings(
                    points = points,
                    first = state.toMove.opponent,
                    lines = Player.entries.associateWith { state.linesOf(it) },
                    pebbles = state.board.linesIn(state.pebbles),
                    charms = Player.entries.associateWith { state.charmsInHand(it) } +
                        (state.toMove.opponent to state.charmsInHand(state.toMove.opponent) + Charm.TWIN_SPIN),
                ).newGame().apply(Action.TwinSpin).state
            }
            if (Player.entries.any { state.charmsInHand(it).isNotEmpty() }) withCharms++
            val outcome = bruteForce(state)
            assertEquals(outcome, solver.value(state).outcome, "$state")
            assertEquals(outcome, outcomes.outcome(state), "$state")
        }
        assertTrue(withCharms > positions * 2 / 3, "only $withCharms of $positions with charms")
    }

    /** Without charms the charm solver is the plain one. */
    @Test
    fun withoutCharmsItValuesAsTheFoldedSolver() {
        val random = Random(6)
        val plain = FoldedSolver(six)
        val solver = CharmSolver(six)
        repeat(500) {
            var state = randomSettings(6, random).copy(charms = emptyMap()).newGame()
            repeat(random.nextInt(8)) { if (!state.isOver) state = state.apply(Action.Draw(state.freeLines().random(random))).state }
            if (state.isOver) return@repeat
            assertEquals(plain.value(state), solver.value(state), "$state")
            // A Firefly in hand changes nothing.
            val withFirefly = GameSettings(
                points = 6,
                first = state.toMove,
                lines = Player.entries.associateWith { state.linesOf(it) },
                pebbles = six.linesIn(state.pebbles),
                charms = mapOf(state.toMove to listOf(Charm.FIREFLY)),
            ).newGame()
            assertEquals(plain.value(state), solver.value(withFirefly))
        }
        assertEquals(0, solver.charmPositions)
    }

    /** A position's value is the best value of its actions, whatever charms both sides hold. */
    @Test
    fun aPositionIsWorthItsBestAction() {
        val random = Random(66)
        val solver = CharmSolver(six)
        repeat(200) {
            // One charm a side at most, a few lines in: bigger hands take seconds a position.
            val hands = Player.entries.associateWith { listOfNotNull(Charm.entries.random(random).takeIf { random.nextBoolean() }) }
            var state = randomSettings(6, random).copy(charms = hands).newGame()
            repeat(3 + random.nextInt(6)) { if (!state.isOver) state = state.apply(randomAction(state, random)).state }
            if (state.isOver) return@repeat
            val value = solver.value(state)
            val actions = solver.actionValues(state)
            val best = actions.values.reduce { a, b -> if (b.betterThan(a)) b else a }
            assertEquals(value.outcome, best.outcome, "$state")
            if (value.outcome != Outcome.DRAW) assertEquals(value, best, "$state")
            assertTrue(solver.bestActions(state).all { !best.betterThan(actions.getValue(it)) })
        }
    }

    /**
     * The win-or-loss search gives the value's outcome, for a position and for each of its
     * actions, on 6 and 7 points with charms in both hands.
     */
    @Test
    fun theOutcomeSearchGivesTheValuesOutcome() {
        for (points in listOf(6, 7)) {
            val random = Random(points * 11L)
            val board = Board.of(points)
            val values = CharmSolver(board)
            val outcomes = CharmSolver(board)
            var checked = 0
            repeat(if (points == 6) 150 else 100) {
                val hands = Player.entries.associateWith { listOfNotNull(Charm.entries.random(random).takeIf { random.nextBoolean() }) }
                var state = randomSettings(points, random).copy(charms = hands).newGame()
                // Deep enough on 7 points that a full search with a Pebble in hand stays quick.
                repeat((if (points == 6) 3 else 9) + random.nextInt(6)) { if (!state.isOver) state = state.apply(randomAction(state, random)).state }
                if (state.isOver) return@repeat
                assertEquals(values.value(state).outcome, outcomes.outcome(state), "$state")
                for ((action, value) in values.actionValues(state)) {
                    assertEquals(value.outcome, outcomes.actionOutcome(state, action), "$action in $state")
                }
                checked++
            }
            assertTrue(checked > (if (points == 6) 75 else 25), "only $checked positions on $points points")
        }
    }

    @Test
    fun aSnipInHandTurnsTheLostEmptyBoardIntoAWin() {
        val plain = FoldedSolver(six)
        val empty = GameSettings(points = 6).newGame()
        assertEquals(Outcome.LOSS, plain.value(empty).outcome)
        val snip = GameSettings(points = 6, charms = mapOf(Player.RED to listOf(Charm.SNIP))).newGame()
        val solver = CharmSolver(six, plain)
        assertEquals(Outcome.WIN, solver.value(snip).outcome)
    }

    @Test
    fun aSecondSnoozeIsWorthNothing() {
        val solver = CharmSolver(six)
        val one = GameSettings(points = 6, charms = mapOf(Player.RED to listOf(Charm.SNOOZE))).newGame().play("0-1 2-3")
        val two = GameSettings(points = 6, charms = mapOf(Player.RED to listOf(Charm.SNOOZE, Charm.SNOOZE))).newGame().play("0-1 2-3")
        assertEquals(solver.value(one), solver.value(two))
        // Red snoozed and blue drew 4-5. Red still holds a Snooze it can't use, so it's worth what no charm is.
        val used = two.apply(Action.Snooze).state.play("4-5")
        assertEquals(Player.RED, used.toMove)
        assertEquals(FoldedSolver(six).value(used.mask(Player.RED), used.mask(Player.BLUE)), solver.value(used))
    }

    // Firefly

    @Test
    fun fireflyMarksEveryLineThatStillWins() {
        val plain = FoldedSolver(six)
        val solver = CharmSolver(six, plain)
        // Blue, second on 6 points, is winning after any first line.
        val state = GameSettings(points = 6, charms = mapOf(Player.BLUE to listOf(Charm.FIREFLY))).newGame().play("0-1")
        val winning = plain.lineValues(state).filterValues { it.outcome == Outcome.WIN }.keys
        assertTrue(winning.isNotEmpty())
        assertEquals(winning.toSet(), solver.fireflyLines(state).toSet())
    }

    @Test
    fun withNoWinningLineFireflyMarksTheLinesThatPutTheLossOffLongest() {
        val plain = FoldedSolver(six)
        val solver = CharmSolver(six, plain)
        val state = GameSettings(points = 6, charms = mapOf(Player.RED to listOf(Charm.FIREFLY))).newGame()
        val values = plain.lineValues(state)
        assertTrue(values.values.none { it.outcome == Outcome.WIN })
        val longest = values.values.maxOf { it.linesToEnd }
        assertEquals(values.filterValues { it.linesToEnd == longest }.keys, solver.fireflyLines(state).toSet())
    }

    @Test
    fun withNoWinningLineFireflyMarksTheLinesThatDraw() {
        // 5 points: perfect play draws, so no first line wins and the drawing ones are marked.
        val board = Board.of(5)
        val state = GameSettings(points = 5).newGame()
        val values = Solver(board).lineValues(state)
        assertTrue(values.values.none { it.outcome == Outcome.WIN })
        assertEquals(values.filterValues { it.outcome == Outcome.DRAW }.keys, CharmSolver(board).fireflyLines(state).toSet())
    }

    @Test
    fun fireflyCountsTheCharmsInHand() {
        // The empty board loses for the first player, but with a Snip in hand some first lines win.
        val solver = CharmSolver(six)
        val state = GameSettings(points = 6, charms = mapOf(Player.RED to listOf(Charm.FIREFLY, Charm.SNIP))).newGame()
        val marked = solver.fireflyLines(state)
        assertTrue(marked.isNotEmpty())
        for (line in marked) assertEquals(Outcome.WIN, solver.actionValue(state, Action.Draw(line)).outcome)
    }

    @Test
    fun aFireflyHasNoValueOfItsOwn() {
        val state = GameSettings(points = 6, charms = mapOf(Player.RED to listOf(Charm.FIREFLY))).newGame()
        assertFailsWith<IllegalArgumentException> { CharmSolver(six).actionValue(state, Action.Firefly) }
        assertTrue(Action.Firefly !in CharmSolver(six).actionValues(state))
    }

    // Twin Spin

    @Test
    fun aTwinSpunTurnIsValuedAsOneTurn() {
        val solver = CharmSolver(six)
        val state = GameSettings(points = 6, charms = mapOf(Player.RED to listOf(Charm.TWIN_SPIN))).newGame()
            .play("0-1 2-3").apply(Action.TwinSpin).state
        assertEquals(2, state.twinSpinLines)
        val values = solver.actionValues(state)
        // Every first line keeps blue on move: its value is blue's, not flipped.
        for ((action, value) in values) {
            val after = state.apply(action).state
            if (!after.isOver) {
                assertEquals(Player.BLUE, after.toMove)
                assertEquals(solver.value(after).outcome, value.outcome, "$action")
            }
        }
    }
}
