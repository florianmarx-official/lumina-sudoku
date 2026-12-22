import Foundation
import SwiftUI

enum AppScreen {
    case home, game, win, stats, leaderboard, achievements, settings
}

struct GameSnapshot {
    var board: [[Int]]
    var notes: [CellPos: Set<Int>]
}

@MainActor
final class GameViewModel: ObservableObject {
    @Published var screen: AppScreen = .home
    @Published var puzzle: SudokuPuzzle?
    @Published var currentBoard: [[Int]] = []
    @Published var notes: [CellPos: Set<Int>] = [:]
    @Published var selectedCell: CellPos?
    @Published var isNotesMode = false
    @Published var elapsedMillis: Int64 = 0
    @Published var isGenerating = false
    @Published var generatingDifficulty: Difficulty?
    @Published var hintsUsed = 0
    @Published var mistakes = 0
    @Published var isWin = false
    @Published var conflicts: Set<CellPos> = []
    @Published var isDaily = false
    @Published var dailyDate = ""
    @Published var progress = Progress()
    @Published var pausedDifficulties: Set<Difficulty> = []
    @Published var achievements: [LocalAchievement] = []
    @Published var showOnboarding = false

    private let store = GameStore.shared
    private var history: [GameSnapshot] = []
    private var timer: Timer?

    init() {
        progress = store.loadProgress()
        achievements = store.loadAchievements()
        refreshPaused()
        showOnboarding = !store.isOnboardingDone
        GameCenterManager.shared.authenticate()
    }

    var givenMatrix: [[Bool]] {
        guard let puzzle else { return [] }
        return puzzle.puzzle.map { $0.map { $0 != 0 } }
    }

    func refreshPaused() {
        let map = store.loadSavedGames()
        pausedDifficulties = Set(Difficulty.allCases.filter { diff in
            if let game = map[diff.rawValue], game.isResumable, !game.isDaily { return true }
            return false
        })
    }

    func startGame(_ difficulty: Difficulty) { startNewEndless(difficulty) }
    func restartGame(_ difficulty: Difficulty) { startNewEndless(difficulty) }

    func endPausedGame(_ difficulty: Difficulty) {
        store.clearSavedGame(difficulty, isDaily: false)
        refreshPaused()
    }

    func resumeGame(_ difficulty: Difficulty) {
        if let saved = store.savedGame(difficulty, isDaily: false) {
            restore(saved)
        } else {
            startNewEndless(difficulty)
        }
    }

    func startDaily(_ difficulty: Difficulty) {
        isGenerating = true
        isWin = false
        generatingDifficulty = difficulty
        screen = .game
        Task.detached(priority: .userInitiated) {
            let today = Date.luminaDayString()
            if let paused = GameStore.shared.savedGame(difficulty, isDaily: true),
               paused.isResumable, paused.dailyDate == today {
                await MainActor.run { self.restore(paused) }
                return
            }
            if GameStore.shared.savedGame(difficulty, isDaily: true) != nil {
                GameStore.shared.clearSavedGame(difficulty, isDaily: true)
            }
            let daily = SudokuEngine.generateDaily(difficulty: difficulty)
            await MainActor.run {
                self.applyNewPuzzle(daily, isDaily: true, dailyDate: today)
            }
        }
    }

    func goHome() {
        stopTimer()
        saveCurrentGame()
        refreshPaused()
        screen = .home
    }

    func replayCurrent() {
        guard let puzzle else { return }
        if isDaily {
            store.clearSavedGame(puzzle.difficulty, isDaily: true)
            startDaily(puzzle.difficulty)
        } else {
            startNewEndless(puzzle.difficulty)
        }
    }

    func goToNextLevel() {
        guard let puzzle else { return }
        startGame(puzzle.difficulty)
    }

    func selectCell(_ row: Int, _ col: Int) {
        selectedCell = CellPos(row: row, col: col)
        LuminaHaptics.light()
        LuminaSound.tap()
    }

