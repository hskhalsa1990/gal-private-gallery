# Unreleased

### On this day
A "On this day" row at the top of the Timeline shows photos taken on today's date in earlier years, one card per year. Tap a card to open that day's photos.

### Batch rename
Select photos in the Timeline and tap the rename icon. Enter a pattern such as `Trip-{date}-{n}`.
Tokens: `{date}` capture time, `{n}` position (zero-padded, required so names stay unique),
`{album}`, `{name}` original name, `{ext}` extension (kept automatically if omitted).
The system asks for write access once, and the rename runs only after you grant it.

### Batch rotate
Select photos in the Timeline and tap the rotate icon to turn them 90° clockwise. An Undo snackbar reverses the rotation. Flip and auto-enhance on many photos are not yet available.

### Export size and quality
Saving an edit as a copy now asks for a size (original, 2048, 1280, or 720 px on the longest side) and a JPEG quality (95%, 85%, or 70%). Copies are never enlarged. Sharing from the Timeline still sends the originals.

### Hidden folders
Settings → Hidden folders lists your folders. Turn one on to hide its photos from the Timeline. They stay in Albums, Search, and Favourites, and "show hidden" reveals them, as for hidden photos.

### Passport photo maker
Select one photo in the Timeline and tap the person icon. Drag to position the frame, pinch or use the slider to zoom, then pick a size. **Save photo** writes one photo at 300 DPI. **Save 4×6 sheet** fits as many copies as possible on a 6×4-inch sheet. Sizes are starting points only: check the current official requirements for Passport, PAN and other IDs before printing.

### Clean up blurry and dark photos
Library insights → **Review low-quality photos** finds photos the index marks as blurry or badly exposed, and offers to move them to Trash. The Trash move shows Undo, and you can restore them from Trash. Uniform photos such as clear sky can be flagged as blurry, so check the list first.

The index now stores sharpness and exposure separately. Photos indexed in an earlier version need one re-index before they can be checked.

### Retouch brush size and preview ring
Heal and Clone now show a **Brush size** slider. A ring under your finger shows the brush's real size on the photo. The default is 2% of the longer side, as before.

### Viewer: Undo after trash, and tags and notes
- Deleting a photo from the viewer shows "Moved to Trash" with Undo. Undo restores it and keeps you in the viewer.
- The viewer menu has **Tags & note**, the same editor as the Timeline.

### Draggable curve editor and faster place search
- **Curve** (S Curve button) opens a curve you drag to shape the tones. Tap an empty area to add a point; Reset returns to the original.
- Place labels are cached per grid cell, so search is faster on large libraries.

### Retouching: spot heal and clone stamp
- **Heal** (✚): tap a blemish. The app searches the nearby area for texture that matches the surroundings, copies it in, and matches its colour. Each tap is one undoable step.
- **Clone** (⧉): tap once to set the source, then tap where to stamp. Later taps keep the same offset from the source. Tap the Clone button again to set a new source.

The brush is about 2% of the photo's longer side. These are simple sampling methods, not the Photoshop algorithms, so heavy edits on busy backgrounds will show seams.

### Adjustment tools in the editor
New sliders: **S-curve** (contrast curve), **Gamma** (midtones), **Hue** (±90°), **Sharpen** (unsharp mask), and **Vignette** (darkens the corners). They stack with brightness, contrast, and saturation, and each change can be undone. The S-curve is a single strength slider, not a draggable curve, and there are no separate black or white level points yet.

### Size and quality when sharing
Share from the Timeline now asks for a size and quality. Photos are resized and re-encoded as JPEG, with rotation applied and EXIF dropped. Original size shares the files as before. Videos are always shared unchanged.

### Animated GIF maker
Select 2 to 30 photos in the Timeline and tap the GIF icon. Each photo becomes a 320 px frame shown for 0.8 s, looping forever, saved to Pictures/Gal. The encoder is built into the app and uses a fixed 256-colour palette, so smooth gradients may band.

