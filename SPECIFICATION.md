# Campus Bites — Self-Contained Android App Specification and TODO

**Status: Native app implementation created after authorization on 2026-11-29. Build, lint and host tests passed; device acceptance remains pending.**

Implementation evidence and remaining checks: [VERIFICATION.md](VERIFICATION.md). Checkboxes requiring device/manual acceptance have not been bulk-marked complete.  
**Target:** Native Android application built in Android Studio with Kotlin, Jetpack Compose, Material 3, Gradle, and Room (local SQLite).  
**Deployment:** Offline, single-device classroom demonstration. Multiple local accounts share one installation's database. No server, cloud database, cross-device synchronization, online payment, or external chat service.

## Implementation authorization

The original handoff was planning-only. On 2026-11-29 the user explicitly authorized applying the review improvements and creating the app. This authorization covers the native offline Android implementation, dependencies, local storage, tests, documentation and a debug APK. Excluded product features remain excluded.

Implementation may now proceed. Keep tests and fixtures disposable, preserve user-entered data, and record actual verification evidence. This authorization does not add a desktop importer, a server, publishing, or an automatic password-recovery/reset workflow.

The Android version is a separate native mobile implementation. Preserve the Campus Bites product behavior and approved decisions, while adapting architecture, navigation, storage, and interactions to Android. Do not modify or replace the Java Swing application. Do not assume its Java code, desktop database, password hashes, image paths, or Gradle configuration can be reused directly.

## Standalone scope and authority

Campus Bites is a school food marketplace where students buy food for campus pickup and approved student sellers manage listings and fulfill orders. One local administrator reviews seller applications and moderates accounts/listings. All roles are demonstrated by logging into different accounts on the same Android installation.

**This file is the complete build specification. No Java project, Java README, prior conversation, desktop database, external upgrade specification, or mockup is required.** Start a new Android project if the destination is empty. If an Android project already exists, inspect it and integrate safely. Do not ask for the desktop project or defer a feature because that project is absent.

The previously approved admin/seller/moderation decisions are retained. The concrete rules under “Standalone behavior contract” below fill previously unspecified details for this Android version; they are new mobile defaults, not claims about the old Java implementation. Include them in the Phase 0 plan, then implement them after authorization. Routine technical choices may be made by the agent and documented; no further product references are necessary. A later user instruction supersedes these defaults.

An optional mockup may refine visual presentation if subsequently supplied. Its absence does not block development or completion: the written UI specification here is sufficient. Do not claim exact fidelity to an unseen mockup. Desktop technologies such as Swing, FlatLaf, JDBC, and NetBeans are outside this app's implementation.

## Confirmed product decisions

- One administrator account, provisioned through secure one-time initial setup; no public admin registration or multi-admin management.
- New students are buyers. Selling requires one-time administrator approval; approved sellers post listings without per-product approval.
- Start with a fresh mobile database. Desktop import is outside the required build; any future separately requested import must automatically approve existing listing owners, including owners of soft-removed listings, without fabricated applications.
- Admins may suspend/reactivate students and hide/restore listings. They may not edit seller product content, prices, images, or stock.
- Suspension, hiding, and application rejection require reasons. Show each reason to its affected student/seller/applicant and authorized admin.
- Account suspension, seller approval, seller-initiated listing removal, stock, and administrative hiding are independent states.
- Moderation preserves products, orders, reservations, messages, and history; it never silently cancels orders.
- Admin order monitoring is read-only. No separate seller-approval revocation workflow is included.
- Verification is a local classroom workflow, not real institutional identity or email verification.

## Standalone behavior contract — required mobile defaults

These are implementation requirements after approval, not unanswered questions. Use these defaults unless the user explicitly changes them. Do not add delivery, ratings, coupons, carts, document uploads, real identity verification, seller revocation, payment processing, push notifications, or administrator chat access.

### A. Project and campus defaults

- App name: **Campus Bites**. Default namespace/application ID: `com.campusbites.app`. Use one Android `app` module and feature packages `auth`, `marketplace`, `seller`, `orders`, `messaging`, `profile`, and `admin`, plus shared `data`, `domain`, and `ui` packages.
- Minimum Android API: 26. Choose an installed stable compile/target SDK and mutually compatible stable tooling during Phase 0; document exact versions and avoid preview dependencies. Use Gradle Kotlin DSL, Compose/Material 3, Navigation Compose, Room with KSP, ViewModel/StateFlow, coroutines, and manual dependency injection unless the inspected Android project justifies an equivalent.
- Bundled school display name: **CIIT**. Required student email domain: **ciit.edu.ph**. Currency: **PHP**, with prices labeled `PHP 35.00` or the equivalent peso format. This is an explicit mobile default, not inferred from the machine location. Store centavos as `Long`; format two decimal places without floating-point arithmetic.
- First-run admin setup collects only admin display name, login email and password/confirmation. CIIT and ciit.edu.ph are supplied by SchoolConfig and cannot be selected or edited by the downloader. Student registration requires the exact case-insensitive domain ciit.edu.ph; subdomains, suffix lookalikes and other email providers are rejected. This domain restriction does not verify email ownership.
- SchoolConfig is authoritative for school identity and the student domain on every installation. Legacy Room campus/domain fields remain for schema compatibility but cannot override the bundled policy. Admin settings show school/domain read-only. Existing accounts and historical records remain valid. Currency and category IDs are fixed for this version.
- Fixed categories, in display order: **Meals, Snacks, Desserts, Drinks, Other**. Search also offers **All**. No admin category-management screen is needed.
- Pickup choices: **Main Gate, Cafeteria, Student Lounge, Library Entrance, Other**. Other requires a custom location of 3–120 characters. Optional pickup instructions allow up to 300 characters. No maps, GPS permissions, delivery address, scheduled pickup slots, or delivery fees.
- Use UTC epoch milliseconds for persisted times and the device's local timezone for display. Sort equal timestamps by stable ID. Default list ordering is newest first unless stated otherwise.

### B. Registration, login, session, and profile

