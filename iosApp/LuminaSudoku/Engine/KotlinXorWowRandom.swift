import Foundation

/// Bit-compatible port of Kotlin's `kotlin.random.Random(seed: Long)` (XorWow).
/// Daily puzzles use the same seeds as Android, so matching this RNG keeps
/// the same calendar-day boards across platforms.
struct KotlinXorWowRandom {
    private var x: Int32
    private var y: Int32
    private var z: Int32
    private var w: Int32
    private var v: Int32
    private var addend: Int32

    init(seed: Int64) {
        let seed1 = Int32(truncatingIfNeeded: seed)
        let seed2 = Int32(truncatingIfNeeded: seed >> 32)
        self.init(seed1: seed1, seed2: seed2)
    }

    /// Matches Kotlin `Random(seed: Int)` → `XorWowRandom(seed, seed.inv())`.
    init(intSeed: Int32) {
        self.init(seed1: intSeed, seed2: ~intSeed)
    }

    init(seed1: Int32, seed2: Int32) {
        x = seed1
        y = seed2
        z = 0
        w = 0
        v = ~seed1
        addend = (seed1 << 10) ^ Int32(bitPattern: UInt32(bitPattern: seed2) >> 4)
        for _ in 0..<64 {
            _ = nextInt()
        }
    }

    mutating func nextInt() -> Int32 {
        var t = x
        t ^= Int32(bitPattern: UInt32(bitPattern: t) >> 2)
        x = y
        y = z
        z = w
        let v0 = v
        w = v0
        t = (t ^ (t << 1)) ^ v0 ^ (v0 << 4)
        v = t
        addend = addend &+ 362_437
        return t &+ addend
    }

    mutating func nextBits(_ bitCount: Int) -> Int32 {
        let value = nextInt()
        let shift = 32 - bitCount
        // Kotlin uses arithmetic shift: (-bitCount) shr 31 → 0 when bitCount==0, else -1.
        let mask: Int32 = bitCount == 0 ? 0 : -1
        return Int32(bitPattern: UInt32(bitPattern: value) >> shift) & mask
    }

    mutating func nextInt(until: Int) -> Int {
        nextInt(from: 0, until: until)
    }

    mutating func nextInt(from: Int, until: Int) -> Int {
        precondition(from < until)
        let n = until - from
        if n > 0 || n == Int(Int32.min) {
            let rnd: Int
            if n & -n == n {
                let bitCount = 31 - Int(Int32(n).leadingZeroBitCount)
                rnd = Int(nextBits(bitCount))
            } else {
                var v: Int
                var bits: Int
                repeat {
                    bits = Int(UInt32(bitPattern: nextInt()) >> 1)
                    v = bits % n
                } while bits - v + (n - 1) < 0
                rnd = v
            }
            return from + rnd
        } else {
            while true {
                let rnd = Int(nextInt())
                if rnd >= from && rnd < until { return rnd }
            }
        }
    }
}

extension Array {
    mutating func shuffle(using rng: inout KotlinXorWowRandom) {
        guard count > 1 else { return }
        for i in stride(from: count - 1, through: 1, by: -1) {
            let j = rng.nextInt(until: i + 1)
            swapAt(i, j)
        }
    }

    func shuffled(using rng: inout KotlinXorWowRandom) -> [Element] {
        var copy = self
        copy.shuffle(using: &rng)
        return copy
    }

    func randomElement(using rng: inout KotlinXorWowRandom) -> Element? {
        guard !isEmpty else { return nil }
        return self[rng.nextInt(until: count)]
    }
}