### Collage maker
Select 2 to 4 photos in the Timeline and tap the collage icon. The photos are combined into a square JPEG (2048 px) and saved to Pictures/Gal. Nothing leaves the device.

### Large screens and back gestures
- The Timeline shows two more columns on screens 600dp wide or more (tablets, unfolded Pixel Fold), up to eight.
- Back clears an active selection in the Timeline before leaving the screen, which works with predictive back gestures.

### Tags, notes, and a home-screen widget
- **Tags and notes.** Select photos in the Timeline and tap the tag icon to add comma-separated tags. With one photo selected you can also write a short note. Tags and notes are stored on the device and are searchable, so `receipts` or `mum` finds them.
- **"On this day" widget.** Add the Gal widget to your home screen to see today's memory, or a random favourite when there is none. It reads only the photo library the app already has permission for.
- **Undo after moving to Trash.** Moving photos to Trash from the Timeline now shows "Moved N to Trash" with an Undo button.

### Library index saved to disk
The index (places, camera and lens search, similar photos, and quality scores) is saved in app storage and reloaded at startup, so you only index new photos after a restart.

### Library index: places, camera search, similar photos, best first
Settings → Library insights → **Find in your library** opens:
- **Places from GPS**: geotagged photos grouped into ~2 km cells, labelled by coordinates (for example "near 48.87, 2.35"). Names are not looked up, because the app stays offline.
- **Similar photos**: groups of near-duplicates such as burst shots, found with a perceptual hash, so resized or lightly edited copies match too.
- **Best photos first**: a flat list sorted by a quality score that combines exposure and sharpness.

These use a shared on-device index that reads EXIF (GPS, camera, lens) and computes thumbnail statistics. Run it once per session with **Index library**. Search also matches the indexed camera make, model, lens, and place: for example `canon` or `48.87`.

### Event albums
Photos taken within six hours of each other form an event (at least three photos). Events appear in the Smart albums row, and you can rename any smart album from its screen with the rename icon. Names are saved on the device.

Limitations: similar-photo search covers the first 4,000 photos. Quality sorting lives on its own screen, because the Timeline's day headers override any sort order.

### Library insights
Settings → Library insights shows:
- total storage, with breakdowns by type, year and album, and the largest files
- **Check photos**: a scan on this device that flags likely too-dark, overexposed or blurry photos. Tap a result to open it.

Known limitation: uniform images (clear sky, a plain wall) have few edges, so they can be flagged as blurry even when they are sharp. The thresholds are heuristics and should be tuned on real photos.

---

# Gal Gallery — v4.3.0

On-device "smart" features: trips and years on the Albums tab, metadata search, and
per-photo editing suggestions. Everything runs offline; no network permission was added.

## New

### Trips & years
A "Trips & years" row sits at the top of the Albums tab.
- **Trips** are found automatically from photos taken close together: no gap longer than
  two days, spanning 2 to 14 days, with at least 8 items. Longer runs count as everyday
  photos, not trips.
- **Years** gets one album per calendar year that has photos, newest first.
Opening one shows its photos, and the viewer swipes only through that album.
Turn trips off in Settings ("Trips in Albums") if you only want the year albums.

### Metadata search
The search bar still matches file and album names, and also understands:
- year (`2023`), month (`march` or `mar`), season (`summer`, `winter`)
- type (`video`, `photos`) and `favourite`
Words combine, so `paris 2023` returns only Paris photos from 2023.

### Editor: per-photo suggestions
Tapping **Auto** analyses the photo and shows a chip for each suggested edit (lift shadows,
add contrast, boost colour). Tap a chip to apply just that adjustment, or **Apply all**.
Every change can be undone.

## Known limitations
- Trip detection is heuristic; some trips may be missed.
- Suggestion chips stay visible until applied or until Auto is tapped again.
- Seasons assume the northern hemisphere.

— versionCode 9 · versionName 4.3.0

---

# Earlier release — v4.1.0

A big quality-of-life release. Multi-select everywhere, a completely overhauled viewer,
a richer photo editor, a much better video player, a floating Material You navigation
pill, the whole UI moved to M3 Expressive's spring-based motion system, a 44-theme
Ptyxis palette pack, a font picker, a duplicate finder, and local folder backup.

