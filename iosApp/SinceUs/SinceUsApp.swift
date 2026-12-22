import SwiftUI
import UniformTypeIdentifiers
import UserNotifications
import SinceUsKit

/*
 * Hülle der iPhone-App. Die Bildschirme kommen aus Kotlin (Ordner ui), hier passiert nur,
 * was Swift besser kann: die Datei aus der Dateien-App wählen und in der App ablegen.
 */
@main
struct SinceUsApp: App {
    @UIApplicationDelegateAdaptor(AppDelegate.self) private var appDelegate

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

/** Zeigt Mitteilungen auch, während die App offen ist (z. B. die Testmitteilung) */
final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {
    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {
        UNUserNotificationCenter.current().delegate = self
        return true
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        completionHandler([.banner, .sound])
    }
}

struct ContentView: View {
    @State private var picking = false
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        ComposeView(onPickBackup: { picking = true }, onShareFile: { path in BackupFiles.share(path: path) })
            .ignoresSafeArea()
            // App-Sperre: In der App-Übersicht nur eine leere Fläche zeigen statt der Inhalte
            .overlay {
                if scenePhase != .active && MainViewControllerKt.appLockOn() {
                    PrivacyCover()
                }
            }
            .onChange(of: scenePhase) { phase in
                switch phase {
                case .active: MainViewControllerKt.appDidReturn()
                case .background: MainViewControllerKt.appDidLeave()
                default: break
                }
            }
            // Auf dem Mac ("Designed for iPad") blendet macOS sonst beim Hinfahren mit der Maus
            // einen Streifen für die iPad-Statusleiste ein; auf dem iPhone bleibt sie wie gewohnt
            .statusBarHidden(ProcessInfo.processInfo.isiOSAppOnMac)
            .persistentSystemOverlays(ProcessInfo.processInfo.isiOSAppOnMac ? .hidden : .automatic)
            .fileImporter(isPresented: $picking, allowedContentTypes: [.zip, .data]) { result in
                if case .success(let url) = result {
                    BackupFiles.importBackup(from: url)
                }
            }
            .onAppear {
                BackupFiles.openSaved()
                // Beim Start ändert sich scenePhase nicht unbedingt, darum hier einmal melden
                MainViewControllerKt.appDidReturn()
            }
    }
}

/** Deckt die App ab, solange sie nicht vorne ist (App-Übersicht, Face-ID-Abfrage) */
struct PrivacyCover: View {
    var body: some View {
        ZStack {
            Color(uiColor: .systemBackground)
            Image(systemName: "lock.fill")
                .font(.system(size: 44))
                .foregroundStyle(.secondary)
        }
        .ignoresSafeArea()
    }
}

/** Zeigt den Kotlin-Bildschirm in SwiftUI */
struct ComposeView: UIViewControllerRepresentable {
    let onPickBackup: () -> Void
    let onShareFile: (String) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(onPickBackup: onPickBackup, onShareFile: onShareFile)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/**
 * Die gewählte Sicherung wird in den Zwischenspeicher kopiert und von Kotlin übernommen;
 * Kotlin löscht die Kopie danach. Eine Sicherung aus der alten Vorschau (backup-*.zip im
 * Dokumente-Ordner) wird beim Start einmal übernommen.
 */
enum BackupFiles {
    private static var documents: URL {
        FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
    }

    /** Übernimmt eine Sicherung aus der alten Vorschau, falls noch eine da ist */
    static func openSaved() {
        let files = (try? FileManager.default.contentsOfDirectory(at: documents, includingPropertiesForKeys: nil)) ?? []
        for file in files where file.lastPathComponent.hasPrefix("backup-") && file.pathExtension == "zip" {
            MainViewControllerKt.importBackup(path: file.path)
        }
    }

    /**
     * Bietet eine fertige Sicherung zum Speichern (z. B. in der Dateien-App) oder Teilen an.
     * Auf dem iPad und dem Mac erscheint das Fenster mittig über der App.
     */
    static func share(path: String) {
        let url = URL(fileURLWithPath: path)
        let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
        guard var top = scene?.windows.first(where: { $0.isKeyWindow })?.rootViewController else { return }
        while let presented = top.presentedViewController { top = presented }
        let sheet = UIActivityViewController(activityItems: [url], applicationActivities: nil)
        if let popover = sheet.popoverPresentationController {
            popover.sourceView = top.view
            popover.sourceRect = CGRect(x: top.view.bounds.midX, y: top.view.bounds.midY, width: 0, height: 0)
            popover.permittedArrowDirections = []
        }
        top.present(sheet, animated: true)
    }

    /** Kopiert die gewählte Datei und übernimmt sie in die App */
    static func importBackup(from url: URL) {
        let access = url.startAccessingSecurityScopedResource()
        defer { if access { url.stopAccessingSecurityScopedResource() } }
        let copy = FileManager.default.temporaryDirectory.appendingPathComponent("import-" + UUID().uuidString + ".zip")
        do {
            try FileManager.default.copyItem(at: url, to: copy)
        } catch {
            MainViewControllerKt.showBackupError()
            return
        }
        MainViewControllerKt.importBackup(path: copy.path)
    }
}
