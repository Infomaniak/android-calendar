# AGENTS.md - Infomaniak Calendar (Top Level)

> **Navigation Guide**: This file describes the composite structure. For app-specific norms, see `app/AGENTS.md`. For the
> shared Kotlin Multiplatform calendar library, see the `multiplatform-calendar/` Git submodule (its own repository).

## Overview
Infomaniak Calendar for Android. Pure Jetpack Compose + Navigation 3, Metro DI (no Hilt), multiplatform business logic via the `multiplatform-calendar` KMP submodule. Two flavors: `standard` and `fdroid`.

## Repository Structure

This is a **multi-module Gradle build** with two Git submodules:

```
android-calendar/
├── app/                            # Android Calendar application (see app/AGENTS.md)
│   ├── src/main/java/...           # App source code (Kotlin + Jetpack Compose)
│   ├── src/main/res/               # Android resources
│   ├── src/test/                   # Unit tests (JUnit)
│   └── src/androidTest/            # Instrumented / Compose UI tests
├── CalendarComponents/             # Portable Android UI component library (this repo)
│   ├── Absence/                    # EmojiSegmentedListItem Composable
│   ├── Foundation/                 # Shared models + base Compose components
│   ├── Event/                      # EventItem Composable
│   ├── EventDetail/                # Event detail module (`detail` UI + reusable `form` UI)
│   ├── EventDetailWear/            # Wear OS event detail Composable (read-only)
│   ├── Days/                       # Day Composable (hour grid, timed events, all-day band)
│   ├── Planning/                   # Planning Composable (week/day/event list)
│   ├── PlanningWear/               # Wear OS planning Composable (TransformingLazyColumn)
│   ├── WearProtocol/               # Pure phone↔watch wire DTOs + JSON (no UI, no flavors)
│   ├── Calendar/                   # Calendar Composable (expanded, unexpanded)
│   └── Resources/                  # Centralised string resources (no code)
├── ScrollPicker/                   # Standalone wheel picker component, to be moved to its own repo
├── wear/                           # Wear OS companion app (planning view fed by the phone)
├── Core/                           # Git submodule - Infomaniak shared Android library
│   ├── build-logic/                # Composite build: provides com.infomaniak.core.composite plugin
│   └── gradle/core.versions.toml  # Core version catalog consumed by the root build
├── multiplatform-calendar/         # Git submodule - KMP shared library
│   └── gradle/kmpCalendar.versions.toml   # Version catalog consumed by the root build
├── gradle/
│   ├── libs.versions.toml          # Android app version catalog
│   └── wrapper/                    # Gradle wrapper
├── build.gradle.kts                # Root build script
├── settings.gradle.kts             # Includes :app + :CalendarComponents:* + :ScrollPicker; composite builds for Core and multiplatform-calendar
└── AGENTS.md                       # This file (top-level overview)
```

## Quick Summary

| Component                    | Location                  | AGENTS.md                          | Purpose                                                                   |
|------------------------------|---------------------------|------------------------------------|---------------------------------------------------------------------------|
| **App**                      | `app/`                    | `app/AGENTS.md`                    | Android Calendar app (Jetpack Compose UI, navigation, lifecycle)          |
| **Wear**                     | `wear/`                   | this file (see Wear OS section)    | Wear OS companion app (planning view + event detail, phone-fed)           |
| **CalendarComponents**       | `CalendarComponents/`     | this file (see section below)      | Portable Compose UI component library; intended for future cross-app reuse|
| **Core**                     | `Core/`                   | `Core/AGENTS.md`                   | Git submodule — Infomaniak shared Android library (auth, network, UI, …)  |
| **Multiplatform Calendar**   | `multiplatform-calendar/` | submodule repo (separate)          | Git submodule — Shared KMP business/data logic (models, networking, etc.) |
| **Root**                     | `./`                      | `AGENTS.md`                        | This file - multi-module build overview                                   |

## Build Layout Explained

