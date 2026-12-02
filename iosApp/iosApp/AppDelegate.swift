import UIKit
import ComposeApp

/// App entry point (UIKit lifecycle, so the root view controller can control the home
/// indicator and edge gestures). Also routes Home Screen Quick Actions
/// (Info.plist UIApplicationShortcutItems) to the shared app.
@main
final class AppDelegate: UIResponder, UIApplicationDelegate {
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

final class SceneDelegate: UIResponder, UIWindowSceneDelegate {
    var window: UIWindow?

    func scene(
        _ scene: UIScene,
        willConnectTo session: UISceneSession,
        options connectionOptions: UIScene.ConnectionOptions
    ) {
        guard let windowScene = scene as? UIWindowScene else { return }
        let window = UIWindow(windowScene: windowScene)
        window.rootViewController = GameHostViewController()
        window.makeKeyAndVisible()
        self.window = window
    }

    /// Quick Action while the app is already running.
    func windowScene(
        _ windowScene: UIWindowScene,
        performActionFor shortcutItem: UIApplicationShortcutItem,
        completionHandler: @escaping (Bool) -> Void
    ) {
        completionHandler(MainViewControllerKt.handleQuickAction(type: shortcutItem.type))
    }
}
