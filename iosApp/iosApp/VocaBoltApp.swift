import SwiftUI
import UIKit
import VocaBoltUi

private struct ComposeHostView: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

@main
struct VocaBoltApp: App {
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
            IosDeepLinkBridge.shared.onFileUrl(path: url.path)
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
