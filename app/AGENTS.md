# AGENTS.md - Infomaniak Calendar App

> For the multi-module / submodule overview, see the root `AGENTS.md`. The shared business logic lives in the
> `multiplatform-calendar/` Git submodule (separate repository).

## Project Summary

**Infomaniak Calendar** is an Android calendar application built by Infomaniak Network SA. The UI is implemented entirely
with Jetpack Compose and Material 3, while shared cross-platform models and logic come from the `multiplatform-calendar`
Kotlin Multiplatform library.

### High-Level Tech Stack

- **Language**: Kotlin — JVM toolchain resolved via the Foojay resolver convention plugin (declared in `settings.gradle.kts`)
- **Platform**: Android — `minSdk`, `targetSdk`, and `compileSdk` are set in `app/build.gradle.kts`
- **Build System**: Gradle with Kotlin DSL, version catalog (`gradle/libs.versions.toml`)
- **UI Framework**: Jetpack Compose (Material 3), Navigation 3; home screen widgets with Jetpack Glance
- **Architecture**: Single-Activity + Compose, with shared logic delegated to the KMP module
- **Shared Logic**: Consumed from `multiplatform-calendar` (`CalendarCore` artifact, or the submodule as a composite build)
- **Testing**: JUnit 4 (unit), Espresso + Compose UI Test (instrumented)

## Context Map

