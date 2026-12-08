# Fiesta Night Cockpit — frozen design, 0.5.5
User approved the portrait 9:16 mockup in the FordFiesta chat on 4 December 2026. Preserve the design until explicit approval of changes. Reference image stays in the chat because its map contains local place information; do not commit personal location labels or screenshots.

## Measured target from 941 × 1672 reference
- Horizontal margin ≈ 26/941 (2.8%); vertical gaps ≈ 20/1672 (1.2%); dark graphite background #101114, graphite gradient surfaces #292C32 → #191B20, metallic outline #777981 at 52% opacity, red #F06470, text #F1F1F4, secondary #B7B9BE. Light scheme pearl/steel #F1F3F6 → #E1E5EA, burgundy #B91C30, dark ink.
- Header x≈28 y≈30..138: existing logo, italic bold DriveHome, clock/date right. Subtle red accent; no decorative image assets.
- Destination field y≈160..254: 52 dp min touch; search symbol, editable text, one action (arrow/IME), clear only when nonempty. Voice icon deferred until approved permission and working recognition.
- Casa/Lavoro/Recenti/Preferiti y≈280..352: distinct destinations, tap fills search; long press Casa/Lavoro edits; explicit encryption; recent only in session.
- Navigator segmented tabs y≈385..470: installed apps, selected tint; selection NEVER launches. Only search submission launches navigator. Provider widget remains independent. No redundant app chooser buttons.
- Widget group y≈495..1195: provider header, native widget fills available space, attached GPS/speed strip. Third-party pixels, Google branding, and controls unmodified. No active route, recenter or compass fabricated. RPM withheld until real source. No map SDK. Empty widget state offers add action.
- Media y≈1218..1334: real Media3 state, compact controls; opening DriveWave only via Musica if dock shown, otherwise via player info. Controls disabled if unsupported.
- Quick actions y≈1357..1455: music, phone, vehicle. Vehicle truthful unavailable status. Bottom dock y≈1495..1672: Home/App/Impostazioni, 64 dp minimum, simple selected red line. No Material navigation pill.
- Sizes adapt to density, font scale and insets; adaptive height allocates remaining space to the real widget; scroll remains available and the search stays mounted during keyboard resize. Landscape two columns. Touch targets ≥48 dp where feasible. Preserve current widget host ID and active selection.

## Release double-check
1. Unit-test URL encoding, provider allowlist, empty/unsupported destination, layout budget. Verify no routing/map SDK or sensitive permission regression.
2. Build/lint, install actual debug APK in clean Android emulator; capture dark/light portrait and landscape screenshot, verify process running and Home UI exists. Screenshots are CI evidence, not production mockups; emulator has no Google Maps widget. No personal data in images.
3. Review screenshots against this spec before manually publishing signed APK; do not claim exact visual match before inspection. Final device tests for existing widget, real Maps/Waze destinations, widget independent of selected navigator, GPS, media and theme. Hardware QS8 separate.
4. Action audit: selector chooses provider; arrow/IME dispatch same logical submit, clear edits text, chips fill/edit destinations, widget gear opens widget settings, GPS icon toggles GPS, media transport controls distinct, dock app launches/vehicle status, bottom tabs navigate pages. No duplicate click targets for selecting/launching navigator. No permission changes, no automatic launch or recording of location.

## 0.5.6 approved UX delta (4 December 2026)
User authorized revision after real device feedback. Preserve the graphite/red identity and native widget; supersede the three navigator tabs with a single selection-only icon menu inside search. Keep one submit arrow/IME action. Local matching suggestions only from explicit saved destinations and session recents; explain no local matches. No remote address autocomplete yet. Save current position by explicit snapshot and confirmation using existing foreground GPS (age ≤10 s, accuracy ≤100 m), encrypted existing store. No new permissions or geocoder. Music and Phone move to optional bottom dock, Vehicle information in Settings; increase widget budget. GPS action labeled. Map remains provider widget, not a live external navigation route. Retain visual release gate; verify IME, multiple providers, old saved data, real GPS and device layout manually.

