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
│   ├── src/main/kotlin/...          # App source code (Kotlin + Jetpack Compose)
│   ├── src/main/res/               # Android resources
│   ├── src/test/                   # Unit tests (JUnit)
│   └── src/androidTest/            # Instrumented / Compose UI tests
├── CalendarComponents/             # Portable Android UI component library (this repo)
│   ├── Absence/                    # EmojiSegmentedListItem Composable
│   ├── Foundation/                 # Shared models + base Compose components
│   ├── Event/                      # EventItem Composable
│   ├── EventDetail/                # Event detail module (`detail` UI + reusable `form` UI)
│   ├── Days/                       # Day Composable (hour grid, timed events, all-day band)
│   ├── Planning/                   # Planning Composable (week/day/event list)
│   ├── Calendar/                   # Calendar Composable (expanded, unexpanded)
│   └── Resources/                  # Centralised string resources (no code)
├── ScrollPicker/                   # Standalone wheel picker component, to be moved to its own repo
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
- **Project inclusion**: `settings.gradle.kts` includes `:app` plus the `:CalendarComponents:*` subprojects. The
  `multiplatform-calendar` library comes either from its published artifact (default) or, with
  `useCalendarCoreCompositeBuild=true` (in `local.properties` or as a Gradle property), from the submodule sources:
  `includeBuild("multiplatform-calendar")` then substitutes `com.infomaniak.multiplaform-calendar:CalendarCore` with the
  `:CalendarCore` project. The app switches between `libs.infomaniak.multiplatform.calendar.core` (published, version
  `calendarCore`) and `libs.infomaniak.multiplatform.calendar.core.submodule` accordingly.
- **Gradle properties**: `gradle.properties` holds the project-wide Gradle settings (parallel execution, build cache,
  configuration cache). `org.gradle.tooling.parallel=true` (Gradle 9.4+) makes IDE sync build its models in parallel
  explicitly: unset, it follows `org.gradle.parallel`, a fallback Gradle has deprecated.