```
app/src/main/kotlin/com/infomaniak/calendar/
├── MainApplication.kt              # Application class, initialises Metro AppGraph, Sentry and Matomo
├── MainActivity.kt                 # Single Activity, hosts Compose content; navigates to an intent's PendingDestination once connected
├── MatomoCalendar.kt               # Matomo tracker (implements Core's Matomo interface)
├── notification/                   # Event notifications & AlarmManager scheduling (AlarmScheduler, AlarmReceiver, BootReceiver, NotificationHelper, CalendarNotificationChannels)
│   └── invitation/                 # Invitation notifications: InvitationChange, InvitationChangesSource, InvitationNotifier, InvitationNotificationBuilder, InvitationAvatarLoader, InvitationReplyReceiver
├── widget/                         # Home screen widgets (Jetpack Glance): CalendarWidgetTheme (the app's colors, following the system's theme)
│   └── nextEvent/                  # "Next event" 2×2 widget: NextEventFinder (pure selection), NextEventRepository (its state),
│                                   # NextEventWidget + its receivers and NextEventWidgetUpdater (refresh), Glance UI and formatters
├── di/
│   ├── AppGraph.kt                 # Metro @DependencyGraph (AppScope) — inherits CalendarCoreGraph, ViewModelGraph (metrox) + worker support
│   └── metroAndroidExtensions/     # Portable Metro↔Android glue (no :app coupling)
│       ├── MetroApplication.kt     # Application interface exposing appGraph + WorkManager Configuration.Provider
│       ├── AndroidComponentProvider.kt # Aggregates the Android component providers (currently WorkerGraphProvider)
│       ├── viewModel/
│       │   └── CalendarViewModelFactory.kt # Concrete metrox MetroViewModelFactory binding (multibinding maps)
│       └── worker/                 # MetroWorker key, MetroWorkerFactory, WorkerGraphProvider, WorkerInstanceFactory
├── manager/
│   ├── SyncEventsManager.kt        # App-scoped: downloads + syncs the events of the months around the visible date
│   ├── BackgroundEventComposer.kt  # App-scoped, temporary until KMP is offline first: runs EventComposerUseCase's changes in
│   │                               # the background for the event ViewModels, so their screens close at once; MainActivity shows
│   │                               # its errors
│   ├── VisibleDateManager.kt       # App-scoped: single visible-date source, restored/saved by MainViewModel
│   ├── VisibleMonthManager.kt      # App-scoped: the months loaded around the shared visible date, and their event dots
│   ├── VisibleEventsManager.kt     # App-scoped: one observation of the day-sliced events around the visible date, for every view
│   ├── DayEventsLoader.kt          # App-scoped: VisibleEventsManager's events split into all-day and timed, for the day views
│   └── PlaceSearcher.kt            # Location search's places, from the platform Geocoder (none on devices without one)
├── utils/
│   ├── AttendeeExt.kt              # KMP Attendee → Attendees mapping for event detail
│   ├── DayEventGroupingExt.kt      # Groups day-sliced events for calendar views
│   ├── EventDaySliceExt.kt         # KMP EventDaySlice → OccurrenceEventUi mapping, shared by every calendar view
│   ├── EventDraftExt.kt        # EventDraft → KMP EventEditData for creation and edition: a new form field is one line in `applyTo`; unchanged notifications leave the stored alarms alone (`AlarmListEdit.Preserve`, since `Event.alarms` lacks the ones KMP can't read), changed ones get back the stored alarm they were read from (matched by the `Notification.sourceId` holding its KMP `AlarmId`). The recurrence rule is only rewritten when the user picked one (`EventDraft.isRecurrenceEdited`) or an untouched recurrence reads differently from the new start date; an untouched rule the form can't show is kept as-is
│   ├── EventExt.kt                 # KMP Event → EventDetailUi mapping, shared by every view opening an event
│   └── LocationExt.kt              # KMP Location ↔ Foundation's LocationUi: a place's name and address are read from and written to the `LOCATION` text until KMP stores them
└── ui/
    ├── model/                     # OccurrenceEventUi calendar item carrying KMP OccurrenceId and attendee summary; TimelineUiState;
    │                              # UserCalendarsUi / CalendarSectionUi / CalendarUi / CalendarColorsUi, the calendars as the drawer and other views draw them
    ├── navigation/
    │   ├── MainNavHost.kt          # Top-level NavDisplay; manual `when` entry provider (dynamic per-key metadata)
    │   ├── PendingDestination.kt   # Where an intent opening MainActivity asks to go (Day on a date, EventCreation, EventDetail):
    │   │                           # read from / written to the intent, saved across recreation as JSON
    │   ├── NavDestination.kt       # Navigation keys (Calendar views, EventDetail, AttendeeSearch(parent: EventForm), EventForm.{EventCreation, EventEdit, EditableAttendeeSearch(parent, config), EventTimeZone(parent, isStart), EventCustomReminder(parent), EventCustomRecurrence(parent), EventCalendarPicker(parent), EventLocationSearch(parent)}, Accounts, Settings.Main / Settings.Theme / Settings.DataManagement / Settings.DataManagementTracker(tracker), Onboarding.Login(onlyLogin) / Onboarding.Permissions)
    │   ├── SharedViewModelStores.kt # `toContentKey` and the `shareViewModelStoreWith(parent)` metadata
    │   ├── SharedViewModelStoreNavEntryDecorator.kt # NavEntryDecorator + `LocalSharedViewModelStoreOwner`: lets a child entry
    │                                                # reach the ViewModelStore of a parent entry (declared via `parent(contentKey)` metadata)
    │   └── ViewModelStoreSavedStates.kt # Saved state of each entry's ViewModelStore, kept until the entry is popped rather than
    │                                    # while it is composed, so a child entry can write to its parent's ViewModels
    ├── screen/
    │   ├── day/                   # DayScreen + DayViewModel
    │   ├── multiDays/             # MultiDaysScreen(dayCount) + MultiDaysViewModel — 3-day and week views share one entry (same contentKey)
    │   ├── month/                 # MonthScreen (CalendarComponents' MonthPager; a day tap opens Day on it) + MonthViewModel
    │                              # (months around the visible one, laid out with their events). pendingKmp/ (temporary, TODO[kmpMonth]):
    │                              #   buildMonths and packWeek lay a month's events into lanes, as iOS MonthWeekLayout does,
    │                              #   until KMP returns them; the package then goes and only MonthViewModel's source changes
    │   ├── eventQuickActions/     # EventQuickActionViewModel runs the long-click menu's actions for the events of Planning,
    │                              # Day and MultiDays; EventQuickActionsHost, beside each screen, asks the delete scope first
    │                              # and opens the duplicated event's creation form on the visible date
    │   ├── planning/              # PlanningScreen + PlanningViewModel (events from VisibleEventsManager) + PlanningEventGroupingExt
    │   ├── accounts/              # AccountsListScreen + AccountActionsScreen + AccountsViewModel + AccountItem
    │                              # Drawer-backed account list, per-account detail/logout screen, and remove-account flow
    │                              # Account deletion opens Core's WebViewActivity on the manager's terminate page (as Mail and kDrive do) and removes the account once it redirects to login
    │   ├── settings/              # SettingScreen (opened from the drawer) + nested SettingThemeScreen + SettingThemeViewModel
    │                              # dataManagement/: Core's PrivacyManagement content (tracker list, tracker consent)
    │                              # in DataManagementScaffold, which styles it like the other settings
    │   ├── eventCreation/         # EventCreationScreen
    │   ├── eventDetail/           # EventDetailScreen + EventEditScreen + EventCreationScreen + their ViewModels, and
    │                              # edit/ (saving an edit goes through TopAppBarButtons.SubmitButton: the recurrence scope first, then,
    │                              #   when the event has attendees before or after the edit, NotifyAttendeesDialog; dismissing it saves nothing.
    │                              #   The answer reaches KMP's updateEvent as notifyAttendees; a creation always notifies)
    │                              # attendeesSearch/ (AttendeesSearchScreen, reading and writing the form's participants;
    │                              # EditableAttendeesSearchScreen, reading EventDetailViewModel's AttendeesSearchState;
    │                              # AttendeesSearchViewModel.EnableSearch searching the contacts as the query is typed)
    │                              # form/ (EventFormViewModel: the event form state of EventCreation / EventEdit; EventFormNavigation: their sub-screen callbacks)
    │                              # timeZoneSearch/ (TimeZoneSearchScreen: writes the picked time zone to the form)
    │                              # calendarPicker/ (CalendarPickerScreen: the form's writable calendars laid out like the drawer, reusing its
    │                              #   account rows, section titles and segmented shapes; selects the picked one in the form)
    │                              # customReminder/ (CustomReminderScreen: adds the made reminder to the form)
    │                              # customRecurrence/ (CustomRecurrenceScreen: edits a RecurrenceState draft of the form's recurrence, written back on submit; utils/RecurrenceExt.kt holds every recurrence conversion)
    │                              # locationSearch/ (LocationSearchScreen: writes the clicked place, the typed text included, to the form as its location,
    │                              #   or the clicked room as its room (saved as a Location.BookableRoom);
    │                              #   LocationSearchViewModel, shared through the form's ViewModelStore, observes the bookable rooms of the form's calendar
    │                              #   as soon as EventCreation / EventEdit opens, then sorts them by availability over the form's time, and over the edited
    │                              #   event's recurrence. Rooms are listed with an unknown availability until it loads (or when it fails), then sorted.
    │                              #   The form shows the same availability above its room's name (pickedRoomAvailability).
    │                              #   It merges the search's results: the typed text, the Geocoder's places, then the rooms whose name matches.
    │                              #   Switching the form's calendar clears its room when the new calendar can't book it (compared by id).
    │                              #   A room unknown locally isn't shown in the form, it's kept on save until another location is picked.
    │                              #   A booked room (Location.BookableRoom with a known resource) maps to LocationUi.Room, shown in the detail
    │                              #   and as the form's location, under its building's place, until another location is picked. The room row isn't clickable,
    │                              #   and the form animates the switch when the room goes, e.g. dropped by a calendar switch)
    │   └── onboarding/            # Two onboardings, each with its own page enum, sharing OnboardingPage + OnboardingButtonDefaults:
    │                              # login/ (LoginOnboardingScreen + LoginOnboardingPage + CrossAppLoginViewModel): welcome + login;
    │                              # permissions/ (PermissionsOnboardingScreen + PermissionsOnboardingPage + NextStepButton): a pager
    │                              # without swipe, one page per missing permission (notifications, contacts), then "Start". After
    │                              # the login, the navigation only goes to the second one if a permission is missing.
    ├── state/
    │   └── timeline/              # Day and MultiDays each own TimelineData in their ViewModel scope. rememberTimelineScreenState
    │                              # collects it with the lifecycle and waits for the saved hour height before opening the grid.
    └── theme/
        ├── Theme.kt                # CalendarTheme Composable (Material 3 color schemes)
        ├── Color.kt / ColorLight.kt / ColorDark.kt  # Color tokens
        └── Type.kt                 # Typography tokens

app/src/main/res/
├── drawable/                       # Vector drawables (icons, launcher, onboarding illustrations, splash screen)
├── drawable-night/                 # Dark variants of the onboarding illustrations
├── drawable-*dpi/                  # Splash screen branding image for Android < 12 (webp)
├── mipmap-*/                       # Launcher icons (per density + adaptive)
├── values/                         # colors.xml, strings.xml, themes.xml (default, English)
├── values-night/                   # Dark theme overrides
├── values-v31/                     # Android 12+ splash screen theme
├── values-<lang>/                  # Per-language string translations (da, de, el, es, fi, fr, it, nb, nl, pl, pt, sv)
└── xml/                            # backup_rules.xml, data_extraction_rules.xml, next_event_widget_info.xml (widget provider)

app/src/test/                       # JUnit unit tests (e.g., ExampleUnitTest.kt)
app/src/androidTest/                # Instrumented / Compose UI tests (e.g., ExampleInstrumentedTest.kt)

app/
├── build.gradle.kts                # App module build script (Android application + Compose plugins)
├── proguard-rules.pro              # ProGuard / R8 rules for release builds
└── AGENTS.md                       # This file
```

## Local Norms

### Architecture & Design

- **Single Activity**: `MainActivity` hosts all Compose content via `setContent { CalendarTheme { Surface { MainNavHost() } } }`.
- **Two-factor approval**: `MainActivity` hosts Core's approval sheet beside the nav host so it is available during
  onboarding as well. The app-scoped `TwoFactorAuthManager` checks for pending requests on foreground entry for all
  signed-in accounts in both `standard` and `fdroid`. `MainApplication` initializes `AuthConfiguration`
  with the existing OAuth client ID for token refresh; there is no global account listener because the manager uses
  `AccountUtils.getHttpClient(userId)`.
