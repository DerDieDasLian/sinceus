import CoreImage
import CryptoKit
import Security
import SwiftUI
import UniformTypeIdentifiers
import UserNotifications
import VisionKit
import WidgetKit
import ImageIO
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
            // Abgleich-Datei (.sinceus) oder Sicherung in einer anderen App angetippt
            .onOpenURL { url in
                guard url.isFileURL else { return }
                BackupFiles.importBackup(from: url)
                // Kopien unter Documents/Inbox legt iOS selbst an, sie werden nicht mehr gebraucht
                if url.path.contains("/Documents/Inbox/") {
                    try? FileManager.default.removeItem(at: url)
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
            onStoreAutoBackup: onStoreAutoBackup,
            services: Services()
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
        let delegate = FolderPicker { url in picked(url) }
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
    private let onPick: (URL) -> Void

    init(onPick: @escaping (URL) -> Void) {
        self.onPick = onPick
    }

    func documentPicker(_ controller: UIDocumentPickerViewController, didPickDocumentsAt urls: [URL]) {
        if let url = urls.first { onPick(url) }
    }
}

/**
 * Was Kotlin für den Abgleich von Swift braucht: AES-256-GCM aus CryptoKit (keine eigene
 * Verschlüsselung), QR-Codes aus Core Image und VisionKit, Schlüsselbund und Teilen.
 * Kamera und Teilen laufen auf dem Hauptthread, Verschlüsselung und Schlüsselbund auf jedem Thread.
 */
@MainActor
final class Services: NSObject, @preconcurrency IosServices {
    nonisolated func aesGcmSeal(key: Data, nonce: Data, aad: Data, plain: Data) -> Data? {
        guard let nonce = try? AES.GCM.Nonce(data: nonce),
              let box = try? AES.GCM.seal(plain, using: SymmetricKey(data: key), nonce: nonce, authenticating: aad)
        else { return nil }
        return box.ciphertext + box.tag
    }

    nonisolated func aesGcmOpen(key: Data, nonce: Data, aad: Data, sealed: Data) -> Data? {
        guard sealed.count >= 16,
              let nonce = try? AES.GCM.Nonce(data: nonce),
              let box = try? AES.GCM.SealedBox(nonce: nonce, ciphertext: sealed.dropLast(16), tag: sealed.suffix(16))
        else { return nil }
        return try? AES.GCM.open(box, using: SymmetricKey(data: key), authenticating: aad)
    }

    /** Ein Bildpunkt pro Feld; Kotlin vergrößert ohne Weichzeichnen */
    nonisolated func qrCode(text: String) -> Data? {
        guard let filter = CIFilter(name: "CIQRCodeGenerator") else { return nil }
        filter.setValue(Data(text.utf8), forKey: "inputMessage")
        filter.setValue("M", forKey: "inputCorrectionLevel")
        guard let image = filter.outputImage, let space = CGColorSpace(name: CGColorSpace.sRGB) else { return nil }
        return CIContext().pngRepresentation(of: image, format: .RGBA8, colorSpace: space)
    }

    func canScanQr() -> Bool {
        DataScannerViewController.isSupported && DataScannerViewController.isAvailable
    }

    func scanQr(prompt: String, onResult: @escaping (String?) -> Void) {
        QrScanner.start(prompt: prompt, onResult: onResult)
    }

    func shareText(text: String) {
        guard let top = topController() else { return }
        let sheet = UIActivityViewController(activityItems: [text], applicationActivities: nil)
        if let popover = sheet.popoverPresentationController {
            popover.sourceView = top.view
            popover.sourceRect = CGRect(x: top.view.bounds.midX, y: top.view.bounds.midY, width: 0, height: 0)
            popover.permittedArrowDirections = []
        }
        top.present(sheet, animated: true)
    }

    nonisolated func loadSecret(name: String) -> Data? {
        var query = Self.query(name)
        query[kSecReturnData as String] = true
        query[kSecMatchLimit as String] = kSecMatchLimitOne
        var result: AnyObject?
        guard SecItemCopyMatching(query as CFDictionary, &result) == errSecSuccess else { return nil }
        return result as? Data
    }

    nonisolated func saveSecret(name: String, value: Data?) {
        SecItemDelete(Self.query(name) as CFDictionary)
        guard let value else { return }
        var query = Self.query(name)
        query[kSecValueData as String] = value
        // Nur auf diesem Gerät; auf einem neuen iPhone wird einfach neu gekoppelt
        query[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        SecItemAdd(query as CFDictionary, nil)
    }

    func chooseSyncFolder() {
        SyncFolder.choose()
    }

    nonisolated func syncFolderName() -> String? {
        SyncFolder.name()
    }

    nonisolated func forgetSyncFolder() {
        SyncFolder.forget()
    }

    nonisolated func syncFolderList() -> [String]? {
        SyncFolder.list()
    }

    nonisolated func syncFolderRead(name: String, target: String) -> Bool {
        SyncFolder.read(name: name, to: URL(fileURLWithPath: target))
    }

    nonisolated func syncFolderWrite(source: String, name: String) -> Bool {
        SyncFolder.write(URL(fileURLWithPath: source), as: name)
    }

    nonisolated func updateWidgets(json: String, photos: [String]) {
        WidgetData.update(json: json, photos: photos)
    }

    nonisolated private static func query(_ name: String) -> [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: "app.sinceus.ios",
            kSecAttrAccount as String: name,
        ]
    }
}

/** Liest einen QR-Code mit der Kamera; Abbrechen oben links */
final class QrScanner: NSObject, DataScannerViewControllerDelegate {
    /** Das Kamerafenster hält seinen Delegate nicht selbst fest */
    private static var current: QrScanner?

    private let onResult: (String?) -> Void
    private weak var scanner: DataScannerViewController?
    private var finished = false

    private init(onResult: @escaping (String?) -> Void) {
        self.onResult = onResult
    }

    static func start(prompt: String, onResult: @escaping (String?) -> Void) {
        guard let top = topController(), DataScannerViewController.isSupported, DataScannerViewController.isAvailable else {
            onResult(nil)
            return
        }
        let me = QrScanner(onResult: onResult)
        current = me
        let scanner = DataScannerViewController(
            recognizedDataTypes: [.barcode(symbologies: [.qr])],
            qualityLevel: .balanced,
            isHighlightingEnabled: true
        )
        scanner.delegate = me
        scanner.navigationItem.title = prompt
        scanner.navigationItem.leftBarButtonItem = UIBarButtonItem(
            systemItem: .cancel,
            primaryAction: UIAction { _ in me.finish(nil) }
        )
        me.scanner = scanner
        let nav = UINavigationController(rootViewController: scanner)
        nav.modalPresentationStyle = .fullScreen
        top.present(nav, animated: true) {
            if (try? scanner.startScanning()) == nil { me.finish(nil) }
        }
    }

    func dataScanner(_ dataScanner: DataScannerViewController, didAdd addedItems: [RecognizedItem], allItems: [RecognizedItem]) {
        for item in addedItems {
            if case .barcode(let code) = item, let text = code.payloadStringValue {
                finish(text)
                return
            }
        }
    }

    func dataScanner(_ dataScanner: DataScannerViewController, becameUnavailableWithError error: DataScannerViewController.ScanningUnavailable) {
        finish(nil)
    }

    private func finish(_ text: String?) {
        guard !finished else { return }
        finished = true
        scanner?.stopScanning()
        scanner?.navigationController?.dismiss(animated: true)
        onResult(text)
        QrScanner.current = nil
    }
}

/**
 * Ordner für den Abgleich (FolderSync.ios.kt): einmal in der Dateien-App wählen, zum Beispiel in
 * iCloud Drive. Die App merkt sich den Zugriff als Lesezeichen und liest und schreibt über
 * NSFileCoordinator, damit iCloud Drive und andere Anbieter die Dateien sauber übernehmen.
 */
enum SyncFolder {
    private static let bookmarkKey = "folder_sync_bookmark"
    private static let nameKey = "folder_sync_name"

    /** Das Auswahlfenster hält seinen Delegate nicht selbst fest */
    private static var picker: FolderPicker?

    @MainActor
    static func choose() {
        guard let top = topController() else { return }
        let delegate = FolderPicker { url in picked(url) }
        picker = delegate
        let sheet = UIDocumentPickerViewController(forOpeningContentTypes: [.folder])
        sheet.delegate = delegate
        top.present(sheet, animated: true)
    }

    private static func picked(_ url: URL) {
        let access = url.startAccessingSecurityScopedResource()
        defer { if access { url.stopAccessingSecurityScopedResource() } }
        guard let bookmark = try? url.bookmarkData() else { return }
        UserDefaults.standard.set(bookmark, forKey: bookmarkKey)
        UserDefaults.standard.set(url.lastPathComponent, forKey: nameKey)
        MainViewControllerKt.syncFolderChosen()
    }

    static func name() -> String? {
        guard UserDefaults.standard.data(forKey: bookmarkKey) != nil else { return nil }
        return UserDefaults.standard.string(forKey: nameKey) ?? ""
    }

    static func forget() {
        UserDefaults.standard.removeObject(forKey: bookmarkKey)
        UserDefaults.standard.removeObject(forKey: nameKey)
    }

    /** Öffnet den Ordner für die Dauer von [body] */
    private static func withFolder<T>(_ body: (URL) -> T?) -> T? {
        let defaults = UserDefaults.standard
        guard let bookmark = defaults.data(forKey: bookmarkKey) else { return nil }
        var stale = false
        guard let folder = try? URL(resolvingBookmarkData: bookmark, bookmarkDataIsStale: &stale) else { return nil }
        let access = folder.startAccessingSecurityScopedResource()
        defer { if access { folder.stopAccessingSecurityScopedResource() } }
        if stale, let fresh = try? folder.bookmarkData() {
            defaults.set(fresh, forKey: bookmarkKey)
        }
        return body(folder)
    }

    /** Dateien als "Name<Tab>Änderungszeit:Größe"; noch nicht geladene iCloud-Dateien werden angestoßen */
    static func list() -> [String]? {
        withFolder { folder -> [String]? in
            var result: [String]?
            var error: NSError?
            NSFileCoordinator().coordinate(readingItemAt: folder, options: [], error: &error) { url in
                let keys: [URLResourceKey] = [.contentModificationDateKey, .fileSizeKey]
                guard let items = try? FileManager.default.contentsOfDirectory(at: url, includingPropertiesForKeys: keys) else { return }
                var lines: [String] = []
                for item in items {
                    let name = item.lastPathComponent
                    // Platzhalter von iCloud Drive (".name.icloud"): herunterladen, beim nächsten Mal lesen
                    if name.hasPrefix("."), name.hasSuffix(".icloud") {
                        try? FileManager.default.startDownloadingUbiquitousItem(at: item)
                        continue
                    }
                    let values = try? item.resourceValues(forKeys: Set(keys))
                    let time = Int64((values?.contentModificationDate?.timeIntervalSince1970 ?? 0) * 1000)
                    let size = values?.fileSize ?? -1
                    lines.append("\(name)\t\(time):\(size)")
                }
                result = lines
            }
            return result
        }
    }

    static func read(name: String, to target: URL) -> Bool {
        withFolder { folder -> Bool in
            let source = folder.appendingPathComponent(name)
            var ok = false
            var error: NSError?
            NSFileCoordinator().coordinate(readingItemAt: source, options: [], error: &error) { url in
                try? FileManager.default.removeItem(at: target)
                ok = (try? FileManager.default.copyItem(at: url, to: target)) != nil
            }
            return ok
        } ?? false
    }

    static func write(_ source: URL, as name: String) -> Bool {
        withFolder { folder -> Bool in
            let target = folder.appendingPathComponent(name)
            var ok = false
            var error: NSError?
            NSFileCoordinator().coordinate(writingItemAt: target, options: .forReplacing, error: &error) { url in
                // Erst löschen statt überschreiben, wie auf Android
                try? FileManager.default.removeItem(at: url)
                ok = (try? FileManager.default.copyItem(at: source, to: url)) != nil
            }
            return ok
        } ?? false
    }
}

/**
 * Daten für die Widgets (iosApp/Widgets): Kotlin liefert die fertigen Texte (WidgetSync.ios.kt),
 * hier landen sie im Ordner der App-Gruppe, die Fotos verkleinert. Danach zeichnet iOS die Widgets neu.
 */
enum WidgetData {
    static let group = "group.app.sinceus.ios"
    private static let queue = DispatchQueue(label: "widgets", qos: .utility)

    static func update(json: String, photos: [String]) {
        queue.async {
            // Ohne App-Gruppe (z. B. unsignierter Build im Simulator) gibt es keinen Ordner
            guard let folder = FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group)?
                .appendingPathComponent("widgets", isDirectory: true) else { return }
            let fm = FileManager.default
            try? fm.createDirectory(at: folder, withIntermediateDirectories: true)
            var keep: Set<String> = ["snapshot.json"]
            for line in photos {
                let parts = line.components(separatedBy: "\t")
                guard parts.count == 2 else { continue }
                let target = folder.appendingPathComponent(parts[1])
                keep.insert(parts[1])
                if fm.fileExists(atPath: target.path) { continue }
                shrink(URL(fileURLWithPath: parts[0]), to: target)
            }
            // Fotos, die kein Widget mehr braucht, wegräumen
            for name in (try? fm.contentsOfDirectory(atPath: folder.path)) ?? [] where !keep.contains(name) {
                try? fm.removeItem(at: folder.appendingPathComponent(name))
            }
            try? Data(json.utf8).write(to: folder.appendingPathComponent("snapshot.json"), options: .atomic)
            WidgetCenter.shared.reloadAllTimelines()
        }
    }

    /** Verkleinert das Foto auf höchstens 720 Pixel (wie WIDGET_PHOTO_PIXELS), Widgets haben wenig Speicher */
    private static func shrink(_ source: URL, to target: URL) {
        guard let image = CGImageSourceCreateWithURL(source as CFURL, nil) else { return }
        let options: [CFString: Any] = [
            kCGImageSourceCreateThumbnailFromImageAlways: true,
            kCGImageSourceCreateThumbnailWithTransform: true,
            kCGImageSourceThumbnailMaxPixelSize: 720,
        ]
        guard let thumb = CGImageSourceCreateThumbnailAtIndex(image, 0, options as CFDictionary),
              let data = UIImage(cgImage: thumb).jpegData(compressionQuality: 0.8) else { return }
        try? data.write(to: target, options: .atomic)
    }
}
