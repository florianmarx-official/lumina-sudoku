import SwiftUI

struct GameScreen: View {
    @EnvironmentObject var viewModel: GameViewModel

    var body: some View {
        if viewModel.puzzle == nil || viewModel.isGenerating {
            LoadingGameView()
        } else if let puzzle = viewModel.puzzle {
            play(puzzle)
        }
    }

    private func play(_ puzzle: SudokuPuzzle) -> some View {
        let remaining = remainingCounts(puzzle)
        return ZStack {
            DifficultyAtmosphere(difficulty: puzzle.difficulty)
            ScrollView {
                VStack(spacing: 16) {
                    HStack {
                        Button {
                            viewModel.goHome()
                        } label: {
                            Image(systemName: "chevron.left")
                                .font(.system(size: 17, weight: .semibold))
                                .foregroundStyle(.white)
                                .frame(width: 44, height: 44)
                                .background(.white.opacity(0.12), in: Circle())
                        }
                        Spacer()
                        Text(viewModel.isDaily ? "Daily \(puzzle.difficulty.displayName) · \(puzzle.difficulty.gridLabel)" : "\(puzzle.difficulty.displayName) · \(puzzle.difficulty.gridLabel)")
                            .font(.system(size: 13, weight: .semibold))
                            .foregroundStyle(puzzle.difficulty.accent)
                            .padding(.horizontal, 14)
                            .padding(.vertical, 8)
                            .background(.black.opacity(0.4), in: Capsule())
                        Spacer()
                        Text(formatClock(viewModel.elapsedMillis))
                            .font(.system(size: 16, weight: .bold))
                            .foregroundStyle(LuminaTheme.secondary)
                            .padding(.horizontal, 12)
                            .padding(.vertical, 10)
                            .background(.black.opacity(0.4), in: Capsule())
                    }

                    SudokuBoardView()
                        .padding(10)
                        .background(.black.opacity(0.42), in: RoundedRectangle(cornerRadius: 28, style: .continuous))

                    GameToolbarView()
                        .background(.black.opacity(0.45), in: RoundedRectangle(cornerRadius: 28, style: .continuous))

                    NumberPadView(size: puzzle.size, remaining: remaining, notesMode: viewModel.isNotesMode)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 10)
                        .frame(maxWidth: .infinity)
                        .background(.black.opacity(0.38), in: RoundedRectangle(cornerRadius: 28, style: .continuous))
                }
                .padding(.horizontal, 12)
                .padding(.bottom, 20)
                .frame(maxWidth: .infinity)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
    }

    private func remainingCounts(_ puzzle: SudokuPuzzle) -> [Int: Int] {
        var count = Array(repeating: 0, count: puzzle.size + 1)
        for row in viewModel.currentBoard {
            for v in row where v >= 1 && v <= puzzle.size {
                count[v] += 1
            }
        }
        var result: [Int: Int] = [:]
        for n in 1...puzzle.size { result[n] = puzzle.size - count[n] }
        return result
    }
}

struct DifficultyAtmosphere: View {
    let difficulty: Difficulty
    var body: some View {
        GeometryReader { geo in
            ZStack(alignment: .top) {
                Image(difficulty.backgroundName)
                    .resizable()
                    .scaledToFill()
                    .frame(width: geo.size.width, height: geo.size.height)
                    .clipped()
                LinearGradient(colors: [Color(hex: 0x0B1120, alpha: 0.80), Color(hex: 0x0B1120, alpha: 0.72), Color(hex: 0x0B1120, alpha: 0.82)], startPoint: .top, endPoint: .bottom)
                LinearGradient(colors: [difficulty.accent.opacity(0.18), .clear], startPoint: .top, endPoint: .bottom)
                    .frame(height: 200)
            }
        }
        .ignoresSafeArea()
    }
}

private struct LoadingGameView: View {
    @EnvironmentObject var viewModel: GameViewModel
    var body: some View {
        ZStack {
            if let diff = viewModel.generatingDifficulty {
                DifficultyAtmosphere(difficulty: diff)
            } else {
                LuminaTheme.background.ignoresSafeArea()
            }
            VStack(spacing: 16) {
                ProgressView()
                    .tint(viewModel.generatingDifficulty?.accent ?? LuminaTheme.primary)
                Text("Generiere Puzzle…").foregroundStyle(.white).fontWeight(.medium)
                Text("Einzigartiges Rätsel wird erstellt\n(große Raster brauchen etwas länger)")
                    .font(.system(size: 13))
                    .foregroundStyle(.white.opacity(0.72))
                    .multilineTextAlignment(.center)
                Button("Abbrechen") { viewModel.goHome() }
                    .foregroundStyle(.white.opacity(0.9))
                    .padding(.top, 16)
            }
        }
    }
}
