import StoreKit
import SwiftUI
import UIKit

struct WinScreen: View {
    @EnvironmentObject var viewModel: GameViewModel
    @State private var showRate = false

    var body: some View {
        if let puzzle = viewModel.puzzle {
            ZStack {
                DifficultyAtmosphere(difficulty: puzzle.difficulty)
                ConfettiView()
                ScrollView {
                    VStack(spacing: 16) {
                        Text(viewModel.isDaily ? "HÖCHSTE EHRE" : "PERFEKT")
                            .font(.system(size: 12, weight: .bold))
                            .tracking(3)
                            .foregroundStyle(viewModel.isDaily ? LuminaTheme.warning : LuminaTheme.tertiary)
                        Text(viewModel.isDaily ? "Tägliche Challenge gemeistert" : "Puzzle abgeschlossen")
                            .font(.system(size: 24, weight: .bold))
                            .foregroundStyle(.white)
                        Text(viewModel.isDaily ? "Daily \(puzzle.difficulty.displayName) · \(puzzle.difficulty.gridLabel)" : "\(puzzle.difficulty.displayName) · \(puzzle.difficulty.gridLabel)")
                            .foregroundStyle(LuminaTheme.primary)
                            .font(.system(size: 14, weight: .medium))

                        Image("ic_win_trophy")
                            .resizable()
                            .scaledToFill()
                            .frame(width: 148, height: 148)
                            .clipShape(RoundedRectangle(cornerRadius: 28, style: .continuous))

                        VStack(spacing: 8) {
                            Text(formatClock(viewModel.elapsedMillis))
                                .font(.system(size: 52, weight: .bold))
                                .foregroundStyle(LuminaTheme.secondary)
                            Text("Zeit").font(.system(size: 12)).foregroundStyle(LuminaTheme.onSurfaceVariant)
                            Text(viewModel.hintsUsed > 0 ? "\(viewModel.hintsUsed) Tipp(s) verwendet" : "Ohne Tipps gelöst")
                                .font(.system(size: 13, weight: .medium))
                                .foregroundStyle(viewModel.hintsUsed > 0 ? LuminaTheme.warning : LuminaTheme.success)
                                .padding(.horizontal, 14)
                                .padding(.vertical, 6)
                                .background((viewModel.hintsUsed > 0 ? LuminaTheme.warning : LuminaTheme.success).opacity(0.15), in: Capsule())
                        }
                        .padding(.vertical, 22)
                        .frame(maxWidth: .infinity)
                        .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))

                        if viewModel.isDaily {
                            primaryButton("Zurück zum Menü") { viewModel.goHome() }
                        } else {
                            primaryButton("Neues Puzzle") { viewModel.goToNextLevel() }
                        }
                        outlineButton(viewModel.isDaily ? "Challenge erneut" : "Nochmal versuchen") { viewModel.replayCurrent() }
                        Button("Zum Menü") { viewModel.goHome() }
                            .foregroundStyle(LuminaTheme.onSurfaceVariant)
                        ShareLink(item: viewModel.shareText()) {
                            HStack {
                                Image("ic_share").resizable().frame(width: 22, height: 22).clipShape(RoundedRectangle(cornerRadius: 6))
                                Text("Erfolg teilen").foregroundStyle(LuminaTheme.secondary)
                            }
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 12)
                            .overlay(Capsule().stroke(.white.opacity(0.25)))
                        }
                    }
                    .padding(24)
                }
            }
            .onAppear {
                LuminaHaptics.success()
                if viewModel.hintsUsed == 0, GameStore.shared.recordWinForRatePrompt() {
                    DispatchQueue.main.asyncAfter(deadline: .now() + 0.9) { showRate = true }
                }
            }
            .alert("Gefällt dir Lumina Sudoku?", isPresented: $showRate) {
                Button("Jetzt bewerten") {
                    GameStore.shared.markRatePromptDone()
                    if let scene = UIApplication.shared.connectedScenes.first as? UIWindowScene {
                        AppStore.requestReview(in: scene)
                    }
                }
                Button("Später", role: .cancel) { GameStore.shared.markRatePromptDone() }
            } message: {
                Text("Eine kurze Bewertung im App Store hilft uns enorm. Danke!")
            }
        } else {
            Color.clear.onAppear { viewModel.goHome() }
        }
    }

    private func primaryButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title).font(.system(size: 16, weight: .semibold)).frame(maxWidth: .infinity).frame(height: 56)
        }
        .background(LuminaTheme.primary, in: Capsule())
        .foregroundStyle(.white)
    }

    private func outlineButton(_ title: String, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(title).frame(maxWidth: .infinity).frame(height: 52)
        }
        .overlay(Capsule().stroke(.white.opacity(0.3)))
        .foregroundStyle(.white)
    }
}

