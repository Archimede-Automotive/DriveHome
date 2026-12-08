## 0.5.21 — GT reference proportion corrections
- Corrected elliptical GPS dial to a circular arc with a larger numerical speed, separated labels and layered metallic rim; proportion-based height allocation.
- Balanced upper panels, larger compass, Trip metric and OBD icons, geometric GT slashes, centered navigation action and framed illuminated dock.
- Favorites title with three red slashes, readable real app tiles, fixed More shortcut; optional installed-app suggestions (Maps, Spotify, YouTube, phone, WhatsApp) without changing saved favorites. Long-press suggestions to add or dismiss.
- Compact media panel, preserved actual media controls, no new permissions or simulated OBD data. Device visual validation pending.

## 0.5.20 — GT Hybrid cockpit (visual candidate)
- Approved 8 Dec reference: black/red silver-rim GPS dial, true limit only, dual Trip rows with independent long-press reset, compass, GT Hybrid instrument, customizable vehicle name, fixed dock and Casa/Lavoro/Preferiti retained.
- Theme options moved to top of Settings; Android status clock remains the only clock. Existing favorite apps, navigation and media data/controls remain real.
- Hybrid instrument is explicitly unavailable until a compatible, separately approved read-only OBD transport is integrated; no new permissions, Bluetooth, networking, stored OBD readings or simulated data. Physical visual QA pending.

## 0.5.19 — GT Red Cockpit
- Reference-driven near-black/red theme, illuminated vector details and instrument styling.
- Local magnetic compass fallback, explicitly device heading; GPS course remains preferred and no invented direction.
- No new permissions, network or history. Physical QA pending.

## 0.5.18 — compact GT header (visual candidate)
- Three zones on normal portrait screens, compact selectors and central compass, no changes to Trip data handling.
- Recover favorite visibility, mandatory emulator screenshots and geometry assertions; publication held for visual review.

## 0.5.17 — Offline Trip & Compass
- Remove online weather completely and enforce no INTERNET permission in APK CI.
- Session-only Trip A/B GPS estimates, independent reset and fresh moving course; configurable responsive header.
- No route history, no new permissions, existing DriveRoad pilot and archives unchanged.
- Signed test prerelease pending mandatory CI; physical QA not yet complete.

## 0.5.11 — GT weather and radio reliability
- Optional Open-Meteo forecast with explicit opt-in, coarse area, foreground-only polling and expiring in-memory data.
- Reconnect verified media controllers after disconnect; preserve actual command availability.
- Compact favorite app tiles and GT spacing, fixed dock unchanged. No new sensitive permissions or OSM migration.

# Changelog

## 0.5.10 — Adaptive audio and offline speed limits (test)
- Authenticated adaptive media source UI; DriveMusic remains disabled until its released signer is known. No TamalutRadio integration.
- Optional offline OSM road-limit archive, local import and directional conservative matching, map speed sign only on recent confirmed fixes; hide when stopped, uncertain, missing or expired. No paid API, new permission or background GPS.

## 0.5.9 — GT refinement and dedicated radio
- Restore the verified DriveWave mini-player regardless of external app launches; Radio dock opens DriveWave. External apps remain in drawer/favorites; old source preferences retained but inactive.
- Playback activity animation only for actual isPlaying, not a spectrum or EQ. Refined GT geometry/background, prominent navigation, horizontally scrollable favorite app tiles and adaptive gauge height. No new permissions or DriveMusic placeholder controls.

## 0.5.8 — Smart Cockpit GT Performance
- Clean unbranded Home header, angular GPS speed gauge, direct navigation, optional widget hidden by default, configurable favorite apps and named encrypted destinations.
- Dynamic audio source picker from installed launchable apps; selecting/launching a registered source updates the panel, only verified DriveWave controls available. No generic active session discovery. Weather placeholder only; no posted speed limit without data source.

## 0.5.7 — Launcher-first cockpit
- Large GPS speed display and direct Navigate action; destination search belongs to navigator. Saved shortcuts launch compatible providers, editing and GPS snapshot retained. Recent session destinations inside Favorites.
- GPS enable/disable in Settings, automatic/manual widget height. No new permission, SDK or external activity embedding.