    func toggleNotesMode() {
        isNotesMode.toggle()
        LuminaHaptics.light()
    }

    func inputNumber(_ num: Int) {
        guard let cell = selectedCell, let puzzle else { return }
        if puzzle.puzzle[cell.row][cell.col] != 0 { return }
        if num < 1 || num > puzzle.size { return }
        saveSnapshot()

        if isNotesMode {
            if currentBoard[cell.row][cell.col] != 0 {
                currentBoard[cell.row][cell.col] = 0
            }
            var current = notes[cell] ?? []
            if current.contains(num) { current.remove(num) } else { current.insert(num) }
            if current.isEmpty { notes.removeValue(forKey: cell) } else { notes[cell] = current }
            conflicts = SudokuEngine.getConflicts(board: currentBoard, given: givenMatrix, difficulty: puzzle.difficulty)
        } else {
            let old = currentBoard[cell.row][cell.col]
            let placed = old == num ? 0 : num
            currentBoard[cell.row][cell.col] = placed
            notes.removeValue(forKey: cell)
            if placed != 0 {
                removeNotesForPeers(row: cell.row, col: cell.col, num: placed)
            }
            if placed != 0 && puzzle.solution[cell.row][cell.col] != placed {
                mistakes += 1
            }
            conflicts = SudokuEngine.getConflicts(board: currentBoard, given: givenMatrix, difficulty: puzzle.difficulty)
            LuminaSound.place()
            checkWin()
        }
        saveCurrentGame()
    }

    func eraseCell() {
        guard let cell = selectedCell, let puzzle else { return }
        if puzzle.puzzle[cell.row][cell.col] != 0 { return }
        saveSnapshot()
        currentBoard[cell.row][cell.col] = 0
        notes.removeValue(forKey: cell)
        conflicts = SudokuEngine.getConflicts(board: currentBoard, given: givenMatrix, difficulty: puzzle.difficulty)
        saveCurrentGame()
    }

    func useHint() {
        guard let puzzle else { return }
        var empty: [CellPos] = []
        for r in 0..<puzzle.size {
            for c in 0..<puzzle.size where currentBoard[r][c] == 0 && puzzle.puzzle[r][c] == 0 {
                empty.append(CellPos(row: r, col: c))
            }
        }
        guard let cell = empty.first else { return }
        saveSnapshot()
        currentBoard[cell.row][cell.col] = puzzle.solution[cell.row][cell.col]
        notes.removeValue(forKey: cell)
        hintsUsed += 1
        selectedCell = cell
        conflicts = SudokuEngine.getConflicts(board: currentBoard, given: givenMatrix, difficulty: puzzle.difficulty)
        checkWin()
        saveCurrentGame()
    }

    func undo() {
        guard let last = history.popLast() else { return }
        currentBoard = last.board
        notes = last.notes
        if let puzzle {
            conflicts = SudokuEngine.getConflicts(board: currentBoard, given: givenMatrix, difficulty: puzzle.difficulty)
        }
        saveCurrentGame()
    }

    func finishOnboarding() {
        store.isOnboardingDone = true
        showOnboarding = false
    }

    func reopenOnboarding() {
        store.isOnboardingDone = false
        showOnboarding = true
    }

    func shareText() -> String {
        guard let puzzle else { return "Ich habe gerade ein Sudoku-Puzzle bei Lumina Sudoku gelöst!" }
        let time = formatClock(elapsedMillis)
        let levelText = isDaily ? "der täglichen Challenge" : "einem \(puzzle.difficulty.displayName) Puzzle"
        var lines = [
            "🔥 Ich habe \(levelText) in Lumina Sudoku gelöst!",
            "⏱️ Zeit: \(time)"
        ]
        if hintsUsed == 0 { lines.append("⭐ Ohne Tipps!") }
        lines.append("")
        lines.append("Lumina Sudoku — Moderne Sudoku-Puzzles mit unendlich vielen Levels")
        return lines.joined(separator: "\n")
    }