struct StatsScreen: View {
    @EnvironmentObject var viewModel: GameViewModel

    var body: some View {
        let stats = statistics()
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                topBar("Statistiken") { viewModel.screen = .home }
                HStack(spacing: 14) {
                    Image("ic_stats").resizable().scaledToFill().frame(width: 56, height: 56).clipShape(RoundedRectangle(cornerRadius: 14))
                    VStack(alignment: .leading) {
                        Text("Deine Fortschritte").font(.system(size: 17, weight: .semibold)).foregroundStyle(.white)
                        Text("Lokal gespeichert · Game Center wenn angemeldet")
                            .font(.system(size: 12)).foregroundStyle(LuminaTheme.onSurfaceVariant)
                    }
                    Spacer()
                }
                .padding(16)
                .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))

                HStack(spacing: 10) {
                    summary("Gelöst", "\(stats.total)", "Puzzles", LuminaTheme.primary)
                    summary("Spielzeit", "\(stats.minutes)", "Minuten", LuminaTheme.secondary)
                    summary("Streak", "\(viewModel.progress.dailyStreak)", "Tage", LuminaTheme.warning)
                }

                Text("Erfolge pro Schwierigkeit").font(.system(size: 15, weight: .semibold)).foregroundStyle(.white)
                VStack(spacing: 10) {
                    let maxCompleted = max(1, Difficulty.allCases.map { viewModel.progress.puzzlesSolved($0) }.max() ?? 1)
                    ForEach(Difficulty.allCases) { diff in
                        let completed = viewModel.progress.puzzlesSolved(diff)
                        HStack {
                            Text(diff.displayName).font(.system(size: 12)).foregroundStyle(.white).frame(width: 100, alignment: .leading)
                            GeometryReader { geo in
                                ZStack(alignment: .leading) {
                                    Capsule().fill(Color(hex: 0x1F2937))
                                    Capsule().fill(diff.accent).frame(width: geo.size.width * CGFloat(completed) / CGFloat(maxCompleted))
                                }
                            }
                            .frame(height: 14)
                            Text("\(completed)").font(.system(size: 13, weight: .semibold)).foregroundStyle(diff.accent).frame(width: 28, alignment: .trailing)
                        }
                    }
                }
                .padding(14)
                .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))

                Text("Details").font(.system(size: 15, weight: .semibold)).foregroundStyle(.white)
                ForEach(Difficulty.allCases) { diff in
                    HStack {
                        Text(diff.gridLabel)
                            .font(.system(size: 10, weight: .bold))
                            .foregroundStyle(diff.accent)
                            .frame(width: 48, height: 48)
                            .background(diff.accent.opacity(0.15), in: RoundedRectangle(cornerRadius: 12))
                        VStack(alignment: .leading) {
                            Text(diff.displayName).foregroundStyle(.white)
                            Text("\(viewModel.progress.puzzlesSolved(diff)) gelöst")
                                .font(.system(size: 12)).foregroundStyle(LuminaTheme.onSurfaceVariant)
                        }
                        Spacer()
                        if let best = viewModel.progress.bestTimes[diff.rawValue] {
                            VStack(alignment: .trailing) {
                                Text(formatClock(best)).font(.system(size: 16, weight: .semibold)).foregroundStyle(diff.accent)
                                Text("Bestzeit").font(.system(size: 11)).foregroundStyle(LuminaTheme.onSurfaceVariant)
                            }
                        } else {
                            Text("—").foregroundStyle(LuminaTheme.onSurfaceVariant.opacity(0.5))
                        }
                    }
                    .padding(14)
                    .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
                }
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 20)
        }
        .background(screenBackground)
    }

    private func statistics() -> (total: Int, minutes: Int64) {
        (viewModel.progress.gamesCompleted.values.reduce(0, +), viewModel.progress.totalPlayTimeMillis / 60000)
    }

    private func summary(_ title: String, _ value: String, _ subtitle: String, _ accent: Color) -> some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(title).font(.system(size: 11)).foregroundStyle(LuminaTheme.onSurfaceVariant)
            Text(value).font(.system(size: 22, weight: .bold)).foregroundStyle(accent)
            Text(subtitle).font(.system(size: 11)).foregroundStyle(LuminaTheme.onSurfaceVariant)
        }
        .padding(12)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
    }
}