- **`Core` is a Git submodule** ([Infomaniak/android-core](https://github.com/Infomaniak/android-core)): Provides shared
  Android infrastructure (auth, network, Compose UI primitives, utilities) consumed across all Infomaniak Android apps.
  It is wired into the build in two ways:
    - `pluginManagement { includeBuild("Core/build-logic") }` — exposes the `com.infomaniak.core.composite` settings
      plugin and all `core.plugins.*` Gradle plugin aliases used in module `build.gradle.kts` files.
    - `Core/gradle/core.versions.toml` — exposed as the `core` version catalog.
  Do **not** modify files under `Core/` from this repository; changes belong in the `Infomaniak/android-core` repo.
- **`multiplatform-calendar` is a Git submodule**: It lives in the separate
  [Infomaniak/multiplatform-calendar](https://github.com/Infomaniak/multiplatform-calendar) repository and is consumed here
  through Gradle. Changes inside it are tracked in that repo, not this one.
- **Three version catalogs**:
    - `gradle/libs.versions.toml` — Android app + CalendarComponents dependencies (default `libs` catalog).
    - `multiplatform-calendar/gradle/kmpCalendar.versions.toml` — KMP-side dependencies, exposed in `settings.gradle.kts`
      as the `kmpCalendar` catalog (e.g. `kotlinx-datetime` used by Foundation and Planning).
    - `Core/gradle/core.versions.toml` — Core library dependencies and plugin aliases, exposed as the `core` catalog
      (e.g. `core.plugins.android.library`, `core.compose.bom`, `core.infomaniak.core.avatar`).
- **Project inclusion**: `settings.gradle.kts` includes `:app`, the `:wear` Wear OS app, `:ScrollPicker` and the
  `:CalendarComponents:*` subprojects. The
  `multiplatform-calendar` library comes either from its published artifact (default) or, with
  `useCalendarCoreCompositeBuild=true` (in `local.properties` or as a Gradle property), from the submodule sources:
  `includeBuild("multiplatform-calendar")` then substitutes `com.infomaniak.multiplaform-calendar:CalendarCore` with the
  `:CalendarCore` project. The app switches between `libs.infomaniak.multiplatform.calendar.core` (published, version
  `calendarCore`) and `libs.infomaniak.multiplatform.calendar.core.submodule` accordingly.
- **Gradle properties**: `gradle.properties` holds the project-wide Gradle settings (parallel execution, build cache,
  configuration cache). `org.gradle.tooling.parallel=true` (Gradle 9.4+) makes IDE sync build its models in parallel
  explicitly: unset, it follows `org.gradle.parallel`, a fallback Gradle has deprecated.
- **Impact**: Editing `multiplatform-calendar/` or `Core/` affects every consumer of those libraries — changes belong in
  their own repos and PRs.

## Submodule Workflow

```bash
# Initial clone of this repo
git clone --recurse-submodules <repo-url>

# Or after a plain clone
git submodule update --init --recursive

# Pull latest submodule revision pointed to by this repo
git submodule update --remote multiplatform-calendar
git submodule update --remote Core
```

## CalendarComponents

`CalendarComponents/` is a group of Android library modules that live **in this repository** and are included as regular
Gradle subprojects (not a composite build). They hold all calendar-specific Compose UI that could eventually be
extracted and shared with other Infomaniak apps.

Every UI component must have a Compose `@Preview` in the same file. Cover meaningful states and useful design cases,
such as long labels, large text, or grouped layouts.

### Design intent

For segmented rows with a leading emoji, reuse `EmojiSegmentedListItem` from `:CalendarComponents:Absence` instead of
recreating it by hand. It was designed with UI/UX to handle varying emoji glyph widths and keep emojis aligned with
standard row icons across font scales. Preserve its design-system icon size, bounded font autosizing, and fixed line height.

The group is intentionally **self-contained**: no dependency on `:app`, no DI framework, no KMP types leaking in.
Dates and times are shown in `LocalTimeZone` (provided by the host), never in `TimeZone.currentSystemDefault()` outside previews.
`VisibleDayState` lives in `Foundation`: date jumps request navigation, and the content reports the date it reaches.
It wraps mutable Compose state, so hosts can share the same date with their ViewModels.
`ExpandableCalendar` accepts this state or explicit date/click callbacks; expansion state stays independent.
String resources follow the single-module pattern — all strings consumed by any CalendarComponents module are declared in 
`:CalendarComponents:Resources` so consumers never have to manage per-module string tags.

`QuickAction.contentColor` defaults to the current Material theme's `onSurface`; override it for exceptional actions
such as destructive ones.

`EventUi.Normal` is an **interface**, not a data class: it declares only what the components need to draw an event,
including attendee summary state rather than a full attendee list. The consumer implements it and is free to carry its
own identity alongside — the components never read anything beyond the declared properties, and hand the instance itself
back through their click callbacks. The app uses `OccurrenceEventSummaryUi` for KMP day-slice summaries, carrying only attendee
summary state rather than full attendee details. It carries the KMP `OccurrenceId` without that type appearing in these
modules. The summary's required `hasRoom` distinguishes a booked room from a place, so Event uses the room icon in the planning
and timed day cards, even when its location text is unavailable. Each day slice of an event also carries the whole event's `eventId`, `eventStart` and `eventEnd`, so dragging a
piece moves the whole event (they default to the piece's own bounds for consumers that don't split events). `SimpleEventSummaryUi` is the ready-made implementation for consumers with nothing extra to carry (previews, simple
hosts).

The consequence is that reading consumer-specific data back out of a clicked event requires a cast on the consumer's
side (the app does it once, in the `EventUi.Normal.occurrenceId` extension). Prefer this over making `EventUi.Normal`
generic: a type parameter there would have to be threaded through every type that transports an event (`DayEvents`,
`TimedEvent`, `Planning`, `DayView`, …), and since `Planning` dispatches over the sealed `EventSummaryUi` hierarchy it could
only narrow to `Normal<*>` and would still need an unchecked cast — an unsafe one, this time inside the library.

### Flavors

Most CalendarComponents modules that contain **code** (`Foundation`, `Event`, `Planning`, `Days`, `Month`, `Calendar`,
`EventDetail`) apply the `core.plugins.infomaniak.android.library.flavor.aware` convention plugin instead of the plain
`core.plugins.android.library`. That plugin declares the same `distribution` flavor dimension (`standard` default /
`fdroid`) as the app. It is required because `Foundation` depends on `core.infomaniak.core.avatar`, which is itself
flavor-aware (see `Core/Avatar/build.gradle.kts`) — AGP requires a consumer module to declare matching product flavors
to resolve a flavored dependency's variants, so `Foundation` had to become flavor-aware, and every module that depends on
it (directly or transitively via `api`) had to follow so the variant graph resolves end to end. `:CalendarComponents:Resources`
stays on plain `core.plugins.android.library`: it holds only `res/values*/strings.xml`, has no Kotlin code and no
dependency on `Foundation` or any flavored library, so there is nothing that needs a `standard`/`fdroid` split.
`:CalendarComponents:WearProtocol` also stays on the plain plugin: it is a pure Kotlin/data module (wire DTOs + JSON)
with no UI and no flavored dependency.
When adding a new CalendarComponents module, apply the flavor-aware plugin if it depends (even transitively) on
`Foundation` or another flavored library; keep the plain plugin for modules with no such dependency (like `Resources` and `Absence`).

The `:wear` app module declares the same `distribution` dimension **manually** in its `build.gradle.kts` (there is no
flavor-aware application convention plugin): only its `standard` variant is built and shipped, because the Data Layer
transport requires Google Play Services — an F-Droid watch app would have no data source.

### Modules

| Gradle path                       | Package                                          | Purpose                                                                                                                   |
|-----------------------------------|--------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------|
| `:CalendarComponents:Absence`     | `com.infomaniak.calendar.components.absence`    | `EmojiSegmentedListItem` Composable in the `component` package — renders a segmented row with a leading emoji. |
| `:CalendarComponents:Foundation`  | `com.infomaniak.calendar.components.foundation`  | Shared models (`EventSummaryUi`, `LocationUi` (an event's place or bookable room, shared by the event detail, its form and the location search) with `RoomAvailability`, `YearWeek`, `WeekNumbering`) and base Compose components (`DayCircle`, `DateState`, `LocalTimeZone` (the time zone dates are shown in, the device's unless the host provides another), `CurrentTimeLine` (the current time line with its dot, shared by Day and Planning), the grid lines (`Dimens.GridLineThickness`, `ComponentColors.GridDividerColor`, drawn by `HorizontalGridLine`, `VerticalGridLine` and the `verticalEndDivider` modifier, shared by the calendar grids, plus the `verticalStartDivider` and `horizontalBottomDivider` modifiers closing a grid's outer edges), `QuickActionsMenuPopup`, the stateless long-press menu listing `QuickAction`s (title, icon, color) around its parent, placed like `DropdownMenuPopup`, and `QuickActionsBox`, opening it around its content on the long click it hands that content, the search screens' `SearchLayout` (shared padding and spacing), `SearchBar`, `EmptyState` and `HighlightedText`, the case- and accent-insensitive `SearchableText`, `rememberInitialFocusRequester` to focus a field once on screen entry, `dayContentDescription`, how the mini calendar and Month announce a day, and `FollowSelectedPage`, which keeps a `PagerState` on a selected page and reports the pages the user swipes to, ignoring the selected one and those a jump crosses) used by all other CalendarComponents modules. |
| `:CalendarComponents:Resources`   | `com.infomaniak.calendar.components.resources`   | String-only module: `res/values/strings.xml` (+ translations). No Kotlin code, no Compose. Centralises all CalendarComponents string resources. |
| `:CalendarComponents:Event`       | `com.infomaniak.calendar.components.event`       | `EventItem` Composable — renders a single event row. Its `highlight` package lets a long press on an event card unfold it as an `EventItem` until the finger lifts: the host owns an `EventHighlightState` (`rememberEventHighlightState`), draws `HighlightedEventOverlay` over its pager and wraps it in `releaseHighlightOnSecondPointer`, freezes its pager and scroll while `isHeld`, marks the area the card unfolds across with `Modifier.eventHighlightArea` (an optional `padding` keeps it off part of that area, e.g. an hour gutter), and makes each card `Modifier.highlightable` (hidden while it is the one shown). Given an `onEventDropped`, `rememberEventHighlightState` also lets the held card be dragged: moving the finger first pulls it with a springy bounce, then, past a short distance, it comes loose, folds back to its own size (drawn by the card's `draggedCard`) and follows the finger, while every card of the same event (Foundation's `EventSummaryUi.Normal.eventId`, shared by the pieces of an event spanning several days or weeks) stays as a faded trace. Where the folded card sits under the finger is the card's `DraggedCardPlacement` (by default where it was grabbed; Day and Month put the start of an event spanning several days under the finger, whichever piece is grabbed, Foundation's `eventStart` / `eventEnd` giving its bounds). Once lifted, it is dropped on the `Modifier.eventDropTarget` nearest the finger (of those under it, the smallest, so a band laid over a timeline wins), reported as an `EventDrop`: the event's new start (the day and, for targets that tell it, the time the card's top lands on), and the card glides back to its own place and size, slipping under the overlay's `contentPadding` as its place does. Used by Day and Month. Re-exports Foundation via `api`. |
| `:CalendarComponents:Planning`    | `com.infomaniak.calendar.components.planning`    | `Planning` Composable — a `LazyColumn` over a `PlanningTimeline`, which gives every date a fixed item index (each week: its header, then one item per day). Each day's events come from an `eventsOf(date)` lambda, `null` while that day isn't loaded. On today's row, a `CurrentTimeLine` takes the gap before the ongoing event that started last, otherwise before the next one to start, otherwise after the last event, all-day ones included (none on a day without events), its dot overhanging the gap before the events. Also provides the `stickyDayIndicator` `Modifier` extension. Re-exports Foundation via `api` (its types appear in `Planning`'s public signature); Event and Resources are internal implementation details and stay `implementation`. Week header design is a **placeholder**. |
| `:CalendarComponents:Days`        | `com.infomaniak.calendar.components.days`        | Day view — a day's header, its all-day band, and the scrollable hour grid carrying its timed events, with the current time indicator and pinch-to-zoom over it. Holds `resolveOverlaps`, the pure-Kotlin solver placing concurrent events, ported from the [Eventually](https://github.com/claustrofob/Eventually) SwiftUI layout the iOS calendar uses so both platforms arrange a day identically. `TimedEventsColumn` resolves and places a day's timed events within its own bounds (no knowledge of the hour gutter), so any timeline can position one column per day. The grid is split the same way: `HourLabels` (the gutter's hour labels only) and `HourLines` (a line per hour across the width it is given), both sized by `Modifier.timelineHeight`, so each screen composes the gutter, lines and columns it needs. `CurrentTimeIndicator` likewise draws across its own bounds (its dot on the start edge), and `Modifier.verticalTimelineScroll` gives every timeline the same vertical scroll and room around the grid. `MultiDayPager` assembles these same blocks for several days side by side in a `HorizontalPager`: `visibleDayCount` columns on screen, swiped `daysPerPage` days at a time, pages cut from `dateRange`'s start by `DayPages` (the app's 3-day view swipes 1 day at a time, its week view 7 from a week-aligned range). The hour gutter stays put while every page scrolls vertically on the shared `TimelineState`; the day headers and, below them, the all-day band (`MultiDayAllDayBand`: each day's all-day chips stacked in its column, named and capped at two rows plus a peek like the single day's `AllDayEventsBand`, shown only while a visible day has some) are placed from the pager's own layout info (`PagerAlignedPages`) rather than by a second pager, and the pinch is caught above all pages (`pinchToZoom` on the `Initial` pass). `MultiDayPager` and `DayPager` each own an Event `EventHighlightState` and draw its `HighlightedEventOverlay` over their pager (so a held card can span every day column), its top padding taking in the day headers so the card stays under them; a second finger hands over to the pinch. Each day column is a `timelineDropTarget`, so a dragged card's top snaps to the nearest quarter of an hour. An event spanning several days is dragged as its first day (`firstDayOfEvent`), its start under the finger. The all-day bands live in the `component.allday` package. All-day chips (`AllDayEvent`, shared by `AllDayEventsBand` and `MultiDayAllDayBand`, with their `AllDayLabel` and sizes) are highlightable too, unfolding across the whole view beside the hour gutter like a timed event (its root is an `eventHighlightArea` padded by the gutter, the band being too short), and each day of a band is an untimed drop target. `onEventMoved` on `DayPager` and `MultiDayPager` reports an `EventMove`: `Timed(start)`, the event's new start on an hour grid, or `AllDay(startDate)`, the day it now starts on, on a band, so a drop can turn a timed event into an all-day one and back. Re-exports Foundation via `api`. |
| `:CalendarComponents:EventDetail` | `com.infomaniak.calendar.components.eventdetail` | Event detail module — the `detail` package contains the read-only `EventDetail` Composable, while the `form` package contains the editable `EventForm` shared by event editing and creation (it takes an `EventFormState`, one state per field, saved through `EventFormState.Saver`), and `CustomReminder`, the content of the screen making a custom reminder. Matching fields can opt into shared-element transitions through optional Compose animation scopes and internal element keys, without depending on app navigation or domain identifier types. Re-exports Foundation and `core.infomaniak.core.filetypes` via `api` since both appear in `EventDetailUi`. |
| `:CalendarComponents:TimeZoneSearch` | `com.infomaniak.calendar.components.timezonesearch` | `TimeZoneSearch` Composable — searchable list of ICU's canonical location time zones, each with its localized name, city and country, and UTC offset (formatters in Foundation's `TimeZoneFormatter`). Filters locally; reports the clicked `TimeZone`. Re-exports Foundation and `kotlinx-datetime` via `api`. |
| `:CalendarComponents:LocationSearch` | `com.infomaniak.calendar.components.locationsearch` | `LocationSearch` Composable — the location search bar over one segmented list of Foundation's `LocationUi` it is given, merged and filtered by the caller: places (`LocationUi.Place`, their name above their address) and bookable rooms (`LocationUi.Room`, with their `RoomAvailability` above their name). The search text is highlighted in them (Foundation's `HighlightedText`), except in the typed place leading the results while something is typed. Picking a place or a room reports it through `onLocationClick`. Each room shows Foundation's `RoomDetails` (capacity and floor), also used by the event detail's room. Re-exports Foundation via `api`. |
| `:CalendarComponents:Month` | `com.infomaniak.calendar.components.month` | Month view. Its input is a `MonthUi` per month: the weeks it touches, each carrying its 7 dates and the event segments packed over them (`MonthEventSegmentUi`: start column, span, lane). Packing happens on the data side. `MonthPager(monthRange, selectedDate, monthOf, …)` pages through the months, following the selected date's one like `DayPager` (Foundation's `FollowSelectedPage`) and marking that date as the mini calendar does; a month `monthOf` returns `null` for stays blank until loaded. Each page shows the weekday header over the weeks, which share its height above the bottom content padding (or the width / 7 when wider than tall, then scrolling, that padding below the last week) and show as many event lanes as fit, a "…" in the last one when some are hidden. A long press on an event chip highlights it across the week grid (Event's `highlight` package); dragged with its first day under the finger onto another day cell, `MonthPager`'s `onEventMoved` reports the event's new start date. Re-exports Foundation via `api`. |
| `:CalendarComponents:WearProtocol` | `com.infomaniak.calendar.components.wear` | Pure phone↔watch wire contract (`WearPlanningData`, `WearEventDetail` DTOs + `WearProtocolJson` + `WearSyncProtocol` path constants). No UI, no flavors, no KMP types: the `OccurrenceId` travels as an opaque JSON string that only the phone encodes/decodes. Consumed by both `:app` (standard flavor) and `:wear`. |
| `:CalendarComponents:PlanningWear` | `com.infomaniak.calendar.components.wear.planning` | Wear OS planning view — `PlanningWear` `TransformingLazyColumn` (week headers, `DayHeaderWear`, `EventItemWear` cards with the phone `EventItem` status semantics) consuming the exact same `Map<YearWeek, Map<LocalDate, List<EventSummaryUi>>>` contract as the phone `Planning`. Round-screen scaling via `rememberTransformationSpec` / `transformedHeight`. Re-exports Foundation via `api`. |
| `:CalendarComponents:EventDetailWear` | `com.infomaniak.calendar.components.wear.eventdetail` | Wear OS read-only event detail — `EventDetailWear` scaling column rendering the `WearEventDetail` wire model (status, date/time, calendar, location, description, attendees). Deliberately action-free: the watch is a companion view. `api` dependency on `WearProtocol` (its type appears in the signature). |

### Dependency graph

| Module     | `api` dependency | `implementation` dependencies |
|------------|-------------------|--------------------------------|
| `Absence`  | —                 | —                              |
| `Foundation` | —               | `Resources`                    |
| `Event`    | `Foundation`      | —                              |
| `Planning` | `Foundation`      | `Event`, `Resources`           |
| `Days`     | `Foundation`      | `Event`, `Resources`           |
| `Month`    | `Foundation`      | `Event`, `Resources`           |
| `Calendar` | `Foundation`      | `Resources`                    |
| `TimeZoneSearch` | `Foundation` | `Resources`                |
| `LocationSearch` | `Foundation` | `Resources`                |
| `EventDetailWear` | `WearProtocol` | `Foundation`, `Resources`  |
| `PlanningWear`   | `Foundation`      | `Resources`                    |

`Absence` and `Resources` have no CalendarComponents dependencies; `Foundation` depends on `Resources` only as `implementation`
(for resource ids carried by its models, e.g. `ParticipationStatus.countPluralRes`). `Event` re-exports `Foundation` via `api` since its
public `EventItem` signature exposes `Foundation` types. `Planning`, `Days` and `Month` each declare their own **direct** `api`
dependency on `Foundation` (its types appear in their own public signatures) and depend on `Event` and `Resources` as
`implementation` only (internal implementation details, not part of their own public API surface — not re-exported).
`Planning`, `Days` and `Month` are the top-level entry points for consumers, one per calendar view; each transitively brings
in the stack it needs. `PlanningWear` is the Wear OS counterpart of `Planning` (same input contract); `EventDetailWear`
sits on `WearProtocol` rather than Foundation models, since it renders the wire detail directly.

### What is final vs placeholder

| Component                             | Status                        |
|---------------------------------------|-------------------------------|
| `DayCircle` + `DateState` (Foundation)| ✅ Final UI                   |
| `DayIndicator` (Planning)             | ✅ Final UI                   |
| `EventItem` (Event)                   | ✅ Final UI                   |
| `EventForm` (EventDetail)             | 🚧 Placeholder                |
| Week header in `Planning`             | 🚧 Placeholder — design TBD   |

### External dependencies used

- `core.compose.bom` / `core.compose.*` — Compose BOM and UI primitives (from `core` catalog).
- `core.infomaniak.core.avatar` — flavor-aware avatar rendering, used by `Foundation`; this is the dependency that makes
  `Foundation` (and every module depending on it) require the `core.plugins.infomaniak.android.library.flavor.aware`
  plugin instead of `core.plugins.android.library` (see the "Flavors" section above).
- `core.infomaniak.common` — `KotlinDateUtils` date helpers (`Clock.today()`, `LocalDate.isToday()`, …) (from `core` catalog).
- `kmpCalendar.kotlinx.datetime` — `kotlinx-datetime` types (`LocalDate`, `TimeZone`, …) (Foundation + Planning).
- `libs.compose.material3` — Material 3 Compose (from `libs` catalog).
- `libs.infomaniak.designsystem.theme.calendar` — Infomaniak Design System; spacing comes from `EsdsTheme.spacing`, not
  Core's `Margin`.
- `libs.wear.compose.*` — Wear Compose foundation/material3/navigation (`wearCompose` version) (PlanningWear, EventDetailWear, wear).
- `libs.wear.tooling.preview` — `WearDevices` preview devices (debugImplementation in the wear UI modules).
- `libs.play.services.wearable` — Wear OS Data Layer (`DataClient`/`MessageClient`) (standard app flavor + wear).

### Ownership

All CalendarComponents source lives **in this repository**. Changes to these modules belong in PRs against
`Infomaniak/android-calendar`. Do **not** edit them from a consuming app or the submodule repositories.

## ScrollPicker

`:ScrollPicker` (`ScrollPicker/`, package `com.infomaniak.scrollpicker`) is a wheel picker meant to move to its own
repository later, so it has no dependency on `:app` or CalendarComponents. It uses Compose, Material 3, and the Infomaniak
Design System foundation for its default styling, through the plain `core.plugins.android.library` plugin. Its API
follows Material component conventions: `ScrollPicker(items, state, …)` is generic over its items (numbers, text, …),
hoists its selection in a `ScrollPickerState` (`rememberScrollPickerState`), can loop infinitely, accepts typed input
when `onInput` is given, and is themed through `ScrollPickerColors` / `ScrollPickerDefaults`, whose defaults read
`MaterialTheme`. It scrolls, flings and snaps a `LazyColumn`, three rows high by default and centered in any given height;
tapping the centre row opens a text field where every keystroke that maps to an item updates `selectedIndex` immediately
(so a form submitted mid-typing reads it). Once no longer input can match,
the picker runs its `ImeAction`: `Next`/`Previous` move focus to the neighbouring focusable, which chains pickers (an
hours "9" jumps to minutes); the last picker of a chain should use `Done`. A `FocusRequester` or `focusProperties` in its
`modifier` reaches the input field, so focus can be moved from code. Pickers whose states share a `ScrollPickerGroupState`
(`rememberScrollPickerState(group = …)`) react as one: while any is edited, all only show their selected value.
Closing the keyboard ends the input and brings the wheels back. The selected item follows the wheel's selected row, but
setting `selectedIndex` takes effect at once and the wheel animates there on its own, unless a drag interrupts it;
manual input and snapping/haptics are kept separately from the wheel's rendering. The wheel exposes an adjustable value
and an edit action to accessibility services, following Material's `ScrollField`: a
`contentDescription` naming what the wheel selects, and the selected item read through `itemAccessibilityDescription`
(the label by default); while editing, the text field keeps the same `contentDescription` through non-clearing semantics,
preserving its native text-editing actions. `TimeScrollPicker` describes its wheels with
its own copy of the `unitHours` / `unitMinutes` and `hourAmount` / `minuteAmount` plurals, duplicated from
`:CalendarComponents:Resources` (with their translations) since the module can't depend on it.
`TimeScrollPicker`'s 12-hour wheel holds all 24 hours (labelled 12 to 11 twice), so one
`hourState` serves both clocks and its index is the hour of the day; the AM/PM wheel only mirrors its half.
Like `TextFieldState`, `TimeScrollPickerState` (`rememberTimeScrollPickerState`) is the single source of truth of the
time, seconds included: it holds the wheels' states internally, saves only the time and rebuilds them from it, and
moves them to it when it is set from code or the picker is shown again.
Only times picked on the wheels go through `TimeScrollPicker`'s `onTimeChange` (like a text field's `onValueChange`),
which commits them itself and defaults to setting them directly. `DateAndTimeState.Entry.time` reads this state, and
`DateAndTimeEntry` passes its `onTimePicked` (its `TimeSession`'s `pickTime`), so corrections apply before the commit.
A typed input (`TimeScrollPickerState.isEditing`) is a `TimeSession` of its own, correcting each typed value from the
range before the input, so a prefix's corrections (the `1` of `12`) don't remain.

## Wear OS

The repo ships a standalone Wear OS app (`:wear`) mirroring the phone planning view. It is **phone-fed**: no login, no
network stack, no KMP Core on the watch — all data arrives over the Wear OS Data Layer API (Google Play Services, hence
the `standard` flavor on both sides).

### Architecture

```
:app (standard)                        :wear
WearSyncManager    ── DataItem ──▶     WearDataRepository  → PlanningWear
(observe CalendarManager →             WearPlanningDataExt → Map<YearWeek, …>
 debounce → putDataItem)
WearPhoneListenerService ◀─ Message ─ WearDataRepository → EventDetailScreenWear
(REQUEST_SYNC, GET_EVENT_DETAIL)       (requestDetail on tap)
```

- **DataItem channel** (persistent): compact `WearPlanningData` JSON pushed by the phone on every debounced data change
  and on `REQUEST_SYNC`; Play Services delivers it to the watch even when the phone app is not running. The payload is
  **gzipped raw JSON bytes** (`PutDataRequest.setData`, not a `DataMap`; `WearProtocolJson.decodePlanningBytes` un-gzips
  by magic bytes while still reading the plain JSON of items persisted by older phone builds): the plain JSON outgrew
  the ~100 KB DataItem cap on busy calendars (`DATA_ITEM_TOO_LARGE`). The watch decodes `dataItem.data` directly, and
  `getDataItem` requires an exact `wear://<nodeId>` URI — scan `getDataItems()` by path
  instead. **The `:wear` app must keep the same `applicationId` as the phone** (`com.infomaniak.calendar`): the Data
  Layer only carries items and messages between the *same application id* on both devices.
- **Message channel** (on demand): `GET_EVENT_DETAIL` carrying the opaque `OccurrenceId` JSON → the phone answers with a
  full `WearEventDetail` message (or `EVENT_DETAIL_UNAVAILABLE`).
- **The watch is a read-only companion**: the planning DataItem only contains the events of calendars the phone drawer
  shows, so visibility is managed on the phone alone. A watch-side picker (list + toggles through
  `updateCalendarVisibility`) was built and then removed by product decision — do not rebuild one without asking.
- **Wire contract**: `:CalendarComponents:WearProtocol` is the single source of truth for both sides. `OccurrenceId` is a
  KMP sealed polymorphic type that only the phone encodes/decodes; the watch treats it as an opaque string it echoes back.

### Key files

| Side    | File | Role |
|---------|------|------|
| Phone   | `app/src/standard/.../wear/WearSyncManager.kt` | Push (debounced observation) + pull answering (detail lookup) |
| Phone   | `app/src/standard/.../wear/WearPhoneListenerService.kt` | `WearableListenerService` routing messages to `WearSyncManager` |
| Phone   | `app/src/standard/.../wear/di/WearSyncGraph.kt` | `@ContributesTo(AppScope)` accessors; implements `AppStartupHook` |
| Phone   | `app/src/main/.../di/metroAndroidExtensions/AppStartupHook.kt` | Main-source-set hook so `MainApplication` never references standard-flavor types |
| Watch   | `wear/.../sync/WearDataRepository.kt` | DataClient/MessageClient listeners → `StateFlow`s, detail request lifecycle |
| Watch   | `wear/.../planning/WearPlanningDataExt.kt` | Wire DTOs → the exact `PlanningWear` input contract (empty states included) |
| Watch   | `wear/.../ui/WearApp.kt` | `SwipeDismissableNavHost` planning → detail, repository lifecycle |

### Conventions

- GMS (`play.services.wearable`) must never leak outside `app/src/standard/` and `:wear` — fdroid builds must stay green.
- Wear Compose M3 specifics: `SurfaceTransformation(spec)` is a `TransformingLazyColumnItemScope` extension (build it
  inside items), `Modifier.transformedHeight(scope, spec)` takes the scope as an argument, and
  `CardDefaults.cardColors` is `@Composable`. `MessageClient.sendMessage` has a single `(nodeId, path, data)` signature
  in `play-services-wearable` 20.0.1 — no broadcast overload.
- Wear Compose 1.7 scrolling: `TransformingLazyColumn` does **not** wire the crown/bezel or snap fling by default —
  pass `flingBehavior = TransformingLazyColumnDefaults.snapFlingBehavior(state)` and
  `rotaryScrollableBehavior = RotaryScrollableDefaults.snapBehavior(state)` explicitly. Round-screen edge padding comes
  from `ScreenScaffoldDefaults.contentPadding` (the `TransformingLazyColumnDefaults.edgePadding` API only exists from
  Wear Compose 1.8), plus `transformedHeight` + `SurfaceTransformation` on the `ListHeader` items.
- Wear previews must not reference `androidx.wear.tooling.preview.devices.WearDevices`: the library is
  `debugImplementation`-only, so referencing it breaks the release variants of the wear UI modules. Inline the device id
  string instead (e.g. `private const val SmallRoundDevice = "id:wearos_small_round"`).
- `ScreenScaffold`'s `edgeButton` slot only **reveals the button when the list is scrolled to its end** and hides it
  otherwise (Wear Compose M3 1.7; no `bottomButton` slot exists in 1.7.2) — unusable for an always-available action on a
  long list. For that, place the `EdgeButton` composable yourself (`Modifier.align(Alignment.BottomCenter)`) and extend
  the list's bottom content padding by the button's measured height (standalone EdgeButton ≈ 64.5dp tall on a
  480×480 watch) — its curved shape still fits the round display.
- `DayCircle` (Foundation) reads the *phone* MaterialTheme; the wear modules reimplement their day indicator with wear
  colors instead (`DayHeaderWear`).

## Key Integration Points

- **Two KMP modules**: The submodule contains two Gradle projects; the app depends on `:CalendarCore` only, which
  re-exports `:CalendarKmpDav` via `api`:
    - **`:CalendarKmpDav`** — Rust/UniFFI CalDAV bridge, remote CalDAV models/client, `CaldavClientModule`, and the
      process-wide client configuration (`configureCaldavClient()`, `CaldavClientConfig`).
    - **`:CalendarCore`** — public API module: domain models, Room database, repositories, `AccountManager`,
      `CalendarManager`, Apple `CalendarSDK`.
- **Contacts module**: `:Contacts` is a standalone KMP module (server address book merged with device contacts, ETag
  sync) wired by `:CalendarCore` via `api` + `ContactsModule`; it is exported in the XCFramework. The app provides
  `ContactsSettings` (contacts database path) and gets `contactsManager` through `CalendarCoreGraph`.
  `AccountManager.initAccount(accountId, davCredentials, accessToken)` / `removeAccount` also init / remove the account in
  `ContactsManager` (token kept in RAM only); the app calls `initAccount` at startup (`AccountUtils.initStoredAccounts()`)
  and on login.
- **Account module**: `:Account` holds the identity types shared by `:CalendarCore` and `:Contacts` (`AccountId`,
  `AccessToken`, package `com.infomaniak.multiplatform_core.account.domain.model`); it is exported in the XCFramework.
- **Shared models / business logic**: The app imports from `com.infomaniak.multiplatform_calendar.core.*` (e.g.,
  `com.infomaniak.multiplatform_calendar.core.domain.model.calendar.Color`) and the bridge from
  `com.infomaniak.multiplatform_calendar.data.remote.caldav.*` (e.g., `DavAccount`, `CaldavClientConfig`).
- **DI**: The app uses Metro's `@DependencyGraph` (`AppGraph`) which picks up the `@ContributesTo(AppScope)` modules of
  both KMP modules (`CalendarCoreGraph`, `DatabaseModule`, `CaldavClientModule`). `CalendarCoreGraph` (in
  `:CalendarCore` `commonMain`) defines the shared accessors (`accountManager`, `calendarManager`, `contactsManager`)
  and is automatically merged into `AppGraph` (Android). On Apple, `CalendarSDK` lives in `:CalendarCore` `appleMain`
  and explicitly inherits `CaldavClientModule` while also receiving the contributed bindings.
- **App environment**: `AppGraph` provides the KMP `AppEnvironment`, mapped from Core's `ApiEnvironment.current` (set by
  `NetworkConfiguration.init`) so the whole app targets the same servers. It selects the Infomaniak servers every
  KMP module reaches.
