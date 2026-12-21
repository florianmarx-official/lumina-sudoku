import SwiftUI

enum Difficulty: String, CaseIterable, Codable, Identifiable {
    case easy = "EASY"
    case medium = "MEDIUM"
    case hard = "HARD"
    case expert = "EXPERT"
    case extreme = "EXTREME"
    case impossible = "IMPOSSIBLE"

    var id: String { rawValue }

    var displayName: String {
        switch self {
        case .easy: return "Leicht"
        case .medium: return "Mittel"
        case .hard: return "Schwer"
        case .expert: return "Sehr schwer"
        case .extreme: return "Extrem schwer"
        case .impossible: return "Unlösbar"
        }
    }

    var subtitle: String {
        switch self {
        case .easy: return "Einstieg"
        case .medium: return "Aufbau"
        case .hard: return "Klassisch"
        case .expert: return "Großes Raster"
        case .extreme: return "Riesen-Sudoku"
        case .impossible: return "Maximale Challenge"
        }
    }

    var minClues: Int {
        switch self {
        case .easy: return 8
        case .medium: return 18
        case .hard: return 24
        case .expert: return 58
        case .extreme: return 130
        case .impossible: return 380
        }
    }

    var maxClues: Int {
        switch self {
        case .easy: return 11
        case .medium: return 24
        case .hard: return 32
        case .expert: return 75
        case .extreme: return 165
        case .impossible: return 430
        }
    }

    var engineId: Int {
        switch self {
        case .easy: return 0
        case .medium: return 1
        case .hard: return 2
        case .expert: return 3
        case .extreme: return 4
        case .impossible: return 5
        }
    }

    var boardSize: Int {
        switch self {
        case .easy: return 4
        case .medium: return 6
        case .hard: return 9
        case .expert: return 12
        case .extreme: return 16
        case .impossible: return 25
        }
    }

    var blockRows: Int {
        switch self {
        case .easy: return 2
        case .medium: return 2
        case .hard: return 3
        case .expert: return 3
        case .extreme: return 4
        case .impossible: return 5
        }
    }

    var blockCols: Int {
        switch self {
        case .easy: return 2
        case .medium: return 3
        case .hard: return 3
        case .expert: return 4
        case .extreme: return 4
        case .impossible: return 5
        }
    }

    var gridLabel: String { "\(boardSize)×\(boardSize)" }

    var accent: Color {
        switch self {
        case .easy: return LuminaTheme.secondary
        case .medium: return LuminaTheme.tertiary
        case .hard: return Color(hex: 0xF472B6)
        case .expert: return Color(hex: 0xA78BFA)
        case .extreme: return Color(hex: 0xF97316)
        case .impossible: return Color(hex: 0xEF4444)
        }
    }

    var iconName: String {
        switch self {
        case .easy: return "ic_diff_easy"
        case .medium: return "ic_diff_medium"
        case .hard: return "ic_diff_hard"
        case .expert: return "ic_diff_expert"
        case .extreme: return "ic_diff_extreme"
        case .impossible: return "ic_diff_impossible"
        }
    }

    var backgroundName: String {
        switch self {
        case .easy: return "bg_diff_easy"
        case .medium: return "bg_diff_medium"
        case .hard: return "bg_diff_hard"
        case .expert: return "bg_diff_expert"
        case .extreme: return "bg_diff_extreme"
        case .impossible: return "bg_diff_impossible"
        }
    }
}

enum SudokuSymbols {
    static func label(_ value: Int) -> String {
        if value <= 0 { return "" }
        if value <= 9 { return String(value) }
        return String(UnicodeScalar(65 + (value - 10))!)
    }
}

struct CellPos: Hashable, Codable {
    var row: Int
    var col: Int
}

struct SudokuPuzzle: Equatable {
    var puzzle: [[Int]]
    var solution: [[Int]]
    var puzzleNumber: Int
    var difficulty: Difficulty

    var size: Int { difficulty.boardSize }
    var clues: Int { puzzle.reduce(0) { $0 + $1.filter { $0 != 0 }.count } }
}