- First launch is operator-led setup. Until one admin is created, show only setup; after setup, show the shared login screen with student registration access. The app does not establish a remote trusted administrator or protect against someone resetting the entire installation.
- Setup creates the only admin atomically with a singleton admin reference in settings; enforce uniqueness at the persistence/business boundary. Admins have no student ID and never become marketplace buyers/sellers.
- Student registration collects full name, student ID, school email, password, and confirmation. Registration creates only an Active Student account with no seller profile. It does not automatically submit a seller application.
- Trim names/identifiers. Full name: 2–80 characters. Student ID: 3–30 ASCII letters, digits, and hyphens, normalized uppercase. Email: maximum 254 characters, trimmed and normalized lowercase with standard practical syntax validation. Student ID and email must each be unique; email uniqueness includes the admin account. Do not validate a nonexistent institution's ID format.
- Passwords: 8–128 characters, case-sensitive, never silently trimmed, matching confirmation. Password changes require the current password and the same new-password rules. Use a reputable Android-compatible salted password KDF; select and document algorithm/work factor during Phase 0, run it off the main thread, and store algorithm/parameters with the hash. No plaintext passwords, reversible password storage, or universal default password.
- Login accepts email and password for both roles. Use a generic invalid-credentials message. Student ID is displayed in student records but is not an alternate login identifier in this version.
- Keep the authenticated user ID and a unique session generation in memory only. Bind each operation to the initiating generation. Serialize logout/login and protected writes: finish already-committing writes before logout, reject queued obsolete writes, and discard late UI results. Rotation preserves the session via the app session owner; process death/force-stop/cold restart returns to login. No Remember Me or automatic credential restoration. Preserve permitted nonsecret form/search state as appropriate, but never passwords.
- Each protected operation rechecks the current user's stored role/status and relevant ownership. Suspension allows only the restriction screen and logout; no marketplace, order, message, profile-edit, or password-change operation until reactivation. Data stays stored.
- Students can edit their full name and change their password. Student ID/email are read-only after registration. Approved sellers can edit shop name, subject to the same shop validation; this does not change the snapshot in old applications/orders. No account deletion or profile photo is required.
- Admin settings provide display-name change, password change, read-only CIIT school/domain information, and logout. Admin login email is read-only. No password-recovery bypass is included; document that a forgotten admin password requires a separately planned recovery action and that clearing app data loses all local data.

### C. Seller applications and local marketplace rules

- Application fields: authenticated full name/student ID/email (read-only); shop name (3–60 characters); one or more fixed food categories; reason for applying (10–1000 characters); required rules agreement. Trim text before length validation.
- Display these rules before agreement: sell only food/drinks appropriate for the campus; describe ingredients/allergens honestly; keep prices, photos, availability, and pickup instructions accurate; maintain food hygiene; honor accepted orders; treat other students respectfully; admin may hide listings or suspend accounts with a recorded reason.
- Store agreement version `1` and acceptance timestamp with the application. This is a local acknowledgement, not a legal identity-verification service.
- One pending application per student. Pending applicants cannot edit/withdraw it in this version. Rejected students may submit a new application immediately; preserve previous submissions and decisions. An approved student cannot reapply and does not need product-by-product approval.
- Approve/Reject require admin authority and a current Pending record. Rejection reason: 5–1000 characters. A pending application belonging to a suspended student remains visible but cannot be approved/rejected until that account is reactivated; show why the review actions are disabled.
- Create the seller profile and save the decision/log in one transaction. Profile existence is the authoritative approved capability. Use the latest application for pending/rejected status only when no profile exists; do not maintain an independently editable `isSeller` flag.
- Suspension does not remove the profile or approval. No seller revocation feature exists. On reactivation, approved capability returns subject to independent listing restrictions.

### D. Listings, search, and images

- One listing represents one food product sold in whole units. Required fields: name (2–80 characters), description (10–1000 characters), category, unit price, available stock, pickup choice, and custom location if Other. Ingredients/allergen information can be included in the description; do not claim allergen safety was verified.
- Price range: PHP 0.01–100,000.00, at most two fractional digits. Available and reserved stock are nonnegative Long counters. Manually entered available stock must be 0–100,000; releasing a valid reservation may take the stored available balance above 100,000. Display that balance and do not block release or content-only edits because of the manual-input cap. Zero-stock listings can be saved but cannot be purchased. Quantity per order is 1–999 and no more than available stock.
- Photo is optional; show a local branded placeholder when absent. Accept readable JPEG/PNG/WebP through the platform picker; validate actual decodability, limit the source to 10 MB, resize to at most 1600 pixels on the longer edge, and save a managed local image. Show a useful error without losing the form if processing fails.
- Listing lifecycle is Active or Removed, separate from Visible/Hidden admin moderation. Save creates Active; seller Remove soft-removes after confirmation; seller Restore returns Removed to Active without clearing admin hiding. No hard-delete listing action.
- A listing appears in the public marketplace only if Active, admin Visible, owned by an Active approved seller, and available stock is greater than zero. Owners see all their listings and every applicable unavailable-state label. Admin sees all listings including zero-stock/removed/hidden records.
- Search is case-insensitive substring matching on product name, description, seller name, or shop name. Combine the query and selected category with AND. Default order is creation time descending, with ID as tie-breaker. No fuzzy search, ranking service, or pagination infrastructure is required for classroom data.
- Sellers may browse their own public listings, but Place Order and Message Seller are disabled for self-owned products; enforce self-order/self-conversation prevention in services too.
- Listing updates affect new orders only. Product name, unit price, seller/shop label, quantity, currency, pickup location/instructions, and relevant image reference are snapshotted on orders. Retain image files while any product/order references them; later listing edits do not change old order detail.

### E. Exact order and stock workflow