- **Apple artifact**: The public `MultiplatformCalendar.xcframework` is produced by `:CalendarCore`. `:CalendarKmpDav`
  is **not** exported: the public Apple API exposes only `:CalendarCore` types (e.g. credentials are passed as
  `DavCredentials`, mapped to `DavAccount` at the repository boundary). `CalendarSDKProvider.sdk(...)` is the Apple
  entry point.
- **Rust/UniFFI**: The Rust crate lives in `multiplatform-calendar/CalendarKmpDav/rust/caldav_bridge`;
  `CalendarKmpDav/build.gradle.kts` wires Gobley (`dev.gobley.cargo` / `dev.gobley.uniffi`) to compile it and generate
  `uniffi.caldav_bridge.*` bindings.
- **Plugin aliases**: Module `build.gradle.kts` files reference plugins from all three catalogs:
  `libs.plugins.*` (app), `kmpCalendar.plugins.*` (KMP), and `core.plugins.*` (Core build-logic).
- **Phone ↔ watch sync**: The standard flavor pushes a compact planning `DataItem` (JSON via `:CalendarComponents:WearProtocol`)
  and answers watch message requests (`REQUEST_SYNC`, `GET_EVENT_DETAIL`) — see the "Wear OS" section below. The watch
  app (`:wear`) consumes the same data without KMP Core or login.

