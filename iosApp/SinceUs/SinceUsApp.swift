import SwiftUI
import UniformTypeIdentifiers
import SinceUsKit

/*
 * Hülle der iPhone-App. Die Bildschirme kommen aus Kotlin (Ordner ui), hier passiert nur,
 * was Swift besser kann: die Datei aus der Dateien-App wählen und in der App ablegen.
 */
@main
struct SinceUsApp: App {
    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

struct ContentView: View {
    @State private var picking = false

    var body: some View {
        ComposeView(onPickBackup: { picking = true })
            .ignoresSafeArea()
            .fileImporter(isPresented: $picking, allowedContentTypes: [.zip, .data]) { result in
                if case .success(let url) = result {
                    BackupFiles.importBackup(from: url)
                }
            }
            .onAppear { BackupFiles.openSaved() }
    }
}

/** Zeigt den Kotlin-Bildschirm in SwiftUI */
struct ComposeView: UIViewControllerRepresentable {
    let onPickBackup: () -> Void

    func makeUIViewController(context: Context) -> UIViewController {
        MainViewControllerKt.MainViewController(onPickBackup: onPickBackup)
    }

    func updateUIViewController(_ uiViewController: UIViewController, context: Context) {}
}

/**
 * Die gewählte Sicherung liegt als Kopie im Dokumente-Ordner der App, damit sie nach einem
 * Neustart wieder da ist. Es bleibt immer nur die zuletzt gültige Sicherung liegen.
 */
enum BackupFiles {
    private static let prefix = "backup-"

    private static var folder: URL {
        FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
    }

    private static func saved() -> [URL] {
        let files = (try? FileManager.default.contentsOfDirectory(
            at: folder, includingPropertiesForKeys: [.contentModificationDateKey])) ?? []
        return files.filter { $0.lastPathComponent.hasPrefix(prefix) && $0.pathExtension == "zip" }
    }

    /** Öffnet beim Start die zuletzt gewählte Sicherung */
    static func openSaved() {
        let newest = saved().max { a, b in
            let da = (try? a.resourceValues(forKeys: [.contentModificationDateKey]).contentModificationDate) ?? .distantPast
            let db = (try? b.resourceValues(forKeys: [.contentModificationDateKey]).contentModificationDate) ?? .distantPast
            return da < db
        }
        if let newest {
            _ = MainViewControllerKt.openBackup(path: newest.path)
        }
    }

    /** Kopiert die gewählte Datei in die App und zeigt sie an; ältere Kopien werden danach gelöscht */
    static func importBackup(from url: URL) {
        let access = url.startAccessingSecurityScopedResource()
        defer { if access { url.stopAccessingSecurityScopedResource() } }
        let copy = folder.appendingPathComponent(prefix + UUID().uuidString + ".zip")
        do {
            try FileManager.default.copyItem(at: url, to: copy)
        } catch {
            MainViewControllerKt.showBackupError()
            return
        }
        if MainViewControllerKt.openBackup(path: copy.path) {
            for old in saved() where old != copy {
                try? FileManager.default.removeItem(at: old)
            }
        } else {
            try? FileManager.default.removeItem(at: copy)
        }
    }
}
