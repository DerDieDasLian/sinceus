import SwiftUI
import WidgetKit

/*
 * Widgets von Since Us auf dem iPhone. Die App legt die fertigen Texte für die nächsten Tage in den
 * Ordner der App-Gruppe (WidgetSync.ios.kt), hier wird nur der Eintrag für den jeweiligen Tag gezeigt.
 * So rechnet das Widget nichts selbst und zeigt dieselben Zahlen und Texte wie die App.
 */
@main
struct SinceUsWidgets: WidgetBundle {
    var body: some Widget {
        DaysWidget()
        CardWidget()
        CountdownWidget()
        MemoryWidget()
    }
}

/** Gemeinsamer Ordner von App und Widgets, gleicher Name wie in SinceUsApp.swift */
enum WidgetFiles {
    static let group = "group.app.sinceus.ios"

    static var folder: URL? {
        FileManager.default.containerURL(forSecurityApplicationGroupIdentifier: group)?
            .appendingPathComponent("widgets", isDirectory: true)
    }
}

/** Was die App für die Widgets abgelegt hat */
struct Snapshot: Decodable {
    struct Day: Decodable {
        let date: String
        let count: String
        let label: String
        let next: String?
        let progress: Double?
        let countdownTitle: String?
        let countdownNumber: String?
        let countdownLabel: String?
        let memoryTitle: String?
        let memoryWhen: String?
        let memoryPhoto: String?
    }

    let start: String
    let kind: String
    let names: [String]
    let texts: [String: String]
    let days: [Day]

    static func load() -> Snapshot? {
        guard let url = WidgetFiles.folder?.appendingPathComponent("snapshot.json"),
              let data = try? Data(contentsOf: url) else { return nil }
        return try? JSONDecoder().decode(Snapshot.self, from: data)
    }

    /** Eintrag für [date]; nach dem letzten Tag zählt nur noch die Zahl weiter */
    func day(for date: Date) -> Day? {
        let key = Snapshot.key(date)
        if let day = days.first(where: { $0.date == key }) { return day }
        guard let last = days.last, key > last.date, let start = Snapshot.date(start) else { return nil }
        let count = Snapshot.calendar.dateComponents([.day], from: start, to: Snapshot.calendar.startOfDay(for: date)).day ?? 0
        let number = NumberFormatter.localizedString(from: NSNumber(value: max(count, 0)), number: .decimal)
        return Day(
            date: key, count: number, label: last.label, next: nil, progress: nil,
            countdownTitle: nil, countdownNumber: nil, countdownLabel: nil,
            memoryTitle: nil, memoryWhen: nil, memoryPhoto: nil
        )
    }

    /** Herz, Menschen oder Haus, wie auf Android */
    var symbol: String {
        switch kind {
        case "friends": return "person.2.fill"
        case "family": return "house.fill"
        default: return "heart.fill"
        }
    }

    /**
     * Die App rechnet immer im gregorianischen Kalender (Datum wie 2026-12-31). Ist am iPhone ein
     * anderer Kalender eingestellt (z. B. buddhistisch oder japanisch), muss das Widget trotzdem so zählen.
     */
    static let calendar: Calendar = {
        var c = Calendar(identifier: .gregorian)
        c.timeZone = .autoupdatingCurrent
        return c
    }()

    static func key(_ date: Date) -> String {
        let c = calendar.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", c.year ?? 0, c.month ?? 0, c.day ?? 0)
    }

    static func date(_ key: String) -> Date? {
        let parts = key.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return nil }
        return calendar.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2]))
    }

    /** Beispiel für die Widget-Galerie, bevor die App Daten abgelegt hat */
    static var preview: Snapshot {
        Snapshot(
            start: "2025-03-15", kind: "love", names: ["Alex", "Sam"], texts: [:],
            days: [Day(
                date: key(Date()), count: "653", label: String(localized: "preview.label"), next: String(localized: "preview.next"),
                progress: 0.6, countdownTitle: String(localized: "preview.countdown"), countdownNumber: "12",
                countdownLabel: String(localized: "preview.countdownLabel"), memoryTitle: String(localized: "preview.memory"),
                memoryWhen: String(localized: "preview.memoryWhen"), memoryPhoto: nil
            )]
        )
    }
}