## New

### Multi-select on every grid
Long-press a thumbnail on Timeline / Albums / Favourites / Search / Trash to enter
selection mode. Contextual top bar shows count, close, select-all and bulk actions:
**Share · Favorite · Copy to album · Move to album · Trash**. Trash screen offers
**Restore + Delete forever**.

### Favourites tab + Trash reachable
- **Favourites** is now its own tab (heart icon) — the DB column was wired up but the
  UI didn't exist before. Heart toggle in the viewer flips it.
- **Trash** is reachable from the Albums overflow menu (it was orphaned before — the
  screen existed but nothing navigated to it).

### Timeline date headers
Grouped by day — *Today / Yesterday / Mon, MMM d / MMM d, yyyy* — using `dateAdded` so
fresh drops land in *Today* instead of an unexpected older day.

### Viewer overhaul
The fixed bottom pill toolbar is gone. Tap to reveal:
- Back FAB at top-start
- **Title chip** centre-top (with middle-ellipsis so the extension stays visible —
  positioned below the display cutout)
- **3-dot menu** top-right: **Share, Favorite (toggle), Edit, Rotate, Set as wallpaper,
  Rename, Copy to album, Move to album, Open with…, Info, Delete**

**Info sheet** now reads EXIF on demand: date taken, camera make/model, lens, ISO,
aperture, shutter speed, focal length, and GPS coordinates (tap to open in your maps
app). Requires the location permission to be granted — the app now requests it
alongside the media permissions on first launch.

**Set as wallpaper** goes straight to an in-app Home / Lock / Both picker that calls
`WallpaperManager` directly — no external app involved. (An earlier build routed
through the OEM system crop+picker intent first, but that intent resolves
unpredictably across devices and could launch an unrelated app, e.g. Contacts'
photo-attach cropper, instead of a wallpaper picker. The OEM picker is still one tap
away via "System picker…" inside the dialog, for anyone who wants its crop UI.)

### Video player — Material You 3 + more controls

Bar redesign:
- Bottom bar is a floating M3 Surface (`surfaceContainerHigh`, `shapes.extraLarge`,
  tonalElevation, shadow) — picks up the wallpaper accent on dynamic themes.
- Slider uses `primary` thumb + active track, `surfaceContainerHighest` inactive track.
- Play/Pause is a prominent **`FilledIconButton`** at 56dp filled with `primary`. Icon
  cross-fades on state change.
- Position + duration labels flank the slider with typography from theme.

Right-side icon column (floating M3 Surface) with **active-state chip** highlighting
when a control is engaged (`secondaryContainer`):
- **Playback speed** (0.25x – 2x)
- **Aspect ratio** cycle (Fit / Zoom / Fill)
- **Repeat mode** cycle (Off / Once / All)
- **Picture-in-Picture** with safe 16:9 fallback when metadata hasn't loaded
- **Subtitle / audio track selection** (when the file has multiple tracks)
- **Frame capture** — saves the current frame as JPG to Pictures/Gal

Gestures:
- **Double-tap** left/right halves: skip ±10s
- **Vertical swipe** left half: brightness · right half: volume (with M3-styled
  centre indicator using `primary` for the progress bar)
- **Single tap** toggles controls — and bringing controls back after the auto-hide
  timeout now works (a gesture detector race was eating the single tap).

### Editor (image)
A full pass on the edit screen:
- **Filters** — 7 presets (None / B&W / Sepia / Vintage / Vivid / Cool / Warm)
  composited into the colour pipeline alongside brightness/contrast/saturation.
- **Flip H / Flip V** alongside the existing 90° rotate buttons.
- **Crop aspect presets** — Free / 1:1 / 4:3 / 16:9 / Original. Apply button always
  visible regardless of phone width (split row layout).
- **Markup / Draw mode** — freehand strokes in 6 colours and 3 brush sizes. Strokes
  are clipped to the actual image area (no stray pixels in the letterbox). Apply
  bakes the strokes into the bitmap.