## Quick Commands

```bash
# Build the Android app (debug)
./gradlew :app:assembleDebug

# Build the Android app (release)
./gradlew :app:assembleRelease

# Run unit tests
./gradlew :app:testDebugUnitTest

# Run instrumented / Compose UI tests (requires a connected device or emulator)
./gradlew :app:connectedDebugAndroidTest

# Build all CalendarComponents modules
./gradlew :CalendarComponents:Planning:assembleDebug

# Build the Wear OS app (debug)
./gradlew :wear:assembleDebug

# Build the Wear OS UI component modules
./gradlew :CalendarComponents:PlanningWear:assembleDebug :CalendarComponents:EventDetailWear:assembleDebug

# Clean
./gradlew clean
```

## Important Rules

1. **Editing submodules**: Do not modify files under `multiplatform-calendar/` or `Core/` from this repository. Open a
   PR in the respective repo (`Infomaniak/multiplatform-calendar` or `Infomaniak/android-core`), then bump the submodule
   pointer here. The `multiplatform-calendar` submodule pointer and the `calendarCore` version in
   `gradle/libs.versions.toml` must always be bumped together in the same PR — this is enforced by the
   [`calendar-core-sync-check.yml`](.github/workflows/calendar-core-sync-check.yml) CI workflow.
2. **CalendarComponents ownership**: All `CalendarComponents/` source lives in **this** repository. Changes go here, not
   in a consuming app or a submodule. The group is designed to be portable — keep it free of `:app` dependencies and DI
   framework references so it can be extracted in the future.
