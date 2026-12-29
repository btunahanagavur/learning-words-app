import Metal
import SwiftUI
import UIKit
import VocaBoltUi

private struct ComposeHostView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        NSLog("VOCABOLT_MAKE_VC")
        return MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

@main
struct VocaBoltApp: App {
    init() {
        let metalName = MTLCreateSystemDefaultDevice()?.name ?? "NONE"
        NSLog("VOCABOLT_SWIFT_INIT metal=%@", metalName)
    }

    var body: some Scene {
        WindowGroup {
            ComposeHostView()
                .ignoresSafeArea()
                .onOpenURL { url in
                    handleIncomingUrl(url)
                }
        }
    }

    private func handleIncomingUrl(_ url: URL) {
        if url.isFileURL {
            let scoped = url.startAccessingSecurityScopedResource()
            defer {
                if scoped { url.stopAccessingSecurityScopedResource() }
            }
            let maxBytes = 6 * 1024 * 1024
            if let values = try? url.resourceValues(forKeys: [.fileSizeKey]),
               let fileSize = values.fileSize,
               fileSize > maxBytes {
                return
            }
            let safeName = url.lastPathComponent.isEmpty ? "import.vocabolt" : url.lastPathComponent
            let dst = FileManager.default.temporaryDirectory
                .appendingPathComponent("\(UUID().uuidString)_\(safeName)")
            do {
                if FileManager.default.fileExists(atPath: dst.path) {
                    try FileManager.default.removeItem(at: dst)
                }
                try FileManager.default.copyItem(at: url, to: dst)
                IosDeepLinkBridge.shared.onFileUrl(path: dst.path)
            } catch {
                // Keep app safe if file copy fails (e.g. cloud placeholder not downloaded).
            }
            return
        }

        if url.scheme?.lowercased() == "vocabolt",
           url.host?.lowercased() == "lookup",
           let components = URLComponents(url: url, resolvingAgainstBaseURL: false),
           let rawText = components.queryItems?.first(where: { $0.name == "text" })?.value {
            let clean = String(rawText.trimmingCharacters(in: .whitespacesAndNewlines).prefix(500))
            if !clean.isEmpty {
                IosDeepLinkBridge.shared.onLookupUrl(text: clean)
            }
        }
    }
}
