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