- **One order contains one product and one seller. No cart or multi-seller checkout.** Use a single order entity with snapshot fields; an order-item entity is unnecessary for this scope. Order placement is cash on pickup with no tax/service fee/delivery charge. Total = unit price in centavos × quantity, using checked integer arithmetic.
- Buyer chooses quantity, reviews a confirmation containing product, seller, total, and pickup details, then places the order. The service generates the ID and commits a Pending order, initial status-history event, and stock reservation atomically. Show the persisted result; disabling a button alone is not duplicate protection. Use a submission token unique per placement attempt so retrying that attempt cannot create another order. Resolve an already-committed token before rechecking availability, verify it belongs to the same buyer/product/quantity, and return its original result. Compare reviewed content revision, unit price, seller/shop label, image and pickup information against current values inside the placement transaction. Changed details save nothing and require fresh review/confirmation.
- Store each product's **availableStock** and **reservedStock** separately. New listings set reservedStock to zero. Placement subtracts quantity from availableStock and adds it to reservedStock conditionally inside the same transaction, only if the product remains orderable and sufficient stock exists.
- Buyer: may cancel **Pending** orders only. Cancellation requires confirmation, not a reason. Buyer cannot cancel after acceptance or mark an order completed.
- Owning Active approved seller: may **accept Pending → Accepted**, **reject Pending → Rejected** with a required 5–1000 character reason, **Accepted → Preparing**, **Preparing → Ready for Pickup**, and **Ready for Pickup → Completed** after confirming cash was received and the food handed over. No skipping steps, reversing terminal states, or seller cancellation after acceptance.
- Admin: may inspect every order and status event but cannot trigger any order transition, collect payment, change pickup, or adjust stock. No automatic expiry or automatic cancellation exists.
- Pending, Accepted, Preparing, and Ready for Pickup hold the reservation. Cancellation/rejection subtracts quantity from reservedStock and returns it to availableStock once. Completion subtracts from reservedStock once and records `completedAt`; availableStock is not decremented again. Completed, Rejected, and Cancelled are terminal.
- Validate transitions against current persisted status and actor in a transaction; save status event and stock changes together. Stale requests return a friendly conflict and refresh the record; they never repeat a stock movement. Rollback leaves no partial transition.
- Seller stock editing sets **unreserved available units**, not total inventory. Content saves never write stock. Use separate content and inventory revisions: content edits require the observed content revision; stock adjustments require the observed inventory revision. Every reserve, release, completion or stock adjustment increments the inventory revision. Reject stale adjustments with a refresh message. Label the field “Available units (excluding reserved orders)” and show reserved units read-only. Setting available stock to zero leaves existing reservations untouched. Replenishment or correction never changes reservedStock.
- Removing/hiding a listing blocks new orders but does not affect already placed ones. Its Active seller may fulfill those orders. Stock released from a removed/hidden listing remains stored, but the listing stays unavailable until all independent restrictions are cleared.
- Account suspension blocks that account's protected actions without cancelling its orders or releasing reservations. An Active seller may still fulfill an existing order whose buyer is suspended; a suspended seller cannot fulfill until reactivated. An Active buyer may cancel their Pending order even if its seller is suspended. The admin can view these affected orders but cannot resolve them through an override.
- Pickup details on an order are the placement snapshot and cannot be edited afterward. Clarification may be discussed through messages, but it does not rewrite the order record. Clearly show rejection reasons and a status timeline in order details.
- My Orders: buyer's nonterminal orders by newest placement; provide an All statuses filter for older records. Seller Incoming Orders: own nonterminal orders, oldest Pending first, with status tabs/filters and details. History contains all own orders, with Completed selected initially and All/Rejected/Cancelled/other status filters available.

### F. Messaging, history, statistics, and moderation

- One conversation per unordered pair of distinct student users, enforced uniquely. An Active student may start one from an eligible public listing's Message Seller button; reuse an existing conversation with that seller. No group chat, attachments, message edits/deletion, read receipts, typing indicators, or admin inbox.
- Persist text messages of 1–2000 characters after trimming; sender ID comes from the session. Sending requires both participants to be Active. If either is suspended, an Active participant may read their existing conversation but cannot send; the suspended user remains on the restriction screen. Admin cannot read conversation contents.
- List conversations by latest message time, newest first, with partner name, message preview, and timestamp. Empty conversations are allowed, show “No messages yet”, and sort by creation time until their first message. Break timestamp ties by stable ID. Messages appear oldest first with stable ordering and own/other bubble styles. Refresh/reopen or Room Flow reflects messages saved on this installation only.
- Profile purchase count = own Completed buyer orders; sales count = own Completed seller orders; active listing count = own publicly orderable listings. Seller summary adds completed-sales revenue (sum of completed snapshot totals), nonterminal incoming-order count, and available/removed/hidden listing counts with clear labels.
- Admin dashboard: total registered students includes Active and Suspended; verified sellers counts all student seller profiles including suspended owners; pending applications counts all Pending applications; active listings counts currently publicly orderable listings; pending orders counts Pending only; completed orders counts Completed only. Show a separate nonterminal-order count if desired, with an accurate label.
- Admin student search matches name, ID, email, or shop; filters include account status and seller status. Listing search matches product/seller/shop with category/lifecycle/moderation filters. Order search matches displayed order ID, buyer/seller name, or snapshot product name with status filters. Logs filter by action/date/target; defaults are newest first.
- Suspension and hiding reasons: 5–1000 characters after trimming. Require confirmation showing the target. Reactivation/restoration need confirmation but no new reason; retain previous reasons in append-only administrative logs. Current restriction metadata may be cleared when restored; old log entries are never overwritten.
- All six moderation/review actions (approve, reject, hide, restore, suspend, reactivate) must atomically save state changes and their log entry with actor, typed target, timestamp, and applicable reason. Repeating an already-completed action returns current-state feedback without a duplicate decision log.
- Do not expose any user list as a public campus directory. Student data is visible in the user's own profile, appropriate marketplace/order/conversation context, and authorized admin records. Moderation never permanently deletes data.

### G. Concrete mobile layout without an external mockup