struct DayEntry: TimelineEntry {
    let date: Date
    let snapshot: Snapshot?
    let day: Snapshot.Day?
}

/** Ein Eintrag pro Tag, jeweils ab Mitternacht; danach fragt iOS neu */
struct DayProvider: TimelineProvider {
    func placeholder(in context: Context) -> DayEntry {
        let s = Snapshot.preview
        return DayEntry(date: Date(), snapshot: s, day: s.days.first)
    }

    func getSnapshot(in context: Context, completion: @escaping (DayEntry) -> Void) {
        let s = Snapshot.load() ?? (context.isPreview ? Snapshot.preview : nil)
        completion(DayEntry(date: Date(), snapshot: s, day: s?.day(for: Date()) ?? s?.days.first))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<DayEntry>) -> Void) {
        let s = Snapshot.load()
        let calendar = Snapshot.calendar
        let today = calendar.startOfDay(for: Date())
        var entries = [DayEntry(date: Date(), snapshot: s, day: s?.day(for: Date()))]
        for offset in 1...7 {
            guard let date = calendar.date(byAdding: .day, value: offset, to: today) else { continue }
            entries.append(DayEntry(date: date, snapshot: s, day: s?.day(for: date)))
        }
        completion(Timeline(entries: entries, policy: .atEnd))
    }
}

// MARK: - Farben und Hintergrund

/** Weinrot-Verlauf der Liebeskarte, wie widget_card_bg auf Android */
struct CardBackground: View {
    var body: some View {
        ZStack {
            LinearGradient(
                colors: [Color(red: 0.55, green: 0.16, blue: 0.27), Color(red: 0.37, green: 0.08, blue: 0.16), Color(red: 0.18, green: 0.03, blue: 0.07)],
                startPoint: .topLeading, endPoint: .bottomTrailing
            )
            RadialGradient(
                colors: [Color(red: 1, green: 0.70, blue: 0.73).opacity(0.25), .clear],
                center: UnitPoint(x: 0.95, y: 0.05), startRadius: 0, endRadius: 220
            )
        }
    }
}

let soft = Color(red: 1, green: 0.70, blue: 0.73)

/** Weinrot von Since Us, für Symbol und Fortschritt auf hellem Grund */
let brand = Color(red: 0.55, green: 0.16, blue: 0.27)

extension View {
    /** Hintergrund des Widgets; ab iOS 17 verlangt iOS ihn auf diesem Weg */
    @ViewBuilder
    func widgetBackground<B: View>(_ background: B) -> some View {
        if #available(iOSApplicationExtension 17.0, *) {
            containerBackground(for: .widget) { background }
        } else {
            self.padding().background(background)
        }
    }
}

/** Namen mit dem passenden Symbol dazwischen */
struct NamesLine: View {
    let snapshot: Snapshot
    let color: Color

    var body: some View {
        HStack(spacing: 5) {
            ForEach(Array(snapshot.names.enumerated()), id: \.offset) { i, name in
                if i > 0 {
                    Image(systemName: snapshot.symbol).font(.system(size: 10)).foregroundStyle(soft)
                }
                Text(name)
            }
        }
        .font(.system(size: 13, weight: .semibold))
        .foregroundStyle(color)
        .lineLimit(1)
        .minimumScaleFactor(0.6)
    }
}

/** Noch keine Daten: zuerst die App öffnen */
struct EmptyHint: View {
    let color: Color

    var body: some View {
        Text("empty.open")
            .font(.system(size: 13))
            .foregroundStyle(color)
            .multilineTextAlignment(.center)
    }
}

// MARK: - Tage zusammen