- **CI Maven Central proxy**: the `.github/actions/setup-maven-proxy` composite action (used by `android.yml` before the
  Gradle steps) copies `maven-central-proxy.init.gradle.kts` to `$GRADLE_USER_HOME/init.d/`
  (`~/.gradle/init.d/` by default) as `infomaniak-maven-central-proxy.init.gradle.kts`, and exports
  `INFOMANIAK_MAVEN_PROXY_ENABLED=true` to `$GITHUB_ENV`. The init script is an opt-in: only when that variable is `true`
  does it redirect every Maven Central repository (settings, buildscript and project ones) to the Infomaniak Maven proxy.
  Local builds are unaffected. Keep the action, the init script and the variable in sync, and use the action in any new
  workflow that resolves dependencies.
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
Its `jumpToNow` (the toolbar's today button on the hour grid views, the widget) also sends the day on its own
`currentTimeCommand`, read only by the hour grid views, so a screen being left can't take it. They pass it to
`TimelineState.requestCenterOn`, and `DayPager` / `MultiDayPager` centre that time once their pager has settled on its page,
clear of the host's overlays and that page's header (the timeline's `contentPadding`).
It wraps mutable Compose state, so hosts can share the same date with their ViewModels.
`ExpandableCalendar` accepts this state or explicit date/click callbacks; expansion state stays independent.
Its optional `visibleDates` draws the days a host's view shows (the 3-day view's days, the week view's whole week) as
a band in the expanded calendar, without dots, the selected day keeping its circle.
String resources follow the single-module pattern — all strings consumed by any CalendarComponents module are declared in 
`:CalendarComponents:Resources` so consumers never have to manage per-module string tags.

In `:CalendarComponents:EventDetail`, an item shown both in the event detail and in the event form lives in a single file at
the root of the `component` package, holding both versions: `X` for the detail and `XEditable` (or `XSwitch` for a toggle)
for the form, sharing their icon and values through private helpers (e.g. `RecurrenceIcon`), with a preview for each.
Both versions must stay visually as similar as possible. Items under `detail/` or `form/` are used by that screen only.

`QuickAction.contentColor` defaults to the current Material theme's `onSurface`; override it for exceptional actions
such as destructive ones.

### Date and time formatting

Formatting is central to a calendar app, so it is kept in one place to give an exhaustive picture of every format the app
shows. Always follow these rules, in CalendarComponents and in `:app` alike:

- **One home**: every function turning dates, times, ranges of them, days of the week, months, time zones, … into text
  lives in Foundation's `com.infomaniak.calendar.components.foundation.utils.timeFormatter` package, in the file matching
  its kind (`DateFormatter`, `TimeFormatter`, `DateTimeFormatter`, `RangeFormatter`, `MonthFormatter`,
  `TimeZoneFormatter`; shared helpers in `FormatterInternals`). Never format dates inline elsewhere (no ad-hoc
  `DateTimeFormatter.ofPattern`, `SimpleDateFormat`, `DateFormat`, `getDisplayName`, string concatenation of date parts, …).
- **Clear grouping**: each file splits its public API in a `//region Exposed formatting methods` from its
  `//region Underlying testable logic` (internal, taking `Locale`, 24-hour format, current year, … explicitly so it can be
  tested), like the existing files.
- **KDoc with an example**: every function, exposed or internal, gets a short KDoc line showing a meaningful formatted
  result in backticks, e.g. ``/** `Wednesday, May 20, 2026` */``, enough to tell it apart from its neighbours. A function
  producing several shapes lists a few representative candidates (e.g. `` `10:30 - 11:30` when on today, `Nov 20, 10:30 -
  11:30` on another day``).
- **Tests for complex formats**: a function that can yield several styles has at least one test in Foundation's
  `src/test/.../utils/timeFormatter` (e.g. `RangeFormatterTest`) showing every meaningful candidate.
- **One function per use case, no duplication**: before adding a formatter, look for an existing one that fits and reuse it;
  build new ones on the existing internals instead of duplicating formatting logic.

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
When adding a new CalendarComponents module, apply the flavor-aware plugin if it depends (even transitively) on
`Foundation` or another flavored library; keep the plain plugin for modules with no such dependency (like `Resources` and `Absence`).

### Modules

| Gradle path                       | Package                                          | Purpose                                                                                                                   |
|-----------------------------------|--------------------------------------------------|---------------------------------------------------------------------------------------------------------------------------|
| `:CalendarComponents:Absence`     | `com.infomaniak.calendar.components.absence`    | `EmojiSegmentedListItem` Composable in the `component` package — renders a segmented row with a leading emoji. |
| `:CalendarComponents:Foundation`  | `com.infomaniak.calendar.components.foundation`  | Shared models (`EventSummaryUi`, `LocationUi` (an event's place or bookable room, shared by the event detail, its form and the location search) with `RoomAvailability`, `YearWeek`, `WeekNumbering`) and base Compose components (`DayCircle`, `DateState`, `LocalTimeZone` (the time zone dates are shown in, the device's unless the host provides another), `CurrentTimeLine` (the current time line with its dot, shared by Day and Planning), `WeekNumberText` (a week number, `W52`, styled alike in every view showing it), the grid lines (`Dimens.GridLineThickness`, `ComponentColors.GridDividerColor`, drawn by `HorizontalGridLine`, `VerticalGridLine` and the `verticalEndDivider` modifier, shared by the calendar grids, plus the `verticalStartDivider` and `horizontalBottomDivider` modifiers closing a grid's outer edges), `QuickActionsMenuPopup`, the stateless long-press menu listing `QuickAction`s (title, icon, color) around its parent, placed like `DropdownMenuPopup`, and `QuickActionsBox`, opening it around its content on the long click it hands that content (or, with `anchorToPress`, around the point pressed in it), the search screens' `SearchLayout` (shared padding and spacing), `SearchBar`, `EmptyState` and `HighlightedText`, the case- and accent-insensitive `SearchableText`, `rememberInitialFocusRequester` to focus a field once on screen entry, `dayContentDescription`, how the mini calendar and Month announce a day, and `FollowSelectedPage`, which keeps a `PagerState` on a selected page and reports the pages the user swipes to, ignoring the selected one and those a jump crosses), and the `monthCount` / `pageOf` / `monthAt` extensions on a `ClosedRange<YearMonth>`, laying one month per pager page (Month and the date picker) used by all other CalendarComponents modules. |
| `:CalendarComponents:Resources`   | `com.infomaniak.calendar.components.resources`   | String-only module: `res/values/strings.xml` (+ translations). No Kotlin code, no Compose. Centralises all CalendarComponents string resources. |
| `:CalendarComponents:Event`       | `com.infomaniak.calendar.components.event`       | `EventItem` Composable — renders a single event row. Also holds `EventQuickActionsBox`, which opens the menu of its `EventQuickAction`s (Delete only when the event's `canEdit`) above the content it wraps through Foundation's `QuickActionsBox`, once that content calls the long click it is given (`Planning` passes it to `EventItem`'s `onLongClick`). `Planning` and `Days` report the picked action with its event through `onEventQuickAction`. Its `hold` package lets a long press on an event card unfold it as an `EventItem` until the finger lifts: the host owns an `EventHoldState` (`rememberEventHoldState`), draws `HeldEventOverlay` over its pager and wraps it in `releaseHoldOnSecondPointer`, freezes its pager and scroll while `isHeld`, marks the area the card unfolds across with `Modifier.eventHoldArea` (an optional `padding` keeps it off part of that area, e.g. an hour gutter), and makes each card `Modifier.holdable` (hidden while it is the one shown). Given an `onEventQuickAction` (Days passes it, Month doesn't), `rememberEventHoldState` also opens the same quick actions menu next to the held card as soon as it is held, on the side the card unfolds on (above or below the finger): the overlay anchors it to the drawn card, so it follows the card's pull, closes once the card comes loose, and stays open when the finger lifts, following the card back to its place. Each card also exposes the menu as its long click accessibility action, for TalkBack and Switch Access. Given an `onEventDropped`, `rememberEventHoldState` also lets the held card be dragged: moving the finger first pulls it with a springy bounce, then, past a short distance, it comes loose, folds back to its own size (drawn by the card's `draggedCard`) and follows the finger, while every card of the same event (Foundation's `EventSummaryUi.Normal.eventId`, shared by the pieces of an event spanning several days or weeks) stays as a faded trace. Where the folded card sits under the finger is the card's `DraggedCardPlacement` (by default where it was grabbed; Day and Month put the start of an event spanning several days under the finger, whichever piece is grabbed, Foundation's `eventStart` / `eventEnd` giving its bounds). Once lifted, it is dropped on the `Modifier.eventDropTarget` nearest the finger (of those under it, the smallest, so a band laid over a timeline wins), reported as an `EventDrop`: the event's new start (the day and, for targets that tell it, the time the card's top lands on), and the card glides back to its own place and size, slipping under the overlay's `contentPadding` as its place does. Used by Day and Month. Re-exports Foundation via `api`. |
| `:CalendarComponents:Planning`    | `com.infomaniak.calendar.components.planning`    | `Planning` Composable — a `LazyColumn` over a `PlanningTimeline`, which gives every date a fixed item index (each week: its header, then one item per day). Each day's events come from an `eventsOf(date)` lambda, `null` while that day isn't loaded. On today's row, a `CurrentTimeLine` takes the gap before the ongoing event that started last, otherwise before the next one to start, otherwise after the last event, all-day ones included (none on a day without events), its dot overhanging the gap before the events. Also provides the `stickyDayIndicator` `Modifier` extension. Re-exports Foundation and Event via `api` (their types appear in `Planning`'s public signature); Resources stays `implementation`. Week header design is a **placeholder**. |
| `:CalendarComponents:Days`        | `com.infomaniak.calendar.components.days`        | Day view — a day's header, its all-day band, and the scrollable hour grid carrying its timed events, with the current time indicator and pinch-to-zoom over it. Holds `resolveOverlaps`, the pure-Kotlin solver placing concurrent events, ported from the [Eventually](https://github.com/claustrofob/Eventually) SwiftUI layout the iOS calendar uses so both platforms arrange a day identically. `TimedEventsColumn` resolves and places a day's timed events within its own bounds (no knowledge of the hour gutter), so any timeline can position one column per day. The grid is split the same way: `HourLabels` (the gutter's hour labels only) and `HourLines` (a line per hour across the width it is given), both sized by `Modifier.timelineHeight`, so each screen composes the gutter, lines and columns it needs. `CurrentTimeIndicator` likewise draws across its own bounds (its dot on the start edge), and `Modifier.verticalTimelineScroll` gives every timeline the same vertical scroll and room around the grid. `MultiDayPager` assembles these same blocks for several days side by side in a `HorizontalPager`: `visibleDayCount` columns on screen, swiped `daysPerPage` days at a time, pages cut from `dateRange`'s start by `DayPages` (the app's 3-day view swipes 1 day at a time, its week view 7 from a week-aligned range). The hour gutter stays put while every page scrolls vertically on the shared `TimelineState`; the day headers and, below them, the all-day band (`MultiDayAllDayBand`: each page's all-day events packed in lanes (`packAllDaySpans`), one continuous chip over all the days an event covers, one chip laid over all the visible pages (lanes packed by `packAllDaySpans` on the events' whole dates, so their order doesn't depend on the scroll history), which shrinks against the left edge as it slides out, keeping its rounded start, accent bar and label in view, down to its last day; the app feeds it with `MultiDayGrouping.UntimedEvents` slices, an event being in the `allDay` of every day it covers; named and capped at two rows plus a peek like the single day's `AllDayEventsBand`, shown only while a visible day has some) are placed from the pager's own layout info (`PagerAlignedPages`) rather than by a second pager, and the pinch is caught above all pages (`pinchToZoom` on the `Initial` pass). `MultiDayPager` and `DayPager` each own an Event `EventHoldState` and draw its `HeldEventOverlay` over their pager (so a held card can span every day column), its top padding taking in the day headers so the card stays under them; a second finger hands over to the pinch. Each day column is a `timelineDropTarget`, so a dragged card's top snaps to the nearest `TimelineDefaults.EventTimeStep`, like a drawn new event's edges. An event spanning several days is dragged as its first day (`firstDayOfEvent`), its start under the finger. The all-day bands live in the `component.allday` package. All-day chips (`AllDayEvent`, shared by `AllDayEventsBand` and `MultiDayAllDayBand`, with their `AllDayLabel` and sizes) are holdable too, unfolding across the whole view beside the hour gutter like a timed event (its root is an `eventHoldArea` padded by the gutter, the band being too short), and each day of a band is an untimed drop target. `onEventMoved` on `DayPager` and `MultiDayPager` reports an `EventMove`: `Timed(start)`, the event's new start on an hour grid, or `AllDay(startDate)`, the day it now starts on, on a band, so a drop can turn a timed event into an all-day one and back. Given a `newEventDuration`, a long press on an empty spot of an hour grid (`NewEventArea`, under the events so a card keeps its own long press) draws a new event (`NewEventState`, outlined by `NewEventOutline` in `Modifier.editingFrame`, the border and two resize handles meant to frame any event being edited): it starts on the `TimelineDefaults.EventTimeStep` nearest to the press (11:45 at 11:44 by 15 minutes) and lasts that duration, kept at least `TimelineDefaults.EventMinDuration` long, then stretches under the finger: its start follows it above, its end below, snapped to the multiples of that step from midnight, while it keeps its first bounds until the finger reaches its end, which the finger then holds, able to bring it back up to the minimum duration (`MinuteSpan`'s `newEventSpan` and `stretchedTo`) while its outline follows the finger unsnapped (`stretchedRange`), the gutter's `HourLabels` writing the off-hour edges of its `markedSpan` (`:30`), and the timeline scrolling while the finger nears its top or bottom (`autoScrollNearEdges`, within `TimelineDefaults.AutoScrollEdgeHeight`, up to `AutoScrollMaxSpeed`); lifting the finger reports the drawn `TimeSlot` to `onTimeSlotDrawn` and clears the outline. A simple press there reports a slot right away, starting on the same step (`newEventStart`) and lasting the whole `newEventDuration`, even past midnight. Re-exports Foundation and Event via `api`. |
| `:CalendarComponents:EventDetail` | `com.infomaniak.calendar.components.eventdetail` | Event detail module — the `detail` package contains the read-only `EventDetail` Composable, while the `form` package contains the editable `EventForm` shared by event editing and creation, and `CustomReminder`, the content of the screen making a custom reminder. `EditableReminders` is the form's editable reminders list, also used by the app's default reminders settings: the notifications, then the emails, each group ending with a button adding one of its type (its offset dialog and custom reminder start with that type). `EventFormState.defaultReminders` (`DefaultReminders`: timed and all-day lists, given by the host) are what `applyDefaultReminders` puts in the reminders, and what replaces them when the all-day switch changes. `EventForm` reads `EventFormState.recurrenceText` from the committed `computeRecurrenceUiAt`. The host supplies the same `RecurrenceFormatter` when creating and restoring the state through `EventFormState.Saver`. `CustomRecurrence` previews its `RecurrenceState` draft with `formatRecurrence` without committing it. Matching fields can opt into shared-element transitions through optional Compose animation scopes and internal element keys, without depending on app navigation or domain identifier types. Its `component.animatedicon` package holds `BouncyIcon`, a stroked icon morphing between two shapes (a path drawn in a 24 x 24 viewport for a progress from 0 to 1) with a squash and tilt bounce, used by `BouncyBriefcase` (open when available) and `BouncyLock` (unlocked when public). Re-exports Foundation and `core.infomaniak.core.filetypes` via `api` since both appear in `EventDetailUi`. |
| `:CalendarComponents:TimeZoneSearch` | `com.infomaniak.calendar.components.timezonesearch` | `TimeZoneSearch` Composable — searchable list of ICU's canonical location time zones, each with its localized name, city and country, and UTC offset (formatters in Foundation's `TimeZoneFormatter`). Filters locally; reports the clicked `TimeZone`. Re-exports Foundation and `kotlinx-datetime` via `api`. |
| `:CalendarComponents:LocationSearch` | `com.infomaniak.calendar.components.locationsearch` | `LocationSearch` Composable — the location search bar over one segmented list of Foundation's `LocationUi` it is given, merged and filtered by the caller: places (`LocationUi.Place`, their name above their address) and bookable rooms (`LocationUi.Room`, with their `RoomAvailability` above their name). The search text is highlighted in them (Foundation's `HighlightedText`), except in the typed place leading the results while something is typed. Picking a place or a room reports it through `onLocationClick`. Each room shows Foundation's `RoomAvailabilityLabel`, also used by the event form's room, and `RoomDetails` (capacity and floor), also used by the event detail's and form's room. Re-exports Foundation via `api`. |
| `:CalendarComponents:Month` | `com.infomaniak.calendar.components.month` | Month view. Its input is a `MonthUi` per month: the weeks it touches, each carrying its 7 dates and the event segments packed over them (`MonthEventSegmentUi`: start column, span, lane). Packing happens on the data side. `MonthPager(monthRange, selectedDate, monthOf, …)` pages through the months, following the selected date's one like `DayPager` (Foundation's `FollowSelectedPage`) and marking that date as the mini calendar does. `monthOf` always returns a month: the app's `MonthsUiState` gives a month not loaded yet as its empty grid, so the grid shows at once and its events fill it once loaded. Each page shows the weekday header over the weeks, which share its height above the bottom content padding (or the width / 7 when wider than tall, then scrolling, that padding below the last week) and show as many event lanes as fit, a "…" in the last one when some are hidden. A long press on an event chip highlights it across the week grid (Event's `highlight` package); dragged with its first day under the finger onto another day cell, `MonthPager`'s `onEventMoved` reports the event's new start date. Re-exports Foundation via `api`. |
| `:CalendarComponents:Calendar` | `com.infomaniak.calendar.components.calendar` | Mini calendar (`ExpandableCalendar`, collapsed week and expanded month, built on kizitonwose) and its shared `Day` cell. Its `component.datepicker` package holds `CalendarDatePicker`, a date picker embedded in a screen's content, mirroring Material's `DatePicker` API (`CalendarDatePickerState` / `rememberCalendarDatePickerState` with `selectedDate`, `displayedMonth`, `yearRange` and `:ScrollPicker`'s `SelectableDates`, in `kotlinx-datetime` dates) with the app's `Day` styles, the weekday header, an explicit `firstDayOfWeek` and columns spread over the width. Unselectable days look like other months' days. Its wheel mode is `:ScrollPicker`'s `DateScrollPicker`, whose `DateScrollPickerState` the picker state owns and delegates `selectedDate` to, so the grid and the wheels share one date; the wheels only show selectable years, months and days, and the header follows their date. Day dots are planned on top. Re-exports Foundation and `:ScrollPicker` (for `SelectableDates`) via `api`. |

### Dependency graph

| Module     | `api` dependency | `implementation` dependencies |
|------------|-------------------|--------------------------------|
| `Absence`  | —                 | —                              |
| `Foundation` | —               | `Resources`                    |
| `Event`    | `Foundation`      | `Resources`                    |
| `Planning` | `Foundation`, `Event` | `Resources`                |
| `Days`     | `Foundation`, `Event` | `Resources`                |
| `Month`    | `Foundation`      | `Event`, `Resources`           |
| `Calendar` | `Foundation`, `:ScrollPicker` | `Resources`  |
| `TimeZoneSearch` | `Foundation` | `Resources`                |
| `LocationSearch` | `Foundation` | `Resources`                |

`Absence` and `Resources` have no CalendarComponents dependencies; `Foundation` depends on `Resources` only as `implementation`
(for resource ids carried by its models, e.g. `ParticipationStatus.countPluralRes`). `Event` re-exports `Foundation` via `api` since its
public `EventItem` signature exposes `Foundation` types. `Planning` and `Days` each declare their own **direct** `api`
dependency on `Foundation` and `Event` (their types, e.g. `EventQuickAction`, appear in their own public signatures) and
depend on `Resources` as `implementation` only. `Month` exposes `Foundation` via `api` and keeps `Event` and `Resources`
as `implementation`. `Planning`, `Days` and `Month` are top-level entry points for consumers, one per calendar view; each
transitively brings in the stack it needs.

### What is final vs placeholder

| Component                             | Status                        |
|---------------------------------------|-------------------------------|
| `DayCircle` + `DateState` (Foundation)| ✅ Final UI                   |
| `DayIndicator` (Planning)             | ✅ Final UI                   |
| `EventItem` (Event)                   | ✅ Final UI                   |
| `EventForm` (EventDetail)             | 🚧 Placeholder                |
| Week header in `Planning`             | 🚧 Placeholder — design TBD   |
| `CalendarDatePicker` (Calendar)       | 🚧 Stubs                      |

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

### Ownership

All CalendarComponents source lives **in this repository**. Changes to these modules belong in PRs against
`Infomaniak/android-calendar`. Do **not** edit them from a consuming app or the submodule repositories.

## ScrollPicker

`:ScrollPicker` (`ScrollPicker/`, package `com.infomaniak.scrollpicker`) is a wheel picker meant to move to its own
repository later, so it has no dependency on `:app` or CalendarComponents. It uses Compose, Material 3, and the Infomaniak
Design System foundation for its default styling, through the plain `core.plugins.android.library` plugin. Its API
follows Material component conventions: `ScrollPicker(state, …)` is generic over its items (numbers, text, …). Its
`ScrollPickerState` (`rememberScrollPickerState(items = { … })`) reads them from a lambda, like `PagerState` reads its
page count, so `selectedIndex` and `selectedItem` always fit the current items, even before the wheel shows them (on the last
item when they shrink past it). The picker can loop infinitely, accepts typed input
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
`ScrollPicker` can reserve a stable width with `rememberWidestTextWidth` and `intrinsicWidth`; callers should cache the
complete label set once, using one integer representative per reachable ICU plural category for pluralized labels.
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
`DateScrollPickerState` is likewise the single source of truth of `DateScrollPicker`: it holds a `date`, coerced into its
`yearRange`, and setting it moves the wheels. Its looping day and month (short names) wheels only show the days and months
of that date's month and year allowed by its `SelectableDates` (like Material's: `isSelectableDate`, and `isSelectableYear`
ruling out a whole year), and a pick lands on the nearest of them; the month wheel only
loops while it shows all 12 months. The year wheel likewise only shows the years with a selectable date (and the selected
date's own); `isSelectableYear` lets it skip checking the days of the years it rules out. The day, month and year wheels accept typed input (only of shown values), chaining from day to month to year; the
three wheels share a group, exposed as `isEditing`.
There is no change callback: callers observe `date`.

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
   `useCalendarCoreCompositeBuild`), the root project's own Gradle wrapper and `appCompileSdk` / `appCompileSdkMinor` (in
   root `build.gradle.kts`, applied by every module of this repository) must stay compatible with `Core`'s AGP version
   (`Core/gradle/core.versions.toml` → `agp`) and `compileSdk` / `compileSdkMinor`
   (`Core/build-logic/convention/.../AndroidModuleConfig.kt`): Core's libraries require the app to compile against at
   least their own API level, or `checkAarMetadata` fails the build. They must also stay compatible with
   `multiplatform-calendar`'s `kmp.compileSdk` / `kmp.minSdk` (`multiplatform-calendar/gradle.properties`) and its own
   Gradle wrapper version. When bumping AGP major versions, also check the required minimum Gradle version for that AGP
   release. AGP 9's built-in Kotlin support means `core.plugins.kotlin.android` must not be applied anywhere (see
   `app/AGENTS.md`).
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
    - `CalendarComponents/...` → read the CalendarComponents section in this file
    - Build files / submodule pointer → read this file
    - KMP shared code → switch to the `multiplatform-calendar` repository
    - Core shared code → switch to the `Core` (`android-core`) repository
