import XCTest
@testable import LuminaSudoku

final class LuminaSudokuTests: XCTestCase {
    func testKotlinRandomMatchesAndroidStdlib() {
        var rng = KotlinXorWowRandom(seed: 1)
        XCTAssertEqual(rng.nextInt(), 600_123_930)
        XCTAssertEqual(rng.nextInt(), -1_531_902_544)
        XCTAssertEqual(rng.nextInt(), -527_218_591)

        rng = KotlinXorWowRandom(seed: 1)
        XCTAssertEqual((0..<8).map { _ in rng.nextInt(until: 9) }, [3, 3, 4, 0, 6, 8, 1, 3])

        rng = KotlinXorWowRandom(seed: 123_456_789)
        XCTAssertEqual(rng.nextInt(), -1_501_324_036)
        rng = KotlinXorWowRandom(seed: 123_456_789)
        XCTAssertEqual((0..<8).map { _ in rng.nextInt(from: 8, until: 12) }, [10, 8, 9, 8, 8, 10, 10, 11])
    }

    func testSymbols() {
        XCTAssertEqual(SudokuSymbols.label(0), "")
        XCTAssertEqual(SudokuSymbols.label(9), "9")
        XCTAssertEqual(SudokuSymbols.label(10), "A")
        XCTAssertEqual(SudokuSymbols.label(16), "G")
    }

    func testGenerateEasyAndMediumAreUnique() {
        for difficulty in [Difficulty.easy, .medium, .hard] {
            let puzzle = SudokuEngine.generate(difficulty: difficulty, puzzleNumber: 42, seed: 42)
            XCTAssertEqual(puzzle.puzzle.count, difficulty.boardSize)
            XCTAssertEqual(puzzle.solution.count, difficulty.boardSize)
            let sols = SudokuEngine.countSolutions(
                puzzle.puzzle,
                size: difficulty.boardSize,
                blockH: difficulty.blockRows,
                blockW: difficulty.blockCols,
                limit: 2
            )
            XCTAssertEqual(sols, 1, "\(difficulty.rawValue) should be unique")
            XCTAssertGreaterThanOrEqual(puzzle.clues, difficulty.minClues / 2)
        }
    }

    func testDailyIsDeterministic() {
        let date = Calendar.current.date(from: DateComponents(year: 2026, month: 12, day: 21, hour: 12))!
        let a = SudokuEngine.generateDaily(date: date, difficulty: .easy)
        let b = SudokuEngine.generateDaily(date: date, difficulty: .easy)
        XCTAssertEqual(a.puzzle, b.puzzle)
        XCTAssertEqual(a.solution, b.solution)
    }

    func testConflictsDetectDuplicates() {
        let board = [
            [1, 1, 0, 0],
            [0, 0, 0, 0],
            [0, 0, 0, 0],
            [0, 0, 0, 0]
        ]
        let given = Array(repeating: Array(repeating: false, count: 4), count: 4)
        let conflicts = SudokuEngine.getConflicts(board: board, given: given, difficulty: .easy)
        XCTAssertTrue(conflicts.contains(CellPos(row: 0, col: 0)))
        XCTAssertTrue(conflicts.contains(CellPos(row: 0, col: 1)))
    }

    func testAchievementCatalogMatchesPlayGames() {
        XCTAssertEqual(AchievementCatalog.all.count, 10)
        XCTAssertEqual(LeaderboardCatalog.easy, "com.luminasudoku.app.lb.easy")
        XCTAssertEqual(LeaderboardCatalog.id(difficulty: .impossible, isDaily: false), LeaderboardCatalog.hard)
        XCTAssertEqual(LeaderboardCatalog.id(difficulty: .easy, isDaily: true), LeaderboardCatalog.daily)
        let fresh = AchievementCatalog.fresh()
        XCTAssertEqual(fresh.filter(\.unlocked).count, 0)
        XCTAssertEqual(fresh.first { $0.id.hasSuffix("ten") }?.incrementalTarget, 10)
    }
}
