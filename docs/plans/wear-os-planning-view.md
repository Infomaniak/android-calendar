# Wear OS — Planning View (with Event Detail)

> Goal: Add a standalone Wear OS app (`:wear`) to the repo showing the same planning view as the phone,
> fed by the phone via the Wear OS Data Layer API (no login, no KMP Core, no network on the watch),
> with a read-only event detail screen. Phone-side sync code lives in the `standard` flavor only (GMS dependency).
>
> Validated with user on 2026-12-03: full Wear app in this repo, data via phone (Data Layer),
> Wear-optimized UI (TransformingLazyColumn), Metro DI from day one, event detail view included.

## Architecture

```
┌──────────────────┐   Data Layer API (GMS)    ┌───────────────────┐
│  :app             │ ──── DataClient ────────▶ │  :wear             │
│  (flavor standard)│   JSON → DTO              │  Wear OS app       │
└────────┬─────────┘                           └─────────┬─────────┘
         ▼                                               ▼
  KMP Core (CalendarManager)              :CalendarComponents:PlanningWear
  EventDaySlice → DTO                      :CalendarComponents:EventDetailWear
```

Two channels (DataItem limit is ~100 KB, so the planning stream stays compact):

| Channel | Content | Direction |
|---|---|---|
| **DataItem** (persistent, auto-sync) | Compact planning: title, times, allDay, color, occurrenceId — no description/location | phone → watch, pushed on data change |
| **MessageClient** (on demand) | `GET_EVENT_DETAIL:<occurrenceId>` → full detail JSON: location, description, attendee names, calendar name, status | watch → phone, on tap |

## Phase 1 — Skeleton `wear/` module with Metro
- [x] Init git submodules (empty in this worktree)
- [x] Catalog: play-services-wear, Wear Compose (material3, foundation, navigation), wear manifest feature
- [x] `settings.gradle.kts`: `include(":wear")`
- [x] `wear/build.gradle.kts` (Android app plugin via core catalog, Compose compiler, Metro, minSdk 30)
- [x] `WearAppGraph` (Metro `@DependencyGraph` + metrox `ViewModelGraph`), `WearMainActivity`, placeholder screen
- [x] Verify: `./gradlew :wear:assembleDebug` — ✅ green (after adding the missing concrete `MetroViewModelFactory` binding `WearViewModelFactory`)

## Phase 2 — `WearProtocol` + phone-side push
- [x] `:CalendarComponents:WearProtocol` module (pure, no flavors, no UI deps): `WearPlanningData` + `WearEventDetail` DTOs
- [x] Phone `app/src/standard/`: planning sync — observe `CalendarManager` (same source as PlanningViewModel) → debounce → `DataClient.putDataItem`
- [x] Phone `WearableListenerService`: answers `REQUEST_SYNC` and `GET_EVENT_DETAIL` (same occurrence lookup as the phone detail screen)
- [x] Unit tests: EventDaySlice → DTO mapping, JSON round-trips
- [x] Verify: `:app:assembleStandardDebug` + `:app:assembleFdroidDebug` (proves no GMS leak) + unit tests — ✅ green, 7 wear unit tests pass

## Phase 3 — Watch UI
- [x] `:CalendarComponents:PlanningWear`: `TransformingLazyColumn`, compact day headers, compact event items
      (title, time range, color bar, all-day chip), empty states (today / other days), round-screen insets, previews (round + square)
- [x] `:CalendarComponents:EventDetailWear`: watch-optimized detail (title, date/time, location, calendar + color,
      scrollable description, attendees, status), swipe-dismiss back
- [x] `wear/`: `WearDataRepository` (read DataItem + MessageClient listener → StateFlow)
- [x] `wear/`: SwipeDismissableNavHost navigation (planning → detail), ViewModels (Metro),
      dark theme, auto-scroll to today, "phone disconnected" / "detail unavailable" states
- [x] Verify: `:wear:assembleDebug` + both component modules assemble + previews — ✅ green (5/5 tasks, incl. app standard + fdroid)

## Phase 4 — Docs + final validation
- [x] Update root `AGENTS.md` (new modules, CalendarComponents tables, catalog entries, "Wear OS" section)
- [x] Update `app/AGENTS.md` (standard-flavor sync component, `AppStartupHook` pattern, flavor test source set)
- [x] Full builds (standard + fdroid + wear) and unit tests green on the rebased base — 8/8 tasks PASS (standard 35, fdroid 27, wear-protocol 4 tests, 0 failures)

## Rebase onto origin/main (2026-12-03)

The work was first committed on a stale base (local `main` from Sep 18, 1187 commits behind). It was rebased onto
`origin/main` (Dec 2) and adapted to the API changes that happened in between:

