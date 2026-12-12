import SwiftUI
import AVFoundation
import UserNotifications

@main
struct ZaquiMessengerMobileApp: App {
    init() {
        Self.configureAudioSession()
        UNUserNotificationCenter.current().requestAuthorization(options: [.alert, .sound, .badge]) { _, _ in }
    }

    /// Voice-chat audio session, kept active so calls keep working
    /// when the app is in the background (the old web version's mic
    /// died when switching apps — the native shell fixes that).
    static func configureAudioSession() {
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .voiceChat,
                                    options: [.allowBluetooth, .defaultToSpeaker])
            try session.setActive(true)
        } catch {
            print("Audio session error: \(error)")
        }
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
                .ignoresSafeArea()
        }
    }
}
