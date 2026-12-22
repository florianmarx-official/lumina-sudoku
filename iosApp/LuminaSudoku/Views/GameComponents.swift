import SwiftUI
import UIKit

struct SudokuBoardView: View {
    @EnvironmentObject var viewModel: GameViewModel

    var body: some View {
        let puzzle = viewModel.puzzle!
        let size = puzzle.size
        let available = UIScreen.main.bounds.width - 44
        let minReadable: CGFloat = size <= 9 ? 0 : (size <= 12 ? 24 : (size <= 16 ? 22 : 18))
        let fit = available / CGFloat(size)
        let maxCell: CGFloat = size <= 4 ? 68 : (size <= 6 ? 52 : (size <= 9 ? 40 : 320))
        let cell = size <= 9 ? min(fit, maxCell) : min(max(fit, minReadable), maxCell)
        let boardWidth = cell * CGFloat(size)
        let needsScroll = boardWidth > available + 0.5

        Group {
            if needsScroll {
                ScrollView(.horizontal, showsIndicators: true) {
                    board(cell: cell, size: size, puzzle: puzzle)
                }
            } else {
                board(cell: cell, size: size, puzzle: puzzle)
                    .frame(maxWidth: .infinity)
            }
        }
        .frame(maxWidth: .infinity)
        .frame(height: boardWidth)
    }

    private func board(cell: CGFloat, size: Int, puzzle: SudokuPuzzle) -> some View {
        let given = viewModel.givenMatrix
        return VStack(spacing: 0) {
            ForEach(0..<size, id: \.self) { row in
                HStack(spacing: 0) {
                    ForEach(0..<size, id: \.self) { col in
                        cellView(row: row, col: col, cell: cell, puzzle: puzzle, given: given)
                    }
                }
            }
        }
        .background(LuminaTheme.surfaceVariant)
        .overlay(gridLines(size: size, blockH: puzzle.difficulty.blockRows, blockW: puzzle.difficulty.blockCols, cell: cell))
        .clipShape(RoundedRectangle(cornerRadius: size <= 9 ? 20 : 12, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: size <= 9 ? 20 : 12, style: .continuous)
                .stroke(Color(hex: 0x334155), lineWidth: size <= 9 ? 2 : 1)
        )
    }

    private func cellView(row: Int, col: Int, cell: CGFloat, puzzle: SudokuPuzzle, given: [[Bool]]) -> some View {
        let value = viewModel.currentBoard[safe: row]?[safe: col] ?? 0
        let isGiven = given[safe: row]?[safe: col] ?? false
        let pos = CellPos(row: row, col: col)
        let selected = viewModel.selectedCell == pos
        let conflict = viewModel.conflicts.contains(pos)
        let notes = viewModel.notes[pos] ?? []
        let peer: Bool = {
            guard let sel = viewModel.selectedCell else { return false }
            return row == sel.row || col == sel.col ||
                (row / puzzle.difficulty.blockRows == sel.row / puzzle.difficulty.blockRows &&
                 col / puzzle.difficulty.blockCols == sel.col / puzzle.difficulty.blockCols)
        }()
        let bg: Color = selected ? LuminaTheme.selectedCell.opacity(0.95) : (peer ? LuminaTheme.highlightPeer.opacity(puzzle.size >= 16 ? 0.5 : 0.38) : .clear)
        let textColor: Color = conflict ? LuminaTheme.cellError : (isGiven ? (puzzle.size >= 16 ? Color(hex: 0xF8FAFC) : LuminaTheme.cellGiven) : (puzzle.size >= 16 ? Color(hex: 0xC7D2FE) : LuminaTheme.cellUser))
        let fontSize = cell * (puzzle.size <= 9 ? 0.48 : puzzle.size <= 12 ? 0.52 : puzzle.size <= 16 ? 0.58 : 0.62)

        return Button {
            viewModel.selectCell(row, col)
        } label: {
            ZStack {
                bg
                if value != 0 {
                    Text(SudokuSymbols.label(value))
                        .font(.system(size: fontSize * (isGiven ? 1.05 : 1), weight: isGiven || puzzle.size >= 16 ? .bold : .semibold))
                        .foregroundStyle(textColor)
                } else if !notes.isEmpty {
                    notesGrid(notes: notes, size: puzzle.size, selected: selected)
                }
            }
            .frame(width: cell, height: cell)
            .scaleEffect(selected && puzzle.size <= 12 ? 1.06 : 1)
        }
        .buttonStyle(.plain)
    }

    private func notesGrid(notes: Set<Int>, size: Int, selected: Bool) -> some View {
        let cols = size <= 4 ? 2 : (size <= 9 ? 3 : (size <= 16 ? 4 : 5))
        let rows = (size + cols - 1) / cols
        let font: CGFloat = size <= 4 ? 10 : size <= 6 ? 9 : size <= 9 ? 8 : size <= 12 ? 6 : size <= 16 ? 5 : 4
        return VStack(spacing: 0) {
            ForEach(0..<rows, id: \.self) { r in
                HStack(spacing: 0) {
                    ForEach(0..<cols, id: \.self) { c in
                        let n = r * cols + c + 1
                        Text(n <= size && notes.contains(n) ? SudokuSymbols.label(n) : "")
                            .font(.system(size: font, weight: .semibold))
                            .foregroundStyle(selected ? Color(hex: 0xC7D2FE) : Color(hex: 0x93C5FD))
                            .frame(maxWidth: .infinity, maxHeight: .infinity)
                    }
                }
            }
        }
        .padding(1)
    }