    func setDisplayName(_ name: String) {
        var p = store.loadProgress()
        p.displayName = String(name.trimmingCharacters(in: .whitespacesAndNewlines).prefix(24))
        if p.displayName.isEmpty { p.displayName = "Spieler" }
        p.displayNameSet = true
        store.saveProgress(p)
        progress = p
    }

    // MARK: - Private

    private func startNewEndless(_ difficulty: Difficulty) {
        isGenerating = true
        isWin = false
        isDaily = false
        generatingDifficulty = difficulty
        screen = .game
        Task.detached(priority: .userInitiated) {
            GameStore.shared.clearSavedGame(difficulty, isDaily: false)
            let generated = SudokuEngine.generate(difficulty)
            await MainActor.run {
                self.applyNewPuzzle(generated, isDaily: false, dailyDate: "")
            }
        }
    }

    private func applyNewPuzzle(_ puzzle: SudokuPuzzle, isDaily: Bool, dailyDate: String) {
        self.puzzle = puzzle
        currentBoard = puzzle.puzzle
        selectedCell = nil
        isNotesMode = false
        elapsedMillis = 0
        isGenerating = false
        generatingDifficulty = nil
        hintsUsed = 0
        mistakes = 0
        self.isDaily = isDaily
        self.dailyDate = dailyDate
        isWin = false
        conflicts = []
        notes = [:]
        history.removeAll()
        startTimer()
        saveCurrentGame()
        refreshPaused()
    }

    private func restore(_ saved: SavedGame) {
        let diff = Difficulty(rawValue: saved.difficulty) ?? .easy
        guard saved.isResumable else {
            startNewEndless(diff)
            return
        }
        isGenerating = true
        generatingDifficulty = diff
        screen = .game
        let puzzle = SudokuPuzzle(puzzle: saved.puzzle, solution: saved.solution, puzzleNumber: saved.level, difficulty: diff)
        var restoredNotes: [CellPos: Set<Int>] = [:]
        for (key, values) in saved.notes {
            let parts = key.split(separator: "_")
            if parts.count == 2, let r = Int(parts[0]), let c = Int(parts[1]) {
                restoredNotes[CellPos(row: r, col: c)] = Set(values)
            }
        }
        self.puzzle = puzzle
        currentBoard = saved.board
        notes = restoredNotes
        selectedCell = nil
        isNotesMode = false
        elapsedMillis = saved.elapsedMillis
        isGenerating = false
        generatingDifficulty = nil
        hintsUsed = saved.hintsUsed
        mistakes = saved.mistakes
        isWin = false
        isDaily = saved.isDaily
        dailyDate = saved.dailyDate
        conflicts = SudokuEngine.getConflicts(
            board: saved.board,
            given: puzzle.puzzle.map { $0.map { $0 != 0 } },
            difficulty: diff
        )
        history.removeAll()
        startTimer()
    }

    private func saveSnapshot() {
        history.append(GameSnapshot(board: currentBoard, notes: notes))
        if history.count > 25 { history.removeFirst() }
    }

    private func removeNotesForPeers(row: Int, col: Int, num: Int) {
        guard let puzzle else { return }
        let size = puzzle.size
        func strip(_ cell: CellPos) {
            guard var current = notes[cell] else { return }
            current.remove(num)
            if current.isEmpty { notes.removeValue(forKey: cell) } else { notes[cell] = current }
        }
        for c in 0..<size { strip(CellPos(row: row, col: c)) }
        for r in 0..<size { strip(CellPos(row: r, col: col)) }
        let sr = (row / puzzle.difficulty.blockRows) * puzzle.difficulty.blockRows
        let sc = (col / puzzle.difficulty.blockCols) * puzzle.difficulty.blockCols
        for r in sr..<(sr + puzzle.difficulty.blockRows) {
            for c in sc..<(sc + puzzle.difficulty.blockCols) {
                strip(CellPos(row: r, col: c))
            }
        }
    }

