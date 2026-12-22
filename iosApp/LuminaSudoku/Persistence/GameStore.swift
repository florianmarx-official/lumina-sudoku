import Foundation

final class GameStore {
    static let shared = GameStore()

    private let defaults = UserDefaults.standard
    private let encoder = JSONEncoder()
    private let decoder = JSONDecoder()

    private let progressKey = "progress"
    private let savedGamesKey = "saved_games_v2"
    private let onboardingKey = "onboarding_done_v1"
    private let rateDoneKey = "rate_prompt_done_v1"
    private let winsForRateKey = "wins_for_rate_prompt"
    private let achievementsKey = "local_achievements_v1"
    private let playerIdKey = "player_id"

    func loadProgress() -> Progress {
        decode(Progress.self, key: progressKey) ?? Progress()
    }

    func saveProgress(_ progress: Progress) {
        encode(progress, key: progressKey)
    }

    func loadSavedGames() -> [String: SavedGame] {
        decode([String: SavedGame].self, key: savedGamesKey) ?? [:]
    }

    func saveGames(_ map: [String: SavedGame]) {
        encode(map, key: savedGamesKey)
    }

    func storageKey(_ difficulty: Difficulty, isDaily: Bool) -> String {
        isDaily ? "DAILY_\(difficulty.rawValue)" : difficulty.rawValue
    }

    func savedGame(_ difficulty: Difficulty, isDaily: Bool) -> SavedGame? {
        loadSavedGames()[storageKey(difficulty, isDaily: isDaily)].flatMap { $0.isResumable ? $0 : nil }
    }

    func saveGame(_ game: SavedGame) {
        guard let difficulty = Difficulty(rawValue: game.difficulty) else { return }
        var map = loadSavedGames()
        map[storageKey(difficulty, isDaily: game.isDaily)] = game
        saveGames(map)
    }

    func clearSavedGame(_ difficulty: Difficulty, isDaily: Bool) {
        var map = loadSavedGames()
        map.removeValue(forKey: storageKey(difficulty, isDaily: isDaily))
        saveGames(map)
    }

    var isOnboardingDone: Bool {
        get { defaults.bool(forKey: onboardingKey) }
        set { defaults.set(newValue, forKey: onboardingKey) }
    }

    func recordWinForRatePrompt() -> Bool {
        if defaults.bool(forKey: rateDoneKey) { return false }
        let wins = defaults.integer(forKey: winsForRateKey) + 1
        defaults.set(wins, forKey: winsForRateKey)
        return wins == 3 || wins == 8
    }

    func markRatePromptDone() {
        defaults.set(true, forKey: rateDoneKey)
    }

    func loadAchievements() -> [LocalAchievement] {
        let stored = decode([LocalAchievement].self, key: achievementsKey) ?? []
        let byId = Dictionary(uniqueKeysWithValues: stored.map { ($0.id, $0) })
        return AchievementCatalog.fresh().map { fresh in
            byId[fresh.id] ?? fresh
        }
    }

    func saveAchievements(_ items: [LocalAchievement]) {
        encode(items, key: achievementsKey)
    }

    func playerId() -> String {
        if let existing = defaults.string(forKey: playerIdKey), !existing.isEmpty {
            return existing
        }
        let id = UUID().uuidString.replacingOccurrences(of: "-", with: "")
        defaults.set(id, forKey: playerIdKey)
        return id
    }

    private func encode<T: Encodable>(_ value: T, key: String) {
        if let data = try? encoder.encode(value) {
            defaults.set(data, forKey: key)
        }
    }

    private func decode<T: Decodable>(_ type: T.Type, key: String) -> T? {
        guard let data = defaults.data(forKey: key) else { return nil }
        return try? decoder.decode(type, from: data)
    }
}