## 0.5.6 — Automotive UX refinement
- Compact selection-only navigator menu inside destination bar; one submit action. Local suggestions from explicit saved places and session recent destinations; no remote autocomplete.
- Save a recent, accurate foreground GPS fix explicitly in the existing encrypted address book; coordinate intents for Maps and Waze, no new location permission.
- Music and phone in optional dock, vehicle information in Settings, larger widget budget; explicit GPS action. External widget and active navigation remain independent; no forced PiP or embedding.

## 0.5.5 — Navigation Cockpit / Fiesta Night
- Custom cockpit shell, compact header, destination field, explicit saved-address shortcuts, selection-only navigator tabs, dominant native widget with integrated speed/GPS strip, compact media and dock.
- Direct destination intents for Google Maps/Waze; unsupported providers open their own app only when field is empty. No live route in the traffic widget, no microphone, no fictional compass/RPM.
- Visual validation gate and duplicate action audit; existing widget and data preserved.

## 0.5.4 — Home Redesign
- Compact GPS/speed and honest RPM placeholder, navigation toolbar, central native widget, media and simplified dock; adaptive widget height and scroll fallback. Two columns in landscape. Existing widget ID/permissions/settings retained.
- Navigation app remains independent from widget provider. No map SDK, no new permissions, no changes to legacy data.

## 0.5.3 — Widget Engine
- One optional Android AppWidgetHost slot, provider selection/search, system binding consent, configuration, persistent ID and height, safe replacement/removal, foreground host lifecycle. Existing navigation shortcuts remain as fallback. No map SDK or data migration.

## 0.5.2 — Pure Launcher
- Remove MapLibre and Maps SDK, map rendering and download/import from launcher. Navigation panel uses installed apps, selected navigator and chooser; no embedded third-party map claimed.
- Preserve independent foreground GPS, speed, solar theme, media and preferences; retain Google location opt-in without Maps SDK. All legacy files preserved.
- Signed APK comparison against v0.5.1 (57,413,467 B); CI checks no map or routing engine classes/assets. No direct Internet permission.

## 0.5.1 — Lightweight Launcher
- Extract routing/search code, bundled BRouter and Italian GeoNames assets into the preserved DriveNav baseline. Retain all installed private files and settings; no migration/deletion on update.
- Home map, GPS, speed, themes, map download/import, external navigator chooser and DriveWave retained. Legacy internal quick navigator preference means ask each time, never silently select an external app.
- CI checks APK for absent navigation assets/classes and reports signed size against verified 0.5.0 (70,517,068 B). No new permissions. DriveNav is not yet a standalone APK.

## 0.5.0 — Launcher First / Home layout
- Navigation-first responsive dashboard: map uses remaining portrait space; compact real DriveWave mini-player and quick actions remain visible when height permits. Scroll fallback for short windows, route previews and large fonts. Landscape side panel.
- Persistent visibility switches for media, quick actions and optional favorite apps strip. Original app icons, selected navigator label, missing/verified/disconnected radio states. No new permissions or changes to navigation engine/data.

## 0.4.14.2.6 — Smart Search Intelligence, UI foundation
- Persistent Home, Work, Favorites and Fuel shortcuts, existing saved destinations and localized common POI category labels.
- Expanded postal aliases. Separate experimental POI generation; no change to trusted installed North database yet.

## 0.4.14.2.5 — Integrated search and North Italy pack
- Search bar on offline home, integrated results with distances, fixed filters, saved destinations and quick POI searches.
- Direct installation of release-pinned, preindexed northern Italy database; separate scope and atomic activation, no arbitrary SQLite execution. Older data retained.
- Explicit Italian POI aliases and detail-first ordering for known category queries. OSM coverage is incomplete.

