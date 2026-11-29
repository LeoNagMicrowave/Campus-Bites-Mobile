# Campus Bites verification

Implementation authorized and performed on 2026-11-29. The reviewed specification is in SPECIFICATION.md; the original Downloads/todo.md was updated with the same review resolutions.

## Implemented scope

- Native Compose buyer, approved seller and administrator flows using a fresh Room database.
- Operator-led single-admin setup, buyer registration, login, profile/password/settings changes and in-memory sessions.
- Seller application/rejection/reapplication/approval, listing images and independent removal/hiding/suspension states.
- Product search/category filtering, immutable single-product cash-on-pickup orders, stock reservation/release/consumption and full status history.
- Private local conversations, purchase/sales history, derived statistics and append-only moderation logs.
- Revision checks for stale stock/content forms, purchase reconfirmation, unique placement/send tokens and session-generation isolation.
- Feature packages, version catalog, schema 1 export, backup exclusions, README and debug/test APKs.

No desktop application was modified. No runtime demo credentials, database reset or importer was added.

## Presentation refinement

The user requested removing classroom-demonstration wording from the app screens. Sign-in/setup, conversations/chat and the admin dashboard now use product-focused copy. The initial presentation refinement used “My Campus”. The subsequent CIIT configuration below supersedes that default.

The update also centers and bounds wide-screen forms, groups authentication fields in a card, improves empty states, distinguishes buyer/approved-seller/removed status colors, shows application status on Profile, preserves disabled-button contrast, adds a message character counter and allows long order confirmations to scroll.

An IDE search for classroom, demonstration and demo wording returned no matches in src/main. Documentation retains the implementation's local-storage limitations; the presentation update does not add a server or cross-device messaging.

## CIIT configuration

The user specified CIIT and ciit.edu.ph. SchoolConfig.kt now bundles these values into every installation. First run collects administrator credentials only; the school name and allowed domain are read-only in admin settings.

Registration validates the exact normalized domain in CampusService before saving any student. Legacy database domain values cannot loosen the rule. Existing accounts, orders and messages remain intact; the schema remains version 1, and the school identity shown in snapshots comes from the bundled configuration.

New regressions cover the first-run form without school fields and the real administrator setup action, registration guidance for CIIT, rejection of other domains/subdomains/suffix lookalikes despite blank legacy settings, and acceptance/normalization of uppercase CIIT addresses.

## Completed verification

The Gradle wrapper ran these tasks successfully:

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleDebugAndroidTest :app:lintDebug --console=plain
```

25 JVM tests passed with zero failures/skips:

- Seven rules tests: money parsing/formatting, identity/domain normalization, all order transitions, stock movements, release beyond the manual cap, invalid/double stock movements, salted passwords and whitespace/case preservation.
- Fourteen Room service scenarios on Robolectric SDK 35 with native SQLite: setup uniqueness/domain restriction; privacy and suspension messaging rules; fulfillment of hidden listings; service authorization; committed retries after sellout; injected write failures and transaction rollback; independent moderation states; cancellation idempotence; rejected applications/reapplication and audit rollback; obsolete sessions/admin transition denial; competing purchases; content/stock revision conflicts; release above the manual-input cap; and the immutable CIIT registration policy despite legacy settings.
- Three Compose behavior tests on Robolectric: first-run administrator setup without school/domain fields and CIIT registration guidance; login → profile → logout → second-account login without prior-account identity leakage; and saved email restoration while the password draft is cleared.
- One pre-existing starter unit test.

Room and UI scenarios are shared between JVM and androidTest runners in app/src/sharedTest. Tests use disposable in-memory databases, not retained classroom data. The instrumented test APK compiles; that does not mean device tests passed.

Android Studio rendered the marketplace phone, tablet and 1.5× font previews, plus the administrator dashboard. The phone layout uses two product columns and the enlarged-font version uses one; the category overlap found in the first preview was corrected. These are visual spot checks, not screenshot regression coverage for every screen.

Lint completed without errors. It still reports nonblocking starter-resource/style and newer-dependency-version warnings. Robolectric emits a deprecated SQLite-mode annotation warning and a JDK native-access warning; these did not fail the tests.

Reports: app/build/reports/tests/testDebugUnitTest/index.html and app/build/reports/lint-results-debug.html. XML evidence is in app/build/test-results/testDebugUnitTest.

## Device and manual acceptance still pending

No physical device was connected. A medium_phone/API 36 emulator was created, but accelerated startup failed because the Android Emulator hypervisor driver is absent. A software-emulation attempt did not yield a running device. Host virtualization settings were not changed.

The following are unverified on an actual device and must not be treated as passed:

- Instrumented Room/UI tests and a complete buyer/seller/admin airplane-mode classroom journey.
- Photo Picker grants/fallbacks, image persistence after restart and missing/corrupt image behavior under device conditions.
- Full rotation/background/foreground/process-death/force-stop flows and session/back-stack behavior on Android itself.
- TalkBack traversal, keyboard/system-bar behavior, large display scaling, landscape, all supported API levels and every screen's long-content/empty/error states.
- Fresh install and retained on-disk database reopening on Android. Schema version 1 is exported; no previous shipped version exists, so no artificial migration test was added.

## Artifacts and operation

Debug app: app/build/outputs/apk/debug/app-debug.apk. Android CLI artifact analysis confirmed package com.campusbites.app, version 1.0, version code 1; generated APK metadata confirms minimum API 26.
Instrumented tests: app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk.

Install the app, complete operator admin setup, and use user-chosen credentials. Follow the README classroom scenario. All data lives in the installation; uninstall/clear-data/device loss erases it. There is no backup/restore, password recovery, cross-device delivery or admin order override. A suspended seller can leave accepted orders blocked indefinitely, as explicitly required by the specification.
