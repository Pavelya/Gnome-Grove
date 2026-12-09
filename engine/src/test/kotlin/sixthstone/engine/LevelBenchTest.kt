package sixthstone.engine

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

class LevelBenchTest {
    private val player = LevelSetup.PLAYER
    private val computer = LevelSetup.COMPUTER

    /** A random level on [points] points: start lines, pebbles, fog, charms for both sides, and the dial. */
    private fun randomLevel(points: Int, random: Random, charms: List<Charm> = Charm.entries): LevelSetup {
        val board = Board.of(points)
        while (true) {
            val shuffled = board.lines.shuffled(random)
            val mine = shuffled.take(random.nextInt(3))
            val theirs = shuffled.drop(2).take(random.nextInt(4))
            val pebbles = shuffled.drop(5).take(random.nextInt(2))
            val k = random.nextDouble()
            val level = runCatching {
                LevelSetup(
                    points = points,
                    playerFirst = random.nextBoolean(),
                    playerLines = mine,
                    computerLines = theirs,
                    pebbles = pebbles,
                    fogged = theirs.filter { random.nextBoolean() },
                    computer = ComputerSettings(k, random.nextDouble(), holdsOut = random.nextBoolean()),
                    playerCharms = charms.shuffled(random).take(random.nextInt(3)),
                    computerCharms = charms.shuffled(random).take(random.nextInt(2)),
                    drawCountsAsPass = random.nextBoolean(),
                )
            }
            level.getOrNull()?.let { return it }
        }
    }

    /**
     * Replays [end] from [level]'s start and checks every move of [side]: no line that closes its
     * own triangle while a safe line exists, and none while it holds a charm it can use instead.
     */
    private fun assertNeverClosesOnPurpose(level: LevelSetup, end: GameState, side: Player) {
        var state = level.start()
        for (turn in end.history) {
            val action = turn.action
            if (turn.player == side && action is Action.Draw && state.closesTriangle(side, action.line)) {
                assertTrue(state.safeLines(side).isEmpty(), "Closed its own triangle with a safe line left: $state, then $action")
                val usable = state.charmsInHand(side).filter { it != Charm.FIREFLY && state.unusable(it) == null }
                assertTrue(usable.isEmpty(), "Closed its own triangle while it could use $usable: $state")
            }
            state = state.apply(action).state
        }
        assertEquals(end, state)
    }

    @Test
    fun noStandInClosesItsOwnTriangleWhileASafeLineExists() {
        val random = Random(6)
        val memory = BenchMemory()
        for (points in 4..6) {
            repeat(12) {
                val level = randomLevel(points, random)
                val bench = LevelBench(level, memory)
                for (standIn in StandIn.entries) {
                    repeat(4) {
                        val end = bench.play(standIn, random.nextLong())
                        assertNeverClosesOnPurpose(level, end, player)
                        // The computer too, when charms make it a bench player.
                        if (level.computerCharms.isNotEmpty()) assertNeverClosesOnPurpose(level, end, computer)
                    }
                }
            }
        }
    }

    @Test
    fun onSevenPointsNoStandInClosesItsOwnTriangleWhileASafeLineExists() {
        val random = Random(7)
        val memory = BenchMemory()
        repeat(4) {
            val level = randomLevel(7, random, charms = emptyList())
            val bench = LevelBench(level, memory)
            for (standIn in StandIn.entries) {
                repeat(5) { assertNeverClosesOnPurpose(level, bench.play(standIn, random.nextLong()), player) }
            }
        }
    }

    @Test
    fun theSameSeedRepeatsTheSameGames() {
        val random = Random(11)
        repeat(6) {
            val level = randomLevel(6, random)
            for (standIn in StandIn.entries) {
                val seed = random.nextLong()
                // A new memory each time: what is remembered must not change a game.
                val first = LevelBench(level).play(standIn, seed)
                val second = LevelBench(level).play(standIn, seed)
                assertEquals(first.history, second.history, "$standIn on $level")
            }
            assertEquals(LevelBench(level).runAll(5, seed = 3), LevelBench(level).runAll(5, seed = 3))
        }
    }

    @Test
    fun differentSeedsPlayDifferentGames() {
        val bench = LevelBench(LevelSetup(computer = ComputerSettings(0.5)))
        val games = (0L until 20L).map { bench.play(StandIn.AVERAGE, it).history }.toSet()
        assertTrue(games.size > 15, "Only ${games.size} different games in 20 seeds")
    }