struct DaysWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "days", provider: DayProvider()) { entry in
            DaysView(entry: entry)
        }
        .configurationDisplayName("days.name")
        .description("days.description")
        .supportedFamilies([.systemSmall, .accessoryCircular, .accessoryRectangular, .accessoryInline])
    }
}

struct DaysView: View {
    let entry: DayEntry
    @Environment(\.widgetFamily) private var family

    var body: some View {
        content.widgetBackground(Color(uiColor: .systemBackground))
    }

    @ViewBuilder
    private var content: some View {
        if let s = entry.snapshot, let day = entry.day {
            switch family {
            case .accessoryInline:
                Label("\(day.count) \(day.label)", systemImage: s.symbol)
            case .accessoryCircular:
                VStack(spacing: 0) {
                    Image(systemName: s.symbol).font(.system(size: 11))
                    Text(day.count).font(.system(size: 17, weight: .bold)).minimumScaleFactor(0.5).lineLimit(1)
                }
            case .accessoryRectangular:
                VStack(alignment: .leading, spacing: 1) {
                    Label(day.count, systemImage: s.symbol).font(.system(size: 17, weight: .bold))
                    Text(day.label).font(.system(size: 13)).lineLimit(1)
                    if let next = day.next { Text(next).font(.system(size: 11)).foregroundStyle(.secondary).lineLimit(1) }
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            default:
                VStack(spacing: 4) {
                    HStack(spacing: 6) {
                        Image(systemName: s.symbol).font(.system(size: 20)).foregroundStyle(brand)
                        Text(day.count).font(.system(size: 34, weight: .bold)).minimumScaleFactor(0.5).lineLimit(1)
                    }
                    Text(day.label).font(.system(size: 13)).foregroundStyle(.secondary).lineLimit(1)
                    if let next = day.next {
                        ProgressView(value: day.progress ?? 0).frame(width: 90).tint(brand).padding(.top, 6)
                        Text(next).font(.system(size: 11)).foregroundStyle(.secondary).lineLimit(1).minimumScaleFactor(0.7)
                    }
                }
            }
        } else {
            EmptyHint(color: .secondary)
        }
    }
}

// MARK: - Liebeskarte

struct CardWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "card", provider: DayProvider()) { entry in
            CardView(entry: entry)
        }
        .configurationDisplayName("card.name")
        .description("card.description")
        .supportedFamilies([.systemSmall, .systemMedium])
    }
}

struct CardView: View {
    let entry: DayEntry
    @Environment(\.widgetFamily) private var family

    var body: some View {
        Group {
            if let s = entry.snapshot, let day = entry.day {
                VStack(alignment: .leading, spacing: 4) {
                    NamesLine(snapshot: s, color: soft)
                    Spacer(minLength: 4)
                    Text(day.count)
                        .font(.system(size: family == .systemMedium ? 44 : 38, weight: .bold))
                        .foregroundStyle(.white).minimumScaleFactor(0.5).lineLimit(1)
                    Text(day.label).font(.system(size: 13)).foregroundStyle(soft).lineLimit(1)
                    if let next = day.next {
                        ProgressView(value: day.progress ?? 0).tint(.white).frame(maxWidth: 140).padding(.top, 4)
                        Text(next).font(.system(size: 11)).foregroundStyle(soft).lineLimit(1).minimumScaleFactor(0.7)
                    }
                }
                .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                .overlay(alignment: .bottomTrailing) {
                    Image(systemName: s.symbol).font(.system(size: 64)).foregroundStyle(.white.opacity(0.07)).offset(x: 12, y: 12)
                }
            } else {
                EmptyHint(color: soft)
            }
        }
        .widgetBackground(CardBackground())
    }
}

// MARK: - Countdown

struct CountdownWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "countdown", provider: DayProvider()) { entry in
            CountdownView(entry: entry)
        }
        .configurationDisplayName("countdown.name")
        .description("countdown.description")
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular])
    }
}

struct CountdownView: View {
    let entry: DayEntry
    @Environment(\.widgetFamily) private var family

