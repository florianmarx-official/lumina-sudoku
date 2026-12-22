import Foundation
import GameKit
import UIKit

@MainActor
final class GameCenterManager: NSObject, ObservableObject {
    static let shared = GameCenterManager()

    @Published private(set) var isAuthenticated = false
    @Published private(set) var playerName: String = ""
    @Published var authViewController: UIViewController?

    private var didStartAuth = false

    func authenticate() {
        if GKLocalPlayer.local.isAuthenticated {
            isAuthenticated = true
            playerName = GKLocalPlayer.local.displayName
            syncLocalUnlocks(GameStore.shared.loadAchievements())
            return
        }
        GKLocalPlayer.local.authenticateHandler = { [weak self] viewController, _ in
            Task { @MainActor in
                guard let self else { return }
                if let viewController {
                    self.present(viewController)
                    return
                }
                self.isAuthenticated = GKLocalPlayer.local.isAuthenticated
                self.playerName = GKLocalPlayer.local.isAuthenticated ? GKLocalPlayer.local.displayName : ""
                if self.isAuthenticated {
                    self.syncLocalUnlocks(GameStore.shared.loadAchievements())
                }
            }
        }
        didStartAuth = true
    }

    func reportSolve(
        difficulty: Difficulty,
        elapsedMillis: Int64,
        isDaily: Bool,
        hintsUsed: Int,
        mistakes: Int,
        lifetimeSolved: Int
    ) {
        var items = GameStore.shared.loadAchievements()
        unlock("com.luminasudoku.app.ach.first_win", in: &items)
        switch difficulty {
        case .easy:
            unlock("com.luminasudoku.app.ach.easy", in: &items)
        case .medium:
            unlock("com.luminasudoku.app.ach.medium", in: &items)
        case .hard, .expert, .extreme, .impossible:
            unlock("com.luminasudoku.app.ach.hard", in: &items)
        }
        if isDaily { unlock("com.luminasudoku.app.ach.daily", in: &items) }
        if elapsedMillis < 120_000 { unlock("com.luminasudoku.app.ach.fast", in: &items) }
        if hintsUsed == 0 { unlock("com.luminasudoku.app.ach.no_hint", in: &items) }
        if mistakes == 0 { unlock("com.luminasudoku.app.ach.perfect", in: &items) }
        increment("com.luminasudoku.app.ach.ten", to: min(lifetimeSolved, 10), in: &items)
        increment("com.luminasudoku.app.ach.fifty", to: min(lifetimeSolved, 50), in: &items)
        GameStore.shared.saveAchievements(items)

        guard GKLocalPlayer.local.isAuthenticated else { return }
        submitAchievements(items)
        submitScore(elapsedMillis: elapsedMillis, leaderboardID: LeaderboardCatalog.id(difficulty: difficulty, isDaily: isDaily))
    }

    func syncLocalUnlocks(_ items: [LocalAchievement]) {
        guard GKLocalPlayer.local.isAuthenticated else { return }
        submitAchievements(items)
    }

    func showGameCenter() {
        guard GKLocalPlayer.local.isAuthenticated else {
            authenticate()
            return
        }
        let controller = GKGameCenterViewController(state: .dashboard)
        controller.gameCenterDelegate = self
        present(controller)
    }

    func showAchievements() {
        guard GKLocalPlayer.local.isAuthenticated else {
            authenticate()
            return
        }
        let controller = GKGameCenterViewController(state: .achievements)
        controller.gameCenterDelegate = self
        present(controller)
    }

    private func unlock(_ id: String, in items: inout [LocalAchievement]) {
        guard let idx = items.firstIndex(where: { $0.id == id }) else { return }
        if items[idx].unlocked { return }
        items[idx].unlocked = true
        items[idx].progress = items[idx].incrementalTarget ?? 1
        items[idx].unlockedAt = Date()
    }

    private func increment(_ id: String, to value: Int, in items: inout [LocalAchievement]) {
        guard let idx = items.firstIndex(where: { $0.id == id }) else { return }
        items[idx].progress = max(items[idx].progress, value)
        if let target = items[idx].incrementalTarget, items[idx].progress >= target, !items[idx].unlocked {
            items[idx].unlocked = true
            items[idx].unlockedAt = Date()
        }
    }

    private func submitAchievements(_ items: [LocalAchievement]) {
        let reports: [GKAchievement] = items.compactMap { item in
            let achievement = GKAchievement(identifier: item.id)
            if let target = item.incrementalTarget, target > 0 {
                achievement.percentComplete = min(100, Double(item.progress) / Double(target) * 100)
            } else {
                achievement.percentComplete = item.unlocked ? 100 : 0
            }
            guard achievement.percentComplete > 0 else { return nil }
            achievement.showsCompletionBanner = true
            return achievement
        }
        guard !reports.isEmpty else { return }
        GKAchievement.report(reports) { _ in
            // Missing App Store Connect IDs or offline: ignore.
        }
    }

    private func submitScore(elapsedMillis: Int64, leaderboardID: String) {
        let hundredths = max(1, Int(elapsedMillis / 10))
        GKLeaderboard.submitScore(
            hundredths,
            context: 0,
            player: GKLocalPlayer.local,
            leaderboardIDs: [leaderboardID]
        ) { _ in }
    }

    private func present(_ controller: UIViewController) {
        guard let root = UIApplication.shared.connectedScenes
            .compactMap({ $0 as? UIWindowScene })
            .flatMap({ $0.windows })
            .first(where: { $0.isKeyWindow })?
            .rootViewController else { return }
        var top = root
        while let presented = top.presentedViewController { top = presented }
        top.present(controller, animated: true)
    }
}

extension GameCenterManager: GKGameCenterControllerDelegate {
    nonisolated func gameCenterViewControllerDidFinish(_ gameCenterViewController: GKGameCenterViewController) {
        Task { @MainActor in
            gameCenterViewController.dismiss(animated: true)
        }
    }
}
