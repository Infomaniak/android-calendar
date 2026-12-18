# android-calendar

## Table of Contents

- [Prerequisites](#prerequisites)
- [Getting Started](#getting-started)
- [Build Modes](#build-modes)
- [Contributing](#contributing)
- [License](#license)

## Prerequisites

Before you begin, ensure you have met the following requirements:

- You are using a Linux, macOS, or Windows machine.
- You have installed Java Development Kit (JDK) 17 or later.
- You have Android Studio installed.
- You have an active internet connection to download project dependencies.

## Getting Started

Clone the repository with its submodules:

```bash
git clone --recurse-submodules <repo-url>
```

Or, after a plain clone:

```bash
git submodule update --init --recursive
```

Then open the project in Android Studio and let Gradle sync.

## Build Modes

The app depends on the `multiplatform-calendar` KMP library. Two modes are available:

### Default — Published AARs (Maven repositories)

No configuration needed. Gradle resolves `com.infomaniak.multiplatform_calendar:CalendarCore` (and `com.infomaniak.designsystem` artifacts) from our self-hosted Reposilite repositories (releases + snapshots).

### Local source — Composite build (for KMP development)

When you need to work on the `multiplatform-calendar` submodule alongside the app, you can tell Gradle
to compile the submodule from source and substitute the published AARs at build time.

Add the following line to your `local.properties` (this file is git-ignored and never committed):

```properties
useCalendarCoreCompositeBuild=true
```

With this flag set, Gradle will:
1. Include `multiplatform-calendar/` as a composite build.
2. Substitute `com.infomaniak.multiplaform-calendar:CalendarCore` → local `:CalendarCore` project.

Remove the line (or set it to `false`) to switch back to the published AARs.

### Firebase push for two-factor approval (`standard` only)

The Calendar Android Firebase configuration (project `infomaniak-calendar`, client `com.infomaniak.calendar`) is
committed at `app/src/standard/google-services.json`; don't replace it with another app's configuration. The Google
Services plugin is applied from the `standard` flavor and reads it to generate that variant's Firebase resources; its
`fdroid` tasks are disabled, so `fdroid` gets neither these resources nor the Firebase SDK. Both variants retain local
event reminders and check for pending approvals when brought to the foreground.

The backend must accept Calendar device registrations through `/1/devices/register` and replace the topics for
each authenticated account/device (including an empty list when notifications are disabled). Use the matching Calendar
Firebase project and its FCM HTTP v1 sending credentials. Target only tokens registered for that account and the
`2fa:push_challenge` backend topic; remove obsolete bindings on token replacement or account/device revocation.
Send a data-only Android message with `type=2fa:push_challenge:approval` and a decimal `user_id`, and set the Android
FCM TTL to match the challenge's remaining lifetime. No backend credentials belong in the app.

## Contributing

If you see a bug or an enhancement point, feel free to create an issue, so that we can discuss it. Once approved, we or you (
depending on the priority of the bug/improvement) will take care of the issue and apply a merge request. Please, don't do a merge
request before creating an issue.

## License

This project is under GPLv3 license. See the LICENSE file for more details.
