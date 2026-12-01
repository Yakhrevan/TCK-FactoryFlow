# TCK FactoryFlow: Android E2E QA and UX review

Date: 2026-12-01 (IST)
Review branch: `fix/offline-auth-e2e-ux-hardening` (draft PR #1; not merged)
Figma concepts: https://www.figma.com/design/EbDQgWWRbVxYC9aNa5aavV
Scope: **TCK FactoryFlow**, not the separate LYRA AI Assistant APK.

## Evidence and test status

| Area | Status | Evidence / follow-up |
| --- | --- | --- |
| Android build | **Passed** | CI #281 built debug and unsigned release APKs; release remains unsigned |
| Installation and launch | **Passed on hosted API 33 Google APIs emulator** | Gradle installed app/test APKs; real `MainActivity` launch test passed. No physical-device or API 26/35 evidence |
| Firebase email/password | Blocked | `app/google-services.json` intentionally absent; no test Firebase organisation, account, membership, or App Check provisioned |
| Registration and logout | **Offline repository test passed** | Verified local staff registration, salted verifier, session and logout; not a live Firebase or admin UI provisioning journey |
| Dashboard and navigation | **17 destinations opened in real Activity** | A provisioned offline admin traversed the bottom bar and full menu, with destination assertions. Form-submit journeys remain to be tested |
| AI chat | Not applicable | No chat screen, LLM client, or AI-backend integration in this repository |
| Notifications and permissions | Not implemented | Manifest currently has internet and network-state permissions; no Android notification permission or push flow |
| Restart and session persistence | **Partial pass** | MainActivity recreated after full navigation; separately local session survived repository re-instantiation, and logout cleared it. True process death/reboot and revoked cloud session untested |
| Crash and performance | **No reported instrumentation failure** | 32/32 tests passed with an empty `AndroidRuntime` fatal-error scan. UTP uninstalled the APK before the initial post-test cold-start attempt; reinstall/metrics fix awaits a new run. No performance threshold or device matrix established |
| Backend TypeScript / Firestore rules | **Passed** | CI #281 `backend-security` green, including Firestore emulator rules; this is not live Firebase acceptance |

Validated CI #281: https://github.com/Yakhrevan/TCK-FactoryFlow/actions/runs/46564865205 — **32 tests, 0 failures, 0 skips; all three jobs successful**. Diagnostics artifact includes 19 PNG captures from the standard-rendering emulator.

CI #280 ATD screenshots were all black because Automated Test Devices disable hardware rendering (see [official Android documentation](https://developer.android.com/studio/test/managed-devices)). CI #281 switched to a standard Google APIs image: dashboard, production, stock, dispatch, and 12 other module screens showed rendered UI. **Reject the `bottle-products.png` capture:** the frame was taken while the More menu remained visible. **Reject `98-login-after-cold-start.png`:** it shows the device launcher because the reinstall script used `app-debug.apk` rather than this project's configured `tck.apk`. Both timing and APK filename are corrected in the follow-up. Functional tests still verified the Products destination; these are screenshot-evidence limits.

## Screenshot-grounded UX observations (CI #281)

1. **Dashboard:** The hero and first metric tile both show "Good bottles today". Deduplicate and put actionable exceptions or shift progress in that tile. Original TCK logo is visibly present in both top bar and hero.
2. **Production/Packing/Staff/Reports:** Shared page headers are quite tall on the 360dp-class viewport; some subtitles wrap below large primary actions. Compact the header and standardize CTA size/location so the first actionable content starts higher.
3. **Finished stock:** The screen shows `0 / 6` configured products and six low-stock alerts but no prominent "Configure product pack sizes" CTA at the top. This should be a blocking setup state, visually distinct from genuinely low warehouse stock.
4. **Dispatch/Customers/Orders/Planning:** Empty states explain missing records, but most do not repeat the creation action in context. Add a "Create first…" button on each empty-state card and show the dependency sequence from customer/product to dispatch.
5. **Sync outbox:** `STAFF_CREATED`, raw event keys and the long NEEDS_REVIEW explanatory paragraph read like diagnostics. Provide human-readable event names, status, last retry, and a short next-action line; keep identifiers in expandable details.
6. **Staff:** Long account email wraps onto multiple lines inside both overview and staff cards. Use truncation/copy affordance and display role/active status separately; audit the permission matrix for large text scaling.
7. **Reports:** Two manually formatted `yyyy-MM-dd` fields dominate the first viewport. Use accessible date pickers, a selected-period summary, and compact presets; provide export feedback.
8. **Machinery:** Four tabs plus detailed cards are usable but tight on a narrow phone. Verify labels/selection/focus at 200% font scale, and improve machine-status hierarchy.

The captures show baseline and empty states, not successful data-entry/modification flows; they cannot prove form validation, visual quality after nonempty data, or TalkBack accessibility.

## Security and functional findings

1. **P0: Offline authentication accepted any non-blank password.** It looked up an active local staff record and portal role, but did not compare the submitted password to credentials. A local administrator record could therefore be impersonated by knowing its email. Fixed in the review branch by requiring a device-provisioned salted PBKDF2-SHA256 verifier and rejecting legacy accounts without one. Offline wrong-password and registration-verification instrumentation passed in CI #281.
2. **P0/P1: Local role switcher offered role escalation.** The switcher allowed an authenticated local admin to create an arbitrary local role session without re-authentication. Its interactive role options are now display-only and the direct role-set helper is removed. A properly authenticated change-account workflow remains future work.
3. **P1: Staff portal could not authenticate staff-role records.** The three-portal UI emits `staff`, but the old allowed-role mapping did not include `staff`; this rejected production, packing, warehouse, dispatch, and viewer roles. Mapping corrected in this review branch.
4. **P1: Cloud organisation fallback.** Cloud role resolution previously defaulted a missing `organisationId` claim to a literal organisation. Now it fails closed when the claim is absent. Admin provisioning must set organisation claims before cloud sign-in.
5. **P1: Restored cloud session lost assigned factory IDs.** `currentSession()` omitted the fetched `factoryIds` and silently used the data class default. The review branch preserves membership-assigned factory scope when restoring cloud sessions.
6. **P1: Potentially misleading connectivity badge.** Firebase initialization or network capability does not prove a successful authenticated backend response, nor realtime sync. Badge copy now distinguishes cloud sign-in availability from proven sync.
7. **P1: Device backup exposure.** Android platform backup was previously enabled for local factory data. It is disabled in the review branch; use the explicit authenticated database backup instead. Confirm the business's data retention and recovery policy before release.
8. **P1: Cloud dispatch acceptance is still unverified.** Per README and source, cloud production/packing callables exist but must be deployed and tested; authoritative dispatch cannot be called complete until Android dispatch posting, membership, stock initialization, and concurrent two-device tests pass.
9. **P2: Main activity is monolithic.** `MainActivity.kt` exceeds 3,000 lines and hosts screen state, workflows, persistence orchestration, and many dialogs. This increases regression risk; migrate incrementally to feature ViewModels and screens.
10. **P2: Small-text density and navigation hierarchy.** Repeated 9–11sp labels and 17 destinations behind a secondary menu reduce legibility and discoverability on 360–390dp displays. Apply the proposed design system and test font scaling to 200%.
11. **P1: Cloud rejection could fall back to stale offline access.** The original login button retried local credentials after any Firebase error, including an inactive/missing membership. Cloud authorization failures now display the cloud error and do not trigger an automatic offline downgrade; a regression test covers this case.

## Required E2E runbook

Use **disposable** Firebase test users and a dedicated non-production factory/organisation. Do not write to live inventory.

| ID | Flow / expected outcome |
| --- | --- |
| E2E-01 | Install signed debug APK on Android API 26/33/35, cold launch, check package name, no fatal logcat exception |
| E2E-02 | On fresh install without Firebase, app displays explicit local/offline state and **never** auto-creates an admin session |
| E2E-03 | Unknown local email and wrong password cannot log in; legacy staff row without verifier is rejected |
| E2E-04 | Admin provisions a staff account with a strong password; correct offline password allows only that account's role; wrong password fails |
| E2E-05 | Cloud sign-in with valid token, explicit organisation, active membership and allowed factory succeeds; invalid/revoked/inactive membership fails |
| E2E-06 | Logout removes local session; cold restart after logout returns to login; cold restart while authenticated restores only valid active member scope |
| E2E-07 | Traverse all 17 modules and back; retain/restore selected context where expected; no blank, dead, or overlapping destinations |
| E2E-08 | Configure product pack size, add 100 good bottles, pack into complete/loose stock, verify ledger and dashboard totals |
| E2E-09 | Attempt insufficient-stock dispatch; reject. Post valid mixed pack/loose dispatch once; repeated identical request must not double-post |
| E2E-10 | Attempt same idempotency key with changed payload; reject. Reverse an eligible dispatch with reason; restore stock once |
| E2E-11 | Two test devices race to consume the final pack through trusted server transaction; exactly one request wins |
| E2E-12 | Insert machine downtime, maintenance, quality, planning, customer, sales order, electricity entries and verify linked reports |
| E2E-13 | Toggle airplane mode, enqueue an event, observe **pending** state, reconnect, verify acknowledged/rejected state; no false cloud-confirmed claim |
| E2E-14 | CSV export and database backup/restore on populated test data; verify referential integrity and Room migrations |
| E2E-15 | Permission surfaces: no requests unrelated to implemented features. Push notification and AI chat tests remain N/A until developed |
| E2E-16 | Repeat cold/warm starts 20 times, rotation, process death and large font; collect fatal logcat, ANR traces, memory and launch timing |

## Page-by-page UX redesign backlog

The Figma file contains **18 editable 390×800 concepts**: login plus all 17 tab destinations. The concepts deliberately use empty/example values; they are **not screenshots or verified runtime behavior**. They preserve TCK brand blue and navy with Material 3 conventions and restrained movement.

| Screen | Recommended improvement |
| --- | --- |
| Login | One credential form; verified cloud/offline badges; role auto-detected from account instead of role-implying color tabs; error inline, loading lockout, show/hide password |
| Home | One critical status banner; only actionable daily KPIs; show data freshness and server/local source |
| Products | Search, filter and active/archived states; prominent pack-size-not-configured warning and product preview |
| Production | A guided product → line/machine → shift → quantities form with immediate good/reject reconciliation |
| Packing | Explain bottles-per-pack conversion, available balance and resulting packs/loose units before confirmation |
| Stock | Server-confirmed badges, clear local-vs-remote amounts, stale/unavailable states and per-product inventory groups |
| Dispatch | Customer and sales-order picker, line-item quantity editor, inventory preflight, review screen and safe idempotent retry |
| Electricity | Meter picker, prior reading, inline validation, kWh units, historical comparison |
| Reports | Date presets, consistent charts, comparison period indicator and export feedback |
| Customers | Searchable directory, deduplication hints and actionable contact information |
| Machines | Running/down/maintenance status, assigned lines, event timeline and service quick action |
| Quality | Inspection batch reference, defect categories, severity and pass/fail arithmetic validation |
| Planning | Date/shift filters, capacity context and status of planned versus actual output |
| Orders | Due-date grouping, fulfillment progress and explicit remaining pack quantity |
| Movements | Immutable movement timeline with signed quantities, source, actor and reason |
| Audit | Advanced filters, exact timestamps, actor identity and reversal relationships |
| Staff | Permission matrix, immutable identity, provisioning status, role security and deactivation confirmation |
| Sync | Pending/retrying/accepted/rejected counts; per-event diagnostics, last successful server acknowledgement |

## Global UI and release acceptance

- Material 3 brand theme: primary `#0756A4`, navy text `#102B4E`, background `#F1F7FC`, surface white. Use semantic green, amber, red only for actual state.
- All actionable controls have screen-reader labels and at least 48dp touch targets. Text should pass WCAG AA and Android font scale at 200%.
- All 17 modules should expose loading, empty, error, offline, and success states without conflating local and authoritative cloud data.
- Navigation must preserve selection and allow a reliable Back path. Avoid showing destructive actions without confirmation.
- Account switching must always reauthenticate; never restore access after staff deactivation or a revoked cloud session.
- Add structured crash/ANR collection with user consent, performance baselines, and an emulator matrix covering API 26/33/35.
- **Release must remain blocked** until a wider emulator/physical-device matrix, the full non-production cloud runbook, business-operation UI journeys, and release signing all pass. CI #281 is a valuable API 33 offline checkpoint, not release acceptance.

## Availability notes

This scratch execution host has no local Android SDK/AVD; testing ran on a **hosted GitHub Actions API 33 Google APIs emulator**. The earlier baseline emulator crash was resolved by CI runner fixes; CI #281 passed 32/32 instrumentation tests. Rendered screenshots were visually inspected with two rejected captures, described above. Figma concepts were created and checked for editable text/components and Roboto font usage; the native UI work preserves the original `tck_brand.png` logo. Canva design generation previously returned `quota_exceeded`, so no Canva design is claimed. TinyFish was used to check official Android Material 3/Compose guidance. **No live Firebase sign-in, AI chat, FCM delivery, full data-entry E2E, or production backend acceptance is claimed.**