7. **Keep AGENTS.md up to date**: For every change to the architecture, build layout, module structure, conventions,
   commands, or anything else that should be reflected in AGENTS.md, you **must** update the relevant AGENTS.md file
   (this one for cross-cutting/build/submodule changes, `app/AGENTS.md` for app-specific changes) as part of the same
   change. If a change is worth notifying agents about, it belongs in AGENTS.md.
8. **Date and time formatting**: Any code turning dates, times, ranges, weekdays, months or time zones into text, in `:app`
   or CalendarComponents, **must** go through Foundation's `utils.timeFormatter` package and follow the
   "Date and time formatting" section above: right file and region, a KDoc example of the output, tests for multi-style
   formats, and reuse of existing formatters instead of new or duplicated logic.

## Self-correction

1. **Stale map**: Update this file when new top-level modules, catalogs, or submodules are added.
2. **CalendarComponents growth**: When a new module is added under `CalendarComponents/`, add it to the table and
   dependency graph in the CalendarComponents section, and pick the right plugin per the "Flavors" section (flavor-aware
   if it depends on `Foundation` or another flavored library, plain otherwise). When placeholder UI is finalised, update
   the status table.
3. **New norms**: Add cross-cutting build/submodule conventions here as they appear.
4. **Reference app**: For any change touching `app/`, also consult `app/AGENTS.md`.
