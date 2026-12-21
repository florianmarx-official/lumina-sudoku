import AVFoundation
import UIKit

enum LuminaHaptics {
    static var enabled: Bool {
        get { UserDefaults.standard.object(forKey: "haptics_enabled") as? Bool ?? true }
        set { UserDefaults.standard.set(newValue, forKey: "haptics_enabled") }
    }

    static func light() {
        guard enabled else { return }
        UIImpactFeedbackGenerator(style: .light).impactOccurred()
    }

    static func medium() {
        guard enabled else { return }
        UIImpactFeedbackGenerator(style: .medium).impactOccurred()
    }

    static func success() {
        guard enabled else { return }
        UINotificationFeedbackGenerator().notificationOccurred(.success)
    }
}

enum LuminaSound {
    static var enabled: Bool {
        get { UserDefaults.standard.object(forKey: "sound_enabled") as? Bool ?? true }
        set { UserDefaults.standard.set(newValue, forKey: "sound_enabled") }
    }

    private static var player: AVAudioPlayer?

    static func tap() { play(frequency: 880, duration: 0.04, volume: 0.18) }
    static func place() { play(frequency: 620, duration: 0.06, volume: 0.22) }
    static func win() { play(frequency: 523, duration: 0.18, volume: 0.28) }

    private static func play(frequency: Double, duration: Double, volume: Float) {
        guard enabled else { return }
        do {
            try AVAudioSession.sharedInstance().setCategory(.ambient, options: [.mixWithOthers])
            try AVAudioSession.sharedInstance().setActive(true)
            let data = wav(frequency: frequency, duration: duration)
            player = try AVAudioPlayer(data: data)
            player?.volume = volume
            player?.play()
        } catch {
            // Audio is optional polish.
        }
    }

    private static func wav(frequency: Double, duration: Double) -> Data {
        let sampleRate = 22_050.0
        let count = Int(sampleRate * duration)
        var samples = [Int16](repeating: 0, count: count)
        for i in 0..<count {
            let t = Double(i) / sampleRate
            let envelope = min(1, Double(count - i) / (sampleRate * 0.02))
            let value = sin(2 * Double.pi * frequency * t) * envelope
            samples[i] = Int16(value * 12_000)
        }
        var data = Data()
        func append(_ value: UInt32) {
            var v = value.littleEndian
            data.append(Data(bytes: &v, count: 4))
        }
        func append16(_ value: UInt16) {
            var v = value.littleEndian
            data.append(Data(bytes: &v, count: 2))
        }
        let dataSize = UInt32(samples.count * 2)
        data.append(contentsOf: Array("RIFF".utf8))
        append(36 + dataSize)
        data.append(contentsOf: Array("WAVE".utf8))
        data.append(contentsOf: Array("fmt ".utf8))
        append(16)
        append16(1)
        append16(1)
        append(UInt32(sampleRate))
        append(UInt32(sampleRate * 2))
        append16(2)
        append16(16)
        data.append(contentsOf: Array("data".utf8))
        append(dataSize)
        samples.withUnsafeBytes { data.append(contentsOf: $0) }
        return data
    }
}