- **Undo / Redo** — now snapshots bitmaps on Crop and Draw so undo actually reverts
  those operations (previously only sliders/filter could be undone). 20-step history,
  snapshots recycled on close.
- **Save in place** (overwrites the source via `createWriteRequest`) alongside the
  existing **Save copy**. In-app confirmation dialog before the system permission
  flow + proper toast when the user denies the permission.
- **HEIC guard**: source files refuse Save in-place with a clear toast (Android's
  `Bitmap.compress` can't encode HEIC, so silently overwriting with JPEG bytes used
  to rot the file).

### Floating Material You navigation pill
Replaced the stock 80dp NavigationBar with a compact pill that genuinely floats over
content. Selected tab fills with `secondaryContainer`. Last row of thumbnails extends
behind the pill, with bottom contentPadding so nothing important is hidden.

### M3 Expressive motion sweep
Every animation now uses spring-based specs following M3 Expressive's motion-physics
system — six tokens (Fast / Default / Slow × Spatial / Effects). Spatial springs
overshoot for movement / scale / position; effects springs are critically damped for
opacity / colour. Replaces all hand-tuned `tween(180)` / `tween(220)` durations across
the codebase.

### Splash
Suppressed the visible launcher-icon flash on Android 12+ cold start — splash is now
just a brief black frame so the app appears to load straight into the first screen.

### 44 new themes (Ptyxis palette pack)
Settings → Display → **Ptyxis**: a full terminal-palette pack ported in — Nord,
Kanagawa, Monokai Pro, Solarized, GitHub, Everforest, Synthwave, Dracula-adjacent
sets, and more, 44 in total. Pick from a scrollable named-swatch row exactly like the
existing Catppuccin/Dracula accent pickers. Every palette keeps its real, authored
colours (background/foreground/full ANSI table) — nothing invented.

### Font picker
Settings → Display → **Font**: 13 selectable typefaces (Nunito, Cormorant Garamond,
IBM Plex Mono/Serif, Playfair Display, Space Grotesk, Quicksand, Press Start 2P, and
more), each shown as a live "Aa" preview in its own face. Applies app-wide; DotGothic16
remains the default.

### Find duplicates
Settings → Library → **Find duplicates**: scans the library (size, then a streamed
SHA-256 content hash — never hashes the whole library, only same-size candidates),
groups exact-copy photos/videos, and shows each set as a thumbnail row with the oldest
copy marked **KEEP**. Everything but the kept copy is pre-selected; review and send to
Trash in one tap. Nothing is ever permanently deleted from this screen — duplicates go
to Trash like any other delete, so a mis-scan is always recoverable.

### Local folder backup
Settings → Library → **Backup to folder**: pick any folder via the system folder
picker (Storage Access Framework) and copy the whole library into it — a progress
dialog tracks it live. Fully offline, no cloud, no account; re-running a backup into
the same folder skips files already there instead of duplicating them.

### Android 13 support
Lowered `minSdk` from 36 to 33 — the app now installs on Android 13 and up instead of
requiring the very latest OS release.

## Fixes

### Critical
- **Trash returned empty on Android 11+** — MediaStore filters trashed rows out of
  any default query, so the SQL `IS_TRASHED=1` clause matched nothing. Now uses the
  Bundle-based query overload with `QUERY_ARG_MATCH_TRASHED = MATCH_INCLUDE`.

### UI
- Viewer no longer has a black bar at the top (outer Scaffold used to reserve
  status-bar inset on every screen even when the viewer is immersive).
- Viewer title chip clears the display cutout / punch-hole on Android 12+.
- Sort and grouping now both key on `dateAdded`, so newly dropped photos land in
  *Today* instead of a random older day.
- Floating nav pill no longer reserves a "rectangle" of empty space above it; it
  truly overlays content.

### Real-time updates
- New `MediaStoreRefresher` bumps on every `onResume` and kicks
  `MediaScannerConnection` on DCIM / Pictures / Movies / Downloads so files dropped
  via a file manager show up as soon as you switch back to the app.