    @Test
    fun onAnEmptySixPointBoardThePlayerCanWinOnlyMovingSecond() {
        val second = LevelBench(LevelSetup(playerFirst = false)).prove()
        assertTrue(second.canBeWon, "Moving second: $second")
        val first = LevelBench(LevelSetup(playerFirst = true)).prove()
        assertFalse(first.canBeWon, "Moving first: $first")
        assertEquals(Outcome.LOSS, first.value.outcome)
        // The 6-point game: the first player loses on the last line (docs/start-here.md).
        assertEquals(Value(Outcome.WIN, 15), second.value)
        assertEquals(Value(Outcome.LOSS, 15), first.value)
    }

    /** docs/engine.md, "Searching with charms": a Snip wins the empty board for the first player, two Snips each lose it. */
    @Test
    fun theProofCountsBothSidesCharms() {
        assertEquals(Value(Outcome.WIN, 15), LevelBench(LevelSetup(playerCharms = listOf(Charm.SNIP))).prove().value)
        val bothSnip = LevelSetup(playerCharms = listOf(Charm.SNIP), computerCharms = listOf(Charm.SNIP))
        assertEquals(Value(Outcome.LOSS, 17), LevelBench(bothSnip).prove().value)
        // A Firefly changes nothing on the board, so it can't make a level winnable.
        assertFalse(LevelBench(LevelSetup(playerCharms = listOf(Charm.FIREFLY))).prove().canBeWon)
    }

    @Test
    fun theProofLiftsTheFog() {
        val plain = LevelSetup(playerFirst = false, playerLines = lines("0-1"), computerLines = lines("2-3 0-4 1-5"))
        val fogged = plain.copy(fogged = lines("2-3 1-5"))
        assertEquals(LevelBench(plain).prove(), LevelBench(fogged).prove())
    }

    @Test
    fun fiveAndFourPointsCanBeProved() {
        assertEquals(Outcome.DRAW, LevelBench(LevelSetup(points = 5)).prove().value.outcome)
        assertTrue(LevelBench(LevelSetup(points = 5)).prove().canDraw)
        assertEquals(Outcome.DRAW, LevelBench(LevelSetup(points = 4, playerFirst = false)).prove().value.outcome)
    }

    @Test
    fun aDrawPassesOnlyWhereTheLevelSaysSo() {
        val level = LevelSetup(points = 5, computer = ComputerSettings(1.0))
        val results = LevelBench(level).run(StandIn.STRONG, 50, seed = 1)
        assertTrue(results.draws > 0, "No draws on 5 points: $results")
        assertEquals(results.wins, results.passes)
        val counted = LevelBench(level.copy(drawCountsAsPass = true)).run(StandIn.STRONG, 50, seed = 1)
        assertEquals(counted.wins + counted.draws, counted.passes)
        assertEquals(results.games, results.wins + results.draws + results.losses)
    }

    /** Stronger stand-ins pass more often: the bench can tell them apart. */
    @Test
    fun strongerStandInsPassMore() {
        val results = LevelBench(LevelSetup(playerFirst = false, computer = ComputerSettings(0.5))).runAll(400, seed = 1)
        val (weak, average, strong) = results.map { it.passShare }
        assertTrue(weak < average && average < strong, "Weak $weak%, average $average%, strong $strong%")
    }

    @Test
    fun aWeakStandInWithNoSafeLineUsesItsSnip() {
        // Red to move holds 0-1, 0-2, 1-3, 2-3 on 4 points; the free lines 0-3 and 1-2 both close a red triangle.
        val level = LevelSetup(
            points = 4,
            playerLines = lines("0-1 0-2 1-3 2-3"),
            computerLines = emptyList(),
            playerCharms = listOf(Charm.SNIP),
        )
        val state = level.start()
        assertTrue(state.safeLines(player).isEmpty())
        repeat(20) { seed -> assertIs<Action.Snip>(StandIn.WEAK.player(seed.toLong()).move(state)) }
    }

    @Test
    fun aStrongStandInKeepsItsCharmWhenALineWins() {
        // Moving second on the empty board wins without a charm, so a best move is a line.
        var state = LevelSetup(playerFirst = false, playerCharms = listOf(Charm.SNIP, Charm.GNOME)).start()
        state = state.apply(Action.Draw(Line(0, 1))).state
        repeat(20) {
            val action = BenchPlayer(ComputerSettings(1.0), seed = it.toLong()).move(state)
            assertIs<Action.Draw>(action)
            assertEquals(Outcome.WIN, CharmSolver(state.board).actionValue(state, action).outcome)
        }
    }