3. **Version alignment**: Since `Core` is always included as a composite build (regardless of
   `useCalendarCoreCompositeBuild`), the root project's own Gradle wrapper and `appCompileSdk` (in root `build.gradle.kts`)
   must stay compatible with `Core`'s AGP version (`Core/gradle/core.versions.toml` → `agp`) and `compileSdk`
   (`Core/build-logic/convention/.../AndroidModuleConfig.kt`), and with `multiplatform-calendar`'s `kmp.compileSdk` /
   `kmp.minSdk` (`multiplatform-calendar/gradle.properties`) and its own Gradle wrapper version. When bumping AGP major
   versions, also check the required minimum Gradle version for that AGP release. AGP 9's built-in Kotlin support means
   `core.plugins.kotlin.android` must not be applied anywhere (see `app/AGENTS.md`).
4. **Compose stability**: The root `build.gradle.kts` hands `stability_config.conf` to every module applying the Compose
   compiler plugin (`:app` and the CalendarComponents alike), so a type listed there (e.g. `kotlin.collections.List`) is
   stable in all of them. Add types to that file rather than configuring `composeCompiler` per module.
5. **Norm separation**:
    - App norms → `app/AGENTS.md`
    - Multi-module / build / submodule / CalendarComponents norms → this file
    - KMP library norms → `multiplatform-calendar` submodule repository
    - Core library norms → `Core` submodule repository (`Core/AGENTS.md`)
