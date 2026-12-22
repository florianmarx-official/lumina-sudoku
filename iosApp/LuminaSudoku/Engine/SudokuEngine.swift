import Foundation

enum SudokuEngine {
    static func generate(_ difficulty: Difficulty, puzzleNumber: Int = 0) -> SudokuPuzzle {
        let seed = Int64(Date().timeIntervalSince1970 * 1000) + Int64(difficulty.engineId) * 99_991 + Int64(puzzleNumber) * 17
        var rng = KotlinXorWowRandom(seed: seed)
        return generateWithRandom(difficulty, puzzleNumber: puzzleNumber, rng: &rng)
    }

    static func generate(difficulty: Difficulty, puzzleNumber: Int, seed: Int64) -> SudokuPuzzle {
        var rng = KotlinXorWowRandom(seed: seed)
        return generateWithRandom(difficulty, puzzleNumber: puzzleNumber, rng: &rng)
    }

    static func generateDaily(date: Date = Date(), difficulty: Difficulty = .hard, calendar: Calendar = Calendar(identifier: .gregorian)) -> SudokuPuzzle {
        var local = calendar
        local.timeZone = TimeZone.current
        let yearFull = local.component(.year, from: date)
        let month = local.component(.month, from: date)
        let day = local.component(.day, from: date)
        var utc = Calendar(identifier: .gregorian)
        utc.timeZone = TimeZone(secondsFromGMT: 0)!
        let utcDate = utc.date(from: DateComponents(year: yearFull, month: month, day: day)) ?? date
        let epoch = Int64((utcDate.timeIntervalSince1970 / 86_400).rounded(.towardZero))
        let seed = epoch * 9_973 + 123_456_789 + Int64(difficulty.engineId) * 1_000_003
        var rng = KotlinXorWowRandom(seed: seed)
        let dayOfYear = local.ordinality(of: .day, in: .year, for: date) ?? 1
        let year = yearFull % 100
        let puzzleNumber = year * 1000 + dayOfYear + difficulty.engineId * 100_000
        return generateWithRandom(difficulty, puzzleNumber: puzzleNumber, rng: &rng)
    }

    static func countSolutions(_ board: [[Int]], size: Int, blockH: Int, blockW: Int, limit: Int = 2) -> Int {
        var work = board
        return countSolutionsMutable(&work, size: size, blockH: blockH, blockW: blockW, limit: limit)
    }

    static func getConflicts(board: [[Int]], given: [[Bool]], difficulty: Difficulty) -> Set<CellPos> {
        let size = difficulty.boardSize
        var conflicts = Set<CellPos>()
        for r in 0..<size {
            for c in 0..<size {
                let v = board[r][c]
                if v == 0 || given[r][c] { continue }
                if !isValidPlacement(board, row: r, col: c, num: v, size: size, blockH: difficulty.blockRows, blockW: difficulty.blockCols) {
                    conflicts.insert(CellPos(row: r, col: c))
                }
            }
        }
        return conflicts
    }

    // MARK: - Generation

    private static func generateWithRandom(_ difficulty: Difficulty, puzzleNumber: Int, rng: inout KotlinXorWowRandom) -> SudokuPuzzle {
        let size = difficulty.boardSize
        let solved = generateFullSolution(size: size, blockH: difficulty.blockRows, blockW: difficulty.blockCols, rng: &rng)
        let puzzle = removeNumbersKeepingUniqueSolution(
            solved: solved,
            difficulty: difficulty,
            rng: &rng,
            size: size,
            blockH: difficulty.blockRows,
            blockW: difficulty.blockCols
        )
        return SudokuPuzzle(puzzle: puzzle, solution: solved, puzzleNumber: puzzleNumber, difficulty: difficulty)
    }

