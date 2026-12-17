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
