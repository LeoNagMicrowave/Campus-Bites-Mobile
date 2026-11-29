# Campus Bites

Native Kotlin / Jetpack Compose classroom marketplace. All accounts, food listings, orders, images, moderation decisions and messages belong to one Android installation. There is no server, cross-device sync, email ownership verification, push delivery or online payment.

## Collaboration

See [CONTRIBUTING.md](CONTRIBUTING.md) for the branch/pull-request workflow and checks. Add this folder as an existing local repository in GitHub Desktop. If an origin remote is already configured, commit your changes and use Push origin; use Publish repository only when setting up a repository without a remote.

The Android entry point is app/src/main/java/com/campusbites/app/MainActivity.kt. Share source and Room schemas; generated APKs, caches and machine-specific settings are ignored.

## Build and run

Open this folder in Android Studio and sync Gradle. Install Android SDK 37 (the installed platform is named android-37.0) and accept its license. The Gradle daemon is pinned to JDK 25 by gradle/gradle-daemon-jvm.properties; Gradle can provision that JDK using the configured download URLs. Android Studio's own runtime may use a different JDK version. The project uses Gradle 9.6.0, AGP 9.4.1, Kotlin Compose compiler 2.2.10 and Compose BOM 2026.02.01. It emits Java 11 bytecode. Minimum API 26; target/compile API 37.

From PowerShell in the project folder:

```powershell
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug
.\gradlew.bat :app:assembleDebugAndroidTest
.\gradlew.bat :app:connectedDebugAndroidTest
```

The last task needs an unlocked emulator or device. The debug APK is app/build/outputs/apk/debug/app-debug.apk. Install it through Android Studio Run or adb install. Application ID: com.campusbites.app. First-time JDK provisioning and dependency resolution need network access; normal app use does not.

## First run and classroom scenario

1. CIIT and the required student email domain ciit.edu.ph are bundled in app/src/main/java/com/campusbites/app/config/SchoolConfig.kt. First run asks only for administrator credentials; school/domain fields are absent. Admin settings show the school policy read-only. New student registration requires an exact, case-insensitive @ciit.edu.ph domain, including when upgrading an installation with a blank or different legacy domain. Existing accounts and records remain intact. Email ownership is not verified.
2. Register two fictitious students. Registration creates buyers only. Use different email addresses and student IDs.
3. Applicant logs in and opens Sell Food. The tab shows a seller application with Proposed shop name, one or more Intended food categories, a “Why would you like to sell” response, and a required marketplace-rules checkbox. Submission switches the tab to Application under review; no listing tools are available yet.
4. Log out; admin logs in and rejects the application with a reason. Applicant sees the reason and reapplies. Admin approves.
5. Seller logs in, adds food and stock. Buyer logs in, selects quantity, reviews details and places a cash-on-pickup order.
6. Seller accepts, prepares, marks ready, then confirms cash received and food handed over to complete. Buyer and seller can inspect history.
7. From a public food listing, buyer opens Message seller. Switch accounts on this installation to read and reply.
8. Admin hides/restores a listing and suspends/reactivates a student with recorded reasons. Inspect the affected account's views.
9. Restart: data remains, but the app returns to login. Repeat in airplane mode.

No credentials are preinstalled. Never use real student data for this demonstration.

## Architecture and permissions

One app module, one Activity, Compose / Material 3, Navigation Compose, lifecycle-aware StateFlow and a manually injected application container. The requested manual dependency injection and stable navigation stack take precedence over optional skill suggestions to add Hilt or Navigation 3.

- data/Database.kt: Room entities, indexed uniqueness, foreign keys and DAOs. Schema version 1 is exported in app/schemas.
- domain/Rules.kt: validation, integer PHP centavos, salted password KDF and order/stock rules.
- domain/CampusService.kt: authoritative actor/role/ownership checks and Room transactions. UI visibility alone never grants a permission.
- ui/CampusViewModel.kt: state observation, save feedback and session generation checks.
- auth/, marketplace/, seller/, orders/, messaging/, profile/, admin/: feature screens. Shared ui/ contains the theme, components, navigation shell, adaptive grids/rail, scrolling forms and system/IME handling.
- data/ImageStore.kt: bounded image decode, EXIF orientation, private JPEG copies up to 1600 px. Historical images are retained.
- CampusApplication.kt: dependency container and database numeric-invariant triggers.

Passwords use platform PBKDF2-HMAC-SHA256 with 600,000 iterations, a random 16-byte salt and 256-bit output. Algorithm, iteration count, salt and derived hash are stored together. Hashing, image processing and database work run off the main thread. Passwords are never saved in instance state.

The authenticated user ID and unique generation live in memory. Rotation retains the session; process death returns to login. Logout and writes share a gate: an already-committing write finishes before logout; queued obsolete operations fail. Screens, saved navigation and drafts are scoped to the session generation. Late results are discarded.

Students cannot act as admins. Seller-profile existence grants approved capability. Admins cannot shop, fulfill orders or read message contents. Students receive only their own private identity/restriction fields, their own orders/messages and appropriate public listing context.

## Orders and inventory

Pending → Accepted → Preparing → Ready for Pickup → Completed.

Buyer can cancel Pending only. Seller can reject Pending with a reason. Completed, Rejected and Cancelled are terminal. Pending through Ready for Pickup reserve stock.

Placement subtracts available and increases reserved in the same transaction as the order and initial history event. Cancel/reject returns reserved units once; completion consumes reserved units once. Unique attempt tokens prevent duplicate placement, including a retry after sellout. Orders keep immutable purchase and pickup snapshots.

Content edits cannot write stock. Manual stock adjustments require the observed inventory revision. The 100,000 available-unit cap applies to manual input; valid reservation release may exceed it. A changed price, content revision, seller/shop label, image or pickup details requires purchase reconfirmation.

Moderation preserves orders and reservations. Hiding/removing a listing blocks new purchases while an active seller can fulfill old ones. Suspension can leave accepted orders blocked indefinitely: there is no expiry, seller cancellation after acceptance or admin fulfillment override. Reactivation restores access without clearing separate listing restrictions.

## Storage and recovery

Room stores campus-bites.db in app-private databases. Managed photos are in files/food-images. No importer, manual export, account deletion, password recovery or universal password is included. Automatic cloud backup and device transfer are excluded in the manifest and backup XML rules.

Uninstalling, clearing data or losing the device loses all records. Forgotten admin credentials need a separately planned recovery action. A second device has independent data.

Schema 1 is a fresh mobile database. Future shipped schema changes require explicit nondestructive Room migrations and migration tests; there is no destructive fallback. No artificial legacy migration is provided.

The written design in SPECIFICATION.md is the reference. Offline platform fonts are used as the permitted sans-serif fallback. See VERIFICATION.md for actual checks and remaining device/manual coverage.