struct LeaderboardScreen: View {
    @EnvironmentObject var viewModel: GameViewModel
    @EnvironmentObject var gameCenter: GameCenterManager
    @State private var selected: Difficulty = .easy
    @State private var nameInput = ""
    @State private var showName = false

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                topBar("Highscores") { viewModel.screen = .home }
                Button("Name") {
                    nameInput = viewModel.progress.displayName
                    showName = true
                }
                .font(.system(size: 12, weight: .semibold))
                .foregroundStyle(LuminaTheme.primary)
                .padding(.horizontal, 10)
                .padding(.vertical, 8)
                .background(LuminaTheme.surfaceContainerHigh, in: Capsule())
            }

            VStack(alignment: .leading, spacing: 12) {
                HStack {
                    Image("ic_highscore").resizable().frame(width: 44, height: 44).clipShape(RoundedRectangle(cornerRadius: 12))
                    VStack(alignment: .leading) {
                        Text(gameCenter.isAuthenticated ? "Game Center: \(gameCenter.playerName)" : "Nicht bei Game Center angemeldet")
                            .font(.system(size: 14, weight: .semibold))
                            .foregroundStyle(LuminaTheme.secondary)
                        Text(viewModel.progress.displayName.isEmpty ? "Spielername wählen" : viewModel.progress.displayName)
                            .font(.system(size: 13)).foregroundStyle(LuminaTheme.onSurfaceVariant)
                    }
                    Spacer()
                }
                Button(gameCenter.isAuthenticated ? "Game Center öffnen" : "Mit Game Center anmelden") {
                    if gameCenter.isAuthenticated {
                        gameCenter.showGameCenter()
                    } else {
                        gameCenter.authenticate()
                    }
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .background(.white, in: Capsule())
                .foregroundStyle(.black)
                Text("App 1.6.1 (30)")
                    .font(.system(size: 11))
                    .foregroundStyle(LuminaTheme.onSurfaceVariant.opacity(0.55))
            }
            .padding(16)
            .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))

            ScrollView(.horizontal, showsIndicators: false) {
                HStack {
                    ForEach(Difficulty.allCases) { diff in
                        Button("\(diff.displayName) · \(diff.gridLabel)") { selected = diff }
                            .font(.system(size: 12))
                            .padding(.horizontal, 12)
                            .padding(.vertical, 8)
                            .background(selected == diff ? LuminaTheme.primary : LuminaTheme.surfaceVariant, in: Capsule())
                            .foregroundStyle(.white)
                    }
                }
            }

            if let best = viewModel.progress.bestTimes[selected.rawValue] {
                HStack {
                    Text("Deine Bestzeit").foregroundStyle(.white)
                    Spacer()
                    Text(formatClock(best)).foregroundStyle(LuminaTheme.secondary).font(.system(size: 18, weight: .semibold))
                }
                .padding(14)
                .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
            }

            VStack(spacing: 12) {
                Image("ic_empty_leaderboard").resizable().frame(width: 72, height: 72).clipShape(RoundedRectangle(cornerRadius: 16))
                Text(gameCenter.isAuthenticated ? "Bestzeiten liegen in Game Center" : "Online-Highscores nach Game Center Login")
                    .font(.system(size: 16, weight: .semibold)).foregroundStyle(.white).multilineTextAlignment(.center)
                Text("Lokale Bestzeiten bleiben erhalten. Tippe auf Game Center, um die Bestenliste zu öffnen.")
                    .font(.system(size: 13)).foregroundStyle(LuminaTheme.onSurfaceVariant).multilineTextAlignment(.center)
                if gameCenter.isAuthenticated {
                    Button("Bestenliste öffnen") { gameCenter.showGameCenter() }
                        .foregroundStyle(LuminaTheme.secondary)
                }
            }
            .padding(24)
            .frame(maxWidth: .infinity)
            .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
            Spacer()
        }
        .padding(.horizontal, 20)
        .background(screenBackground)
        .alert("Spielername", isPresented: $showName) {
            TextField("Name", text: $nameInput)
            Button("Speichern") { viewModel.setDisplayName(nameInput) }
            Button("Abbrechen", role: .cancel) {}
        }
    }
}