| Change upstream | Adaptation |
|---|---|
| KMP `calendarCore` 0.9.0 → 4.0.0: `EventDaySlice.event` is now an `EventSummary` (not `Event`) | mappings + tests rebuilt on `EventSummary` |
| KMP `Event.location` is now a `Location` sealed model (`Place`/`BookableRoom`) | detail mapping: `Place → text`, `BookableRoom → resource?.name` (like the phone's `Location.toLocationUi`) |
| KMP `EventTiming` now wraps `EventBounds` (Zoned/Floating/AllDay) | tests construct `EventBounds.Zoned(ZonedWallClock…)` |
| KMP `EventDaySlice`: `date`/`position` → `startDate`/`endDate`/`startPosition` | test fixture updated; new `myStatus` wire test |
| Foundation renamed `EventUi` → `EventSummaryUi`, `SimpleEventUi` → `SimpleEventSummaryUi` with new required members (`hasAttendees`, `myStatus`, `hasRoom`) | all wear modules migrated; status logic now reads `myStatus` |
| `metrox` 1.2.1 → 1.4.5 | `WearViewModelFactory` matched against the app's current `CalendarViewModelFactory` pattern (unchanged API) |

The wire model gained `WearEvent.hasAttendees` / `WearEvent.myStatus` (both defaulted, JSON-backward-compatible) so the
watch keeps the phone's status semantics (declined strikethrough, pending variant colors) despite carrying no attendee list.

## On-device verification + fixes (2026-12-03)

Installed on real hardware (Pixel 10 Pro over USB, Pixel Watch 5 over Wi-Fi wireless debugging). The first runs exposed
four bugs, all fixed and verified:

| Symptom | Root cause | Fix |
|---|---|---|
| Watch app crashed at startup (`SentryInitProvider`) | Sentry auto-init inherited from Core with no DSN on the watch | `io.sentry.auto-init=false` meta-data in `wear/src/main/AndroidManifest.xml` |
| Crash: `Cannot create an instance of PlanningWearViewModel` | `viewModel()` inside a `SwipeDismissableNavHost` destination resolves through the `NavBackStackEntry`'s default factory, skipping the Metro factory on the Activity | ViewModel created in `WearApp` (activity scope) and passed down as a parameter |
| Watch stuck on "En attente de votre téléphone…" | Data Layer only carries items/messages between the **same application id** on both devices; the watch used `com.infomaniak.calendar.wear` | `:wear` `applicationId` set to `com.infomaniak.calendar` (namespace stays `com.infomaniak.calendar.wear`) |
| `JsonDecodingException` on the received item | phone pushed a `DataMap` (GMS protobuf), watch read `dataItem.data` raw | phone pushes raw JSON bytes via `PutDataRequest.setData`; watch scans `getDataItems()` by path (`getDataItem` needs an exact `wear://<nodeId>` URI) |

Verified end to end: planning pushed (`9 weeks`), received and decoded on the watch, list rendered and auto-scrolled to
today; tapping an event round-trips `GET_EVENT_DETAIL` and renders the full detail (organizer, location, attendees).
Gradle daemon stale-VFS note: repeated "successful" builds silently produced stale APKs — `./gradlew --stop` plus
verifying the dex contents (`unzip -p … | strings`) is the reliable check.

- [x] Full builds + tests green after fixes (standard, fdroid, wear, WearProtocol)
- [x] Planning sync + event detail verified on physical phone + watch

## Scrolling performance + round-screen clipping (2026-12-04)

User-reported: heavy scrolling lag and UI overflowing the round screen edges (worst on the event detail). Root causes
found with the jetpack-compose-performance audit, confirmed by measurement (`dumpsys gfxinfo` + pixel analysis of
`uiautomator`/screencap output — content rendered at y=0 and y=480 on the 480×480 round display):

| Symptom | Root cause | Fix |
|---|---|---|
| Heavy scrolling lag | `PlanningWearViewModel.weekEvents` ran `toEventsByWeekAndDay()` (parsing 60+ day strings + rebuilding maps per sync) on the watch's **main thread** in `stateIn` | `.flowOn(Dispatchers.Default)` before `stateIn` |
| Lag + crown/bezel dead | Wear Compose 1.7 wires neither snap fling nor rotary scrolling by default on `TransformingLazyColumn` | explicit `TransformingLazyColumnDefaults.snapFlingBehavior` + `RotaryScrollableDefaults.snapBehavior` on both lists |
| Content clipped at the circle's top/bottom arcs (worst: detail title) | no `contentPadding`; `ListHeader` items (week header, detail title) had no edge transformation | `ScreenScaffoldDefaults.contentPadding` on both lists; `ListHeader` with `transformation` + `transformedHeight` + `minimumVerticalContentPadding` |
| Release variants of the wear UI modules never compiled | previews referenced `WearDevices` (`wear-tooling-preview` is `debugImplementation`-only); hidden until the first `assembleRelease` | device id strings inlined as private constants; noted in AGENTS.md |

Measured on the Pixel Watch 5 (`dumpsys gfxinfo`, 12 swipe flings): debug build **90.3% janky frames, p99=250 ms** →
release build **12.2% janky, p50=17 ms, p90=38 ms, p99=69 ms**. At rest, 0 pixels outside the display circle (planning
and detail, before: full text rows clipped at y=0/y=480); mid-scroll only ~14 antialiased pixels graze the mathematical
arc (distance 240.0–241.5 px), same as native Wear apps.

Note: the `:wear` release APK is unsigned by Gradle (no release keystore); sign with the debug keystore via
`zipalign` + `apksigner` (`$ANDROID_HOME/build-tools/<v>/`) for local device testing — the Data Layer requires matching
signatures with the phone app.

- [x] Perf + clipping fixes committed and measured on the watch