    private func startTimer() {
        stopTimer()
        timer = Timer.scheduledTimer(withTimeInterval: 1, repeats: true) { [weak self] _ in
            Task { @MainActor in
                self?.elapsedMillis += 1000
            }
        }
    }

    private func stopTimer() {
        timer?.invalidate()
        timer = nil
    }

    private func checkWin() {
        guard let puzzle else { return }
        if currentBoard.flatMap({ $0 }).contains(0) { return }
        let correct = currentBoard.indices.allSatisfy { r in
            currentBoard[r].indices.allSatisfy { c in currentBoard[r][c] == puzzle.solution[r][c] }
        }
        guard correct else { return }
        stopTimer()
        isWin = true
        var p = store.loadProgress()
        p.setPuzzlesSolved(puzzle.difficulty, p.puzzlesSolved(puzzle.difficulty) + 1)
        let previous = p.bestTimes[puzzle.difficulty.rawValue]
        if previous == nil || elapsedMillis < previous! {
            p.bestTimes[puzzle.difficulty.rawValue] = elapsedMillis
        }
        p.gamesCompleted[puzzle.difficulty.rawValue] = (p.gamesCompleted[puzzle.difficulty.rawValue] ?? 0) + 1
        p.totalPlayTimeMillis += elapsedMillis
        if isDaily && !dailyDate.isEmpty {
            updateDaily(&p, date: dailyDate, difficulty: puzzle.difficulty)
        }
        store.saveProgress(p)
        progress = p
        store.clearSavedGame(puzzle.difficulty, isDaily: isDaily)
        refreshPaused()
        GameCenterManager.shared.reportSolve(
            difficulty: puzzle.difficulty,
            elapsedMillis: elapsedMillis,
            isDaily: isDaily,
            hintsUsed: hintsUsed,
            mistakes: mistakes,
            lifetimeSolved: p.totalSolved()
        )
        achievements = store.loadAchievements()
        LuminaHaptics.success()
        LuminaSound.win()
        screen = .win
    }

    private func updateDaily(_ progress: inout Progress, date: String, difficulty: Difficulty) {
        let alreadyAnyToday = progress.dailyCompletedByDifficulty.values.contains(date)
        let newStreak: Int
        if alreadyAnyToday || progress.lastDailyCompleted == date {
            newStreak = progress.dailyStreak
        } else if isConsecutive(progress.lastDailyCompleted, date) {
            newStreak = progress.dailyStreak + 1
        } else {
            newStreak = 1
        }
        progress.lastDailyCompleted = date
        progress.dailyStreak = max(progress.dailyStreak, newStreak)
        progress.dailyCompletedByDifficulty[difficulty.rawValue] = date
    }

    private func isConsecutive(_ last: String, _ today: String) -> Bool {
        let f = DateFormatter()
        f.calendar = Calendar(identifier: .gregorian)
        f.locale = Locale(identifier: "en_US_POSIX")
        f.dateFormat = "yyyy-MM-dd"
        guard let lastDate = f.date(from: last), let todayDate = f.date(from: today) else { return false }
        return Calendar.current.date(byAdding: .day, value: 1, to: lastDate).map { Calendar.current.isDate($0, inSameDayAs: todayDate) } ?? false
    }

    private func saveCurrentGame() {
        guard let puzzle, !isWin, !isGenerating else { return }
        var notesMap: [String: [Int]] = [:]
        for (cell, values) in notes {
            notesMap["\(cell.row)_\(cell.col)"] = Array(values)
        }
        store.saveGame(
            SavedGame(
                difficulty: puzzle.difficulty.rawValue,
                level: puzzle.puzzleNumber,
                board: currentBoard,
                puzzle: puzzle.puzzle,
                solution: puzzle.solution,
                notes: notesMap,
                elapsedMillis: elapsedMillis,
                hintsUsed: hintsUsed,
                mistakes: mistakes,
                isDaily: isDaily,
                dailyDate: dailyDate
            )
        )
        refreshPaused()
    }
}
