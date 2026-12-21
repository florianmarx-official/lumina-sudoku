import Foundation

struct SavedGame: Codable, Equatable {
    var difficulty: String
    var level: Int = 0
    var board: [[Int]]
    var puzzle: [[Int]] = []
    var solution: [[Int]] = []
    var notes: [String: [Int]] = [:]
    var elapsedMillis: Int64 = 0
    var hintsUsed: Int = 0
    var mistakes: Int = 0
    var isDaily: Bool = false
    var dailyDate: String = ""

    var isResumable: Bool {
        !board.isEmpty &&
        !puzzle.isEmpty &&
        !solution.isEmpty &&
        puzzle.count == board.count &&
        solution.count == board.count
    }
}

struct Progress: Codable, Equatable {
    var puzzlesSolvedEasy: Int = 0
    var puzzlesSolvedMedium: Int = 0
    var puzzlesSolvedHard: Int = 0
    var puzzlesSolvedExpert: Int = 0
    var puzzlesSolvedExtreme: Int = 0
    var puzzlesSolvedImpossible: Int = 0
    var bestTimes: [String: Int64] = [:]
    var gamesCompleted: [String: Int] = [:]
    var totalPlayTimeMillis: Int64 = 0
    var dailyStreak: Int = 0
    var lastDailyCompleted: String = ""
    var dailyCompletedByDifficulty: [String: String] = [:]
    var displayName: String = ""
    var displayNameSet: Bool = false

    func puzzlesSolved(_ difficulty: Difficulty) -> Int {
        switch difficulty {
        case .easy: return puzzlesSolvedEasy
        case .medium: return puzzlesSolvedMedium
        case .hard: return puzzlesSolvedHard
        case .expert: return puzzlesSolvedExpert
        case .extreme: return puzzlesSolvedExtreme
        case .impossible: return puzzlesSolvedImpossible
        }
    }

    mutating func setPuzzlesSolved(_ difficulty: Difficulty, _ count: Int) {
        switch difficulty {
        case .easy: puzzlesSolvedEasy = count
        case .medium: puzzlesSolvedMedium = count
        case .hard: puzzlesSolvedHard = count
        case .expert: puzzlesSolvedExpert = count
        case .extreme: puzzlesSolvedExtreme = count
        case .impossible: puzzlesSolvedImpossible = count
        }
    }

    func totalSolved() -> Int {
        Difficulty.allCases.reduce(0) { $0 + puzzlesSolved($1) }
    }

    func isDailyCompletedToday(_ difficulty: Difficulty, today: String = Date.luminaDayString()) -> Bool {
        dailyCompletedByDifficulty[difficulty.rawValue] == today
    }

    func dailyCompletedCountToday(_ today: String = Date.luminaDayString()) -> Int {
        dailyCompletedByDifficulty.values.filter { $0 == today }.count
    }
}

struct LocalAchievement: Identifiable, Codable, Equatable {
    var id: String
    var title: String
    var detail: String
    var points: Int
    var incrementalTarget: Int?
    var progress: Int
    var unlocked: Bool
    var unlockedAt: Date?
}

enum AchievementCatalog {
    static let all: [(id: String, title: String, detail: String, points: Int, steps: Int?)] = [
        ("com.luminasudoku.app.ach.first_win", "Erster Schritt", "Löse dein erstes Sudoku.", 5, nil),
        ("com.luminasudoku.app.ach.easy", "4×4-Meister", "Löse ein leichtes 4×4-Puzzle.", 10, nil),
        ("com.luminasudoku.app.ach.medium", "6×6-Profi", "Löse ein mittleres 6×6-Puzzle.", 15, nil),
        ("com.luminasudoku.app.ach.hard", "9×9-Champion", "Löse ein schweres 9×9-Puzzle.", 25, nil),
        ("com.luminasudoku.app.ach.daily", "Täglicher Denker", "Schließe die tägliche Challenge ab.", 20, nil),
        ("com.luminasudoku.app.ach.fast", "Schnellstarter", "Löse ein Puzzle in unter 2 Minuten.", 15, nil),
        ("com.luminasudoku.app.ach.no_hint", "Ohne Tipp", "Löse ein Puzzle ohne Tipps.", 20, nil),
        ("com.luminasudoku.app.ach.perfect", "Perfekt", "Löse ein Puzzle ohne Fehler.", 25, nil),
        ("com.luminasudoku.app.ach.ten", "Puzzle-Sammler", "Löse 10 Sudokus.", 30, 10),
        ("com.luminasudoku.app.ach.fifty", "Sudoku-Veteran", "Löse 50 Sudokus.", 50, 50)
    ]

    static func fresh() -> [LocalAchievement] {
        all.map {
            LocalAchievement(
                id: $0.id,
                title: $0.title,
                detail: $0.detail,
                points: $0.points,
                incrementalTarget: $0.steps,
                progress: 0,
                unlocked: false,
                unlockedAt: nil
            )
        }
    }
}

enum LeaderboardCatalog {
    static let easy = "com.luminasudoku.app.lb.easy"
    static let medium = "com.luminasudoku.app.lb.medium"
    static let hard = "com.luminasudoku.app.lb.hard"
    static let daily = "com.luminasudoku.app.lb.daily"

    static func id(difficulty: Difficulty, isDaily: Bool) -> String {
        if isDaily { return daily }
        switch difficulty {
        case .easy: return easy
        case .medium: return medium
        case .hard, .expert, .extreme, .impossible: return hard
        }
    }
}

extension Date {
    static func luminaDayString(_ date: Date = Date()) -> String {
        let f = DateFormatter()
        f.calendar = Calendar(identifier: .gregorian)
        f.locale = Locale(identifier: "en_US_POSIX")
        f.timeZone = TimeZone.current
        f.dateFormat = "yyyy-MM-dd"
        return f.string(from: date)
    }
}

func formatClock(_ millis: Int64) -> String {
    let total = max(0, millis / 1000)
    return String(format: "%02d:%02d", total / 60, total % 60)
}
