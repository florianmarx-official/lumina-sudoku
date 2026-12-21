import SwiftUI
import UIKit

struct HomeScreen: View {
    @EnvironmentObject var viewModel: GameViewModel
    @EnvironmentObject var gameCenter: GameCenterManager

    var body: some View {
        ScrollView {
            VStack(spacing: 20) {
                HStack {
                    iconButton("ic_highscore") { viewModel.screen = .leaderboard }
                    Spacer()
                    VStack(spacing: 2) {
                        Text("LUMINA")
                            .font(.system(size: 32, weight: .heavy))
                            .tracking(4)
                            .foregroundStyle(.white)
                        Text("SUDOKU")
                            .font(.system(size: 12, weight: .medium))
                            .tracking(4)
                            .foregroundStyle(LuminaTheme.primary)
                    }
                    Spacer()
                    iconButton("ic_stats") { viewModel.screen = .stats }
                }
                .padding(.top, 8)

                DailyHero()

                Text("Schwierigkeit wählen")
                    .font(.system(size: 16, weight: .semibold))
                    .foregroundStyle(.white)
                    .frame(maxWidth: .infinity, alignment: .leading)

                VStack(spacing: 10) {
                    ForEach(Difficulty.allCases) { diff in
                        DifficultyCard(difficulty: diff)
                    }
                }

                if viewModel.progress.gamesCompleted.values.reduce(0, +) > 0 {
                    statsSummary
                }

                moreCard
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 28)
        }
        .background {
            ZStack(alignment: .top) {
                LuminaTheme.background.ignoresSafeArea()
                LinearGradient(colors: [LuminaTheme.primary.opacity(0.18), .clear], startPoint: .top, endPoint: .bottom)
                    .frame(height: 280)
                    .ignoresSafeArea()
            }
        }
    }

    private var statsSummary: some View {
        HStack {
            summaryItem("Gelöst", "\(viewModel.progress.gamesCompleted.values.reduce(0, +))")
            summaryItem("Streak", "\(viewModel.progress.dailyStreak)")
            summaryItem("Spielzeit", "\(viewModel.progress.totalPlayTimeMillis / 60000)m")
        }
        .padding(.vertical, 16)
        .frame(maxWidth: .infinity)
        .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }

    private func summaryItem(_ label: String, _ value: String) -> some View {
        VStack {
            Text(value).font(.system(size: 20, weight: .semibold)).foregroundStyle(LuminaTheme.primary)
            Text(label).font(.system(size: 11)).foregroundStyle(LuminaTheme.onSurfaceVariant)
        }
        .frame(maxWidth: .infinity)
    }

    private var moreCard: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text("Mehr").font(.system(size: 15, weight: .semibold)).foregroundStyle(.white)
            linkRow("🏆  Erfolge") { viewModel.screen = .achievements }
            linkRow("🎮  Game Center") { gameCenter.showGameCenter() }
            linkRow("⚙️  Einstellungen") { viewModel.screen = .settings }
            linkRow("📖  Kurzanleitung anzeigen") { viewModel.reopenOnboarding() }
            linkRow("🔒  Datenschutz") { open("https://lumina-sudoku-80585.web.app/") }
            linkRow("📄  Nutzungsbedingungen") { open("https://lumina-sudoku-80585.web.app/terms.html") }
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }

    private func linkRow(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 14))
                .foregroundStyle(.white.opacity(0.88))
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, 12)
        }
    }

    private func iconButton(_ name: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Image(name)
                .resizable()
                .scaledToFill()
                .frame(width: 40, height: 40)
                .clipShape(RoundedRectangle(cornerRadius: 14, style: .continuous))
                .frame(width: 56, height: 56)
                .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
        }
        .accessibilityLabel(name == "ic_highscore" ? "Highscores" : "Statistiken")
    }

    private func open(_ url: String) {
        if let url = URL(string: url) {
            UIApplication.shared.open(url)
        }
    }
}

private struct DailyHero: View {
    @EnvironmentObject var viewModel: GameViewModel

