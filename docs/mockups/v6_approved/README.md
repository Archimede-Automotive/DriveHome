# DriveHome v6 — riferimento grafico approvato

Approvazione esplicita utente nella chat FordFiesta il 30/12/2026. Non sostituisce né modifica i mockup storici v1–v5.

- `v6_approved_sport_red_ice_blue.png`: board originale (Notte · percorso, Giorno · percorso, Notte · senza percorso), SHA-256 `4075c23fefed370729bf01ee06c44cf460996a77bc2f3cc6c1d9e066ca20e652`.
- `v6_door_ajar_reference.png`: tavola complementare per Fiesta blu metallizzato, vista 3/4 e vista dall'alto con aperture multiple, SHA-256 `c74cde42ba25fb67b4210c8248ad1f96d641d97556a09b33637f676b6d1abbf5`. L'utente ha esplicitamente incluso il comportamento porte nell'approvazione; questa tavola integra il riferimento, non sostituisce il layout principale.

Riferimento hardware verificato NWD G5 Android 13/API33, 768×1024, mdpi; safe-zone sinistra regolabile proposta 28dp, insets runtime, barra superiore OEM invariata. Valori numerici rappresentativi, non hardcoded. Misure dei mockup da tradurre in vincoli Compose e confrontare con acquisizioni reali; approvazione layout non equivale a collaudo fisico APK. Nessuna alterazione firmware, nessun accesso CAN arbitrario, nessuna duplicazione dei provider DriveCAN/DriveNav/DriveWave. PNG originali veicolo blu 3/4 e top-down attesi dall'utente. Dati porte sconosciuti finché non disponibili da sorgente verificata, simulazione separata. Il targetSdk 35 corrente resta da preservare; nessun downgrade implicito. Firma permanente, privacy e gate CI esistenti invariati. Base 0.5.39-dev/versionCode 67.