    /** A random position of careful play on 6 points, red to move, red holding [charms]. */
    private fun randomPosition(random: Random, charms: List<Charm>): GameState? {
        var s = LevelSetup(playerCharms = charms).start()
        repeat(2 * random.nextInt(7)) {
            if (!s.isOver) s = s.apply(Action.Draw(s.safeLines(s.toMove).ifEmpty { s.freeLines() }.random(random))).state
        }
        return s.takeIf { !it.isOver && it.toMove == player }
    }

    /**
     * The charm rule for a best move: it keeps the best result any action keeps, and it is a charm
     * only when no safe line keeps that result.
     */
    @Test
    fun aBestMoveUsesACharmOnlyWhenNoSafeLineDoesAsWell() {
        val solver = CharmSolver(Board.of(6))
        val random = Random(5)
        val hands = listOf(Charm.SNIP, Charm.GNOME, Charm.MAGPIE, Charm.SNOOZE, Charm.TWIN_SPIN).map { listOf(it) }
        var charmsUsed = 0
        repeat(400) { i ->
            val state = randomPosition(random, hands[i % hands.size]) ?: return@repeat
            val values = solver.actionValues(state)
            val best = values.values.maxOf { rank(it.outcome) }
            val action = BenchPlayer(ComputerSettings(1.0), seed = i.toLong()).move(state)
            assertEquals(best, rank(values.getValue(action).outcome), "$action in $state")
            val safeKeeps = state.safeLines(player).any { rank(values.getValue(Action.Draw(it)).outcome) == best }
            if (action is Action.UseCharm) {
                charmsUsed++
                assertFalse(safeKeeps, "Used $action though a safe line does as well, in $state")
            } else {
                assertIs<Action.Draw>(action)
                assertTrue(safeKeeps || state.safeLines(player).isEmpty())
            }
        }
        assertTrue(charmsUsed > 0, "No position needed a charm")
    }

    private fun rank(outcome: Outcome): Int = when (outcome) {
        Outcome.WIN -> 2
        Outcome.DRAW -> 1
        Outcome.LOSS -> 0
    }

    @Test
    fun aStandInSpendsItsFireflyOnlyWhenItMarksFewerLinesThanAreSafe() {
        val solver = CharmSolver(Board.of(6))
        val random = Random(3)
        var spent = 0
        var kept = 0
        repeat(300) { i ->
            val state = randomPosition(random, listOf(Charm.FIREFLY)) ?: return@repeat
            val safe = state.safeLines(player)
            if (safe.isEmpty()) return@repeat
            val marked = solver.fireflyLines(state)
            val weak = StandIn.WEAK.player(seed = i.toLong())
            val action = weak.move(state)
            if (marked.size < safe.size) {
                assertEquals(Action.Firefly, action, "In $state")
                spent++
                // The same turn goes on: it draws a marked line.
                val after = state.apply(Action.Firefly).state
                assertEquals(player, after.toMove)
                val line = weak.move(after)
                assertIs<Action.Draw>(line)
                assertTrue(line.line in marked, "$line is not one of $marked")
            } else {
                assertIs<Action.Draw>(action)
                kept++
            }
        }
        assertTrue(spent > 0 && kept > 0, "Spent $spent, kept $kept")
    }

    @Test
    fun aLevelChecksItsFields() {
        assertFailsWith<IllegalArgumentException> { LevelSetup(points = 8) }
        assertFailsWith<IllegalArgumentException> { LevelSetup(playerLines = lines("0-1"), fogged = lines("0-1")) }
        assertFailsWith<IllegalArgumentException> { LevelSetup(playerLines = lines("0-1 0-2 1-2")) }
        assertFailsWith<IllegalArgumentException> { LevelSetup(playerLines = lines("0-1"), pebbles = lines("0-1")) }
        assertFailsWith<IllegalArgumentException> {
            LevelSetup(points = 7, pebbles = lines("0-1"), computer = ComputerSettings(1.0, holdsOut = true))
        }
        // A Pebble charm is allowed: the computer holds out within a time limit (decision 0011).
        LevelSetup(points = 7, playerCharms = listOf(Charm.PEBBLE), computer = ComputerSettings(1.0, holdsOut = true))
    }
}
