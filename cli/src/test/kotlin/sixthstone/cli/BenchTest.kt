package sixthstone.cli

import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BenchTest {
    /** The whole bench, as `cli bench dial` runs it: every cell within 3 points of start-here's table. */
    @Test
    fun theDialMatchesTheTable() {
        val cells = measureDial(games = 4000, seed = 1)
        assertEquals(12, cells.size)
        val off = cells.filterNot { it.withinTolerance }
        assertTrue(off.isEmpty(), "Cells more than $DIAL_TOLERANCE points from the table: $off")
    }

    /** Decision 0005: a perfect computer that moves first and holds out lets the beginner win under 3%. */
    @Test
    fun holdingOutAtFullStrengthLeavesTheBeginnerUnderThreePercent() {
        val wins = measureCell(k = 1.0, beginnerFirst = false, games = 4000, seed = 1, holdsOut = true)
        assertTrue(wins < HOLD_OUT_TARGET, "The beginner won $wins% moving second against k = 100% holding out")
    }

    @Test
    fun theSameSeedGivesTheSameBench() {
        assertEquals(measureDial(games = 50, seed = 7), measureDial(games = 50, seed = 7))
    }

    @Test
    fun theReportShowsEveryRow() {
        val text = benchDial(games = 20, seed = 2)
        for (k in listOf("0%", "25%", "50%", "75%", "90%", "100%")) assertContains(text, "| %5s |".format(k))
        assertContains(text, "20 games per cell, seed 2")
        val holdOut = benchDial(games = 20, seed = 2, holdsOut = true)
        assertContains(holdOut, "holds out when losing")
        assertContains(holdOut, "At k = 100% with the beginner moving second, the beginner wins")
    }

    /** G-12: on 7 points a perfect computer moving second never loses to the careful beginner. */
    @Test
    fun onSevenPointsAPerfectComputerMovingSecondNeverLoses() {
        for (holdsOut in listOf(false, true)) {
            val cell = sevenPointCell(beginnerFirst = true, holdsOut = holdsOut, games = 1000, seed = 1)
            assertEquals(0, cell.beginnerWins, "holds out: $holdsOut")
        }
    }

    /** G-12 and decision 0005: moving first, a perfect computer that holds out is harder to beat and loses later. */
    @Test
    fun onSevenPointsHoldingOutMovingFirstLetsTheBeginnerWinLess() {
        val plain = sevenPointCell(beginnerFirst = false, holdsOut = false, games = 1000, seed = 1)
        val holdsOut = sevenPointCell(beginnerFirst = false, holdsOut = true, games = 1000, seed = 1)
        assertTrue(holdsOut.winShare < plain.winShare - 5, "Holding out: ${holdsOut.winShare}%, without: ${plain.winShare}%")
        assertTrue(holdsOut.meanLines > plain.meanLines, "Holding out: ${holdsOut.meanLines} lines, without: ${plain.meanLines}")
    }

    @Test
    fun theSevenPointLayoutsAreTheEightOfDecision0006() {
        assertEquals(8, SEVEN_POINT_PEBBLE_LAYOUTS.size)
        assertEquals((1..4).toSet(), SEVEN_POINT_PEBBLE_LAYOUTS.map { it.size }.toSet())
    }

    @Test
    fun theSevenPointReportShowsBothParts() {
        val text = benchSeven(games = 20, seed = 2, pebbleGames = 1, layouts = listOf(SEVEN_POINT_PEBBLE_LAYOUTS[5]))
        assertContains(text, "20 games per cell, seed 2")
        assertContains(text, "| Doesn't hold out   |")
        assertContains(text, "| Holds out          |")
        assertContains(text, "Moving second, the computer never lost.")
        assertContains(text, "| 0-1 1-2 0-2     |")
        assertContains(text, "The longest move took")
    }

    /** A pebble on the empty board, the boss to move: the slowest position a Pebble can make. */
    @Test
    fun aPebbleOnTheEmptyBoardIsTheOnlyPositionWithNoLines() {
        val early = earlyPebbles(0).single()
        assertEquals(emptyList(), early.boss + early.beginner)
    }

    /** With no time to search, the boss plays win or loss only for its first move, then holds out again. */
    @Test
    fun aPebbleGameCountsTheMovesPlayedWinOrLossOnly() {
        val position = pebblePosition(3, sixthstone.engine.ComputerMemory())
        assertEquals(0, playOnAfterPebble(position, 1.0, 3, kotlin.time.Duration.INFINITE).winOrLossOnly)
        assertTrue(playOnAfterPebble(position, 1.0, 3, kotlin.time.Duration.ZERO).winOrLossOnly >= 1)
    }

    @Test
    fun earlyPebblesJoinRenumberings() {
        // No lines: one position. The boss's first line: the pebble touches it or not.
        assertEquals(3, earlyPebbles(1).size)
    }

    @Test
    fun aPebblePositionHasOnePebbleAndTheBossToMove() {
        val memory = sixthstone.engine.ComputerMemory()
        repeat(20) { i ->
            val state = pebblePosition(i.toLong(), memory)
            assertEquals(1, state.pebbles.countOneBits())
            assertEquals(sixthstone.engine.Player.BLUE, state.toMove)
            assertTrue(!state.isOver)
        }
    }

    @Test
    fun thePebbleReportShowsEveryPart() {
        val text = benchPebble(samples = 4, seed = 2, earlyLines = 0)
        assertContains(text, "4 positions, seed 2")
        assertContains(text, "k = 70%:")
        assertContains(text, "k = 100%:")
        assertContains(text, "| All          |     4 |")
        assertContains(text, "| -            | -                | 0-1    |")
        assertContains(text, "Games with every boss move under 1,300 ms:")
        assertContains(text, "Games with at most one move played win or loss only:")
        assertContains(text, "The most moves played win or loss only in one game:")
        assertContains(text, "A computer that doesn't hold out, at k = 100%")
        assertContains(text, "| 0-0, every   |     1 |")
        assertContains(text, "The longest move of the computer that doesn't hold out:")
    }

    /** A computer that doesn't hold out times every one of its moves after the pebble. */
    @Test
    fun aWinOrLossOnlyGameTimesEveryMove() {
        val game = playOnWinOrLossOnly(pebblePosition(3, sixthstone.engine.ComputerMemory()), 3)
        assertTrue(game.first > 0.0)
        assertEquals(maxOf(game.first, game.later), game.longest)
    }
}
