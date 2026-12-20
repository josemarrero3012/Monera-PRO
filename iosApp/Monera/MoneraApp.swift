import SwiftUI
import ComposeApp

@main
struct MoneraApp: App {
    var body: some Scene {
        WindowGroup {
            PantallaCompose().ignoresSafeArea()
        }
    }
}

/// Muestra la interfaz de Kotlin (Compose Multiplatform). Firebase se configura dentro, con GoogleService-Info.plist.
struct PantallaCompose: UIViewControllerRepresentable {
    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController()
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}