6. **When working on**:
    - `app/src/...` → read `app/AGENTS.md`
    - `wear/src/...` → read the "Wear OS" section in this file
    - `CalendarComponents/...` → read the CalendarComponents section in this file
    - Build files / submodule pointer → read this file
    - KMP shared code → switch to the `multiplatform-calendar` repository
    - Core shared code → switch to the `Core` (`android-core`) repository
7. **Keep AGENTS.md up to date**: For every change to the architecture, build layout, module structure, conventions,
   commands, or anything else that should be reflected in AGENTS.md, you **must** update the relevant AGENTS.md file
   (this one for cross-cutting/build/submodule changes, `app/AGENTS.md` for app-specific changes) as part of the same
   change. If a change is worth notifying agents about, it belongs in AGENTS.md.

## Self-correction

1. **Stale map**: Update this file when new top-level modules, catalogs, or submodules are added.
2. **CalendarComponents growth**: When a new module is added under `CalendarComponents/`, add it to the table and
   dependency graph in the CalendarComponents section, and pick the right plugin per the "Flavors" section (flavor-aware
   if it depends on `Foundation` or another flavored library, plain otherwise). When placeholder UI is finalised, update
   the status table.
3. **New norms**: Add cross-cutting build/submodule conventions here as they appear.
4. **Reference app**: For any change touching `app/`, also consult `app/AGENTS.md`.