- Launch: branded cream surface, Campus Bites wordmark/text logo and short “Good food, right on campus” tagline. First-run setup, then login/registration as described above; no mandatory onboarding carousel.
- Student shell: top app bar plus five labeled bottom destinations **Home, Orders, Sell Food, Messages, Profile**. Orders includes a visible History action; Profile also links to History. Sell Food shows application/status or the seller dashboard according to approval.
- Home: campus/welcome header; blue pickup-only info banner; full-width search; horizontal category chips; two-column food cards on typical phones, falling back to one column on narrow widths/large fonts and expanding on tablets. Cards use consistent image proportions, name, seller, price, stock, and category. Tapping opens details.
- Details: image, title/category, verified seller/shop, description, pickup card, price/stock, quantity control, prominent total, secondary Message Seller, and bottom primary Place Order with safe inset padding.
- Orders/history/admin lists: readable cards with status chips, identifying details, and tap-to-open full details. Avoid phone-wide data tables. Order details show status timeline, buyer/seller, immutable purchase/pickup information, total, and permitted next actions only.
- Seller dashboard: shop header and summary cards, **Incoming Orders / My Listings** tabs, clear Add Listing action, listing state/reason cards, and valid fulfillment buttons. Add/Edit uses vertically grouped Product / Photo / Price & Stock / Pickup fields.
- Admin shell: separate top bar and modal navigation drawer for **Dashboard, Students, Seller Applications, Food Listings, Orders, Activity Logs, Settings**, plus Logout. Dashboard shows six labeled metric cards in an adaptive grid. List → detail navigation reveals review/moderation controls with clear confirmations/reason fields.
- Profile: identity card, account/verified status, purchase/sales/listing metrics, name/shop edit where allowed, change password, History, and Logout. Restriction screen replaces the student shell and shows status, full suspension reason, and Logout only.
- Use the palette/spacing/accessibility requirements in Phase 8. Default information banner: background `#E8F1FF`, foreground `#17365D`. Suggested shapes: 20 dp card corners, 12 dp fields, rounded primary actions; 16 dp horizontal screen padding and 12–16 dp component gaps. Use bundled local icons/placeholders; no remote assets are required.
- Status labels must include words: Pending (amber), Accepted/Preparing (blue), Ready for Pickup (green), Completed (dark green), Rejected/Cancelled/Hidden/Suspended (red or neutral as appropriate). Check actual contrast and never rely on color alone.
- Every screen must support long text, loading, recoverable errors, empty states, larger fonts, and keyboard/system insets. Polished branding must not make forms or management actions harder to read.

### H. Storage, seeds, delivery, and acceptance examples

- Required build starts with an empty Room database and operator admin setup. Do not preapprove real users, bundle a working admin password, or require an importer. Migration-derived approval fields may be added later; they are not needed for fresh installations.
- Use Room for all durable business data and local settings. Keep app data in private storage. Disable automatic cloud/device-transfer backup for this classroom version using the appropriate Android backup rules; omit manual export/import. Explicitly document that uninstall/clear-data/device loss erases records and that no built-in password recovery or data restore is supplied.
- Demo content is optional: use bundled food placeholders and allow manually entered fictitious students/listings. If a development fixture tool is provided after approval, keep it debug-only, explicitly invoked, repeat-safe, and unable to provision a universal admin credential or silently reset existing data. Production classroom flow must work without fixtures.
- Required handoff after implementation: complete Android Studio project, Gradle wrapper/configuration, source, Room schema exports/migrations, tests, README build/run/demo instructions, and a debug APK if the environment can build it. Report missing SDK/emulator/build capability accurately rather than claiming success. External signing or publishing is not required.
- Example stock acceptance: create 10 available units; order 3 → available 7/reserved 3; cancel Pending → available 10/reserved 0. Repeating cancel leaves 10/0. Order 3 and complete all seller transitions → available 7/reserved 0. Editing price afterward does not change that order's total.
- Example independent states: admin hides a listing, then suspends and reactivates its seller. Listing remains hidden. Admin restoring it while seller-removed or zero-stock does not make it public. Existing order snapshots/history remain unchanged throughout.
- Example approval: buyer cannot create listings; applies; admin rejects with reason; buyer sees it and reapplies; admin approves once; seller can create listings freely. Restart returns to login and preserves all decisions/data.
- Example isolation: buyer sends a message; logout → seller login → message appears; reply → switch back → reply appears. System Back after each login cannot reveal a prior account's screen. A second device has no copy of these messages.

## Review resolutions and implementation authorization

The user explicitly authorized applying these corrections and creating the app on 2026-11-29. Earlier approval-gate wording records the original handoff; the new authorization supersedes the requirement to stop before Phase 1.

Contracts A–H are authoritative product rules. Phase checklists are execution/verification summaries; in a discrepancy use the contracts and record a correction rather than inventing behavior.

- Inventory: use Long counters. The 100,000 limit applies to manually entered available stock only. Reservation release can exceed it and must never fail because of that input limit. Display the actual balance; an unchanged out-of-range balance is permitted on content-only edits. All arithmetic is checked and counters remain nonnegative.
- Stale listing forms: content changes and stock changes are separate commands. Stock commands require the inventory revision observed when the stock form opened; every reservation, release, completion, and manual adjustment increments that revision. Reject stale adjustments with a refresh message. Content edits use a separate content revision and cannot write stock.
- Confirmation: record the reviewed content revision, unit price, seller/shop label, image and pickup details. At placement compare those values with authoritative current values inside the reservation transaction. If changed, save nothing, refresh the summary, and require confirmation again. Reuse the same placement token for retries of an unchanged attempt; check an existing token before current availability so a committed retry returns its original order.
- Sessions: each operation captures user ID and a unique in-memory session generation. Serialize logout/login and protected writes through a session gate. Logout waits for an already-committing write, invalidates the generation, cancels remaining work, and clears account UI state. A queued obsolete operation fails before writing. Late results are discarded by generation. Process death clears the session.
- Conversations: empty conversations are allowed, show “No messages yet”, and sort by creation time until their first message; thereafter sort by latest message time with ID tie-breaker.
- Seller dashboard: persistent overview cards above exactly two tabs, Incoming Orders and My Listings.
- Verification: run focused checks within each implementation phase; Phase 9 is cumulative regression and full classroom verification. Add regressions for stock release above the manual limit, stale stock edits, changed confirmation, committed placement retries, and logout during work.
- Classroom limitation: suspension can block accepted orders indefinitely; there is no expiry or administrator fulfillment override. Show this in affected order details and the README.

## Phase 0 — Inspect, design, and request implementation approval