- **Two-factor push (`standard` only)**: `notification/push/StandardApplication` creates Core's approval channel
  before observing registration changes (only FCM pushes post to it, so `fdroid` doesn't create it). The Metro `RegisterUserDeviceWorker` syncs the token and topics for each
  eligible account; include the approval topic only while the channel and app notifications are enabled.
  `AccountUtils` uses the application's cleanup list to reset account registration on add/remove. The FCM service
  forwards approval messages to the same `TwoFactorAuthManager` as `MainActivity`, only for a connected, non-temporary
  account (`routeApprovalPush` parses `user_id`, then looks it up with `AccountUtils.getUserById`; a push queued before
  logout is dropped). The Calendar Firebase config is
  `src/standard/google-services.json`. The Google Services plugin is applied from the `standard` flavor block; since
  Gradle still applies it to the whole module, `build.gradle.kts` disables its `processFdroid*GoogleServices` tasks, so
  `fdroid` gets no Firebase resources and no Firebase SDK.
- **Theme preference**: `MainApplication` mirrors `SettingsDataValues.theme` into `AppCompatDelegate.setDefaultNightMode`,
  so `-night` resources (e.g. onboarding illustrations) and the AppCompat login activities follow the same mode as
  `CalendarTheme`. `MainActivity` must stay an `AppCompatActivity` for this override to reach its configuration. It
  declares `configChanges="uiMode"`: a mode change updates its configuration without recreating it, so Compose
  (`isSystemInDarkTheme()`) and the system bars follow the configuration, never the setting directly. The splash stays
  up until the stored theme has been applied, to avoid drawing a first frame in the wrong mode.
- **First day of week**: `SettingsDataValues.firstDayOfWeek` (defaulting to the locale's) is the single source of the
  week layout. `MainViewModel` turns it into a `WeekNumbering`, which `MainActivity` provides through
  `LocalWeekNumbering` to every calendar screen; `MonthViewModel` reads the setting directly to lay out its weeks.
- **Time zone**: `SettingsDataValues.timeZone` is the single source of the time zone dates are shown in, resolved by
  `SettingTimeZone.toTimeZone()` (the device's unless a custom one is picked). Outside Compose, `TimeZoneManager.timeZone`
  follows it (event loading, sync, form defaults, reminders), and while it follows the device, emits again on
  `ACTION_TIMEZONE_CHANGED` (a receiver registered while collected); in Compose, `MainActivity` provides it as Foundation's
  `LocalTimeZone`, which `rememberToday()`, `rememberCurrentDateTime()` and the date formatters default to.
  Every new feature must use this time zone: never `TimeZone.currentSystemDefault()` or a zone-less `Clock.today()` outside
  previews, and pass the zone explicitly to KMP APIs whose `timeZone` parameter defaults to the device's.
- **Date and time formatting**: never format dates, times or their ranges inline in the app; reuse or add a formatter in
  Foundation's `utils.timeFormatter` package, following the rules of the root `AGENTS.md` "Date and time formatting" section.
- **Week numbers**: the "Show week numbers" setting (`SettingsDataValues.showWeekNumbers`, off by default, like iOS) is read by
  the ViewModel of each screen showing a week number (Planning, Day, multi-day), which hands it to the components as an
  explicit `showWeekNumbers` parameter: components never read settings through a CompositionLocal. Any new view showing a
  week number must do the same.
  To audit, start from where the device zone is read rather than from the call sites. A device-zone read rarely shows
  at the call site; it hides in a default parameter or inside a library:
  1. List every function that reads the device zone, in this repository and its libraries:
     `grep -rn -B8 "currentSystemDefault()" --include=*.kt app/src/main CalendarComponents Core multiplatform-calendar/*/src/commonMain`.
     The list includes functions whose zone parameter defaults to the device's, and functions that read the device zone
     with no zone parameter at all.
  2. Check each call to these functions from `app/` and `CalendarComponents/` (and the functions calling them):
     - It passes the chosen zone, or it sits in a preview.
     - A function with no zone parameter (e.g. KMP `getEditData`) can't follow the setting. Report it so the
       library takes a zone, rather than working around it here.
- **Splash screen**: `androidx.core:core-splashscreen`. `MainActivity` launches with `AppThemeLauncher`, which hands over to
  `Theme.Calendar` (`postSplashScreenTheme`). The splash and the content read the same state: `MainViewModel.uiState`
  stays `MainUiState.Loading` until both the users and the last calendar view are read, and the splash stays up meanwhile. Android 12+ draws it from `values-v31/themes.xml` (launcher foreground, `splashscreenBackground`,
  "powered by infomaniak" branding image); older versions show `drawable/splashscreen_legacy.xml` as window background,
  since the compat library has no branding image.
- **Compose-only UI**: No XML layouts / ViewBinding; use Material 3 components.
- **Navigation**: Uses Jetpack Navigation 3 (`NavDisplay`). Destinations are `NavDestination` keys, and
  `MainNavHost.baseEntryProvider` maps each key to a `NavEntry` with a manual `when` (not the `entryProvider { entry<…> }`
  DSL): the DSL can't read the key while building `metadata`, which `AttendeeSearch` needs in order to declare its parent.
  Entries are decorated with `rememberSaveableStateHolderNavEntryDecorator()` followed by
  `rememberSharedViewModelStoreNavEntryDecorator()`, in that order.
- **Calendar views are roots**: picking one replaces the whole back stack, so back leaves the app. The one exception is
  a Month day click, which opens Day above Month so back returns to Month.
- **List/detail (Settings)**: Material 3's `ListDetailSceneStrategy` (`adaptive-navigation3`) lays settings out side by
  side when the window's smallest side is at least medium (`listDetailPaneScaffoldDirective`), so tablets do in any
  orientation and phones never do. The root settings entry is always `metaDataOf(SettingsListPane)` (it brings the
  `SettingDetailPlaceholder` shown while nothing is opened). Build every sub-page with `backStack.settingsSubPageEntry`
  in `MainNavHost`: the last entry gets `DetailPane` and earlier ones `SettingsListPane`, so at any depth the last two
  settings screens show as list | detail (A > B > C shows B | C, back shows A | B). This is why the strategy uses
  `BackNavigationBehavior.PopLatest`. Open a page with `backStack.replaceAbove(currentDestination, next)` so it replaces
  the detail already shown instead of stacking on it. The helper hides the back button of whatever is drawn in the detail
  pane while the list pane is beside it (read from the pane, not the back stack, to avoid a flicker). A page opened from
  the root list and shown beside it is that list's selection, not a step: back, like the root's back button, leaves the
  settings at once (`leaveSettings`, through a `BackHandler` in the root entry while `isListBesideDetail()`) instead of
  returning to the placeholder; deeper pages still go back one level. On compact windows the strategy steps aside and
  entries display one at a time as before. `rememberListDetailPaneInsetsNavEntryDecorator` consumes the window insets of
  the sides where a pane meets another one shown beside it, so pane screens keep their default `Scaffold` insets and
  only pad the sides on a window edge.
- **Sharing a ViewModel between a parent entry and a child entry**: the child's key carries its parent
  (`AttendeeSearch(parent)`), and its metadata uses `SharedViewModelStoreNavEntryDecorator.parent(parent.toContentKey())`.
  The parent entry must set `contentKey = destination.toContentKey()`, so both resolve the same store. The child reads the
  parent's store through `LocalSharedViewModelStoreOwner.current`, passed as a default parameter
  (`viewModel(LocalSharedViewModelStoreOwner.current)`); the parent calls plain `viewModel()`. Currently used for
  `EventDetailSharedDataViewModel` (the event loaded by EventDetail, reused by EventEdit), `EventFormViewModel` (below),
  and `EventDetailViewModel`, whose `AttendeesSearchState` `EditableAttendeesSearchScreen` edits.
- **Event form state**: `EventFormViewModel` holds the `EventFormState` of a `NavDestination.EventForm.EventCreation` /
  `EventEdit` as `formState`, `null` until the form's screen initializes it, in that destination's own store.
  `EventFormState` holds one state per field, like Material state holders: the title's `TextFieldState`, the participants'
  `SnapshotStateSet`, the notifications' `SnapshotStateList`, a `MutableState` for each other field, and the dates'
  `DateAndTimeState`. It also holds the selected `calendar` itself and the calendars it can be put in, and builds
  `toEventDraft()`. `EventCreation.mode` (`EventCreationMode`) picks how a new event starts on its `date`: `Empty`
  from `EventFormState.default`, `Duplicate(occurrenceId, date)` from that event's fields moved to `date`. `TimeRange(start, end)` from a time slot pressed or drawn on the Day or MultiDays timeline, with the settings' default event duration (`TimelineScreenState.newEventDuration`, an `EventDurationUiState` whose drawing waits for it to be `Loaded`) as its initial length. The ViewModel saves it under one `SavedStateHandle` key
  through `saveable` and `EventFormState.Saver` (`EventFormStateSaver.kt`: one constant key per field, delegating to each
  state's own saver or `autoSaver` where one exists), read live from the states when Android saves, and restores it when the
  ViewModel is created, so a child screen restored alone after a process death still gets it. The form's screen initializes
  it with `initCreation(date)` / `initEdition(event)`, which only run once per ViewModel instance; a restored form wins over
  the loaded one, so no saved "initialized" flag is needed. Editing also saves the initial `EventDraft` directly in
  `SavedStateHandle` so the submit button can compare against it after restoration. The calendars the form can be put in
  are never saved (empty after a restoration), and `EventFormState.selectCalendar` makes a new event's owner follow the selected calendar. A new
  form field goes in `EventFormState` (its constructor, state and `default` / `toEventDraft`), its key in
  `EventFormStateSaver.kt`, `initEdition`, and the `EventForm` composable. The edit screen calls `initEdition` from a
  `LaunchedEffect` once `EventDetailSharedDataViewModel` has loaded the event. Each form screen combines its sources into a
  single private screen state (`EventCreationScreenState`, `EventEditScreenState`) that its stateless content draws:
  `Success` only once `formState` is there (and the initial draft for editing). `EventCreationViewModel` /
  `EventEditViewModel` only keep the calendars' availability (creation) and the submission.
- **Screens opened by the event form** (time zone, custom reminder, attendees, location) follow the screens' usual split: a public
  composable reading `EventFormViewModel` from its parent's store (`viewModel(LocalSharedViewModelStoreOwner.current)` as a
  default parameter; its `formState` is `null` until the form is loaded), and a private stateless one taking initial values,
  keeping its own draft until submitted, and reporting it through `onSubmit`-like callbacks before calling `goBack`. The
  public one writes the result to the form's states. The attendees search edits the form's participants set directly,
  without any copy. Their key carries the form's destination as `parent` (plus navigation-only arguments such as
  `isStart`), which only selects the store they share.
- **DI**: Metro `@DependencyGraph` (`AppGraph`) scoped to `AppScope`. ViewModels are auto-registered
  via multibinding (`@ContributesIntoMap` + `@ViewModelKey`) and resolved through the `metrox-viewmodel`
  `MetroViewModelFactory` (exposed as `metroViewModelFactory` by the `ViewModelGraph` the graph implements,
  bound concretely by `CalendarViewModelFactory`), set as `defaultViewModelProviderFactory` in `MainActivity`.
  In Composables, use the standard `viewModel<MyViewModel>()` from `androidx.lifecycle.viewmodel.compose`.
- **Edge-to-edge**: Call `enableEdgeToEdge()` in `onCreate` before `setContent` (already wired in `MainActivity`).
- **Event reminders**: `AlarmScheduler` (`AppScope` singleton, started from `MainApplication`) mirrors
  `CalendarManager.observeUpcomingAlarms` (device alarms only: `DISPLAY` / `AUDIO`, max 400 over 30 days) into exact
  `AlarmManager` alarms. `AlarmReceiver` posts the notification (tap opens `EventDetail`; a "Join kMeet" action opens the
  meeting when the event has a meet room, its URL read from `CalendarManager.getOccurrence` when it fires, capped at 1 s,
  since `EventSummary` only carries `hasMeetRoom`; for a place, not a bookable room, an "Open map" action opens its
  `mapsQuery` straight in a maps app, computed at registration; until the event ends, a "Remind in 5 min" action dismisses
  it and fires the reminder again after `AlarmReceiver.SNOOZE_DELAY`, under its own `calendar://alarm-snooze/` URI so the
  alarms sync leaves it alone, and lost on reboot like retries), `BootReceiver` reschedules on
  boot, app update, time / time zone change and once exact alarm access is granted. The 30-day window doesn't follow the
  clock, so each refresh also sets an inexact, non-wakeup `ACTION_REFRESH_ALARMS` alarm one day later (handled by
  `AlarmReceiver`) to move it forward. Alarms, snoozes and retries all go through `AlarmScheduler.scheduleReminder`, which
  registers a reminder intent, exact when allowed (retries stay inexact).
  Reminders go to one notification channel per calendar (`CalendarNotificationChannels`, started from `MainApplication`),
  grouped per account under its email, like Mail's per-mailbox channels. Channels follow `CalendarManager.observeCalendars`:
  created / renamed with their calendar and deleted with it (a channel created again gets its settings back). Each alarm
  carries its calendar ID (`EventSummary.calendarId`), and `AlarmReceiver` creates the channel if it's still missing
  (capped at 1 s) since a notification on an unknown channel is dropped.
  Each process registers every alarm once (the system may have dropped them while it was dead: force stop, hibernation,
  revoked exact alarm access), then only registers alarms whose content (`AlarmRegistration`) changed. Failed
  registrations aren't kept (neither in memory nor in the persisted `scheduledAlarmIds`), so they're retried next sync,
  and are cancelled, since a failed replacement may leave the previous alarm in place.
  Receivers await `AlarmScheduler.syncUpcomingAlarms` (capped at 8 s, within their `goAsync()` budget) before finishing:
  a process started for a broadcast may be killed or frozen as soon as it's over.
  The `POST_NOTIFICATIONS` runtime permission (Android 13+) is only requested by the onboarding's notifications step;
  `AlarmReceiver` skips posting while notifications are disabled. Exact alarms need no request: `USE_EXACT_ALARM` on API 33+, `SCHEDULE_EXACT_ALARM` on API 31–32 (falls
  back to inexact alarms while the user revokes it; exactness is part of `AlarmRegistration`, so they're all registered
  again as exact ones once it's granted back).
  Notification small icons use ESDS vectors rendered by `ImageVector.toBitmap` into white-on-transparent bitmaps,
  wrapped in `IconCompat`; this works without an attached Compose UI, including from `AlarmReceiver`.
- **Invitation notifications**: `InvitationNotifier` (`AppScope` singleton, started from `MainApplication`) posts one
  notification per `InvitationChange` its `InvitationChangesSource` reports: a `NewInvitation` (the event's date or
  recurrence, timing, place and organizer) or an `AttendeeReplied` (accepted, declined or tentative, and who replied),
  tagged per occurrence (and attendee) so a later change replaces it. They go to their own `event_invitations` channel,
  skipped while notifications are disabled, read the event through `CalendarManager.getOccurrence` in the settings time
  zone, and open `EventDetail` on tap. Their large icon is the organizer's (new invitation) or the attendee's (reply)
  avatar, from `InvitationAvatarLoader`: the contact photo through `AppAvatarFinder`'s Coil loader, else initials drawn
  by Core's `generateInitialsAvatarBitmap` (like Mail's notifications) on the app's avatar colors. A new invitation offers
  Yes / Maybe / No actions, handled by `InvitationReplyReceiver`: it cancels the notification, replies through
  `BackgroundEventComposer.updateParticipationStatus` (to the whole series for a recurring event, the event itself
  otherwise) and posts the notification again if that fails. The production `SyncInvitationChangesSource` reports
  nothing yet: it waits for the KMP sync to report which invitations and replies it received. Until then, debug builds
  show them through `DebugInvitationReceiver` (`app/src/debug`): `adb shell am broadcast -n
  com.infomaniak.calendar/.notification.invitation.DebugInvitationReceiver` notifies a new invitation to the next event
  with attendees, `--es occurrenceId <OccurrenceId.value>` picks the event, `--es status accepted|declined|tentative`
  notifies a reply instead, from `--es attendee <email>` or the event's first attendee.
- **Opening the app on a destination**: notifications and widgets open `MainActivity` with a `PendingDestination`
  intent (`PendingDestination.toIntent`, its own `calendar://` data per destination so PendingIntents don't merge).
  `MainActivity` keeps it (saved across recreation, ignored when launched from recents since the task replays it) until
  the user is connected and no `NavDestination.Onboarding` screen is left in the back stack (login, account import,
  permissions), then navigates: `Today` sets the shared visible date to today and replaces the root with the day
  view, `EventCreation` (on today) and `EventDetail` are pushed. `Today` and `EventCreation` carry no date: today is read in
  the settings time zone when navigating, so a widget not redrawn since midnight can't open yesterday. The activity is
  exported: unreadable extras are ignored.
- **Next event widget** (`widget/nextEvent/`, Jetpack Glance): a fixed 2×2 widget (`resizeMode="none"`;
  `SizeMode.Exact`, drawn at the size the launcher gives its cells: an abbreviated weekday below `NextEventWidgetWideWidth`,
  a compact layout below `NextEventWidgetRegularHeight`; the timing may wrap on 2 lines, measured from its
  formatted text, localized all-day label included), and its timing's format is picked by `widgetTimingFormat`
  (`NextEventTimingFormat`): in a wide widget, a timed event ending on another date than its start's (its actual end,
  midnight included) shows its dates and times, otherwise its times only; a narrow widget shows only the dates of an
  event during which 24 hours or more elapse (`NextEventUi.lastsADayOrMore`, from its `duration` between instants) or
  ending on another day at its start's time (23 hours across a DST change), up to its exclusive end
  (`NextEventUi.lastDay`: an event ending at midnight ends on the day before, a single date if it's its start's),
  otherwise its times only, even across midnight) showing today (settings time zone) with a "+" creating an event on it,
  over the next event within 30 days (`NextEventFinder`, on the first day with an ongoing or upcoming event: an ongoing
  event stays until its end; that day's timed events come first, its all-day ones, always labelled "All day", only shown
  once no timed one is left; ongoing events, and upcoming ones starting together, favor the account's primary calendar
  (`Calendar.isDefaultCalendar`), then an event including the account user (`EventSummary.myStatus != null`, matched
  by CalendarCore against the account's emails), then the one started first, then the end-time and occurrence order,
  the widget refreshing when such a favored event starts during the shown one. Only confirmed events are shown: neither
  cancelled nor tentative, and accepted, still awaiting an answer or not an invitation;
  "Tomorrow" or its short date with day name and month, Foundation's `formatShortDateWithDayName`, above it when not today), or "No event" (also when
  logged out). Taps open the day view on today, the event creation on today or the event detail. The event card fills
  the rest of the widget, its texts at the top and its quick actions (`NextEventUi.actions`: joining its kMeet room,
  only a parsed https link with a host, opened as a `BROWSABLE` view, then opening its place in a maps app with the event
  detail's `geo:` query, the shared `EventSummary.mapsQuery()`) as round accent buttons at the bottom end, their icon
  black or white by the WCAG contrast ratio. They open the other app straight from the widget, and are only offered
  when an app resolves their intent (the manifest's `<queries>` for `geo` views and browsable `https` ones). Each button
  is laid over the card with a touch area larger than its circle, the texts leaving its room: an ESDS icon token sizes
  its icon (`icon.sizeMd`, or `icon.sizeXs` for small buttons), the circle adding an even spacing margin around it.
  Neighbouring buttons are 8 dp apart, so regular (32 dp) ones keep 40 dp wide touch areas. The buttons are small on compact
  cards, or when the regular ones would reach past the texts' start (`nextEventHasSmallActions`). On narrow widgets
  (under 180 dp), the directions button stands for the location, which is hidden to leave the buttons and the title
  its room (`isLocationInActions`), unless it still fits above the buttons without costing the title a line, or the buttons don't fit. Ripples stay round on
  every API level (the "+" button is a 40 dp circle, 24 dp icon, with 4 dp of touch area on each side, smaller when compact): the action buttons and the "+" button, whose touch areas are larger than their circles, turn off
  their touch area's ripple (`widget_no_ripple`) and draw `widget_circle_ripple` over their circle instead; the touch
  area's pressed state reaches the circle, which isn't clickable itself. `NextEventCardLayout`
  fits the texts and buttons in the card's free height, from their widths and heights (`nextEventCardTextWidth`,
  `nextEventCardTextHeight`, `nextEventActionsWidth`), the timing's lines reserved before the title grows. Glance
  doesn't measure its texts: their heights are estimated from the font size scaled by the user's font scale
  (`NextEventTextMeasures`, from the font's metrics checked on device), and their lines measured by a
  `NextEventLineCounter`: `measuringLineCounter` lays them out in a `StaticLayout` with a default-theme TextView's paint,
  line breaking and hyphenation, bold for the title, the timing a dp narrower so a launcher font a bit wider never clips
  it (unit tests inject a fake counter; `NextEventLineCounterTest`, instrumented, checks the real one). The buttons go on their own row, else beside the location while it
  keeps a readable width, else on their own row instead of the location, else they are left out. They never go beside
  the timing, which always shows in full. The title, two lines at most (`NextEventCardLayout.TitleMaxLines`) so the
  buttons keep their room, and the location then wrap over the lines still free, one at a time
  while they need some (a text needing fewer leaves its lines to the other), then in case the launcher lays them out longer
  (`titleMaxLines`, `locationMaxLines`), ellipsized only past them. `NextEventRepository`
  (app-scoped) observes `CalendarManager.observeDaySlices` in `TimeZoneManager.timeZone` and `observeCalendars` for
  primary-calendar changes, and, for the event shown only,
  its kMeet URL (`observeOccurrence`, as a summary only tells if it has a room), restarted when the shown event changes;
  not read within 2 s, below the updater's whole-state timeout, the event is first published with the last URL observed
  for it (`LastKnownValue`, forgotten once its room is removed), so a URL read late still reaches the refresh it triggers. `NextEventWidgetUpdater`
  (started from `MainApplication`) owns the drawn `state` (dropped as soon as `onDisabled` reports the last widget
  removed, a run that read it before then not publishing it; the widget waits for one before `provideContent`) and
  refreshes through a single worker (`CoalescedRequests`): triggers only request a refresh, coalesced while one runs.
  They are the repository's changes, collected only while widgets exist (and again from each new day or event a run reads,
  so its 30 days range and the observed kMeet room follow), `NextEventWidgetReceiver` (`onUpdate` / `onEnabled` /
  `onDisabled`, exported for system widget broadcasts and protected by `android.permission.BIND_APPWIDGET`), and the
  non-exported
  `NextEventWidgetRefreshReceiver` and `BootReceiver` (boot, time / format / time zone change; side by side with the
  reminders sync), which await it within `BroadcastRefreshTimeout`. Each run arms a 15 min inexact retry first (its own
  alarm, so the previous transition keeps its deadline), then reads the state at that time (`loadState`, bounded),
  replaces the transition alarm with the one it calls for, draws it (`updateAll`) and only then cancels the retry, if
  the transition alarm was registered, so a timeout or failure never loses an alarm. The transition alarm is non-wakeup,
  exact when `AlarmScheduler.canScheduleExactAlarms()` allows it (inexact if that fails, doubled by an inexact one on
  API 31–32, where revoking the access silently cancels exact alarms), at `NextEventWidgetState.nextRefresh`
  (`NextEventFinder.nextRefresh`: the shown event's start, or its end once started, or midnight if sooner; data changes
  come through the observed flow). A configuration change (an app language picked in the system settings sends no
  broadcast) requests a run too, which publishes `NextEventWidgetFormatting` (locales, 12/24 h, and the font scale, bold
  text setting and display density the card's lines are measured with): the content is keyed on it, as an unchanged
  state wouldn't compose it again in the new language or measure its lines again. It also tracks night mode and the
  system contrast level (a `UiModeManager` listener requests a refresh while the process runs): both Glance day/night
  palettes and event-card surfaces use the selected contrast. The create button has a 48 dp wide touch area as tall as
  its circle, preserving the card's space in the compact layout. Glance can't round corners before API 31:
  backgrounds are tinted drawables (`widget_*`). Event colors come from the KMP event colors, like `EventItem`'s.
  Previews use Glance's `@Preview`.
- **Shared logic**: Prefer reusing models / logic from `com.infomaniak.multiplatform_calendar.*` instead of duplicating
  Android-only equivalents.
  KMP's `EventDaySlice` spans `startDate` through `endDate`; the app identifies each slice by its occurrence and
  `startDate`, while `displayStart` / `displayEnd` provide its display bounds.
- **KISS / SOLID**: Keep Composables focused; extract reusable pieces into small `@Composable` functions.

### CalDAV client configuration

`MainApplication.initCaldavClient()` installs `CaldavClientConfig` into the Rust CalDAV client at startup
(`configureCaldavClient()`, from `:CalendarKmpDav`). It sets the `User-Agent` and, in debug, the proxy interception
below; timeouts and pool settings stay at the library defaults until a measurement justifies otherwise. The call is
cheap and stays synchronous in `onCreate()`: it must land before the first CalDAV request.

**Debugging CalDAV traffic**: those requests are issued by Rust, not OkHttp, so they ignore the system proxy
and `network_security_config.xml`. To route them through Proxyman/Charles/mitmproxy, export the proxy's root CA
in PEM form to `app/src/debug/assets/certificates/` — any file name works, as long as it ends with `.pem`. That
directory's content is **git-ignored**: these tools generate one certificate per machine, so they are
per-developer files, not shared assets — never commit them.

The presence of at least one certificate is what **opts in**: without it HTTPS would fail anyway, since the
bridge's TLS store ignores user-installed certificates. The proxy address defaults to the host machine as seen
from an emulator; for a physical device, override it in `local.properties` (git-ignored):

```properties
caldavDebugProxyUrl=http://<machine LAN address>:9090
```

The proxy is probed once at startup: when it is unreachable, the client connects directly and logs a warning, so
start the proxy, then restart the app to intercept. See `CaldavDebugConfig`.

The Rust bridge ships the interception code in every build; the app keeps it **debug-only, by construction**
rather than by a runtime `if`:

| Piece | Where |
|---|---|
| `CaldavDebugConfig` implementation | `src/debug/kotlin/…` — `src/release/kotlin/…` holds a stub returning `null` |
| `CALDAV_DEBUG_PROXY_URL` | declared on the `debug` build type only, so it doesn't exist in release |
| The root CA assets | live in the `debug` source set only, so they are absent from release APKs |

When touching `CaldavDebugConfig`, keep the debug and release declarations in sync: they are two separate
files and only the variant being compiled is checked.

### Planning scroll position

- Every date has a fixed item index (`PlanningTimeline`), so loading events never moves the list: the initial position,
  the jumps (`ProcessJumpRequests`) and the reported visible date (`ReportVisibleDate`) are plain index ↔ date conversions.
- `VisibleEventsManager` observes the days around the shared visible date, and only moves that window once the visible
  date nears one of its edges. The planning and `DayEventsLoader` both derive their UI from it, so switching views reuses
  the loaded events; the day pager spans `NAVIGABLE_DATES`. A day outside the window shows no event until it is loaded.

### Commands

```bash
# Build debug
./gradlew :app:assembleDebug

# Build release
./gradlew :app:assembleRelease

# Run unit tests
./gradlew :app:testDebugUnitTest

# Run instrumented / Compose UI tests (device or emulator required)
./gradlew :app:connectedDebugAndroidTest

# Install on a connected device
./gradlew :app:installDebug

# Clean
./gradlew clean
```

### Code Style

**General:**

- Official Kotlin code style enforced through `kotlin.code.style=official` in `gradle.properties`.
- Use Android Studio's default Kotlin formatter; no extra linter is configured at this time — keep diffs clean.

**Line Length:**

- Aim for **130 characters** per line maximum for Kotlin files.
- Exceptions: long string literals, URLs, and import statements.

**Blank Lines:**

- Never use more than 1 consecutive blank line.
- Add 1 blank line after an early `return` statement.

**Copyright Headers:**

- Required in **all** Kotlin source files (and any non-generated XML where applicable).
- Format used across the codebase (see `MainActivity.kt`, `app/build.gradle.kts`):
  ```
  /*
   * Infomaniak Calendar - Android
   * Copyright (C) YYYY Infomaniak Network SA
   *
   * This program is free software: you can redistribute it and/or modify
   * it under the terms of the GNU General Public License as published by
   * the Free Software Foundation, either version 3 of the License, or
   * (at your option) any later version.
   *
   * ...full GPLv3 header...
   */
  ```
- Use a range when a file spans multiple years: `Copyright (C) 2026-2027 Infomaniak Network SA`.
- **No blank line between the copyright block and the `package` declaration.**

**Naming:**

- Classes / Composables / enums: PascalCase (`MainActivity`, `CalendarTheme`, `HomeViewModel`).
- Functions / properties: camelCase (`enableEdgeToEdge`, `viewModelFactory`).
- Packages: single word if possible  (`com.infomaniak.calendar.ui.theme`) or camelCase if not possible in one word.
- Enum entries: PascalCase for new enums (`Home`, `Favorites`). Existing entries that are persisted (e.g., to
  `SharedPreferences`) must not be renamed.
- Resource IDs (drawables, mipmaps, layouts, etc.): snake_case (`ic_home`, `ic_account_box`).
- String resource names: keep the existing camelCase pattern (`dayTitle`, `planningTitle`).

**Control Flow:**

```kotlin
// Trivial statements: prefer one-line (under 130 chars)
if (condition) return result

// Trivial if/else: prefer one-line
val color = if (isDark) darkColor else lightColor

// Non-trivial: always use braces + newlines
if (condition) {
    doSomething()
    doAnotherThing()
}
```

**Jetpack Compose:**

```kotlin
// One parameter: one line (if under 130 chars)
@Composable
fun MyComponent(name: String) {
    Text("Hello $name!")
}

// Multiple parameters: each on its own line with trailing comma
@Composable
fun MyComponent(
    name: String,
    modifier: Modifier = Modifier,
) {
    Text(text = "Hello $name!", modifier = modifier)
}
```

- Always accept `modifier: Modifier = Modifier` as the first optional parameter for reusable Composables.
- Every UI component must have a Compose `@Preview` in the same file, covering meaningful states and useful design cases.
- Place theme tokens in `ui/theme/` and use `CalendarTheme { ... }` as the outermost wrapper in every entry point and
  preview.

**Resources (XML):**

- Remove `fillColor="#00000000"` entries (invisible colors auto-added by Figma exports).
- Run Android Studio's "Reformat Code" on `res/drawable/` before committing icon changes.
- Keep `values/` and `values-night/` in sync for any new color / theme attribute.
- Localization: supported app languages are limited via `androidResources.localeFilters` in `app/build.gradle.kts`, and
  `generateLocaleConfig = true` produces the locale config so users can pick a per-app language (Android 13+ system
  setting). When adding or removing a `values-<lang>/` folder, update `localeFilters` accordingly.

### UI Development

- **Compose-first**: All new screens are Compose. Do not introduce XML layouts or ViewBinding.
- **Material 3**: Use `androidx.compose.material3.*` components.
- **Theming**: Wrap content in `CalendarTheme`. Add new tokens to `ui/theme/Color.kt`, `Type.kt`, and `Theme.kt`.
- **Edge-to-edge & insets**: Honor `Scaffold` inner padding (see `Modifier.padding(innerPadding)`); do not hardcode
  system bar insets.
- **Overlaid top bars**: A screen whose content scrolls behind its top bar uses `OverlaidTopBarScaffold`
  (`ui/component/`) instead of `Scaffold`. It has the same shape as a `Scaffold`, and owns the details that go with
  overlaying: the top bar is drawn over the content and keeps the top window insets, and the content padding it hands
  out already includes the measured top bar height. Do not re-implement that per screen.
- **Visible date**: `VisibleDateManager` owns one app-scoped `MutableState<LocalDate>` and exposes its changes through
  `snapshotFlow` for date-dependent queries. `MainViewModel` binds the manager to `SavedStateHandle` under
  `"visibleDate"`; the saved-state provider stores the date string in a `Bundle` under the same key, and binding restores
  it when present. Restoration only initializes a fresh manager. `MainActivity` passes the same mutable state to Foundation's
  `VisibleDayState`, provided through `LocalVisibleDayState`. Months are derived in `VisibleMonthManager`: its
  `loadedMonths` (the visible one and its neighbours) feed both the mini calendar's dots and the Month view; screens do not
  report them separately. Jump commands remain independent of the date the content reaches.

### Testing

- **Unit Tests**: `app/src/test/kotlin/com/infomaniak/calendar/`
    - JUnit 4 (`libs.junit`). Add MockK or other tools through the version catalog if needed.
- **UI / Instrumented Tests**: `app/src/androidTest/kotlin/com/infomaniak/calendar/`
    - Compose UI Test (`androidx-compose-ui-test-junit4`) and Espresso (`androidx-espresso-core`).
    - Use `createAndroidComposeRule` / `createComposeRule` for Composable tests.
- **Naming**: `*Test.kt` for unit tests, `*Test.kt` / `*InstrumentedTest.kt` for androidTest.
- Keep tests deterministic — avoid relying on real time/network; mock collaborators from the KMP module when possible.

### Dependencies & Version Catalogs

- App dependencies are declared in `gradle/libs.versions.toml` (accessed via the `libs` accessor).
- The KMP submodule exposes `multiplatform-calendar/gradle/kmpCalendar.versions.toml` as the `kmpCalendar` catalog
  (see root `settings.gradle.kts`). Use it for plugin/library coordinates shared with the KMP world.
- The `multiplatform-calendar` library is consumed as the published `CalendarCore` artifact
  (`libs.infomaniak.multiplatform.calendar.core`, version `calendarCore`). With `useCalendarCoreCompositeBuild=true`,
  the submodule is included as a composite build instead and its `:CalendarCore` project substitutes the
  `com.infomaniak.multiplaform-calendar:CalendarCore` coordinate (`libs.infomaniak.multiplatform.calendar.core.submodule`).
  `:CalendarKmpDav` (CalDAV bridge) comes transitively through `CalendarCore`'s `api`.
- When adding a dependency:
    1. Add the version to `[versions]`, the coordinate to `[libraries]` (or `[plugins]`), in `libs.versions.toml`.
    2. Reference it as `libs.<group>.<name>` in `app/build.gradle.kts`.
    3. Avoid hard-coded versions in module build files.

### Environment

- **JDK**: 17 or later (see root `README.md`).
- **Gradle**: Wrapper is committed; always invoke `./gradlew`. AGP 9 / Gradle 9 (see root `AGENTS.md` for cross-module
  version alignment rules with the `Core` and `multiplatform-calendar` submodules).
- **Kotlin plugin**: AGP 9's built-in Kotlin support is used — do **not** apply `core.plugins.kotlin.android` /
  `org.jetbrains.kotlin.android` in any Android module's `plugins {}` block (applying it fails the build since it is no
  longer required, see https://kotl.in/gradle/agp-built-in-kotlin).
- **Configuration cache**: Enabled (`org.gradle.configuration-cache=true`). Keep build scripts cache-compatible (no
  `Task.project` access at execution time, etc.).
- **`local.properties`**: Auto-generated by Android Studio (SDK path). Never commit.
- **`env.properties`**: Holds the `sentryAuthToken` used by the Sentry Gradle plugin (see `env.example.properties`). Git-ignored;
  required for `release` builds (the build fails fast otherwise), optional for debug builds.
- **Analytics & crash reporting**: Sentry (`io.sentry.dsn` + `auto-init=false` in the manifest, initialised via Core's
  `configureSentry` in `MainApplication`) and Matomo (`MatomoCalendar`, built on Core's `Matomo` module).
  Each tracker's consent, edited in the "Data management" setting (`SettingTrackerViewModel`), has a single source:
  `SettingsDataValues.isSentryAuthorized` for Sentry, read by `MainApplication`'s Sentry filter, and Matomo's own SDK
  for Matomo (`MatomoCalendar.tracker.isOptOut`, which it persists itself), as in the other Infomaniak apps.
  `MainApplication` starts Sentry only once that choice is read: Core sets Sentry's session tracking from it at start,
  so a refusal stops error reports at once and sessions from the next launch. It attaches the accounts (Sentry user and
  `AccountIds` tag) only then, as Sentry ignores what is set before it starts. Session Replay is always off (Core).
- **Submodule**: Run `git submodule update --init --recursive` after a fresh clone before building.

## Learned Preferences

*Add project-specific corrections here as they occur.*

**ViewModel DI pattern:**

Every new ViewModel needs three annotations — no changes to `AppGraph` required:

```kotlin
@Inject
@ContributesIntoMap(AppScope::class)
@ViewModelKey
class MyViewModel(...) : ViewModel()
```

`@ViewModelKey` comes from `dev.zacsweers.metrox.viewmodel` and needs no class argument (implicit class
key). In Composables, use the standard `viewModel<MyViewModel>()`. The metrox `MetroViewModelFactory`
(exposed as `metroViewModelFactory` and set as `defaultViewModelProviderFactory` in `MainActivity`)
resolves the VM from the multibinding map automatically.

**ViewModel that needs a `SavedStateHandle` (assisted injection):**

`SavedStateHandle` isn't a graph binding — it comes from the `CreationExtras` handed in at ViewModel
creation time. Use assisted injection with the metrox `ViewModelAssistedFactory`:

```kotlin
@AssistedInject
class MyViewModel(
    @Assisted savedStateHandle: SavedStateHandle,
    private val someDependency: SomeDependency,
) : ViewModel() {

    @AssistedFactory
    @ViewModelAssistedFactoryKey(MyViewModel::class)
    @ContributesIntoMap(AppScope::class)
    fun interface Factory : ViewModelAssistedFactory {
        override fun create(extras: CreationExtras): MyViewModel = create(extras.createSavedStateHandle())

        fun create(@Assisted savedStateHandle: SavedStateHandle): MyViewModel
    }
}
```

`ViewModelAssistedFactory` / `ViewModelAssistedFactoryKey` come from `dev.zacsweers.metrox.viewmodel`.
The `@AssistedFactory` (not the ViewModel class) carries `@ContributesIntoMap` +
`@ViewModelAssistedFactoryKey`, and is resolved from the assisted-factory multibinding map by the metrox
`MetroViewModelFactory`. Composable usage is unchanged: `viewModel<MyViewModel>()`.

**WorkManager (Metro-injected) Worker pattern:**

WorkManager uses on-demand initialization: the default `WorkManagerInitializer` is removed in
`AndroidManifest.xml` and `MainApplication` (via `MetroApplication`) implements `Configuration.Provider`,
supplying `appGraph.workerFactory` (the `MetroWorkerFactory`). A `ListenableWorker` is DI-built by
declaring an assisted `@AssistedInject` constructor plus a nested factory bound into the worker
multibinding map:

```kotlin
@AssistedInject
class MyWorker(
    appContext: Context,
    @Assisted params: WorkerParameters,
    private val someDependency: SomeDependency,
) : AbstractWorker(appContext, params) {

    @MetroWorker(MyWorker::class)
    @ContributesIntoMap(scope = AppScope::class, binding = binding<WorkerInstanceFactory<*>>())
    @AssistedFactory
    abstract class Factory : WorkerInstanceFactory<MyWorker>
}
```

`MetroWorker`, `WorkerInstanceFactory`, `MetroWorkerFactory` and `WorkerGraphProvider` live in
`di/metroAndroidExtensions/worker/`; `AppGraph` gets the worker support by implementing
`AndroidComponentProvider`.

**Kotlin Control Flow:**

- One-line `if` / `if/else` for trivial expressions within the line-length limit.
- Braces + newlines for any non-trivial branch.

**Jetpack Compose:**

- Single-parameter Composables may stay on one line when within the line limit.
- Always thread `Modifier` through reusable Composables.

**Resources (XML):**

- Strip Figma-generated `fillColor="#00000000"` attributes.
- Reformat drawables with Android Studio before committing.

## Self-correction

1. **Stale Map**: Update the Context Map when new packages, screens, or top-level files appear under `app/`.
2. **New Norms**: Add user corrections to "Learned Preferences" immediately.
3. **Reference Submodule**: When touching imports from `com.infomaniak.multiplatform_calendar.*`, remember the source
   lives in the `multiplatform-calendar` repository — coordinate changes there, not in `app/`.
4. **Always document architecture changes here**: Any change to the app's architecture, module layout, navigation,
   theming approach, conventions, commands, testing setup, or anything else that future agents should know about
   **must** be reflected in this `app/AGENTS.md` (or the root `AGENTS.md` if it is cross-cutting) as part of the same
   change. Treat AGENTS.md as part of the deliverable, not as optional documentation.
