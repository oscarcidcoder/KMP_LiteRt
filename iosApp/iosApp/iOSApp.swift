import SwiftUI
import SharedAssistant

@main
struct iOSApp: App {
    init() {
        let swiftBridge = LiteRtSwiftBridge()
        IosKoinHelper.shared.start(swiftBridge: swiftBridge, uiModules: [UiModuleKt.uiAssistantModule])
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