## 0.4.14.2.4 — Smart Data Manager foundation
- Explicit local search-pack installation via a foreground dataSync service, independent of dashboard lifecycle. Pause/resume, private staged input, committed batch checkpoints; no boot receiver or background GPS.
- Existing search packs stay valid. Device indexing still required for v1 text packs; preindexed distribution remains separate work.

## 0.4.14.2.3 — Destination filters
- Filter cities, addresses or POIs before database result limits; all remains default. Search keyboard action dismisses keyboard, fixed field and filters.
- Include municipality names only from unambiguous full GeoNames ADM3 keys; compact province names, retain genuine homonyms.
- Explicit straight-line distance label and missing-pack message. Existing data untouched.

## 0.4.14.2.2 — Country search data foundation
- Import country-specific OSM address/street/POI data packs and search locally by names, civic numbers, postcodes and brand/category aliases; distance estimates when GPS available.
- Fixed search field, compact results and simpler map settings. Separate data generation workflow; country packs require successful build and explicit browser download/import (private repository).
- No complete country data coverage guarantee; automatic country prompts, integrated RD5 downloads and route preferences remain pending.

## 0.4.14.2.1 — Route overview & saved places
- Fit successful route in expanded offline map, separate full-route action and endpoint markers.
- Saved-place cards, item-specific menus and named delete confirmation; explicit GPS save with confirmation and freshness checks.
- Group equivalent administrative seat and municipality records only when names and full administration codes agree.
- Address/POI catalog and country packages remain mandatory in the same milestone.

## 0.4.14.2 — Smart Search foundation
- Bundled Italian SQLite FTS catalog with aliases, administrative context and capital ranking; existing imports and routing segments retained. Morocco still uses its manual index.
- Local encrypted Casa/Lavoro and named saved destinations, select from search or map, edit/remove, no backup or automatic location history.
- Search errors distinguished from no results; duration displayed in hours/minutes.
- Street/civic/CAP/POI data, guided national package downloads and country prompts remain pending; routing engine unchanged.

## 0.4.14.1 — Routing compatibility and bundled Italy index
- BRouter v1.7.10 pinned release with lookup version 11 (previous 10), header compatibility count and validation before route/import, safe diagnostic categories R1–R9.
- GeoNames Italy ZIP bundled in CI with bounded HTTPS data download, validation and snapshot SHA256/source attribution; local initialization only when no existing IT index.
- Existing archives and RD5 files retained; incompatible ones can be replaced manually. Country package download, address index, turns, reroute and voice remain in 0.4.14 milestone. Device routing still requires verification.

## 0.4.14 — Offline Routing, stage 1
- Pinned BRouter 1.7.8 local engine built from MIT-licensed Java sources; manual official RD5 import and car profile.
- Optional GeoNames Italy/Morocco city indexes imported locally; city search or map-center destination, route calculation from recent GPS and route overlay with estimated distance/duration.
- Ford-inspired night palette for offline cartography. Existing map library, Sport Edition and Google/Waze settings unchanged.
- Preview only: street-address search, turn instructions, automatic rerouting and local voice remain in the routing milestone, not complete. Real data and device verification required.

## 0.4.13 — Solar Theme and Navigation HUD
- Automatic day/night theme from approximate local sunrise/sunset calculated offline using existing foreground GPS fixes; daily derived schedule in RAM, fixed 07–19 fallback, manual themes unchanged.
- Estimated sunrise/sunset displayed in Settings; accent/tint animate briefly while map and contrast-critical colors switch together.
- Compact GPS speed overlay in expanded map, respecting the existing visibility and freshness policy. Retain map camera in memory during MapLibre theme reload.
- Navigation polish only: all installed map archives and provider preferences preserved; next milestone is offline address search and routing.

## 0.4.12 — Unified Offline Maps
- Load all existing local archives in a single map style, no country selector or redownload. GPS and gestures use the same local map.
- Read archive bounds and indicate when the viewport center is outside all known detailed map bounds; bounds are approximate, not a guarantee of actual coverage.
- Shortbread country/capital/city labels and improved fallback names in Morocco, major road labels and boundary lines. Arabic coverage still requires device testing.
- Keep existing custom raster as a low-zoom overview if vector maps exist. No additional downloads, permissions or routing engine.

