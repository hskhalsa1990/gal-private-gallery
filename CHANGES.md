# Changes in this fork

- Vault: `VaultCrypto.buildDecryptCipher` now reads the 12-byte IV with `readFully` (a plain `read()` may return fewer bytes and corrupt decryption) and closes the file if the header or key is bad.
- Signature check: upstream pins the original author's signing key, so a release APK signed with your own key would show the tamper dialog and refuse to start. It is now behind `BuildConfig.ENFORCE_SIGNATURE_CHECK` (default false, in `app/build.gradle.kts`).
- Added GitHub Actions workflow to build the debug APK.
- README: fork notice, 3D 360° diagrams, charts; clone URL placeholder.
- Added `make_diagrams.py` and the generated images.

Not compiled in this environment (no Android SDK or network): please run the CI build to confirm.

## Upgrade pass (v4.2.1)

- Security: `ExifScrubber.scrubAndShare` now closes its streams, sanitises the file extension, uses random temp names, and deletes the temp copy if scrubbing fails (no unscrubbed leftovers).
- Privacy: removed unused `POST_NOTIFICATIONS` permission (nothing posts notifications).
- Fix: "Yesterday" in the timeline is now calendar-based, so it is correct on DST change days.
- Feature: pinch to resize the Timeline grid (2–6 columns, one step per pinch, saved to the same setting as Settings → Grid). Observes gestures without consuming them, so scrolling and taps are unaffected.
- Feature: slideshow. Viewer ⋮ menu → Slideshow auto-advances (interval 2–10 s and loop on/off in Settings → Grid; default 4 s, loop on), keeps the screen on, waits for videos to finish being on screen (never cuts them), and stops on any tap.
- Feature: drag-to-select. Long-press a thumbnail, keep the finger down and slide across others to add them to the selection (works on Timeline, Albums, Favourites, Search, Trash). Auto-scrolls near the top/bottom edge; plain taps and normal scrolling are unaffected.
- Feature: hide from timeline. Select items → eye-slash button hides them from the Timeline only (they still show in Albums, Search, Favourites). An eye button appears in the top bar once something is hidden; tap it to reveal hidden items, select them and tap the eye to un-hide. This is tidiness, not security: hidden items are not encrypted. Use the Vault for private media.
- Feature: Trash countdown. Trashed thumbnails show "Nd" (days until the system deletes them); turns red at 2 days or less.
- Feature: Trash ⋮ menu → "Restore expiring soon (N)" restores everything the system will delete within the chosen window (Settings, 1–14 days, default 7).
- Feature: tap a date header on the Timeline to select that whole day (tap again to deselect). The header turns accent-coloured with a ✓ when the day is fully selected.
- Feature: "Go to date". Calendar button in the Timeline top bar opens a date picker and scrolls to the nearest day that has media (works with either sort order).
- Feature: fast-scroll thumb on the Timeline (libraries of 60+ rows/items). Appears while scrolling; drag it to scrub, with a date bubble. Not composed when idle, so it never blocks taps.
- Feature: album sorting (Albums ⋮ menu): Default, Name (A–Z), Most items. Remembered across restarts.
- Feature: pin albums. Long-press an album to pin/unpin it; pinned albums stay at the top (in the chosen sort order) and show a pin badge.
- Feature: settings backup. Settings → Library → Export/Import settings (JSON). Covers display/gallery prefs, pinned albums, hidden-item ids. Security options (biometric lock, secure delete, EXIF stripping, screenshot blocking, touch filtering, secure thumbnail cache) are never exported and never imported; all imported values are allow-listed and range-checked (`SettingsBackup`, unit-tested).
- Feature: search filters. All / Photos / Videos chips, plus a scrolling date row (Any time, Today, Last 7 days, Last 30 days, This year) at the top of the expanded search results. The chips also work without typing: with an empty search box, a chosen type/date browses the whole library (newest first). Date windows are calendar-day based (`DateRange`, unit-tested).
- Feature: optional "Boost brightness in viewer" (Settings, next to “Keep screen on”). Max brightness only while the viewer is open; the system brightness is handed back on exit and never modified.
- Feature: "Group by date taken" (Settings → Grid). The Timeline can group and sort by the photo’s capture date (MediaStore DATE_TAKEN) instead of when it was added, falling back to date added when unknown. Go-to-date follows the same choice. Included in settings export/import.
- Smart edit: "Auto" button in the photo editor. One-tap auto-levels (stretches the tonal range, lifts dark photos, small saturation boost) from a luma histogram. Fully on-device and undoable; sliders can fine-tune afterwards (`AutoEnhance`, unit-tested). No network, no ML model, no new dependencies.
- Tests: unit tests for date grouping (JUnit + MockK); `isReturnDefaultValues` enabled.
- Build: Android lint now fails the build on errors.
- CI: actions bumped (checkout/setup-java/gradle v5), Gradle wrapper validation, concurrency cancel, least-privilege permissions, runs unit tests + lint before building, uploads reports; Dependabot also tracks GitHub Actions and test libs.

Still not compiled here (no Android SDK or network): run the CI build to confirm. Not changed: `biometric` is on an alpha and `material3` on a beta; swap to stable releases once you have verified them against your Compose BOM.

## Cleanup pass (v4.3.0)

- Removed committed binary build output (`app/release/baselineProfiles/*.dm`).
- Removed a stray comment in `app/build.gradle.kts` and fixed the "Lifecycle" typo.
- `make_diagrams.py` now counts real lines and manifest permissions instead of using hard-coded numbers; all diagrams regenerated for v4.3.0.
- README rewritten: current version, full feature list, correct permission list, CI note.
- Added `NOTICE.md` with font and library credits.

Not changed: still not compiled here (no Android SDK or network). `biometric` is on an alpha and `material3` on a beta; confirm the CI run is green before releasing.

## Flat layout (v4.3.0)

- Moved from the standard `app/src/main/...` tree to a flat layout: `src/` (all app Kotlin), `tests/` (unit tests), `res/` (resources), and the manifest and Gradle files at the root. The `:app` module is now the root project, using custom `sourceSets` in `build.gradle.kts`. Folder count dropped from 54 to 16.
- Version catalog moved to `libs.versions.toml` at the root and registered in `settings.gradle.kts`.
- Removed the Gradle wrapper and the daemon JVM file. CI now installs Gradle 9.8.2 with `gradle/actions/setup-gradle` and runs `gradle` directly. Android Studio uses its own Gradle.
- `make_diagrams.py` reads the `package` line of each file, since folders no longer mirror packages.

Not verified: this layout was not compiled here (no Android SDK or network). The first CI run is the real test.
