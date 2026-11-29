import SwiftUI
import WidgetKit
import AppIntents

struct LibrusSyncWidgetEntry: TimelineEntry {
    let date: Date
    let events: [AgendaEvent]
}

struct LibrusSyncWidgetConfigurationIntent: WidgetConfigurationIntent {
    static var title: LocalizedStringResource = "Konfiguracja widżetu LibrusSync"
    static var description = IntentDescription("Wklej kod z aplikacji LibrusSync, aby widżet pobierał prywatne wydarzenia.")

    @Parameter(title: "Kod widżetu", description: "Wklej kod skopiowany w aplikacji LibrusSync.")
    var accessCode: String

    init() {
        accessCode = ""
    }
}

struct LibrusSyncWidgetProvider: AppIntentTimelineProvider {
    func placeholder(in context: Context) -> LibrusSyncWidgetEntry {
        LibrusSyncWidgetEntry(date: Date(), events: Self.previewEvents)
    }

    func snapshot(for configuration: LibrusSyncWidgetConfigurationIntent, in context: Context) async -> LibrusSyncWidgetEntry {
        if context.isPreview {
            return LibrusSyncWidgetEntry(date: Date(), events: Self.previewEvents)
        }
        let events = await WidgetRemoteStore.loadUpcomingEvents(accessCode: configuration.accessCode)
        return LibrusSyncWidgetEntry(date: Date(), events: events)
    }

    func timeline(for configuration: LibrusSyncWidgetConfigurationIntent, in context: Context) async -> Timeline<LibrusSyncWidgetEntry> {
        let events = await WidgetRemoteStore.loadUpcomingEvents(accessCode: configuration.accessCode)
        let entry = LibrusSyncWidgetEntry(date: Date(), events: events)
        let refresh = Calendar.current.date(byAdding: .minute, value: 15, to: Date()) ?? Date().addingTimeInterval(900)
        return Timeline(entries: [entry], policy: .after(refresh))
    }

    private static var previewEvents: [AgendaEvent] {
        let eventDate = Calendar.current.date(byAdding: .day, value: 2, to: Date()) ?? Date()
        return [
            AgendaEvent(
                uid: "preview",
                title: "Sprawdzian z matematyki",
                startDate: eventDate,
                endDate: eventDate.addingTimeInterval(3600),
                notes: "Kategoria: Sprawdzian"
            )
        ]
    }
}

struct LibrusSyncUpcomingWidgetView: View {
    @Environment(\.widgetFamily) private var family
    let entry: LibrusSyncWidgetEntry

    // Events arrive sorted by start date. Do not skip homework in favor of
    // a later assessment: the widget must show the genuinely next item.
    private var nextEvent: AgendaEvent? {
        entry.events.first
    }

    private var visibleEvents: [AgendaEvent] {
        let limit = family == .systemSmall ? 2 : (family == .systemLarge ? 6 : 3)
        return Array(entry.events.prefix(limit))
    }

    private var hiddenEventsCount: Int {
        max(0, entry.events.count - visibleEvents.count)
    }

    private var daysUntilNextEvent: Int {
        guard let event = nextEvent else { return 0 }
        let calendar = Calendar.current
        let today = calendar.startOfDay(for: Date())
        let eventDay = calendar.startOfDay(for: event.startDate)
        return max(0, calendar.dateComponents([.day], from: today, to: eventDay).day ?? 0)
    }

