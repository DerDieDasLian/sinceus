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

    func shareCard(photos: [String], lines: [String], names: [String], symbol: String, text: String) {
        let image = ShareCard.render(photos: photos, lines: lines, names: names, symbol: symbol)
        guard let top = topController() else { return }
        let sheet = UIActivityViewController(activityItems: [image, text], applicationActivities: nil)
        if let popover = sheet.popoverPresentationController {
            popover.sourceView = top.view
            popover.sourceRect = CGRect(x: top.view.bounds.midX, y: top.view.bounds.midY, width: 0, height: 0)
            popover.permittedArrowDirections = []
        }
        top.present(sheet, animated: true)
    }

    func savePhotobook(json: String, fileName: String) {
        guard let url = Photobook.write(json: json, fileName: fileName) else { return }
        BackupFiles.share(path: url.path)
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

/**
 * Bild zum Teilen, wie ShareCard.kt auf Android: 1080 x 1350, Foto (oder Weinrot), unten dunkler
 * Verlauf, oben "Since Us" mit Herz, Texte von unten nach oben (Texte aus Share.ios.kt).
 */
enum ShareCard {
    static let width: CGFloat = 1080
    static let height: CGFloat = 1350
    private static let margin: CGFloat = 88
    private static let white = UIColor.white
    private static let soft = UIColor(red: 1, green: 0.89, blue: 0.91, alpha: 0.9)
    private static let pink = UIColor(red: 1, green: 0.56, blue: 0.64, alpha: 1)

    static func render(photos: [String], lines: [String], names: [String], symbol: String) -> UIImage {
        let format = UIGraphicsImageRendererFormat()
        format.scale = 1
        let size = CGSize(width: width, height: height)
        return UIGraphicsImageRenderer(size: size, format: format).image { ctx in
            let cg = ctx.cgContext
            background(photos, in: cg)
            shade(cg)
            brand()
            var y = height - margin
            let maxWidth = width - 2 * margin
            for raw in lines {
                let parts = raw.components(separatedBy: "\t")
                guard parts.count >= 3 else { continue }
                let kind = parts[0]
                let gap = CGFloat(Double(parts[1]) ?? 0)
                let text = parts[2...].joined(separator: "\t")
                switch kind {
                case "small":
                    draw(text, at: y, font: fit(text, sans(38), maxWidth), color: soft)
                case "medium":
                    draw(text, at: y, font: fit(text, sans(46, weight: .medium), maxWidth), color: white)
                case "count":
                    draw(text, at: y, font: fit(text, sans(50, weight: .medium), maxWidth), color: white)
                case "namesSmall":
                    draw(text, at: y, font: fit(text, sans(44, weight: .medium), maxWidth), color: soft)
                case "yearTitle":
                    draw(text, at: y, font: fit(text, serif(120), maxWidth), color: white)
                case "title":
                    let font = serif(104)
                    for line in wrap(text, font: font, maxWidth: maxWidth, maxLines: 3).reversed() {
                        draw(line, at: y, font: font, color: white)
                        y -= font.pointSize * 1.12
                    }
                case "number":
                    let pieces = text.components(separatedBy: "\t")
                    let number = pieces.first ?? ""
                    let unit = pieces.count > 1 ? pieces[1] : ""
                    let numberFont = fit(number, serif(230), maxWidth)
                    draw(number, at: y, font: numberFont, color: white)
                    let unitX = margin + measure(number, numberFont) + 24
                    draw(unit, at: y - 18, x: unitX, font: fit(unit, sans(52), width - margin - unitX), color: soft)
                case "names":
                    namesRow(names, symbol: symbol, at: y, maxWidth: maxWidth)
                case "accent":
                    let rect = CGRect(x: margin, y: y, width: 96, height: 10)
                    pink.setFill()
                    UIBezierPath(roundedRect: rect, cornerRadius: 5).fill()
                default:
                    break
                }
                y -= gap
            }
        }
    }

    // MARK: Hintergrund

    private static func background(_ photos: [String], in cg: CGContext) {
        let images = photos.compactMap { UIImage(contentsOfFile: $0) }
        let full = CGRect(x: 0, y: 0, width: width, height: height)
        if images.isEmpty {
            // Weinrot-Verlauf wie die Liebeskarte
            let colors = [UIColor(red: 0.55, green: 0.16, blue: 0.27, alpha: 1).cgColor,
                          UIColor(red: 0.37, green: 0.08, blue: 0.16, alpha: 1).cgColor,
                          UIColor(red: 0.18, green: 0.03, blue: 0.07, alpha: 1).cgColor]
            if let gradient = CGGradient(colorsSpace: CGColorSpaceCreateDeviceRGB(), colors: colors as CFArray, locations: [0, 0.5, 1]) {
                cg.drawLinearGradient(gradient, start: .zero, end: CGPoint(x: width, y: height), options: [])
            }
            return
        }
        let h2 = height / 2
        let w2 = width / 2
        let cells: [CGRect]
        switch images.count {
        case 1: cells = [full]
        case 2: cells = [CGRect(x: 0, y: 0, width: width, height: h2), CGRect(x: 0, y: h2, width: width, height: h2)]
        case 3: cells = [CGRect(x: 0, y: 0, width: width, height: h2), CGRect(x: 0, y: h2, width: w2, height: h2), CGRect(x: w2, y: h2, width: w2, height: h2)]
        default: cells = [CGRect(x: 0, y: 0, width: w2, height: h2), CGRect(x: w2, y: 0, width: w2, height: h2),
                          CGRect(x: 0, y: h2, width: w2, height: h2), CGRect(x: w2, y: h2, width: w2, height: h2)]
        }
        for (image, cell) in zip(images, cells) {
            cg.saveGState()
            cg.clip(to: cell)
            // Wie "füllen": so groß, dass die Zelle ganz bedeckt ist, Mitte etwas oberhalb (Gesichter)
            let scale = max(cell.width / image.size.width, cell.height / image.size.height)
            let w = image.size.width * scale
            let h = image.size.height * scale
            image.draw(in: CGRect(x: cell.midX - w / 2, y: cell.minY + (cell.height - h) * 0.4, width: w, height: h))
            cg.restoreGState()
        }
    }

    /** Dunkler Verlauf unten ins Weinrot und leicht oben, damit die Schrift auf jedem Foto lesbar ist */
    private static func shade(_ cg: CGContext) {
        let space = CGColorSpaceCreateDeviceRGB()
        let bottom = [UIColor.clear.cgColor,
                      UIColor(red: 0.16, green: 0.03, blue: 0.06, alpha: 0.7).cgColor,
                      UIColor(red: 0.23, green: 0.03, blue: 0.07, alpha: 0.95).cgColor]
        if let g = CGGradient(colorsSpace: space, colors: bottom as CFArray, locations: [0, 0.55, 1]) {
            cg.drawLinearGradient(g, start: CGPoint(x: 0, y: height * 0.3), end: CGPoint(x: 0, y: height), options: [.drawsAfterEndLocation])
        }
        let top = [UIColor.black.withAlphaComponent(0.4).cgColor, UIColor.clear.cgColor]
        if let g = CGGradient(colorsSpace: space, colors: top as CFArray, locations: [0, 1]) {
            cg.drawLinearGradient(g, start: .zero, end: CGPoint(x: 0, y: height * 0.18), options: [])
        }
    }

    /** "Since Us" mit Herz oben links */
    private static func brand() {
        let font = sans(40, weight: .medium)
        draw("Since Us", at: 120, font: font, color: soft)
        heart(symbol: "heart.fill", x: margin + measure("Since Us", font) + 12, baseline: 120, size: 34)
    }

    // MARK: Schrift

    private static func sans(_ size: CGFloat, weight: UIFont.Weight = .regular) -> UIFont {
        UIFont.systemFont(ofSize: size, weight: weight)
    }

    private static func serif(_ size: CGFloat) -> UIFont {
        let base = UIFont.systemFont(ofSize: size, weight: .bold)
        guard let descriptor = base.fontDescriptor.withDesign(.serif) else { return base }
        return UIFont(descriptor: descriptor, size: size)
    }

    private static func measure(_ text: String, _ font: UIFont) -> CGFloat {
        (text as NSString).size(withAttributes: [.font: font]).width
    }

    /** Schrift verkleinern, bis der Text in [maxWidth] passt */
    private static func fit(_ text: String, _ font: UIFont, _ maxWidth: CGFloat) -> UIFont {
        var f = font
        while measure(text, f) > maxWidth && f.pointSize > 20 { f = f.withSize(f.pointSize - 2) }
        return f
    }

    /** Text mit der Grundlinie bei [y] */
    private static func draw(_ text: String, at y: CGFloat, x: CGFloat = margin, font: UIFont, color: UIColor) {
        (text as NSString).draw(at: CGPoint(x: x, y: y - font.ascender), withAttributes: [.font: font, .foregroundColor: color])
    }

    /** Text in höchstens [maxLines] Zeilen umbrechen; was nicht passt, wird mit "…" gekürzt */
    private static func wrap(_ text: String, font: UIFont, maxWidth: CGFloat, maxLines: Int) -> [String] {
        let fits = { (s: String) in measure(s, font) <= maxWidth }
        var lines: [String] = []
        var words = text.split(separator: " ").map(String.init)
        while !words.isEmpty && lines.count < maxLines {
            var line = words.removeFirst()
            while let next = words.first, fits(line + " " + next) {
                line += " " + next
                words.removeFirst()
            }
            if (lines.count == maxLines - 1 && !words.isEmpty) || !fits(line) {
                var cut = ([line] + words).joined(separator: " ")
                while cut.count > 1 && !fits(cut + "…") { cut.removeLast() }
                lines.append(cut.trimmingCharacters(in: .whitespaces) + "…")
                return lines
            }
            lines.append(line)
        }
        return lines
    }

    // MARK: Namen

    /** Namen mit Herz (oder Menschen, Haus) dazwischen, verkleinert, bis alles passt */
    private static func namesRow(_ names: [String], symbol: String, at y: CGFloat, maxWidth: CGFloat) {
        var font = serif(92)
        func total(_ f: UIFont) -> CGFloat {
            names.reduce(0) { $0 + measure($1, f) } + CGFloat(max(names.count - 1, 0)) * (f.pointSize * 0.62 + 2 * f.pointSize * 0.25)
        }
        while total(font) > maxWidth && font.pointSize > 20 { font = font.withSize(font.pointSize - 2) }
        var x = margin
        for (i, name) in names.enumerated() {
            if i > 0 {
                let gap = font.pointSize * 0.25
                let size = font.pointSize * 0.62
                heart(symbol: symbol, x: x + gap, baseline: y, size: size)
                x += size + 2 * gap
            }
            draw(name, at: y, x: x, font: font, color: white)
            x += measure(name, font)
        }
    }

    /** Gezeichnetes Symbol statt Emoji, unten auf der Grundlinie */
    private static func heart(symbol: String, x: CGFloat, baseline: CGFloat, size: CGFloat) {
        let config = UIImage.SymbolConfiguration(pointSize: size, weight: .regular)
        guard let image = UIImage(systemName: symbol, withConfiguration: config)?.withTintColor(pink, renderingMode: .alwaysOriginal) else { return }
        let scale = size / max(image.size.width, 1)
        let h = image.size.height * scale
        image.draw(in: CGRect(x: x, y: baseline - h - size * 0.05, width: size, height: h))
    }
}

/**
 * Fotobuch als PDF, wie Photobook.kt auf Android: A5, Titelblatt mit der Teilen-Karte, dann eine
 * Seite pro Moment. Die Texte kommen fertig aus Share.ios.kt.
 */
enum Photobook {
    struct Book: Decodable {
        struct Cover: Decodable {
            let photos: [String]
            let lines: [String]
            let names: [String]
            let symbol: String
        }
        struct Page: Decodable {
            let date: String
            let title: String
            let details: [String]
            let note: String
            let photos: [String]
        }
        let cover: Cover
        let title: String
        let range: String
        let made: String
        let pages: [Page]
    }

    // A5 in Punkt
    private static let pageW: CGFloat = 420
    private static let pageH: CGFloat = 595
    private static let margin: CGFloat = 36
    private static var contentW: CGFloat { pageW - 2 * margin }

    private static let ink = UIColor(red: 0.13, green: 0.10, blue: 0.10, alpha: 1)
    private static let softInk = UIColor(red: 0.42, green: 0.35, blue: 0.36, alpha: 1)
    private static let accent = UIColor(red: 0.55, green: 0.12, blue: 0.19, alpha: 1)
    private static let coverBg = UIColor(red: 0.23, green: 0.03, blue: 0.07, alpha: 1)
    private static let coverSoft = UIColor(red: 1, green: 0.89, blue: 0.91, alpha: 0.9)

    /** Schreibt das PDF in den Zwischenspeicher; nil, wenn es nicht geklappt hat */
    static func write(json: String, fileName: String) -> URL? {
        guard let book = try? JSONDecoder().decode(Book.self, from: Data(json.utf8)) else { return nil }
        let url = FileManager.default.temporaryDirectory.appendingPathComponent(fileName)
        let renderer = UIGraphicsPDFRenderer(bounds: CGRect(x: 0, y: 0, width: pageW, height: pageH))
        do {
            try renderer.writePDF(to: url) { ctx in
                ctx.beginPage()
                cover(book)
                for (i, page) in book.pages.enumerated() {
                    ctx.beginPage()
                    momentPage(page, number: i + 2)
                }
            }
        } catch {
            return nil
        }
        return url
    }

    private static func cover(_ book: Book) {
        coverBg.setFill()
        UIRectFill(CGRect(x: 0, y: 0, width: pageW, height: pageH))
        let card = ShareCard.render(photos: book.cover.photos, lines: book.cover.lines, names: book.cover.names, symbol: book.cover.symbol)
        let cardH = pageW * ShareCard.height / ShareCard.width
        card.draw(in: CGRect(x: 0, y: 0, width: pageW, height: cardH))
        var y = cardH + 30
        let titleFont = fit(book.title, serif(22))
        line(book.title, baseline: y, font: titleFont, color: .white)
        y += 18
        line(book.range, baseline: y, font: fit(book.range, UIFont.systemFont(ofSize: 10)), color: coverSoft)
        line(book.made, baseline: pageH - 18, font: UIFont.systemFont(ofSize: 7), color: coverSoft)
    }

    private static func momentPage(_ page: Book.Page, number: Int) {
        UIColor.white.setFill()
        UIRectFill(CGRect(x: 0, y: 0, width: pageW, height: pageH))
        var y = margin
        if let first = page.photos.first {
            let h = contentW * 0.66
            photo(first, CGRect(x: margin, y: y, width: contentW, height: h))
            y += h
            let rest = Array(page.photos.dropFirst().prefix(3))
            if !rest.isEmpty {
                let gap: CGFloat = 8
                let w = (contentW - gap * CGFloat(rest.count - 1)) / CGFloat(rest.count)
                let th = min(w * 0.75, 110)
                y += gap
                for (i, p) in rest.enumerated() {
                    photo(p, CGRect(x: margin + CGFloat(i) * (w + gap), y: y, width: w, height: th))
                }
                y += th
            }
            y += 22
        } else {
            y += 12
        }

        let dateFont = UIFont.systemFont(ofSize: 8.5, weight: .semibold)
        (page.date as NSString).draw(
            at: CGPoint(x: margin, y: y - dateFont.ascender),
            withAttributes: [.font: dateFont, .foregroundColor: accent, .kern: 8.5 * 0.12]
        )
        y += 8
        y = block(page.title, at: y, font: serif(22), color: ink, maxLines: 3, spacing: 1.1)
        for detail in page.details {
            y += 4
            y = block(detail, at: y, font: UIFont.systemFont(ofSize: 10, weight: .medium), color: softInk, maxLines: 2)
        }
        if !page.note.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
            y += 10
            let font = UIFont.systemFont(ofSize: 11)
            let lineHeight = font.lineHeight * 1.3
            let lines = Int((pageH - 48 - y) / lineHeight)
            if lines > 0 { _ = block(page.note, at: y, font: font, color: ink, maxLines: lines, spacing: 1.3) }
        }

        // Fußzeile mit Seitenzahl
        let footer = UIFont.systemFont(ofSize: 7.5)
        line("Since Us", baseline: pageH - 22, font: footer, color: softInk)
        let n = String(number)
        let nw = (n as NSString).size(withAttributes: [.font: footer]).width
        line(n, baseline: pageH - 22, x: pageW - margin - nw, font: footer, color: softInk)
    }

    /** Foto mittig zugeschnitten mit runden Ecken; fehlt die Datei, bleibt eine helle Fläche */
    private static func photo(_ path: String, _ rect: CGRect) {
        guard let cg = UIGraphicsGetCurrentContext() else { return }
        cg.saveGState()
        UIBezierPath(roundedRect: rect, cornerRadius: 10).addClip()
        if let image = UIImage(contentsOfFile: path) {
            let scale = max(rect.width / image.size.width, rect.height / image.size.height)
            let w = image.size.width * scale
            let h = image.size.height * scale
            // Etwa doppelte Auflösung der Seite reicht zum Drucken und hält die Datei klein
            let target = CGSize(width: rect.width * 2, height: rect.height * 2)
            let small = UIGraphicsImageRenderer(size: target).image { _ in
                image.draw(in: CGRect(x: (target.width - w * 2) / 2, y: (target.height - h * 2) / 2, width: w * 2, height: h * 2))
            }
            small.draw(in: rect)
        } else {
            UIColor(red: 0.99, green: 0.92, blue: 0.92, alpha: 1).setFill()
            UIRectFill(rect)
        }
        cg.restoreGState()
    }

    /** Text über die ganze Breite ab [y], höchstens [maxLines] Zeilen; gibt die Unterkante zurück */
    private static func block(_ text: String, at y: CGFloat, font: UIFont, color: UIColor, maxLines: Int, spacing: CGFloat = 1.15) -> CGFloat {
        let style = NSMutableParagraphStyle()
        style.lineHeightMultiple = spacing
        style.lineBreakMode = .byWordWrapping
        let attrs: [NSAttributedString.Key: Any] = [.font: font, .foregroundColor: color, .paragraphStyle: style]
        let maxH = font.lineHeight * spacing * CGFloat(maxLines) + 1
        let options: NSStringDrawingOptions = [.usesLineFragmentOrigin, .truncatesLastVisibleLine]
        let bounds = (text as NSString).boundingRect(with: CGSize(width: contentW, height: maxH), options: options, attributes: attrs, context: nil)
        let rect = CGRect(x: margin, y: y, width: contentW, height: min(ceil(bounds.height), maxH))
        (text as NSString).draw(with: rect, options: options, attributes: attrs, context: nil)
        return y + rect.height
    }

    private static func line(_ text: String, baseline: CGFloat, x: CGFloat = margin, font: UIFont, color: UIColor) {
        (text as NSString).draw(at: CGPoint(x: x, y: baseline - font.ascender), withAttributes: [.font: font, .foregroundColor: color])
    }

    private static func serif(_ size: CGFloat) -> UIFont {
        let base = UIFont.systemFont(ofSize: size, weight: .bold)
        guard let descriptor = base.fontDescriptor.withDesign(.serif) else { return base }
        return UIFont(descriptor: descriptor, size: size)
    }

    private static func fit(_ text: String, _ font: UIFont) -> UIFont {
        var f = font
        while (text as NSString).size(withAttributes: [.font: f]).width > contentW && f.pointSize > 6 { f = f.withSize(f.pointSize - 0.5) }
        return f
    }
}
