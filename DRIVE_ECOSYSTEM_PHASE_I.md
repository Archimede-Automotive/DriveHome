# Drive Ecosystem — Phase I: Foundation & Integration
Data: 2026-12-08 (Europe/Rome). FordFiesta | Archimede Projects.
Autorizzazione utente: tutte le sette attività della Phase I, rispettando gate tecnici, grafici e sicurezza. Questo registro provvisorio vive nel branch documentale di DriveHome perché il connettore non espone creazione repository. Migrare nella futura DriveEcosystem privata, solo documentazione; non unire project-context in main.

## Baseline verificata
| App | Sorgente | APK pubblicata | CI | Gate fisico |
|---|---|---|---|---|
| DriveHome | main 5c629f07, 0.5.21 code49 | v0.5.21 | 48102399219 success, visual skipped | screenshot ricevuto; freeze grafico, QS8 non validata |
| DriveWave | feature/android-mvp 70761809 (solo docs/CI sopra 60f516c4), 0.3.7 code14 | v0.3.7-debug da 60f516c4 | 47664602030 e 47664705527 success sul codice pubblicato; nuova CI da verificare | smoke test PR da registrare |
| DriveNav | main bd339b41, 0.3.12 code20 | v0.3.12 da 7aba1290 | 47655455699 success | regressioni in marcia da verificare |
| DriveRoad | main 285b736a, 0.2.0-SNAPSHOT | nessuna release, motore | 47932673699/30/23 success su 3149bba0 | emulator/replay non equivalgono a strada |
| DriveLink | main bde21f26, 0.1.0 code1 | nessuna release | 48111610060 build success, publish failure | diagnostica non installata |

## Responsabilità e contratti
- Home unico launcher/cockpit, Trip GPS, sorgenti e controlli media; no routing interno, nessun RPM simulato.
- Wave radio Internet autonoma, Media3 con verifica reciproca package/UID/firma; Link non sostituisce Wave.
- Nav mappe, ricerca, BRouter, guida vocale e lifecycle del viaggio; Home apre destinazioni mediante intent supportati. Futuro contratto di stato navigazione autenticato, opt-in, freshness monotona, nessun dato sensibile in broadcast, fallback se assente.
- Road unico futuro motore di limiti affidabili; snapshot 12 file in Home verificato da CI, default-off shadow su v1. Non modifica il cartello. Nav usa ancora RD5 indipendente, dati approssimati non equivalgono a limiti verificati. Distribuzione libreria AAR/JAR versionata e dataset v2 con provenienza/hash/rollback prima della promozione.
- Link connessione smartphone: A2DP Sink, AVRCP Controller, HFP Client, PBAP Client sono capacità condizionate a firmware/API. Diagnostica read-only prima di qualunque pairing/controllo. Nessuna seconda Home.
- Audio: AudioFocus nelle app sorgente, MediaSession per stato effettivo, nessun Play al bind, stop/pause espliciti preservati, navigazione con transient may-duck, chiamata prioritaria se OEM consente. Verificare in condizioni reali; nessun controllo globale promesso.
- Contratti v1 inizialmente documentali, fail closed, campi opzionali/capability flags, revoca e scadenza, nessuna dipendenza circolare. DriveCore rinviata.

