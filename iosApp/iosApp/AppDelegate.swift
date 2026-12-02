import UIKit
import ComposeApp

/// Routes Home Screen Quick Actions (Info.plist UIApplicationShortcutItems) to the shared app.
final class AppDelegate: NSObject, UIApplicationDelegate {
    func application(
        _ application: UIApplication,
        configurationForConnecting connectingSceneSession: UISceneSession,
        options: UIScene.ConnectionOptions
    ) -> UISceneConfiguration {
        // Cold start from a Quick Action.
        if let item = options.shortcutItem {
            _ = MainViewControllerKt.handleQuickAction(type: item.type)
        }
        let config = UISceneConfiguration(name: nil, sessionRole: connectingSceneSession.role)
        config.delegateClass = SceneDelegate.self
        return config
    }
}

final class SceneDelegate: NSObject, UIWindowSceneDelegate {
    /// Quick Action while the app is already running.
    func windowScene(
        _ windowScene: UIWindowScene,
        performActionFor shortcutItem: UIApplicationShortcutItem,
        completionHandler: @escaping (Bool) -> Void
    ) {
        completionHandler(MainViewControllerKt.handleQuickAction(type: shortcutItem.type))
    }
}