## 0.4.11 — Country map library
- Separate Italy, Morocco and custom offline archives, persistent manual selection, manual download/update/remove.
- Shortbread vector style, ZIP extraction with CRC and bounded storage, preserve old map on failed downloads.
- Opt-in HTTPS download from public BBBike extracts with progress/cancellation; no scheduled update or GPS transmission.
- Additional offline glyph ranges for Arabic, rendering pending device validation. Routing still pending.

## 0.4.10 — Regional Offline Maps
- Local PMTiles v3 vector archive import (Protomaps v4 / OpenMapTiles) plus existing MBTiles support; bounded metadata validation, 8 GB maximum subject to free space, atomic replacement.
- Offline road hierarchy, town/street labels using bundled verified Latin glyphs, day/night colors and actual building-height extrusion where available. Overzoom vector tiles to z19.
- Show imported archive name, schema, size and max zoom in Settings. Explicit external link to map provider; no automatic download or bundled regional data.
- Sport Edition unchanged. Routing still unavailable; no new permissions or runtime network services.

## 0.4.9 — Sport Edition
- Portrait-first sporty instrument strip, angular accent graphics, compact header and DriveWave player, larger map area, perspective toggle on compatible maps.
- Home favorites replaced by Navigate, Music, Phone and Vehicle quick actions; favorites retained in Apps.
- Navigate target configured separately from Home map. DriveHome expands its map; installed external navigation apps open normally. Phone opens dialer only; Vehicle explains unavailable ECU connection.
- Remove redundant map settings shortcut from Home, retain map attribution and preview status. No permissions, dependencies, routing or OBD2 changes.

## 0.4.8 — Premium Instruments
- Portrait-first compact speed and engine instrument strip, independent visibility settings, larger adaptive navigation card.
- Real GPS speed from existing foreground fixes only; invalid or stale values show a dash after at most five seconds. No speed extrapolation.
- RPM field and inactive segments clearly marked as not integrated; no OBD connection, engine assumptions or simulated values.
- Expanded map remains dedicated to navigation. No new permissions or dependencies.

## 0.4.7 — Clean Home and optional Google map
- Remove navigator names, selector and external launch shortcut from Home. Waze and other installed apps remain in Apps/Favorites.
- Home map provider selected only in Settings: local DriveHome (new default), OpenFreeMap online, Google Maps SDK online.
- Google Maps requires an explicitly configured restricted Android API key and separate user consent. No key bundled by default. Existing GPS reused; provider-specific logo/attribution retained.
- Regional offline vector data and routing not included in this increment.

## 0.4.6 — Navigation UI
- Directional arrow on reliable GPS bearing, circle when unavailable; interpolated rotation.
- Explicit Recenter after map gestures; fixed navigation zoom 16, optional speed-dependent zoom, no persistence of temporary browsing zoom.
- GPS off action remains in Settings, removed from Home; expand map to full app screen.
- Persistent quick navigator selection, external launch explicitly labeled; DriveHome integrated map preview does not calculate routes yet.
- Adjust selected Fiord road colors for contrast. No new permissions or network providers.

## 0.4.5 — GPS motion and offline navigator shortcut
- Animate between measured fixes (bounded to 750 ms), synchronize marker and camera, suppress limited stationary jitter and prefer recent Google fixes with fallback.
- Optional travel-direction orientation with reliable speed/bearing accuracy, north-up default.
- Recognize installed Organic Maps store and web versions as external navigators.
- No new permissions or network services. Internal offline routing, regional vector data, speed limits and traffic remain future work.

## 0.4.4 — Persistent navigation preferences and positioning
- Persist map mode, GPS enablement, chosen location provider and preferred zoom; never store coordinates in preferences.
- Optional Google Play Services location with explicit separate consent, recent fix and current request; Android/GNSS fallback.
- GPS accuracy circle, compact controls below map, map settings in Settings, taller map, Fiord night style, transparent logo.
- Foreground only, cancel location requests on pause, advertising/activity permissions blocked. Device performance and network behavior not yet verified.