struct AchievementsScreen: View {
    @EnvironmentObject var viewModel: GameViewModel
    @EnvironmentObject var gameCenter: GameCenterManager

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 12) {
                topBar("Erfolge") { viewModel.screen = .home }
                Text(gameCenter.isAuthenticated ? "Lokal gespeichert und mit Game Center synchronisiert." : "Lokal verfügbar. Game Center synchronisiert nach der Anmeldung.")
                    .font(.system(size: 13))
                    .foregroundStyle(LuminaTheme.onSurfaceVariant)
                Button(gameCenter.isAuthenticated ? "Game Center Erfolge" : "Game Center anmelden") {
                    gameCenter.showAchievements()
                }
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .background(LuminaTheme.primary, in: Capsule())
                .foregroundStyle(.white)

                ForEach(viewModel.achievements) { item in
                    HStack(alignment: .top, spacing: 12) {
                        Text(item.unlocked ? "🏆" : "🔒").font(.system(size: 24))
                        VStack(alignment: .leading, spacing: 4) {
                            Text(item.title).font(.system(size: 16, weight: .semibold)).foregroundStyle(.white)
                            Text(item.detail).font(.system(size: 13)).foregroundStyle(LuminaTheme.onSurfaceVariant)
                            if let target = item.incrementalTarget {
                                ProgressView(value: Double(min(item.progress, target)), total: Double(target))
                                    .tint(LuminaTheme.secondary)
                                Text("\(min(item.progress, target))/\(target)")
                                    .font(.system(size: 11)).foregroundStyle(LuminaTheme.onSurfaceVariant)
                            }
                        }
                        Spacer()
                        Text("\(item.points)")
                            .font(.system(size: 13, weight: .bold))
                            .foregroundStyle(LuminaTheme.warning)
                    }
                    .padding(14)
                    .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                    .opacity(item.unlocked ? 1 : 0.78)
                }
            }
            .padding(.horizontal, 20)
            .padding(.bottom, 24)
        }
        .background(screenBackground)
        .onAppear { viewModel.achievements = GameStore.shared.loadAchievements() }
    }
}

struct SettingsScreen: View {
    @EnvironmentObject var viewModel: GameViewModel
    @State private var haptics = LuminaHaptics.enabled
    @State private var sound = LuminaSound.enabled

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                topBar("Einstellungen") { viewModel.screen = .home }
                toggleRow("Haptik", isOn: $haptics) { LuminaHaptics.enabled = $0 }
                toggleRow("Töne", isOn: $sound) { LuminaSound.enabled = $0 }
                VStack(alignment: .leading, spacing: 6) {
                    Text("Erscheinungsbild").foregroundStyle(.white).fontWeight(.semibold)
                    Text("Dunkel — wie in Lumina Sudoku auf Android.")
                        .font(.system(size: 13)).foregroundStyle(LuminaTheme.onSurfaceVariant)
                }
                .padding(16)
                .frame(maxWidth: .infinity, alignment: .leading)
                .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                Button("Kurzanleitung anzeigen") {
                    viewModel.reopenOnboarding()
                    viewModel.screen = .home
                }
                .foregroundStyle(LuminaTheme.secondary)
            }
            .padding(.horizontal, 20)
        }
        .background(screenBackground)
    }

    private func toggleRow(_ title: String, isOn: Binding<Bool>, onChange: @escaping (Bool) -> Void) -> some View {
        Toggle(title, isOn: isOn)
            .tint(LuminaTheme.primary)
            .foregroundStyle(.white)
            .padding(16)
            .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
            .onChange(of: isOn.wrappedValue) { _, new in onChange(new) }
    }
}

struct OnboardingOverlay: View {
    let onFinished: () -> Void
    @State private var page = 0
    private let pages: [(String, String, String)] = [
        ("🧩", "Willkommen bei Lumina Sudoku", "Spiele 4×4 bis 25×25. Wähle eine Schwierigkeit und starte – unendlich viele Puzzles."),
        ("📅", "Tägliche Challenges", "Oben auf der Startseite findest du die Daily-Challenges. Alle Spieler erhalten am selben Tag dieselben Rätsel."),
        ("✏️", "Notizen & Tipps", "Im Spiel: Zelle antippen, „Notizen AN“ für Kandidaten, „Tipp“ für Hilfe, „Undo“ zum Zurücknehmen."),
        ("⏸️", "Pause & Highscores", "Verlässt du ein Spiel, wird es pausiert. Weiterspielen oder neu starten auf der Kachel. Erfolge lokal und über Game Center.")
    ]

