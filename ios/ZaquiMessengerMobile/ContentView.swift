import SwiftUI
import WebKit
import UserNotifications

/// The app UI is bundled inside the app (index.html) and talks to the
/// ZaquiMessenger server. Same UI as the web version, so every device
/// stays in sync on the same account.
struct ContentView: UIViewRepresentable {
    func makeCoordinator() -> Coordinator { Coordinator() }

    func makeUIView(context: Context) -> WKWebView {
        let config = WKWebViewConfiguration()
        config.allowsInlineMediaPlayback = true
        config.mediaTypesRequiringUserActionForPlayback = []
        config.userContentController.add(context.coordinator, name: "zmm")

        let webView = WKWebView(frame: .zero, configuration: config)
        webView.uiDelegate = context.coordinator
        webView.isOpaque = false
        webView.backgroundColor = UIColor(red: 0.027, green: 0.027, blue: 0.059, alpha: 1)
        webView.scrollView.backgroundColor = webView.backgroundColor
        webView.scrollView.isScrollEnabled = false
        webView.scrollView.bounces = false

        if let url = Bundle.main.url(forResource: "index", withExtension: "html") {
            webView.loadFileURL(url, allowingReadAccessTo: url.deletingLastPathComponent())
        }
        return webView
    }

    func updateUIView(_ uiView: WKWebView, context: Context) {}

    final class Coordinator: NSObject, WKUIDelegate, WKScriptMessageHandler {
        // Grant mic/camera to our own bundled UI without extra prompts
        // (iOS still shows its system permission dialog the first time).
        func webView(_ webView: WKWebView,
                     requestMediaCapturePermissionFor origin: WKSecurityOrigin,
                     initiatedByFrame frame: WKFrameInfo,
                     type: WKMediaCaptureType,
                     decisionHandler: @escaping (WKPermissionDecision) -> Void) {
            decisionHandler(.grant)
        }

        func userContentController(_ userContentController: WKUserContentController,
                                   didReceive message: WKScriptMessage) {
            guard let body = message.body as? [String: Any],
                  let type = body["type"] as? String else { return }
            switch type {
            case "notify":
                let title = body["title"] as? String ?? "ZaquiMessenger"
                let text = body["body"] as? String ?? ""
                notify(title: title, body: text)
            case "callStarted":
                ZaquiMessengerMobileApp.configureAudioSession()
                UIApplication.shared.isIdleTimerDisabled = true
            case "callEnded":
                UIApplication.shared.isIdleTimerDisabled = false
            default:
                break
            }
        }

        private func notify(title: String, body: String) {
            // Only banner when the app is not on screen; the UI itself
            // shows the message when it is.
            guard UIApplication.shared.applicationState != .active else { return }
            let content = UNMutableNotificationContent()
            content.title = title
            content.body = body
            content.sound = .default
            let request = UNNotificationRequest(identifier: UUID().uuidString,
                                                content: content, trigger: nil)
            UNUserNotificationCenter.current().add(request)
        }
    }
}