    var body: some View {
        Group {
            if let s = entry.snapshot, let day = entry.day {
                if let title = day.countdownTitle, let number = day.countdownNumber {
                    if family == .accessoryRectangular {
                        VStack(alignment: .leading, spacing: 1) {
                            Text(title).font(.system(size: 13, weight: .semibold)).lineLimit(1)
                            Text(number).font(.system(size: 20, weight: .bold)).lineLimit(1)
                            if let label = day.countdownLabel { Text(label).font(.system(size: 11)).lineLimit(1) }
                        }
                        .frame(maxWidth: .infinity, alignment: .leading)
                    } else {
                        VStack(alignment: .leading, spacing: 4) {
                            Text(title).font(.system(size: 13, weight: .semibold)).foregroundStyle(soft).lineLimit(2)
                            Spacer(minLength: 4)
                            Text(number).font(.system(size: 40, weight: .bold)).foregroundStyle(.white).minimumScaleFactor(0.4).lineLimit(1)
                            if let label = day.countdownLabel {
                                Text(label).font(.system(size: 13)).foregroundStyle(soft).lineLimit(1)
                            }
                        }
                        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                        .overlay(alignment: .bottomTrailing) {
                            Image(systemName: s.symbol).font(.system(size: 64)).foregroundStyle(.white.opacity(0.07)).offset(x: 12, y: 12)
                        }
                    }
                } else {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(s.texts["countdownEmpty"] ?? "").font(.system(size: 15, weight: .semibold)).foregroundStyle(family == .accessoryRectangular ? Color.primary : Color.white)
                        Text(s.texts["countdownEmptyHint"] ?? "").font(.system(size: 12)).foregroundStyle(family == .accessoryRectangular ? Color.secondary : soft)
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                }
            } else {
                EmptyHint(color: soft)
            }
        }
        .widgetBackground(CardBackground())
    }
}

// MARK: - Erinnerung

struct MemoryWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "memory", provider: DayProvider()) { entry in
            MemoryView(entry: entry)
        }
        .configurationDisplayName("memory.name")
        .description("memory.description")
        .supportedFamilies([.systemSmall, .systemMedium, .systemLarge])
    }
}

struct MemoryView: View {
    let entry: DayEntry

    private var photo: UIImage? {
        guard let name = entry.day?.memoryPhoto, let url = WidgetFiles.folder?.appendingPathComponent(name) else { return nil }
        return UIImage(contentsOfFile: url.path)
    }

    var body: some View {
        let image = photo
        Group {
            if let s = entry.snapshot, let day = entry.day {
                if let title = day.memoryTitle {
                    VStack(alignment: .leading, spacing: 2) {
                        Spacer(minLength: 0)
                        Text(title).font(.system(size: 15, weight: .semibold)).foregroundStyle(.white).lineLimit(2)
                        if let ago = day.memoryWhen {
                            Text(ago).font(.system(size: 12)).foregroundStyle(image == nil ? soft : .white.opacity(0.85)).lineLimit(1)
                        }
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                    .shadow(color: image == nil ? .clear : .black.opacity(0.5), radius: 3)
                } else {
                    VStack(alignment: .leading, spacing: 4) {
                        Text(s.texts["memoryEmpty"] ?? "").font(.system(size: 15, weight: .semibold)).foregroundStyle(.white)
                        Text(s.texts["memoryEmptyHint"] ?? "").font(.system(size: 12)).foregroundStyle(soft)
                    }
                    .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
                }
            } else {
                EmptyHint(color: soft)
            }
        }
        .widgetBackground(MemoryBackground(image: image))
    }
}

/** Foto der Erinnerung mit dunklem Verlauf unten, damit der Text lesbar bleibt; ohne Foto die Liebeskarte */
struct MemoryBackground: View {
    let image: UIImage?

    var body: some View {
        if let image {
            ZStack {
                Image(uiImage: image).resizable().scaledToFill()
                LinearGradient(colors: [.clear, .black.opacity(0.6)], startPoint: .center, endPoint: .bottom)
            }
        } else {
            CardBackground()
        }
    }
}