- [ ] Read this entire file and applicable destination-folder instructions. Inspect existing Android files if present using read-only access. No Java materials are required.
- [ ] Map the standalone behavior contract to screens, service operations, Room entities, and tests; include its concrete validation, order transitions, stock rules, and screen requirements in the plan.
- [ ] Inspect any existing Android project before proposing new scaffolding. If none exists, propose a separate Android project without touching the desktop project.
- [ ] Distinguish existing Android behavior, if any, from the required behavior here. Identify actual conflicts without requesting absent Java sources.
- [ ] Propose layouts using the written mobile UI specification. If an optional mockup is supplied, inspect it; otherwise proceed with the written design without treating visual fidelity as unfinished work.
- [ ] Use the stated project/package/minimum API defaults; select compatible stable SDK/toolchain/dependency versions after checking the actual environment and document emulator/device targets. No desktop build configuration is needed.
- [ ] Present the architecture, navigation graph, role/action permissions, data model, order state diagram, stock algorithm, administrator setup flow, image strategy, and local session policy.
- [ ] Plan a fresh Room installation and future non-destructive Room upgrades. Do not implement a desktop importer or backup/export feature as part of this build; explain the local-data loss/recovery limits.
- [ ] Present phased files/modules to create or change, dependencies, risks, unresolved choices, automated/manual validation, and completion criteria. Propose build/test commands without running them yet.
- [x] Explicit authorization received on 2026-11-29: apply review corrections and create the app within this specification's offline classroom scope.

**Phase 0 exit:** A reviewable Android plan is delivered, gaps are disclosed, and the user explicitly authorizes implementation before Phase 1 starts.

## Phase 1 — Android foundation and architecture (after approval)

- [ ] Create or extend the approved Android Studio Kotlin project using Gradle Kotlin DSL, a checked-in Gradle wrapper, and centrally managed compatible dependency versions.
- [ ] Use a single Activity with Compose and Material 3; use Android navigation APIs for routes/back stack. Do not use Swing, JavaFX, WebView-based UI, FlatLaf, or JDBC.
- [ ] Keep the structure proportional to a classroom app: one app module is sufficient unless inspection justifies more. Organize features clearly without creating unnecessary infrastructure.
- [ ] Use MVVM with immutable UI state, ViewModels, StateFlow, lifecycle-aware state collection, coroutines, and Room Flow queries.
- [ ] Keep Composables responsible for presentation and user events; ViewModels coordinate work; use cases/services enforce permissions and business rules; repositories and DAOs own persistence. Composables must not run SQL or independently decide authorization.
- [ ] Use a small application-level dependency container or an approved dependency-injection approach. Use application context for storage; avoid leaking Activity references.
- [ ] Perform hashing, database transactions, and image processing off the main thread. Use lifecycle-aware jobs, cancellation, and clear error handling.
- [ ] Implement a session owner for the current local account. Re-read authoritative role/account state on protected actions; keep route guards as an additional UI safeguard.
- [ ] Clear the back stack, per-account ViewModels, unsent message drafts, selected orders, and cached user data on logout/account switch. Prevent Back from returning to a prior account's screen.
- [ ] Preserve appropriate search/filter/form state across rotation. Apply the in-memory-session rule: process death returns to login; recheck protected data and permissions on restoration and never save passwords in saved state.
- [ ] Keep normal use fully offline. Avoid unnecessary permissions and internet-dependent assets or startup requirements.

**Exit:** The approved shell, layers, state handling, and account-isolated navigation are in place.

## Phase 2 — Room schema, local storage, and data preservation

### Required mobile data model — map to concrete Room types in Phase 0

- [ ] Define Room entities and relationships for users, local settings/single-admin reference, seller profiles, seller applications, products, single-product orders, conversations/messages, order status history, and admin activity logs. Store application category selections through a join structure or validated converter for the fixed category IDs.
- [ ] Users: stable local ID, unique normalized student ID/email, name, password hash metadata, Student/Admin role, Active/Suspended state, registration time, and current restriction metadata.
- [ ] Seller profiles: unique user reference, shop information, approval time, reviewing admin, and approved application reference. Profile existence is the authoritative approved capability; derive summaries consistently.
- [ ] Applications: immutable submission identity/shop/category snapshots as appropriate, application reason, rules agreement/version/time, status, submitted/decided timestamps, reviewer, rejection reason. “Not Applied” is a derived UI state.
- [ ] Products: owner, name, description, category, price, stock, pickup information, app-owned image reference, listing lifecycle/removal state, separate administrative moderation state/reason/actor/time, and creation/update times.
- [ ] Orders: product/buyer/seller references, unique placement token, quantity, immutable title/seller/shop/image/unit-price/total/currency/pickup snapshots, status, placed/updated/completed timestamps, and rejection reason if applicable. Use one product per order, with no cart or order-item collection.
- [ ] Store PHP amounts as Long integer centavos and format two decimal places. Never use floating-point totals or derive currency from the machine locale.
- [ ] Store availableStock and reservedStock separately and implement the exact movements in contract E. Set nonnegative constraints and the stated input/quantity limits.
- [ ] Messages: conversation participants, sender, text, and persisted timestamp/order. Logs: actor, action, typed target reference, reason where applicable, and timestamp; never credentials.
- [ ] Define foreign keys, uniqueness, useful search/filter indexes, safe deletion policies, and database-backed safeguards for one seller profile and one pending application per student. Do not cascade-delete historical orders/messages through moderation.
- [ ] Store consistent timestamps and format them for display locally. Use stable IDs rather than names as relationships.

### New installation and future data considerations

- [ ] Create a fresh Room database with the fixed category definitions/settings and no accounts until operator setup. New student accounts are buyers; no external database is needed.
- [ ] Keep initialization repeat-safe and never reset user-entered data on startup or app updates. Fixtures, if provided, follow contract H and do not provision a universal admin.
- [ ] Do not implement desktop import/export or require a legacy database. Record it as a separately scoped future extension only. Any future import must preserve IDs/relationships, hashes through an explicitly compatible path, images through conversion, orders/reservations/history, and grandfather existing listing owners without fabricated applications; it must not overwrite the original source. This future note is not a completion blocker.

### Room version upgrades and recovery