## QA procedure update (4 December 2026)
User explicitly approved making emulator verification optional after intermittent CI acquisition failures. Build, unit tests, lint, sensitive-permission and launcher APK checks, persistent signing and certificate verification remain mandatory. Publish signed test prereleases only after mandatory checks pass; optional emulator runs are available through workflow dispatch and must pass if requested together with publication. Review actual physical-device screenshots against the frozen design and approved UX delta during collaudo, before declaring the version validated or starting further development. Do not equate skipped emulator with a passed visual test. No production certification implied.

## 0.5.7 approved launcher-first delta
Remove Home free-text search and selector; one direct Navigate action beside prominent 44–52sp GPS speed, provider selected in Settings. Casa/Lavoro/Preferiti keep encrypted storage and explicit GPS snapshot, tap saved destination launches a compatible navigator or offers compatible chooser, save is separate from launch. Session recents inside Favorites. GPS toggle in Settings; widget automatic or manual height respects provider minimum. Preserve media/dock and theme. No active external navigation in widget. Physical device QA required.

## 0.5.8 GT Performance — approved delta
Approved clean portrait GT concept, no DriveHome/Fiesta header text, time/date right, weather area left (unavailable until real source approved), angular large GPS speed and direct full-width Navigate, three place shortcuts, media, configurable app shortcuts, bottom dock. No fictitious road limit or weather. Widget hidden by default without deleting host binding; Settings enables it. Existing encrypted favorites keep addresses and gain optional name map, edit and rename. Audio source menu dynamically uses installed apps; explicit launch updates selected source, verified DriveWave only has real controls; automatic cross-app active playback detection blocked by permission policy. No notification listener, internet, new permissions or sibling changes. Physical QA required; mockup not proof of implementation fidelity.

## 0.5.9 refinement
Refine approved GT visual language with layered graphite gradient, angular gauge, subtle accent on Navigate, dynamic gauge height and consistent favorite tiles. Keep DriveWave mini-player even when external apps open; Radio dock is direct. Actual Media3 isPlaying drives decorative playback pulse only, never audio capture. DriveMusic independent later, no placeholder. Preserve old source prefs, favorites and widget. No live weather/road limit until real source. Physical visual QA still needed.

## 0.5.11 approved refinement
Weather header shows actual temperature and conditions with Open-Meteo attribution and time, tap for consent/settings. Reduce gauge budget and vertical spacing for favorites, responsive 2–4 tile widths; fixed dock, GT palette and navigation unchanged. No fabricated weather or media state.

## 0.5.12 approved refinement
Weather condition vectors, nearest area label and diagnostic states. Adapt gauge height to visible media/favorites/widget and available space, center remaining content if it fits, scroll otherwise; dock remains fixed. Optional FM external launch in existing audio selector, no fake radio state. Preserve GT palette and navigation.

## 0.5.13 media delta
One media card follows the chosen source and observed playback starts across accessible sessions. Show real app icon/name and actual metadata/commands only when connected; fallback card opens the external app and has no transport controls or playback animation. Audio chooser shows configured sources and selection, dock remains fixed. No invented FM frequency or audio state.

## 0.5.14 road-limit settings
Preserve GT gauge and sign styling; show regional inventory, size/date, status, manual import/update and confirmed removal in Settings. No fictitious sign or default limit. Other cockpit panels unchanged.

## 0.5.17 offline cockpit — user approved 8 Dec 2026
Remove online weather. Replace header with Trip A/B and moving GPS course plus single clock/date; adapt three-column concept to narrow/large-font screens, preserve light/dark GT identity, existing favorite apps, gauge, navigation, media and fixed dock. Trip and heading are offline estimates and never fabricated. See docs/offline-trip-compass.md. User-approved mockup remains reference, not exact implementation evidence.

## 0.5.18 — corrected compact travel header, 8 Dec 2026
0.5.17 physical screenshots rejected. Use three zones in ordinary portrait, approximately 48dp tab touch targets, compact stacked trip metrics, centered dial/course and clock/date at right. Target header <=128dp on 360/393dp default-font portrait. Only narrow or accessibility font-scale fallback may stack. Keep existing light and graphite palettes and all functions; cap gauge with media/favorites to recover visible favorite tiles. No new location or privacy behavior. Mandatory actual-emulator screenshot and accessibility bounds gate (360dp dark,393dp light,landscape); fixture selects a real Settings app as external FM shortcut and favorite, does not emulate trusted DriveWave playback. Inspect actual PNGs separately before publication; no automatic push release for this change. Physical device test still required.
