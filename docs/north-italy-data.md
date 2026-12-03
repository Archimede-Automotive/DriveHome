# Northern Italy pilot

Prioritize detailed search coverage for the eight regions in the Geofabrik Nord-Ovest and Nord-Est extracts. The lightweight nationwide city catalog remains unchanged. Existing map and RD5 files are not removed or downgraded. Source boundaries may include limited cross-border or boundary spill.

The North Italy validation workflow selects a common dated official HTTPS snapshot, checks source checksums, merges filtered PBFs, builds a text catalog and preindexes SQLite. It records source hashes, input/accepted row counts and skipped unsearchable rows, and actual compressed/uncompressed sizes. Empty normalized text is skipped rather than inventing tokens; malformed records still fail validation. Whole-Italy preindex is now manual only. The existing national packs/releases remain untouched.

Output is an experimental Actions artifact, not an app-installable file. The current app identifies search packs by country, not geographic scope. Before release, add an authenticated manifest and region-aware storage/status, validate database compatibility on Android and avoid replacing a larger existing pack with a partial pack. Then offer North as default, other regions optionally; map and routing coverage must be reported independently.
