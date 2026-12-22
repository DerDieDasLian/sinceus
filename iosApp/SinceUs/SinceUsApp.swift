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
        ComposeView(
            onPickBackup: { picking = true },
            onShareFile: { path in BackupFiles.share(path: path) },
            onChooseBackupFolder: { AutoBackupFolder.choose() },
            onStoreAutoBackup: { path in AutoBackupFolder.store(path: path) }
        )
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
    let onChooseBackupFolder: () -> Void
    let onStoreAutoBackup: (String) -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(
            onPickBackup: onPickBackup,
            onShareFile: onShareFile,
            onChooseBackupFolder: onChooseBackupFolder,
            onStoreAutoBackup: onStoreAutoBackup
        )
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
        guard let top = topController() else { return }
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

/** Oberstes Fenster der App, um darüber Auswahl- und Teilen-Fenster zu zeigen */
func topController() -> UIViewController? {
    let scene = UIApplication.shared.connectedScenes.compactMap { $0 as? UIWindowScene }.first
    guard var top = scene?.windows.first(where: { $0.isKeyWindow })?.rootViewController else { return nil }
    while let presented = top.presentedViewController { top = presented }
    return top
}

/**
 * Ordner für die automatische Sicherung: einmal in der Dateien-App wählen (z. B. iCloud Drive
 * oder "Auf meinem iPhone"), die App merkt sich den Zugriff als Lesezeichen. Kotlin schreibt die
 * Sicherung (AutoBackup.ios.kt), hier wird sie abgelegt; die drei neuesten bleiben liegen.
 */
enum AutoBackupFolder {
    // Gleiche Schlüssel wie in AutoBackup.ios.kt
    private static let bookmarkKey = "auto_backup_bookmark"
    private static let nameKey = "auto_backup_name"
    private static let lastKey = "auto_backup_last"
    private static let prefix = "since-us-auto-"
    private static let keep = 3

    /** Das Auswahlfenster hält seinen Delegate nicht selbst fest */
    private static var picker: FolderPicker?

    static func choose() {
        guard let top = topController() else { return }
        let delegate = FolderPicker()
        picker = delegate
        let sheet = UIDocumentPickerViewController(forOpeningContentTypes: [.folder])
        sheet.delegate = delegate
        top.present(sheet, animated: true)
    }

    fileprivate static func picked(_ url: URL) {
        let access = url.startAccessingSecurityScopedResource()
        defer { if access { url.stopAccessingSecurityScopedResource() } }
        guard let bookmark = try? url.bookmarkData() else { return }
        let defaults = UserDefaults.standard
        defaults.set(bookmark, forKey: bookmarkKey)
        defaults.set(url.lastPathComponent, forKey: nameKey)
        defaults.set(0.0, forKey: lastKey)
        MainViewControllerKt.autoBackupFolderChosen()
    }

    /** Legt die fertige Sicherung unter [path] im Ordner ab, löscht die Kopie und räumt auf */
    static func store(path: String) {
        DispatchQueue.global(qos: .utility).async {
            let source = URL(fileURLWithPath: path)
            let ok = copy(source)
            try? FileManager.default.removeItem(at: source)
            DispatchQueue.main.async {
                if ok {
                    UserDefaults.standard.set(Date().timeIntervalSince1970 * 1000, forKey: lastKey)
                }
                MainViewControllerKt.autoBackupStored()
            }
        }
    }

    private static func copy(_ source: URL) -> Bool {
        let defaults = UserDefaults.standard
        guard let bookmark = defaults.data(forKey: bookmarkKey) else { return false }
        var stale = false
        guard let folder = try? URL(resolvingBookmarkData: bookmark, bookmarkDataIsStale: &stale) else { return false }
        let access = folder.startAccessingSecurityScopedResource()
        defer { if access { folder.stopAccessingSecurityScopedResource() } }
        if stale, let fresh = try? folder.bookmarkData() {
            defaults.set(fresh, forKey: bookmarkKey)
        }
        let fm = FileManager.default
        let target = folder.appendingPathComponent(source.lastPathComponent)
        var ok = false
        // Über NSFileCoordinator, damit iCloud Drive und andere Anbieter die Datei sauber übernehmen
        var error: NSError?
        NSFileCoordinator().coordinate(writingItemAt: target, options: .forReplacing, error: &error) { url in
            try? fm.removeItem(at: url)
            ok = (try? fm.copyItem(at: source, to: url)) != nil
        }
        guard ok else { return false }
        // Nur die neuesten automatischen Sicherungen behalten, eigene Dateien bleiben unberührt
        let names = ((try? fm.contentsOfDirectory(atPath: folder.path)) ?? [])
            .filter { $0.hasPrefix(prefix) && $0.hasSuffix(".zip") }
            .sorted(by: >)
        for old in names.dropFirst(keep) {
            try? fm.removeItem(at: folder.appendingPathComponent(old))
        }
        return true
    }
}

final class FolderPicker: NSObject, UIDocumentPickerDelegate {
    func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
        if let url = urls.first { AutoBackupFolder.picked(url) }
    }
}
