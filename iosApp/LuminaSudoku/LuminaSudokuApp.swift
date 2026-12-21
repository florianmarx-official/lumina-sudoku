import SwiftUI
import UIKit

@main
struct LuminaSudokuApp: App {
    @StateObject private var viewModel = GameViewModel()
    @StateObject private var gameCenter = GameCenterManager.shared

    init() {
        UINavigationBar.appearance().tintColor = UIColor(red: 0.39, green: 0.40, blue: 0.95, alpha: 1)
    }

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(viewModel)
                .environmentObject(gameCenter)
                .preferredColorScheme(.dark)
                .statusBarHidden(false)
        }
    }
}

struct RootView: View {
    @EnvironmentObject var viewModel: GameViewModel

    var body: some View {
        ZStack {
            LuminaTheme.background.ignoresSafeArea()
            switch viewModel.screen {
            case .home:
                HomeScreen()
            case .game:
                GameScreen()
            case .win:
                WinScreen()
            case .stats:
                StatsScreen()
            case .leaderboard:
                LeaderboardScreen()
            case .achievements:
                AchievementsScreen()
            case .settings:
                SettingsScreen()
            }
        }
        .overlay {
            if viewModel.showOnboarding {
                OnboardingOverlay(onFinished: viewModel.finishOnboarding)
            }
        }
    }
}