    var body: some View {
        ZStack {
            Color.black.opacity(0.55).ignoresSafeArea()
            VStack(spacing: 16) {
                Text(pages[page].0).font(.system(size: 48))
                Text(pages[page].1).font(.system(size: 20, weight: .bold)).foregroundStyle(.white).multilineTextAlignment(.center)
                Text(pages[page].2).font(.system(size: 15)).foregroundStyle(.white.opacity(0.78)).multilineTextAlignment(.center)
                HStack(spacing: 8) {
                    ForEach(pages.indices, id: \.self) { i in
                        Circle().fill(i == page ? LuminaTheme.primary : .white.opacity(0.25)).frame(width: i == page ? 10 : 8, height: i == page ? 10 : 8)
                    }
                }
                if page < pages.count - 1 {
                    HStack {
                        Button("Überspringen", action: onFinished).foregroundStyle(.white.opacity(0.7)).frame(maxWidth: .infinity)
                        Button("Weiter") { page += 1 }
                            .frame(maxWidth: .infinity).frame(height: 52)
                            .background(LuminaTheme.primary, in: Capsule())
                            .foregroundStyle(.white)
                    }
                } else {
                    Button("Los geht’s", action: onFinished)
                        .fontWeight(.semibold)
                        .frame(maxWidth: .infinity).frame(height: 52)
                        .background(LuminaTheme.secondary, in: Capsule())
                        .foregroundStyle(.black)
                }
            }
            .padding(24)
            .background(LuminaTheme.surfaceContainerHigh, in: RoundedRectangle(cornerRadius: 28, style: .continuous))
            .padding(24)
        }
    }
}

struct ConfettiView: View {
    @State private var particles: [ConfettiParticle] = []
    var body: some View {
        TimelineView(.animation) { timeline in
            Canvas { context, size in
                let t = timeline.date.timeIntervalSinceReferenceDate
                for p in particles {
                    let age = t - p.born
                    let x = (p.x + p.vx * age) * size.width
                    let y = (p.y + p.vy * age + 0.35 * age * age) * size.height
                    let rect = CGRect(x: x, y: y, width: p.size, height: p.size * (p.square ? 1 : 0.6))
                    context.fill(Path(ellipseIn: rect), with: .color(p.color.opacity(max(0, 1 - age / 2.2))))
                }
            }
        }
        .allowsHitTesting(false)
        .ignoresSafeArea()
        .onAppear {
            let colors = [LuminaTheme.primary, LuminaTheme.secondary, LuminaTheme.tertiary, Color(hex: 0xF472B6), LuminaTheme.warning, Color(hex: 0xA78BFA)]
            particles = (0..<140).map { _ in
                ConfettiParticle(
                    x: 0.5 + Double.random(in: -0.15...0.15),
                    y: 0.4 + Double.random(in: -0.1...0.1),
                    vx: Double.random(in: -0.35...0.35),
                    vy: Double.random(in: -0.55...(-0.05)),
                    size: Double.random(in: 5...14),
                    square: Bool.random(),
                    color: colors.randomElement()!,
                    born: Date().timeIntervalSinceReferenceDate
                )
            }
        }
    }
}

private struct ConfettiParticle {
    var x, y, vx, vy, size: Double
    var square: Bool
    var color: Color
    var born: TimeInterval
}

func topBar(_ title: String, back: @escaping () -> Void) -> some View {
    HStack {
        Button(action: back) {
            Image(systemName: "chevron.left")
                .font(.system(size: 17, weight: .semibold))
                .foregroundStyle(.white)
                .frame(width: 44, height: 44)
                .background(.white.opacity(0.12), in: Circle())
        }
        Text(title)
            .font(.system(size: 22, weight: .bold))
            .foregroundStyle(LuminaTheme.primary)
        Spacer()
    }
    .padding(.top, 4)
}

var screenBackground: some View {
    ZStack(alignment: .top) {
        LuminaTheme.background.ignoresSafeArea()
        LinearGradient(colors: [LuminaTheme.primary.opacity(0.16), .clear], startPoint: .top, endPoint: .bottom)
            .frame(height: 240)
            .ignoresSafeArea()
    }
}