## Sequenza e criteri di accettazione
P0.1 DriveEcosystem: creare repo privata nell'organizzazione (utente deve eseguire UI se connettore non consente), inizializzare README; poi portare roadmap, status, architettura, contratti, design, hardware, testing, decisions e changelog. Nessuna app nuova.
P0.2 DriveLink: build/test/lint/permessi già green; log job 147641014475: KEYSTORE_B64 missing. Configurare una sola chiave dedicata PKCS12, 3 secrets e fingerprint pubblico secondo docs/signing.md; backup privato. Dispatch publish=true, controllare firma e asset; mai APK unsigned o segreti in chat. Diagnostica su Galaxy S25 FE e QS8.
P0.3 Wave: commit 70761809 docs + lint CI/publish; PR #1 resta draft fino a nuova CI verde e smoke test documentato: install/update, 30 min streaming, perdita/ritorno rete, Play/Pause/Stop da Home, assenza autoplay, overlay facoltativo e revoca. Solo dopo gate, merge preservando storico e CI main. Nessun nuovo tag per docs-only.
P0.4 Nav: test 0.3.12 su tracce note, passeggero o fermo; marker e coda linea residua, rotatoria, ricalcolo (tempo reale misurato), perdita/recupero GPS, uscite e voce, limiti assenti/approssimati. Non dichiarare causa unica da screenshot. Freeze di collaudo; 0.3.13 candidato dopo gate: foreground service location avviato da UI visibile, sessione di viaggio unica, notifica stop, PiP API26+ solo se supportato, nessun overlay forzato/ACCESS_BACKGROUND_LOCATION; permessi e specifica grafica da approvare ove necessario. Test lifecycle, audio focus, process death, screen-off, ritorno Home.
P1.1 Road: pilot shadow v1 su QS8/S25 FE, niente logging posizione o valori in UI. Registrare aggregati e performance, stop/restart/freshness, confronti non ground truth. Preparare v2 separato con verifica hash/provenienza, import/rollback e riferimenti indipendenti reali. 25 campioni paralleli/300 fix sintetici: 77 match corretti, 223 unknown, 38 limiti noti, zero errati nel campione; copertura e restrizioni globali restano aperte. Non attivare display né integrare Nav senza gate specifico.
P1.2 Home: conservare mockup GT approvato. Screenshot 0.5.21: preferiti con tile parziale, texture da attenuare, proporzioni da verificare; futura lancetta RPM confinata nel widget OBD, solo dati validi, nessuna sovrapposizione al GPS. Nessuna modifica runtime finché collaudo/freeze non concluso. Mini player: test Wave, sorgenti esterne realmente accessibili e futuro Link, nessuna lettura globale notifiche.
P2 OBD: solo preparazione, identificare marca/modello e trasporto (Classic SPP, BLE, USB o Wi-Fi), supporto Ford/protocolli, Android e app compatibili. Mai scritture ECU, cancellazione DTC, coding o accesso CAN non verificato. RPM/temperatura/voltaggio solo PID effettivamente supportati, timestamp e scadenza; tensione adattatore non spacciata per tensione ECU. Proposta DriveOBD separata da Link; nessuna repo finché approvazione specifica.

## Hardware e design
Ford Fiesta VI, Hizpo QS8 8/128 verticale, Galaxy S25 FE, OBD da identificare. Verificare Android/SDK/ABI, RAM, risoluzione e densità, firmware/MCU/decoder CAN e comportamento ACC/standby; nessun riferimento progettuale 8227L. Test da fermo o passeggero; non interagire alla guida.
Fiesta Night Cockpit GT: #0E0E10, #1B1C20, #D32E3E, #B7B9BE; giorno/notte/solare, controlli grandi e contrasto. Conservare mockup approvati; nuove schermate sostanziali: proposta, approvazione, freeze reference, implementazione, screenshot comparativo, correzione. Nessun valore fittizio.
## Regole
Versioni e SHA verificati live prima di ogni intervento; distinguere implementato, build, test, emulatore, APK, device e guida. CI obbligatoria e firma permanente, niente overwrite. Non cambiare app estranee, permessi sensibili, sicurezza ECU o UI approvata senza specifico gate. Nessun tracking/ads/root/server obbligatorio. Priorità P3 rifiniture grafiche, P4 DriveCam/Guard/Service/Control/Core da valutare senza creazione automatica.

## Readback Phase I
- DriveWave commit 70761809 readback: 5 soli file docs/CI, PR #1 rinominata Phase I consolidation e resta draft. Nuovo [run 48116787160](https://github.com/archimede-projects/DriveWave/actions/runs/48116787160): in_progress / non concluso all'ultima verifica; non dichiarare green prima del readback success.
- Staging centrale creato in questo branch, commit 431afae8 verificato (3 soli file Markdown). Nessuna modifica runtime delle cinque app, nessuna nuova APK. DriveEcosystem da creare via UI privata nell'organizzazione; connettore non espone l'azione di creazione né i segreti/dispatch Actions.