    private func gridLines(size: Int, blockH: Int, blockW: Int, cell: CGFloat) -> some View {
        Canvas { context, canvasSize in
            let thick: CGFloat = size <= 9 ? 3.2 : size <= 16 ? 2.2 : 1.6
            let thin: CGFloat = size <= 9 ? 1.1 : size <= 16 ? 0.8 : 0.55
            for i in 1..<size {
                let thickH = i % blockH == 0
                let thickW = i % blockW == 0
                var h = Path()
                h.move(to: CGPoint(x: 0, y: cell * CGFloat(i)))
                h.addLine(to: CGPoint(x: canvasSize.width, y: cell * CGFloat(i)))
                context.stroke(h, with: .color(thickH ? Color(hex: 0x64748B) : Color(hex: 0x334155)), lineWidth: thickH ? thick : thin)
                var v = Path()
                v.move(to: CGPoint(x: cell * CGFloat(i), y: 0))
                v.addLine(to: CGPoint(x: cell * CGFloat(i), y: canvasSize.height))
                context.stroke(v, with: .color(thickW ? Color(hex: 0x64748B) : Color(hex: 0x334155)), lineWidth: thickW ? thick : thin)
            }
        }
        .allowsHitTesting(false)
    }
}

struct GameToolbarView: View {
    @EnvironmentObject var viewModel: GameViewModel
    var body: some View {
        HStack {
            tool("pencil", viewModel.isNotesMode ? "Notizen AN" : "Notizen", active: viewModel.isNotesMode) {
                viewModel.toggleNotesMode()
            }
            tool("arrow.uturn.backward", "Undo") { viewModel.undo() }
            tool("eraser", "Löschen") { viewModel.eraseCell() }
            tool("lightbulb.fill", "Tipp", tint: LuminaTheme.primary) { viewModel.useHint() }
        }
        .padding(.horizontal, 8)
        .padding(.vertical, 10)
    }

    private func tool(_ icon: String, _ label: String, active: Bool = false, tint: Color = .white, action: @escaping () -> Void) -> some View {
        Button(action: {
            LuminaHaptics.medium()
            action()
        }) {
            VStack(spacing: 4) {
                Image(systemName: icon)
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(active ? LuminaTheme.primary : tint)
                Text(label)
                    .font(.system(size: 10, weight: active ? .semibold : .medium))
                    .foregroundStyle(active ? LuminaTheme.primary : LuminaTheme.onSurfaceVariant)
            }
            .frame(width: 78)
            .padding(.vertical, 12)
            .background(active ? LuminaTheme.primary.opacity(0.2) : LuminaTheme.surfaceContainerHigh.opacity(0.85), in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        }
        .frame(maxWidth: .infinity)
    }
}

struct NumberPadView: View {
    @EnvironmentObject var viewModel: GameViewModel
    let size: Int
    let remaining: [Int: Int]
    let notesMode: Bool

    var body: some View {
        let cols = size <= 6 ? size : size <= 9 ? 5 : size <= 12 ? 6 : size <= 16 ? 8 : 9
        let rows = (size + cols - 1) / cols
        VStack(spacing: size <= 9 ? 8 : 4) {
            if notesMode {
                Text("Notiz-Modus · Ziffer tippen zum Markieren")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(LuminaTheme.primary)
            }
            ForEach(0..<rows, id: \.self) { row in
                HStack(spacing: 2) {
                    ForEach(0..<cols, id: \.self) { col in
                        let num = row * cols + col + 1
                        if num <= size {
                            numberButton(num)
                        } else {
                            Color.clear.frame(maxWidth: .infinity)
                        }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity)
    }

    private func numberButton(_ num: Int) -> some View {
        let left = remaining[num] ?? 0
        let exhausted = !notesMode && left <= 0
        return Button {
            guard !exhausted else { return }
            LuminaHaptics.medium()
            viewModel.inputNumber(num)
        } label: {
            VStack(spacing: 2) {
                Text(SudokuSymbols.label(num))
                    .font(.system(size: size <= 9 ? 20 : size <= 12 ? 16 : 14, weight: .semibold))
                    .foregroundStyle(exhausted ? .white.opacity(0.35) : .white)
                if !notesMode && (size <= 9 || left > 0) {
                    Text("\(max(0, left))")
                        .font(.system(size: size > 9 ? 8 : 10, weight: .medium))
                        .foregroundStyle(exhausted ? .white.opacity(0.25) : LuminaTheme.primary.opacity(0.85))
                }
            }
            .frame(maxWidth: .infinity, minHeight: size > 9 ? 36 : 56)
            .background(notesMode ? LuminaTheme.primary.opacity(0.22) : LuminaTheme.surfaceContainerHigh.opacity(exhausted ? 0.45 : 1), in: RoundedRectangle(cornerRadius: size > 9 ? 16 : 22, style: .continuous))
            .overlay {
                if notesMode {
                    RoundedRectangle(cornerRadius: size > 9 ? 16 : 22, style: .continuous)
                        .stroke(LuminaTheme.primary.opacity(0.45), lineWidth: 1)
                }
            }
        }
        .disabled(exhausted)
    }
}

private extension Array {
    subscript(safe index: Int) -> Element? {
        indices.contains(index) ? self[index] : nil
    }
}