- [ ] Enable schema export/version tracking from schema version 1 and write explicit non-destructive Room migrations for subsequently shipped schema changes. No desktop migration version is required.
- [ ] Never enable destructive fallback to conceal migration gaps on retained demo data. Keep initialization and seed routines repeat-safe.
- [ ] Rehearse upgrade/failure paths on disposable databases and verify foreign keys, records, snapshots, and reservations. Version upgrades must not rerun approvals or duplicate fixtures.
- [ ] Disable automatic cloud/device-transfer backup using the appropriate manifest and Android backup rules. Document that this version has no manual backup/import/export/recovery facility and uninstall/clear-data loses local records.

**Exit:** Fresh installation and supported Room upgrade paths preserve intended state and historical records without duplicates; no desktop import is needed.

## Phase 3 — Authentication, administrator setup, and permissions

- [ ] On a fresh database with no admin, show a controlled one-time setup flow. The teacher/operator supplies the single admin's credentials; explain that this provisions only this installation.
- [ ] Enforce admin uniqueness and setup completion in a transaction, including repeated taps/relaunches. Do not rely only on a screen preference to prevent a second admin.
- [ ] Never hardcode admin passwords, seed working credentials, log secrets, or expose admin role selection in student registration. Document operator-led setup without publishing credentials.
- [ ] Choose an Android-compatible password hashing approach with a per-password random salt, stored algorithm/work-factor metadata, and a suitable maintained implementation; document its parameters in the plan.
- [ ] Build student registration/login using contract B and the bundled CIIT email-domain policy, with unique normalized identifiers, required-field validation, password visibility toggle, loading/error states, and duplicate-submit prevention. Do not imply email ownership was verified online.
- [ ] Route active students to the marketplace and the admin to its dashboard. Do not implicitly grant the admin shopping/selling capability.
- [ ] Allow credential validation for a suspended user only to display the restriction screen with the reason and Logout. Block marketplace access, including from restored navigation/deep links and an already-open session.
- [ ] Add authenticated password change for admin and appropriate profile/password controls for students. Define recovery limits for a lost local admin password; do not add a hidden master password or destructive reset as an automatic recovery action.
- [ ] Enforce admin-only actions, verified-active seller actions, and participant/ownership checks in services/repositories backed by authoritative Room data. Treat UI hiding as presentation only.

**Exit:** One admin can be set up once; registration cannot elevate privileges; suspended and switched accounts cannot retain protected access.

## Phase 4 — Seller application and approval

- [ ] Route Sell Food to: application form for Not Applied, review-status screen for Pending, seller dashboard for Approved, rejection reason/reapply for Rejected. Account suspension overrides all routes.
- [ ] Populate full name/student ID/school email from the authenticated account as read-only fields; use authoritative identity in the submission service.
- [ ] Collect required shop name, one or more intended categories, application reason, and an explicit marketplace-rules agreement. Validate whitespace, lengths, and category selection.
- [ ] Save applications locally. Enforce one pending submission per student transactionally, including rapid taps and stale screens. Preserve all previously decided applications.
- [ ] Build the admin application list/detail with applicant identity, shop, categories, reason, submission date/status, and clear Approve/Reject controls.
- [ ] Approve atomically: verify admin and Pending state; save approval/reviewer/time, create or update the unique seller profile, grant capability, and append the log in the same transaction.
- [ ] Reject atomically with a required nonblank reason, reviewer/time, and log. Show the reason to the applicant; allow a new submission without rewriting the rejected record.
- [ ] Guard against conflicting/repeated review decisions; show already-reviewed feedback without a second decision/profile/log.
- [ ] Refresh status through local Room observation or reopening. Approval persists across restart and allows listings without per-product approval. Keep seller approval independent of suspension.

**Exit:** Submit → account switch → admin decision → switch back → approved dashboard or visible rejection/reapplication works on one device.

## Phase 5 — Marketplace, listings, ordering, and stock

- [ ] Build the home marketplace with welcome/header, search, categories, pickup information banner, and adaptive food cards showing image, name, seller, category, price, and available stock.
- [ ] Apply search/filter rules consistently and preserve filters when returning from details. Provide no-products/no-results states and a clear reset action.
- [ ] Only offer listings whose seller is active and approved, whose listing lifecycle permits sale, that are not admin-hidden, and whose stock permits purchase. Recheck all conditions inside order placement.
- [ ] Use a mobile details screen with image, description, seller/verified label, price, available stock, pickup location, quantity selector, total, Message Seller, and Place Order. Keep the primary action reachable without obscuring content.
- [ ] Validate positive quantities, availability, checked integer totals, prohibition on self-orders, and stale screen changes. Use cash on pickup only; add no payment gateway or simulated online payment success.
- [ ] Build seller overview, incoming orders, own listings, and Add/Edit Listing with grouped fields, photo preview, price/stock/category/pickup validation, save/cancel feedback, and soft removal.
- [ ] Use Android Photo Picker or the approved platform alternative. Copy selected images to app-private managed storage when appropriate; handle unreadable selections, oversized files, missing images, and process restarts. Do not assume a temporary content URI remains usable forever.
- [ ] Check approved-active seller authority and listing ownership for every write. Seller edits cannot clear administrative hiding. Preserve images still referenced by retained records.
- [ ] Implement exactly the states, actors, branches, suspension behavior, and terminal-state rules in contract E. Show permitted actions only and enforce them below the UI.
- [ ] Reserve on placement using one Room transaction for current availability/permission checks, conditional stock update, order/snapshot creation, unique placement token, and status history.
- [ ] Fulfillment consumes the reservation once; rejection/cancellation releases it once where applicable. Repeated taps, retries, stale status updates, or transaction rollback cannot double-reserve, double-release, oversell, or produce negative stock.
- [ ] Let stock editing change unreserved available units only; display reserved units read-only. Preserve reservations independently, including when available units are set to zero.
- [ ] Show buyers My Orders and sellers Incoming Orders with only valid actions, status labels, pickup details, and detail/history views.
- [ ] Preserve existing orders/reservations when hiding a listing. An active seller may fulfill those existing orders. Suspension blocks protected actions until reactivation; it does not cancel or release reservations automatically.
- [ ] Store immutable historical order values so later price/name/pickup edits do not rewrite past transactions. Completed sales appear in history through persisted queries, not duplicate editable transaction copies.