    var body: some View {
        Group {
            switch family {
            case .accessoryCircular:
                circularLockScreenView
            case .accessoryRectangular:
                rectangularLockScreenView
            case .accessoryInline:
                inlineLockScreenView
            default:
                homeScreenView
            }
        }
        .containerBackground(for: .widget) {
            switch family {
            case .accessoryCircular, .accessoryRectangular, .accessoryInline:
                Color.clear
            default:
                LinearGradient(
                    colors: [Color(red: 0.28, green: 0.22, blue: 0.78), Color(red: 0.58, green: 0.36, blue: 0.94)],
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
            }
        }
    }

    private var homeScreenView: some View {
        VStack(alignment: .leading, spacing: family == .systemSmall ? 6 : 8) {
            HStack(spacing: 5) {
                Image(systemName: "calendar.badge.clock")
                Text("LIBRUSSYNC").tracking(0.8)
                Spacer(minLength: 0)
                Text("\(entry.events.count)")
            }
            .font(.system(size: family == .systemSmall ? 9 : 10, weight: .bold))
            .foregroundStyle(.white.opacity(0.82))
            .lineLimit(1)
            .minimumScaleFactor(0.75)

            if entry.events.isEmpty {
                Spacer(minLength: 0)
                Text("Brak nadchodzących wydarzeń")
                    .font(.headline.weight(.bold))
                    .foregroundStyle(.white)
                    .fixedSize(horizontal: false, vertical: true)
                Text("Otwórz LibrusSync i zsynchronizuj Librusa.")
                    .font(.caption)
                    .foregroundStyle(.white.opacity(0.82))
                    .fixedSize(horizontal: false, vertical: true)
                Spacer(minLength: 0)
            } else {
                Text("NAJBLIŻSZE WYDARZENIA")
                    .font(.system(size: 9, weight: .bold))
                    .foregroundStyle(.white.opacity(0.78))
                    .lineLimit(1)

                VStack(alignment: .leading, spacing: family == .systemSmall ? 5 : 7) {
                    ForEach(Array(visibleEvents.enumerated()), id: \.element.uid) { index, event in
                        eventRow(event)
                        if index < visibleEvents.count - 1 {
                            Rectangle()
                                .fill(Color.white.opacity(0.16))
                                .frame(height: 1)
                        }
                    }
                }

                Spacer(minLength: 0)
                if hiddenEventsCount > 0 {
                    Text("+\(hiddenEventsCount) kolejnych wydarzeń — otwórz aplikację")
                        .font(.system(size: 9, weight: .semibold))
                        .foregroundStyle(.white.opacity(0.78))
                        .lineLimit(1)
                        .minimumScaleFactor(0.75)
                }
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .topLeading)
        .padding(family == .systemSmall ? 12 : 16)
    }

    private func eventRow(_ event: AgendaEvent) -> some View {
        HStack(alignment: .center, spacing: 7) {
            Image(systemName: event.isAssessment ? "graduationcap.fill" : "calendar")
                .font(.system(size: family == .systemSmall ? 13 : 15, weight: .semibold))
                .foregroundStyle(.white.opacity(0.95))
                .frame(width: 18)

            VStack(alignment: .leading, spacing: 2) {
                Text(event.title)
                    .font(.system(size: family == .systemSmall ? 11 : 13, weight: .semibold, design: .rounded))
                    .foregroundStyle(.white)
                    .lineLimit(family == .systemSmall ? 2 : 1)
                    .minimumScaleFactor(0.78)

                HStack(spacing: 3) {
                    Text(event.startDate.formatted(.dateTime.locale(Locale(identifier: "pl_PL")).weekday(.abbreviated).day().month(.abbreviated)))
                    Text("·")
                    Text(event.timeLabel)
                }
                .font(.system(size: family == .systemSmall ? 8 : 9, weight: .medium))
                .foregroundStyle(.white.opacity(0.78))
                .lineLimit(1)
                .minimumScaleFactor(0.7)
            }

            Spacer(minLength: 2)

            // WidgetKit updates relative date Text without waiting for a new
            // timeline snapshot, so "Za 7 dni" does not stay stale for days.
            Text(event.startDate, style: .relative)
                .font(.system(size: family == .systemSmall ? 9 : 10, weight: .bold))
                .foregroundStyle(.white)
                .lineLimit(1)
                .minimumScaleFactor(0.7)
                .frame(maxWidth: family == .systemSmall ? 48 : 62, alignment: .trailing)
        }
    }

    private var circularLockScreenView: some View {
        VStack(spacing: 1) {
            Image(systemName: nextEvent?.isAssessment == true ? "pencil.and.list.clipboard" : "calendar")
                .font(.caption2)
            if let event = nextEvent {
                Text("\(daysUntilNextEvent)")
                    .font(.system(size: 23, weight: .bold, design: .rounded))
                    .minimumScaleFactor(0.7)
                Text(daysUntilNextEvent == 1 ? "dzień" : "dni")
                    .font(.system(size: 9, weight: .semibold))
            } else {
                Text("—").font(.headline)
                Text("brak").font(.system(size: 9, weight: .semibold))
            }
        }
        .widgetAccentable()
    }

    private var rectangularLockScreenView: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(nextEvent?.isAssessment == true ? "NAJBLIŻSZY SPRAWDZIAN" : "LIBRUSSYNC")
                .font(.caption2.weight(.bold))
                .foregroundStyle(.secondary)
            if let event = nextEvent {
                Text(event.title)
                    .font(.headline.weight(.semibold))
                    .lineLimit(1)
                HStack(spacing: 4) {
                    Text(event.countdownLabel)
                    Text("·")
                    Text(event.startDate.formatted(.dateTime.locale(Locale(identifier: "pl_PL")).day().month(.abbreviated)))
                }
                .font(.caption2)
            } else {
                Text("Brak nadchodzących wydarzeń")
                    .font(.headline)
                    .lineLimit(1)
            }
        }
    }

    @ViewBuilder
    private var inlineLockScreenView: some View {
        if let event = nextEvent {
            let category = event.isAssessment ? "Sprawdzian" : "Wydarzenie"
            Text("\(category): \(event.title) — \(event.countdownLabel)")
        } else {
            Text("LibrusSync: brak nadchodzących wydarzeń")
        }
    }
}

struct LibrusSyncUpcomingWidget: Widget {
    let kind = "LibrusSyncUpcomingWidget"

    var body: some WidgetConfiguration {
        AppIntentConfiguration(kind: kind, intent: LibrusSyncWidgetConfigurationIntent.self, provider: LibrusSyncWidgetProvider()) { entry in
            LibrusSyncUpcomingWidgetView(entry: entry)
        }
        .configurationDisplayName("LibrusSync — sprawdziany")
        .description("Najbliższy sprawdzian i odliczanie na ekranie początkowym lub blokady.")
        .supportedFamilies([
            .systemSmall,
            .systemMedium,
            .systemLarge,
            .accessoryCircular,
            .accessoryRectangular,
            .accessoryInline
        ])
    }
}

@main
struct LibrusSyncWidgetBundle: WidgetBundle {
    var body: some Widget {
        LibrusSyncUpcomingWidget()
    }
}