## 0.4.3 — Optional online street maps and faster positioning
- OpenFreeMap Liberty/Dark with explicit in-app disclosure, disabled by default; local MBTiles retained.
- Optional Android fused location provider (API 31+, when available), satellite fallback, recent bounded-age fix, accuracy display, throttled camera movement.
- Network access limited by app mode and foreground lifecycle, HTTPS only; online tile cache may remain. No background location or GPS history.
- Regional Protomaps data/style packaging and routing remain pending.

## 0.4.2 — Native offline map and local GPS
- Native MapLibre renderer for local raster MBTiles and OpenMapTiles vector MBTiles; no Internet permission.
- Optional foreground GPS with no history, explicit permission and local marker; no routing or remote tiles.
- App context menu via long press, favorites filter, hidden app restore in Settings, compact Home. Stop remains removed.
- Street labels, data package, device validation and online provider pending.

## 0.4.1 — Compact media controls
- Remove the redundant Stop button from the DriveHome dashboard; retain previous/next station and central Play/Pause.
- No changes to permissions, signing, or DriveWave service.

## 0.4.0 — Offline Navigation Preview
- Real local raster MBTiles map viewer, pan and zoom, file picker and remove map action.
- No GPS, network, location history or broad file permission. No map data bundled; external navigator handles directions.
- Compact favorites, highlighted play/pause, settings scroll reset.
- Device and actual tileset tests pending.

## 0.3.1 — Security Fix
- Remove notification listener service and authorization UI. Do not install 0.3.0.
- Direct Media3 session, verified DriveWave signing certificate; requires DriveWave 0.3.4.
- No automatic playback or external artwork requests.

## 0.3.0 — Zero Layer Media
- DriveWave active media session controls and metadata, using optional Android notification access; no notification content read.
- Compact app grid, explicit edit mode, header logo and settings spacing.
- Playback starts in DriveWave; available commands depend on the session. Standard stop is not DriveWave's private shutdown command. Hardware and runtime verification pending.

## 0.2.0 — Premium UI
- Graphite/silver/red design, no duplicate dashboard clock, coordinated system bar contrast.
- Original app icons, adaptive app grid, persistent favorites and reversible hidden apps.
- Preferred installed navigator and explicit external navigation card.
- Grouped settings, adaptive portrait/landscape, signed prerelease via existing CI.
- Embedded map and media controls deferred to future versions.

## 0.1.0 — Foundation
- Navigation-first dashboard, app drawer, favorites, theme settings and DriveWave shortcut.
- Android build workflow and theme unit tests.
- Initial implementation; hardware validation and stable release signing pending.

## 0.5.12 — Adaptive GT and OEM radio preparation
- Adaptive visible-panel layout, fixed dock.
- Weather status and backoff, condition icons, local approximate town label (ISTAT/GeoNames CC BY 4.0).
- Configurable original FM app shortcut; no tuner integration or new permissions. CANBUS hardware validation checklist.

## 0.5.13 — Universal Media Player (first phase)
- Persist selected audio source; external app fallback card instead of stale DriveWave panel.
- Opt-in public Media3/legacy media service connections for up to four approved apps; observed playback transitions, true commands and signer checks.
- No notification access, privileged media permission, autoplay or new sensitive permissions. Hardware FM and individual app compatibility pending.

## 0.5.14 — Multi-region offline road limits
- Preserve legacy v1 archive, install multiple regional packages and update only matching region.
- Merge indexed candidates across extracts; conflicts, stale or unknown geometry suppress the sign.
- Region inventory, size/date, explicit removal, manual browser downloads; remaining macro-regions built separately in CI. No new permissions.

## 0.5.16 — DriveRoad shadow pilot (development)
- Opt-in session-only comparison on existing local v1 road-limit archives; no change to dashboard limit source, GPS permissions or network. Counts only, no location history. Pin exact DriveRoad source, including verified bounded low-speed motion window. Build/security and physical QA pending; no automatic release.