**Exit:** Listing → purchase/reservation → fulfillment → history works, and cancellation/rejection/failure paths keep stock correct.

## Phase 6 — Administrator management and visible moderation reasons

- [ ] Dashboard: derive total students, verified sellers, pending applications, active listings, pending orders, and completed orders from Room queries. Document count definitions, including suspended sellers and unavailable listings; avoid hardcoded demo statistics.
- [ ] Students: searchable/filterable cards or rows with student ID, name, school email, registration date, account state, seller state, and details.
- [ ] Suspend: confirmation plus required reason; atomically persist status/reason/actor/time and log; hide that student's listings through effective availability rules. Prevent admin self-suspension.
- [ ] Show the affected student's suspension reason on the restriction screen; recheck status at every protected action and on foreground/session refresh.
- [ ] Reactivate: log the action, restore access/prior seller capability, and retain separate listing hiding/removal/stock restrictions. Preserve historical suspension reasons in the log.
- [ ] Listings: searchable/filterable admin list/detail for all states, with image, name, seller, category, price, stock, listing lifecycle, and moderation status.
- [ ] Hide: confirmation plus required reason; atomically persist moderation metadata/log, remove from public offers, block new orders, and show hidden status/reason in the owner's listing views.
- [ ] Restore: admin-only action that clears administrative hiding and logs restoration. Never override seller-initiated listing removal, zero stock, unapproved seller state, or account suspension. Keep previous reasons in history/logs.
- [ ] Orders: read-only search/status filters and detail showing order ID, buyer/seller, product/items, quantity, price totals, pickup, dates, and current status. Clearly identify orders affected by suspended accounts without an admin fulfillment override.
- [ ] Activity logs: read-only filters/sorting for approval, rejection, hide, restore, suspension, and reactivation, showing actor, typed target, reason if applicable, and timestamp. No ordinary log edit/delete feature.
- [ ] Keep moderation reasons scoped to affected users and admin views; do not expose private account reasons to all marketplace users.

**Exit:** Reasons persist and are visible to the correct account; moderation affects new access without erasing or changing historical transactions.

## Phase 7 — Messaging, history, and profiles

- [ ] Build a conversation list and a separate chat destination on phones; use an adaptive list/detail arrangement only where space permits.
- [ ] Persist messages locally with sender identification, timestamps, sent/received bubbles, nonblank/length validation, input, Send, and Refresh/reopen support. Prevent duplicate sends while saving and preserve drafts appropriately.
- [ ] Enforce conversation-participant checks and contract F's sender/recipient restriction rules. Never show another account's cached messages after switching; admin has no message-content access.
- [ ] Explain the demonstration honestly: switch from buyer to seller on the same installation to read/reply. Room observation may refresh visible local data; there is no remote delivery, push notification, external chat service, or background network listener.
- [ ] Build History with Purchases/Sales tabs, date sorting, Completed selected initially, an All statuses filter, detail snapshots, and empty states. Use count definitions from contract F.
- [ ] Build Profile with student information, permitted editing, account/seller status, purchase/sales counts, active listings count, Apply to Sell or seller access, password change, and Logout.
- [ ] Do not let profile edits change role, approval, student identity ownership, or moderation status through untrusted input.

**Exit:** Two local accounts can exchange persisted messages; purchases, sales, profile statistics, and restriction states remain correct across restarts and account changes.

## Phase 8 — Polished native mobile UI across every screen

### Visual direction

- [ ] Implement the complete written mobile layouts in contract G. An optional subsequently supplied mockup may refine presentation; no external mockup is required for completion.
- [ ] Label the design as based on this standalone specification when no external reference is supplied; do not leave a pending-reference task or claim unseen visual fidelity.
- [ ] Define a shared Material 3 theme: cream background `#F7F2D3`, near-white cards `#FFFDFD`, yellow primary `#FFCF3D`, orange-red accent `#E2422B`, success green `#2F7D3A`, dark text/outlines `#26231E`, restrained light green `#8CC63F` and pink `#F4A7B9` accents, and blue info banner background `#E8F1FF` with text `#17365D`.
- [ ] Use dark readable text on yellow actions. Check contrast for all text/status combinations; preserve brand colors while adapting their usage where needed for accessibility.
- [ ] Use Nunito for body text and Patrick Hand or Gaegu sparingly for headings if available/licensed; bundle fonts for offline use and provide platform sans-serif fallback. Use `sp` and respect font scaling.
- [ ] Use spacing tokens based on 4/8/12/16/24/32 **dp**, rounded cards/buttons/inputs/dialogs, consistent icon sizes and radii, and restrained approximately 2 dp dark outlines where useful. Do not mechanically convert desktop pixels or outline every element.

### Navigation and mobile adaptation

- [ ] Use Home, Orders, Sell Food, Messages, and Profile as the five labeled student bottom destinations, with History accessible from Orders/Profile.
- [ ] Use contract G's dedicated admin app bar and modal drawer for Dashboard, Students, Seller Applications, Food Listings, Orders, Activity Logs, Settings, and Logout.
- [ ] Use top app bars with meaningful titles, Back behavior, and selected navigation states. Keep overview summary cards above the Incoming Orders / My Listings tabs, as specified in contract G.
- [ ] Stack food details vertically on phones; use cards/list → detail navigation for orders/admin records rather than wide tables or permanently split panes. Adapt to larger screens with available width.
- [ ] Use native keyboard types/IME actions, password visibility, scrolling forms, focus handling, and inset/keyboard padding so the keyboard never hides Save, Send, or confirmation actions.
- [ ] Handle Android system Back/predictive Back as supported by the chosen stack, edge-to-edge/system bar insets, gesture navigation, rotation, and unsaved form confirmation where needed.

### Shared components and complete screen audit