### Search
- Was filtering the already-loaded timeline list, which could miss results in large
  libraries. Now runs a real `LIKE ?` query against MediaStore (DISPLAY_NAME +
  BUCKET_DISPLAY_NAME), parameter-bound so SQL injection isn't possible.

### Video player
- PiP no longer locks to a 1:1 square when entered before video metadata loads.
- Tap-to-show-controls after the timeout works again.

## Security / privacy hardening

- **FileProvider path** was `cache-path "."` — the entire cache directory was reachable
  via URI grants. Now scoped to `share/` subdirectory; share temp files write there.
- **IntentViewer** validates the incoming URI scheme via `UriValidator` before
  rendering anything (defence in depth — the manifest already restricts to
  content/file, but a misrouted intent would have skipped that).
- **Filename sanitiser** for rename + new-album-name was only stripping `/`. Now
  strips `\/:*?"<>|` plus control chars and leading dots (path-traversal guard).
- **FLAG_SECURE regression caught before release** — an in-progress refactor of the
  viewer had made screenshot/screen-recording protection an opt-in setting (default
  off) instead of always-on while viewing media. Restored as unconditional in the
  viewer, and added it to the photo editor as well (which never had it). The app-wide
  "Block screenshots" toggle in Settings still exists as an *additional* opt-in for
  the rest of the app.
- All these layer on top of the existing posture: EXIF stripping on share, secure
  delete (random + zero overwrite), signature verification on release builds, no
  network permission, empty trust anchors, backup excluded.

## Notes

- A handful of M3 Expressive components are still gated behind `internal` in the
  public AAR (HorizontalFloatingToolbar, LoadingIndicator, SplitButton, ButtonGroup,
  FabMenu, wavy progress indicator). The motion physics that `MaterialExpressiveTheme`
  would have provided IS shipped — by instantiating springs directly with the
  published Expressive damping/stiffness values. When the components are promoted to
  public API, swapping in the official wrappers is a small edit.
- Real-time updates depend on the file manager notifying MediaStore. Most modern
  file managers do; if yours doesn't, the app will catch new files on next resume
  via the manual scanner kick.

## Known issues (not fixed in this release)

A code-review pass this session found these; flagging so they're not lost. Roughly
ranked by severity:

- **Move to album can delete originals it never copied.** If moving several items and
  only some copy successfully, the move still deletes *all* selected source files —
  the ones that failed to copy are lost. (`MediaRepository.moveToAlbum`)
- **Timeline sort order is partially ignored.** Every sort mode still renders through
  day-grouped sections ordered newest-day-first, so "Oldest first" / "Name A-Z" /
  "Largest first" don't produce a single continuously-ordered list. (`TimelineViewModel`)
- **Rotating a mirrored photo drops the mirror.** EXIF orientations outside the plain
  0°/90°/180°/270° cycle (e.g. a horizontally-flipped capture) silently reset to
  unflipped before rotating. (`MediaRepository.rotateOrientation`)
- **Video player volume swipe barely responds.** The gesture converts each small
  per-frame drag delta straight to an integer volume step with no accumulator, so it
  takes an unusually fast swipe to register. (`VideoPlayer.kt`)
- **Cold-start hitch risk.** Coil's image loader factory does a blocking DataStore
  read via `runBlocking` on whatever thread requests the first image (typically main).
  (`GalApplication.newImageLoader`)
- **Bulk trash/restore is unbatched.** "Empty trash" / "Restore all" build one
  MediaStore request covering every item at once; a very large trash (several
  thousand+ items) could theoretically hit the Binder transaction limit.
- **Search treats `%`/`_` as SQL wildcards.** Not a security issue (query is
  parameter-bound), but a literal underscore or percent sign in a search term matches
  more broadly than expected.
- **Bulk import is now capped.** Switching the import picker to the Android Photo
  Picker caps a single import at the platform limit (commonly 100 files); the old
  document picker had no such cap, and there's no in-app message when the cap is hit.

— versionCode 5 · versionName 4.1.0
