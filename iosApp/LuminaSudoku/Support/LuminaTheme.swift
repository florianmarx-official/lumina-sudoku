import SwiftUI

enum LuminaTheme {
    static let background = Color(hex: 0x0B1120)
    static let surface = Color(hex: 0x111827)
    static let surfaceVariant = Color(hex: 0x1E2937)
    static let onSurface = Color(hex: 0xE2E8F0)
    static let primary = Color(hex: 0x6366F1)
    static let primaryContainer = Color(hex: 0x4F46E5)
    static let secondary = Color(hex: 0x22D3EE)
    static let tertiary = Color(hex: 0x34D399)
    static let cellGiven = Color(hex: 0xE2E8F0)
    static let cellUser = Color(hex: 0xA5B4FC)
    static let cellError = Color(hex: 0xF87171)
    static let highlightPeer = Color(hex: 0x1E3A8A)
    static let selectedCell = Color(hex: 0x4338CA)
    static let success = Color(hex: 0x10B981)
    static let warning = Color(hex: 0xFBBF24)
    static let surfaceContainerHigh = Color(hex: 0x273449)
    static let onSurfaceVariant = Color(hex: 0x94A3B8)
}

extension Color {
    init(hex: UInt32, alpha: Double = 1) {
        self.init(
            .sRGB,
            red: Double((hex >> 16) & 0xFF) / 255,
            green: Double((hex >> 8) & 0xFF) / 255,
            blue: Double(hex & 0xFF) / 255,
            opacity: alpha
        )
    }
}

extension View {
    @ViewBuilder
    func luminaGlass(cornerRadius: CGFloat = 28) -> some View {
        if #available(iOS 26.0, *) {
            self.glassEffect(.regular, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
        } else {
            self.background(.ultraThinMaterial, in: RoundedRectangle(cornerRadius: cornerRadius, style: .continuous))
        }
    }
}