    private static func generateFullSolution(size: Int, blockH: Int, blockW: Int, rng: inout KotlinXorWowRandom) -> [[Int]] {
        if blockH == blockW && size % blockH == 0 {
            for _ in 0..<8 {
                var board = Array(repeating: Array(repeating: 0, count: size), count: size)
                fillDiagonalBlocks(&board, size: size, blockH: blockH, blockW: blockW, rng: &rng)
                if solveBoardFast(&board, size: size, blockH: blockH, blockW: blockW, rng: &rng) {
                    return board
                }
            }
        }
        for _ in 0..<12 {
            var board = Array(repeating: Array(repeating: 0, count: size), count: size)
            if solveBoardFast(&board, size: size, blockH: blockH, blockW: blockW, rng: &rng) {
                return board
            }
        }
        var board = Array(repeating: Array(repeating: 0, count: size), count: size)
        var fallback = KotlinXorWowRandom(intSeed: 1)
        _ = solveBoardFast(&board, size: size, blockH: blockH, blockW: blockW, rng: &fallback)
        return board
    }

    private static func fillDiagonalBlocks(_ board: inout [[Int]], size: Int, blockH: Int, blockW: Int, rng: inout KotlinXorWowRandom) {
        let step = blockH
        var b = 0
        while b * step < size {
            let nums = Array(1...size).shuffled(using: &rng)
            var idx = 0
            for i in 0..<blockH {
                for j in 0..<blockW {
                    let r = b * blockH + i
                    let c = b * blockW + j
                    if r < size && c < size {
                        board[r][c] = nums[idx]
                        idx += 1
                    }
                }
            }
            b += 1
        }
    }

    @discardableResult
    private static func solveBoardFast(_ board: inout [[Int]], size: Int, blockH: Int, blockW: Int, rng: inout KotlinXorWowRandom) -> Bool {
        var rowMask = Array(repeating: 0, count: size)
        var colMask = Array(repeating: 0, count: size)
        var boxMask = Array(repeating: 0, count: size)
        let boxesPerRow = size / blockW

        func boxIndex(_ r: Int, _ c: Int) -> Int { (r / blockH) * boxesPerRow + (c / blockW) }

        for r in 0..<size {
            for c in 0..<size {
                let v = board[r][c]
                if v != 0 {
                    let bit = 1 << v
                    rowMask[r] |= bit
                    colMask[c] |= bit
                    boxMask[boxIndex(r, c)] |= bit
                }
            }
        }

        func candidates(_ r: Int, _ c: Int) -> Int {
            let used = rowMask[r] | colMask[c] | boxMask[boxIndex(r, c)]
            return ((1 << (size + 1)) - 2) & ~used
        }

        func findBestEmpty() -> (Int, Int)? {
            var bestR = -1
            var bestC = -1
            var bestCount = Int.max
            for r in 0..<size {
                for c in 0..<size where board[r][c] == 0 {
                    let mask = candidates(r, c)
                    let cnt = mask.nonzeroBitCount
                    if cnt == 0 { return (r, c) }
                    if cnt < bestCount {
                        bestCount = cnt
                        bestR = r
                        bestC = c
                        if cnt == 1 { return (bestR, bestC) }
                    }
                }
            }
            return bestR >= 0 ? (bestR, bestC) : nil
        }

        func place(_ r: Int, _ c: Int, _ v: Int) {
            board[r][c] = v
            let bit = 1 << v
            rowMask[r] |= bit
            colMask[c] |= bit
            boxMask[boxIndex(r, c)] |= bit
        }

        func unplace(_ r: Int, _ c: Int, _ v: Int) {
            board[r][c] = 0
            let bit = 1 << v
            rowMask[r] &= ~bit
            colMask[c] &= ~bit
            boxMask[boxIndex(r, c)] &= ~bit
        }

        func dfs() -> Bool {
            guard let cell = findBestEmpty() else { return true }
            let (r, c) = cell
            let mask = candidates(r, c)
            if mask == 0 { return false }
            var nums: [Int] = []
            var m = mask
            while m != 0 {
                nums.append(m.trailingZeroBitCount)
                m &= m - 1
            }
            nums.shuffle(using: &rng)
            for v in nums {
                place(r, c, v)
                if dfs() { return true }
                unplace(r, c, v)
            }
            return false
        }

        return dfs()
    }