    var body: some View {
        let today = Date.luminaDayString()
        let completed = viewModel.progress.dailyCompletedCountToday(today)
        let streak = viewModel.progress.dailyStreak
        let dateLabel = Self.germanDateLabel()

        ZStack(alignment: .topLeading) {
            Image("hero_home")
                .resizable()
                .scaledToFill()
                .frame(maxWidth: .infinity, minHeight: 230)
                .clipped()
            LinearGradient(colors: [Color(hex: 0x0B1120, alpha: 0.80), Color(hex: 0x0B1120, alpha: 0.60), Color(hex: 0x0B1120, alpha: 0.94)], startPoint: .top, endPoint: .bottom)
            VStack(alignment: .leading, spacing: 12) {
                HStack {
                    Text("HEUTE")
                        .font(.system(size: 11, weight: .bold))
                        .tracking(1.5)
                        .foregroundStyle(LuminaTheme.secondary)
                        .padding(.horizontal, 12)
                        .padding(.vertical, 5)
                        .background(LuminaTheme.secondary.opacity(0.18), in: Capsule())
                    Spacer()
                    Text(streak > 0 ? "🔥 \(streak) Tage" : "🔥 Streak")
                        .font(.system(size: 12, weight: .semibold))
                        .foregroundStyle(streak > 0 ? LuminaTheme.warning : .white.opacity(0.85))
                        .padding(.horizontal, 12)
                        .padding(.vertical, 5)
                        .background(.white.opacity(0.12), in: Capsule())
                }
                Text("Tägliche Challenges")
                    .font(.system(size: 22, weight: .bold))
                    .foregroundStyle(.white)
                Text("\(dateLabel) · \(completed)/\(Difficulty.allCases.count) erledigt")
                    .font(.system(size: 13))
                    .foregroundStyle(.white.opacity(0.78))

                ForEach(Array(Difficulty.allCases.chunked(into: 3).enumerated()), id: \.offset) { _, row in
                    HStack(spacing: 8) {
                        ForEach(row) { diff in
                            let done = viewModel.progress.isDailyCompletedToday(diff, today: today)
                            Button {
                                viewModel.startDaily(diff)
                            } label: {
                                VStack(spacing: 4) {
                                    Text(done ? "✓" : "▶")
                                        .font(.system(size: done ? 16 : 12, weight: .bold))
                                        .foregroundStyle(done ? LuminaTheme.success : diff.accent)
                                    Text(diff.displayName)
                                        .font(.system(size: 10, weight: .semibold))
                                        .foregroundStyle(.white)
                                        .lineLimit(1)
                                }
                                .frame(maxWidth: .infinity)
                                .frame(height: 76)
                                .background(done ? diff.accent.opacity(0.28) : .white.opacity(0.12), in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                            }
                        }
                    }
                }
            }
            .padding(20)
        }
        .frame(maxWidth: .infinity, minHeight: 230)
        .clipped()
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 28, style: .continuous)
                .stroke(LinearGradient(colors: [LuminaTheme.primary.opacity(0.55), LuminaTheme.secondary.opacity(0.25), .clear], startPoint: .topLeading, endPoint: .bottomTrailing), lineWidth: 1)
        )
    }

    private static func germanDateLabel() -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "de_DE")
        formatter.dateFormat = "EEEE, d. MMMM"
        return formatter.string(from: Date())
    }
}

private struct DifficultyCard: View {
    @EnvironmentObject var viewModel: GameViewModel
    let difficulty: Difficulty

    var body: some View {
        let paused = viewModel.pausedDifficulties.contains(difficulty)
        let solved = viewModel.progress.puzzlesSolved(difficulty)
        ZStack {
            Image(difficulty.backgroundName)
                .resizable()
                .scaledToFill()
                .frame(minWidth: 0, maxWidth: .infinity, minHeight: 0, maxHeight: .infinity)
                .clipped()
            LinearGradient(colors: [Color(hex: 0x0B1120, alpha: 0.88), Color(hex: 0x0B1120, alpha: 0.69), Color(hex: 0x0B1120, alpha: 0.44)], startPoint: .leading, endPoint: .trailing)
            VStack(alignment: .leading, spacing: 12) {
                HStack(spacing: 12) {
                    Image(difficulty.iconName)
                        .resizable()
                        .scaledToFill()
                        .frame(width: 54, height: 54)
                        .clipShape(RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .overlay(RoundedRectangle(cornerRadius: 16).stroke(difficulty.accent.opacity(0.55), lineWidth: 1.5))
                    VStack(alignment: .leading, spacing: 2) {
                        HStack {
                            Text(difficulty.displayName)
                                .font(.system(size: 17, weight: .semibold))
                                .foregroundStyle(.white)
                            if paused {
                                Text("Pausiert")
                                    .font(.system(size: 10, weight: .bold))
                                    .foregroundStyle(difficulty.accent)
                                    .padding(.horizontal, 8)
                                    .padding(.vertical, 3)
                                    .background(difficulty.accent.opacity(0.25), in: Capsule())
                            }
                        }
                        Text(difficulty.subtitle).font(.system(size: 12)).foregroundStyle(.white.opacity(0.78))
                        Text(solved > 0 ? "\(solved) Puzzle gelöst" : "Noch nicht gespielt")
                            .font(.system(size: 13)).foregroundStyle(.white.opacity(0.68))
                        if let best = viewModel.progress.bestTimes[difficulty.rawValue] {
                            Text("Bestzeit \(formatClock(best))")
                                .font(.system(size: 12, weight: .medium))
                                .foregroundStyle(difficulty.accent)
                        }
                    }
                    Spacer()
                }
                if paused {
                    HStack(spacing: 8) {
                        pill("Weiterspielen", fill: difficulty.accent.opacity(0.9)) { viewModel.resumeGame(difficulty) }
                        pill("Neu starten", fill: .white.opacity(0.12)) { viewModel.restartGame(difficulty) }
                    }
                    pill("Spiel beenden", fill: Color(hex: 0x7F1D1D, alpha: 0.55), text: Color(hex: 0xFECACA)) {
                        viewModel.endPausedGame(difficulty)
                    }
                } else {
                    pill("Spielen", fill: difficulty.accent.opacity(0.9)) { viewModel.restartGame(difficulty) }
                }
            }
            .padding(14)
        }
        .frame(maxWidth: .infinity)
        .clipped()
        .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))
        .overlay(
            RoundedRectangle(cornerRadius: 28, style: .continuous)
                .stroke(LinearGradient(colors: [difficulty.accent.opacity(0.55), difficulty.accent.opacity(0.15), .white.opacity(0.08)], startPoint: .topLeading, endPoint: .bottomTrailing), lineWidth: 1)
        )
    }

    private func pill(_ title: String, fill: Color, text: Color = .white, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title)
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(text)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 14)
                .background(fill, in: Capsule())
        }
    }
}

private extension Array {
    func chunked(into size: Int) -> [[Element]] {
        stride(from: 0, to: count, by: size).map { Array(self[$0..<Swift.min($0 + size, count)]) }
    }
}
