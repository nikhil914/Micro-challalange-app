import UIKit
import ComposeApp

/// Root view controller: hosts the shared Compose UI (MainViewController.kt) and owns the
/// system chrome. While a game runs it hides the home indicator and defers the screen-edge
/// gestures, so a fast swipe in a game needs a second swipe to leave the app.
final class GameHostViewController: UIViewController {
    private var immersive = false

    override func viewDidLoad() {
        super.viewDidLoad()
        view.backgroundColor = UIColor(named: "LaunchBackground")

        let compose = MainViewControllerKt.MainViewController()
        addChild(compose)
        compose.view.frame = view.bounds
        compose.view.autoresizingMask = [.flexibleWidth, .flexibleHeight]
        view.addSubview(compose.view)
        compose.didMove(toParent: self)

        IosSystemChrome.shared.listener = { [weak self] on in
            self?.setImmersive(on.boolValue)
        }
    }

    private func setImmersive(_ on: Bool) {
        guard on != immersive else { return }
        immersive = on
        setNeedsUpdateOfHomeIndicatorAutoHidden()
        setNeedsUpdateOfScreenEdgesDeferringSystemGestures()
    }

    override var prefersHomeIndicatorAutoHidden: Bool { immersive }

    override var preferredScreenEdgesDeferringSystemGestures: UIRectEdge { immersive ? .all : [] }

    override var preferredStatusBarStyle: UIStatusBarStyle { .lightContent }

    override var supportedInterfaceOrientations: UIInterfaceOrientationMask { .portrait }
}