    private static func removeNumbersKeepingUniqueSolution(
        solved: [[Int]],
        difficulty: Difficulty,
        rng: inout KotlinXorWowRandom,
        size: Int,
        blockH: Int,
        blockW: Int
    ) -> [[Int]] {
        var puzzle = solved
        let targetClues = rng.nextInt(from: difficulty.minClues, until: difficulty.maxClues + 1)

        if size >= 12 {
            bulkRemoveThenRepair(&puzzle, solved: solved, targetClues: targetClues, minClues: difficulty.minClues, rng: &rng, size: size, blockH: blockH, blockW: blockW)
            return puzzle
        }

        var positions: [(Int, Int)] = []
        for r in 0..<size { for c in 0..<size { positions.append((r, c)) } }
        positions.shuffle(using: &rng)

        var cluesLeft = size * size
        for (row, col) in positions {
            if cluesLeft <= targetClues { break }
            let backup = puzzle[row][col]
            if backup == 0 { continue }
            puzzle[row][col] = 0
            cluesLeft -= 1
            if countSolutions(puzzle, size: size, blockH: blockH, blockW: blockW, limit: 2) != 1 {
                puzzle[row][col] = backup
                cluesLeft += 1
            }
        }

        while cluesLeft < difficulty.minClues {
            var empties: [(Int, Int)] = []
            for r in 0..<size { for c in 0..<size where puzzle[r][c] == 0 { empties.append((r, c)) } }
            if empties.isEmpty { break }
            if let pick = empties.randomElement(using: &rng) {
                puzzle[pick.0][pick.1] = solved[pick.0][pick.1]
                cluesLeft += 1
            }
        }
        return puzzle
    }

    private static func bulkRemoveThenRepair(
        _ puzzle: inout [[Int]],
        solved: [[Int]],
        targetClues: Int,
        minClues: Int,
        rng: inout KotlinXorWowRandom,
        size: Int,
        blockH: Int,
        blockW: Int
    ) {
        var positions: [(Int, Int)] = []
        for r in 0..<size { for c in 0..<size { positions.append((r, c)) } }
        positions.shuffle(using: &rng)

        var cluesLeft = size * size
        for (row, col) in positions {
            if cluesLeft <= targetClues { break }
            if puzzle[row][col] == 0 { continue }
            puzzle[row][col] = 0
            cluesLeft -= 1
        }

        var empties = positions.filter { puzzle[$0.0][$0.1] == 0 }
        empties.shuffle(using: &rng)

        var guardCount = 0
        while guardCount < size * size {
            guardCount += 1
            if countSolutions(puzzle, size: size, blockH: blockH, blockW: blockW, limit: 2) == 1 { break }
            if empties.isEmpty { break }
            let (r, c) = empties.removeLast()
            puzzle[r][c] = solved[r][c]
            cluesLeft += 1
            if cluesLeft >= size * size { break }
        }

        if cluesLeft > minClues && size <= 16 {
            var filled: [(Int, Int)] = []
            for r in 0..<size { for c in 0..<size where puzzle[r][c] != 0 { filled.append((r, c)) } }
            filled.shuffle(using: &rng)
            var tries = 0
            let maxTries = size <= 12 ? filled.count : min(filled.count, 80)
            for (row, col) in filled {
                if cluesLeft <= minClues || tries >= maxTries { break }
                tries += 1
                let backup = puzzle[row][col]
                puzzle[row][col] = 0
                if countSolutions(puzzle, size: size, blockH: blockH, blockW: blockW, limit: 2) == 1 {
                    cluesLeft -= 1
                } else {
                    puzzle[row][col] = backup
                }
            }
        }
    }