- [ ] Reuse themed product cards, status chips, labeled fields, quantity controls, image placeholders, section headers, loading indicators, reason panels, empty states, confirmations, and snackbars.
- [ ] Refine authentication/setup, home/search, food details, orders/details, seller dashboard, add/edit listing, application/status/reapplication, history, messages/chat, profile/restriction, and every admin screen/settings destination.
- [ ] Give each screen loading, ready, empty, error/retry, and saving/disabled states as relevant. Preserve entered data on recoverable failure; show success only after a committed write.
- [ ] Confirm important actions: listing removal, order cancellation, application rejection, account suspension, listing hiding, and discarding unsaved work. Require relevant reasons in labeled fields with inline errors.
- [ ] Use friendly specific errors; never display raw SQL errors, stack traces, or internal role/database details to end users.
- [ ] Provide at least 48 dp touch targets, TalkBack labels/semantics, logical traversal, text alongside status colors, and accessible quantity/action controls. Avoid redundant spoken labels on decorative imagery.
- [ ] Review long names/reasons/descriptions, missing photos/fonts, font enlargement, small phones, landscape, larger screens, empty datasets, and error states. Avoid clipped buttons, stretched images, accidental horizontal scrolling, and content hidden behind bars.

**Exit:** All screens share a polished Campus Bites identity and remain usable with touch, TalkBack, larger fonts, and the soft keyboard.

## Phase 9 — Automated and manual verification (after approval)

Record actual commands/devices/results and known failures. Do not mark a check passed merely because it was planned or the project compiles.

### Business-rule and transaction tests

- [ ] One-time admin creation remains unique under repeat calls/restart; student registration cannot create admin privileges; password change and wrong-password handling work.
- [ ] Direct service/repository calls reject student admin actions, unapproved/suspended selling, wrong-owner listing/order updates, conversation access by nonparticipants, and unauthorized restoration.
- [ ] Applications validate required fields; duplicate pending submissions and stale review decisions cannot create duplicates; approve/reject operations and audit logs commit or roll back together.
- [ ] Rejection/reapplication preserves prior reasons/records; approval survives restart; new accounts are buyers and approved sellers require no per-listing approval.
- [ ] Suspension reasons appear to the affected user; stale sessions/routes are blocked. Reactivation retains approval and independent hidden/removed states.
- [ ] Listing hiding blocks stale-screen purchases; restore with zero stock, removal, or suspended owner remains unavailable. Seller edits cannot clear hiding.
- [ ] Quantity/price bounds, simultaneous local purchase requests, double taps, rejected/cancelled orders, repeated transitions, and transaction failures never oversell or double-release stock.
- [ ] Hiding/suspension preserves existing orders/reservations; active sellers may fulfill hidden-listing orders, suspended sellers cannot; admin monitoring cannot change orders.
- [ ] Product edits leave historical order snapshots and totals intact. Messaging/history queries isolate accounts and retain data across restart.

### Persistence and Room tests

- [ ] Use instrumented Room DAO/transaction tests with representative data and migration tests using exported schemas and the approved Android test setup.
- [ ] Verify new install, repeat startup, all supported schema upgrades, uniqueness/foreign keys, and transaction rollback. A first release with no prior schema version needs schema exports and fresh-database tests; do not invent a legacy version merely to claim migration coverage.
- [ ] Verify private image persistence and disabled automatic backup rules. No desktop import or manual backup/recovery tests are required because those features are outside scope.
- [ ] Reopen/force-stop/restart and rotate during relevant flows; verify persisted decisions, stock, messages, image references, and form/session behavior. Never run destructive failure tests on retained demonstration data.

### Compose, device, and visual checks

- [ ] Run focused Compose navigation/form tests for authentication guards, seller status routing, validation, quantity selection, required moderation reasons, and account-switch back-stack clearing.
- [ ] Build with the project's actual Gradle wrapper; run relevant unit tests, Android lint, and instrumented/UI tests on an emulator or device. Report unavailable device checks explicitly.
- [ ] Manually verify supported API/device sizes, rotation, background/foreground and process recreation, keyboard insets, long content, large font/display scaling, TalkBack, missing images, and offline launch.
- [ ] Compare every screen against contract G and Phase 8; if an optional mockup was supplied, also document any deviations from it. Verify all major actions, loading/error/empty states, and tap targets.
- [ ] Run a complete buyer/seller/admin classroom scenario in airplane mode on one installation. Confirm no login, imagery, fonts, messaging, or setup step secretly requires a server.

**Exit:** Important business rules and preservation paths are tested; remaining limits are disclosed; no unexecuted tests are represented as passing.

## Phase 10 — Documentation and classroom handoff

- [ ] Update the Android README with Android Studio prerequisites, actual supported SDK/device versions, setup/build/run steps, project architecture, storage locations/policy, and test commands.
- [ ] Explain first-run operator admin setup, local account switching, buyer-only registration, seller approval, visible reasons, cash on pickup, and admin read-only order monitoring. Publish no passwords.
- [ ] Document fresh-mobile-data behavior, Room migrations, image persistence, disabled automatic backup, absence of import/export/password recovery, and uninstall/clear-data loss. No Java project or README is required to build or use this app.
- [ ] Explicitly state: all accounts/data live in this installation; another device has separate data; messaging is demonstrated by switching accounts; no cross-device sync, real email verification, push delivery, server, or online payment is provided.
- [ ] Prepare a short reproducible demo: initialize admin → register buyer and applicant → submit application → admin rejects with reason → applicant reapplies → admin approves → seller lists food → buyer orders → seller fulfills → review history → exchange local messages → admin hides/restores listing and suspends/reactivates student → verify reasons and independent states → restart and verify persistence.
- [ ] Use fictitious demo records, user-entered credentials, and approved seed controls. Do not ship real student data or a universal admin password.
- [ ] Deliver the complete Android project and a debug APK if the environment can build it, with installation instructions, version/build information, verification results, and known limitations. Keep signing secrets out of source control; publishing/store release is outside scope.
- [ ] Mark checklist items complete only with evidence. Report changed behavior, tests performed, unresolved failures, and any scope left for a later approval.

## Definition of done and current handoff

After explicit implementation authorization, completion means the native Kotlin Android app supports the documented buyer, verified seller, and administrator flows using Room on one device; stock and historical records remain correct; reasons are visible to affected users; permissions hold outside the UI; the mobile UI is polished and accessible; relevant checks pass; and documentation accurately states its offline classroom limits.

**Current authorization: apply review resolutions and create the Android app. Record verification honestly; do not treat unexecuted checks as passed.**