    private static func countSolutionsMutable(_ board: inout [[Int]], size: Int, blockH: Int, blockW: Int, limit: Int) -> Int {
        var rowMask = Array(repeating: 0, count: size)
        var colMask = Array(repeating: 0, count: size)
        var boxMask = Array(repeating: 0, count: size)
        let boxesPerRow = size / blockW
        let nodeBudget: Int
        switch size {
        case ...9: nodeBudget = 500_000
        case ...12: nodeBudget = 300_000
        case ...16: nodeBudget = 200_000
        default: nodeBudget = 120_000
        }
        var nodes = 0
        func boxIndex(_ r: Int, _ c: Int) -> Int { (r / blockH) * boxesPerRow + (c / blockW) }

        var work = board
        for r in 0..<size {
            for c in 0..<size {
                let v = work[r][c]
                if v != 0 {
                    let bit = 1 << v
                    if (rowMask[r] & bit) != 0 || (colMask[c] & bit) != 0 || (boxMask[boxIndex(r, c)] & bit) != 0 {
                        return 0
                    }
                    rowMask[r] |= bit
                    colMask[c] |= bit
                    boxMask[boxIndex(r, c)] |= bit
                }
            }
        }

        var count = 0
        let allMask = (1 << (size + 1)) - 2

        func candidates(_ r: Int, _ c: Int) -> Int {
            let used = rowMask[r] | colMask[c] | boxMask[boxIndex(r, c)]
            return allMask & ~used
        }

        func findBestEmpty() -> (Int, Int)? {
            var bestR = -1
            var bestC = -1
            var bestCount = Int.max
            for r in 0..<size {
                for c in 0..<size where work[r][c] == 0 {
                    let mask = candidates(r, c)
                    let cnt = mask.nonzeroBitCount
                    if cnt == 0 { return (r, c) }
                    if cnt < bestCount {
                        bestCount = cnt
                        bestR = r
                        bestC = c
                        if cnt == 1 { return (bestR, bestC) }
                    }
                }
            }
            return bestR >= 0 ? (bestR, bestC) : nil
        }

        func dfs() -> Bool {
            if count >= limit { return true }
            nodes += 1
            if nodes > nodeBudget {
                count = max(count, 2)
                return true
            }
            guard let cell = findBestEmpty() else {
                count += 1
                return count >= limit
            }
            let (r, c) = cell
            var mask = candidates(r, c)
            if mask == 0 { return false }
            while mask != 0 {
                let v = mask.trailingZeroBitCount
                mask &= mask - 1
                let bit = 1 << v
                work[r][c] = v
                rowMask[r] |= bit
                colMask[c] |= bit
                boxMask[boxIndex(r, c)] |= bit
                if dfs() && count >= limit {
                    work[r][c] = 0
                    rowMask[r] &= ~bit
                    colMask[c] &= ~bit
                    boxMask[boxIndex(r, c)] &= ~bit
                    return true
                }
                work[r][c] = 0
                rowMask[r] &= ~bit
                colMask[c] &= ~bit
                boxMask[boxIndex(r, c)] &= ~bit
            }
            return count >= limit
        }

        _ = dfs()
        return count
    }

    private static func isValidPlacement(_ board: [[Int]], row: Int, col: Int, num: Int, size: Int, blockH: Int, blockW: Int) -> Bool {
        if num == 0 { return true }
        for c in 0..<size where c != col && board[row][c] == num { return false }
        for r in 0..<size where r != row && board[r][col] == num { return false }
        let sr = (row / blockH) * blockH
        let sc = (col / blockW) * blockW
        for r in 0..<blockH {
            for c in 0..<blockW {
                let rr = sr + r
                let cc = sc + c
                if (rr != row || cc != col) && board[rr][cc] == num { return false }
            }
        }
        return true
    }
}
