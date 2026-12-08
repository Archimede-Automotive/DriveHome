# Drive Ecosystem — roadmap generale
Decisione di prodotto: 4 dicembre 2026. La separazione launcher/navigatore è confermata dall'utente. Questa roadmap sostituisce la precedente priorità obbligatoria di completare il navigatore dentro DriveHome; il backlog tecnico offline esistente rimane valido per la futura app. Nomi e suddivisione delle altre app sono proposte da confermare, non nuovi repository già creati.

## Architettura
- DriveHome: launcher centrale, dashboard, selezione app di navigazione, controlli multimediali, temi e impostazioni del launcher.
- DriveWave: radio e audio, già in sviluppo, app autonoma.
- DriveNav (nome provvisorio): navigatore offline autonomo, eredita il lavoro già svolto in DriveHome.
- DriveConnect, DriveVehicle, DriveParking, DriveTools: possibili app autonome per connettività, informazioni veicolo, parcheggio e utilità. Consolidare le precedenti idee DriveDash/DriveCare/DriveTrip/DriveControl/DriveAssist/DriveCore senza moltiplicare app inutili.
- Contratti minimi e versionati per apertura app, controllo media e condivisione destinazione; nessuna dipendenza obbligatoria da tutte le app. Nessuna comunicazione sensibile senza consenso e verifica del chiamante. Design comune Fiesta Night, modalità chiara/scura/automatica. Non promettere embedding o controllo di app terze senza API compatibili.

## 0 — Congelamento sicuro
Baseline 0.4.14.2.6: Android CI 47277044538 success, release firmata pubblicata con asset 70496588 B. Verificare su dispositivo shortcut e regressioni; precedente 0.4.14.2.5 confermata con indice Nord installato e ricerca POI parziale. Pilot POI-only 47277044488 ancora in corso al controllo, non è un pacchetto installabile. Non avviare altre feature offline. Conservare tag, storico, sorgenti, licenze, dataset e istruzioni di build. Nessuna cancellazione mappe o luoghi. Non rimuovere ancora il navigatore esistente.

**Decisione 04/12/2026:** baseline navigatore archiviata e verificata in DriveNav (105/105 file); utente autorizza separazione del codice prima della piena app autonoma. DriveHome 0.5.1 rimuove motore routing e ricerca dall'APK, mantiene cartografia Home e GPS. I dati privati esistenti non vengono cancellati né trasferiti automaticamente. DriveNav eseguibile e migrazione dati ancora pendenti; nel frattempo aprire altri navigatori installati. Verificare CI e release prima di installare.

**Aggiornamento Pure Launcher:** utente approva 0.5.2 senza MapLibre, Google Maps SDK o gestore cartografia. Sostituisce il requisito precedente di mappa interattiva interna sempre disponibile: Home con pannello navigatore selezionato e app esterne, GPS/strumenti/tema/DriveWave; futura integrazione widget DriveNav e split-screen solo se supportati. Conservare tutti i dati privati preesistenti fino a migrazione esplicita. 0.5.1 firmata 57.413.467 B (-18,58% da 0.5.0). 0.5.2 CI da verificare.

## 1 — DriveHome launcher (priorità)
1.1 Definire Home portrait/landscape, elementi essenziali, orologio, scorciatoie app/navigatore, media, app drawer, preferiti, personalizzazione widget e temi.
1.2 Selettore navigatore predefinito (Maps/Waze/Organic Maps/OsmAnd/DriveNav quando disponibile), apertura tramite intent supportati, fallback se app assente. Mappa/miniatura/widget solo se tecnicamente e legalmente supportati; non simulare indicazioni.
1.3 Consolidare prestazioni e lifecycle, avvio/sospensione/ritorno, launcher predefinito Android se disponibile, configurazione persistente, temi, layout touch ampio, recovery e gestione memoria.
Gate: telefono e QS8 reali; conservare impostazioni, funzionamento senza app sorelle, nessun accesso aggiuntivo non approvato.

## 2 — DriveWave e integrazione media
Verificare repo DriveWave e stato release prima di intervenire. Radio streaming, ricerca, preferiti, tema alba/tramonto, stazioni e recupero errori. Media3 e widget vero nel launcher: play/pausa, avanti/indietro dove supportati, metadata, gestione audio focus e riconnessione. Controlli autorizzati con verifica peer, nessun NotificationListener. Gate: riproduzione, passaggi tra app, sleep/wake, rete assente, stop e ripresa volontaria.

## 3 — Validazione hardware e funzioni automotive
Testare QS8 non appena disponibile (non attendere la fine del progetto): firmware, risoluzione e orientamento, launcher di default, Bluetooth, audio, comandi al volante, CANBUS, telecamere, accensione/spegnimento, standby e stabilità. Inventario delle API e degli accessi realmente disponibili. Non supporre accesso MCU/CAN proprietario.
3.1 DriveConnect: collegamento telefono, chiamate e Bluetooth tramite API o app OEM supportate, permessi specifici da approvare.
3.2 DriveVehicle: diagnostica OBD2 inizialmente sola lettura, parametri reali e manutenzione; nessuna scrittura CAN, automazione serrature o funzioni critiche senza verifica e consenso.
3.3 DriveParking: retrocamera/DVR e avvisi solo se hardware e API consentono; preservare priorità e funzionamento OEM della retrocamera, non promettere accesso al video grezzo.
3.4 DriveTools: utilità realmente utili, raggruppare funzioni semplici in DriveHome invece di creare app ridondanti.
Gate: ognuna è condizionata alla fattibilità e approvazione; evitare duplicazione di funzioni OEM e distrazioni in marcia.

## 4 — Ecosistema stabile
Coerenza grafica, integrazione opzionale, contratti IPC autenticati quando necessario, gestione errori, versioni indipendenti, test di regressione, APK firmati via GitHub Releases. Release candidate launcher prima di riaprire sviluppo offline avanzato.

## 5 — DriveNav: estrazione e ripresa del navigatore
Repository/app ID separati (da creare quando autorizzato), portare MapLibre/PMTiles, BRouter/RD5, indice GeoNames, indice SQLite FTS4 Nord, import background/checkpoint, ricerca e filtri, GPS e UI, test, workflow/licenze/attribuzioni. Conservare baseline 0.4.14.2.6 e documentazione; non riscrivere motori funzionanti.
Migrazione esplicita: Android separa le directory private e le chiavi AndroidKeyStore per app. DriveNav non può leggere automaticamente mappe/indici/preferiti privati di DriveHome. Prevedere reimport dei pacchetti originali oppure export/import locale scelto dall'utente tramite SAF, verifica integrità, spazio temporaneo e conferma per luoghi salvati; non esportare chiavi o storico, ricifrare nella nuova app. Conservare originale fino a migrazione verificata, poi rimuovere componenti offline dal launcher in un aggiornamento separato autorizzato. Evitare duplicazione permanente dei dati. Non promettere copia senza spazio temporaneo.
**Libreria portabile DriveNav:** APK leggero, dataset scaricabili separatamente; selettore SAF di sottocartella utente (es. Download/DriveNav) e scansione controllata maps/routing/search/metadata, catalogo città e voci opzionali. Verifica integrità con metadati autenticati, versioni e copertura. Accesso diretto read-only solo dove compatibile e sicuro, copia/staging privato verificato per motori che richiedono path o dati affidabili, spazio dichiarato; niente accesso indiscriminato storage, niente cancellazione sorgenti. Dati personali e chiavi restano privati. Test reale QS8/Samsung prima di promettere zero copie.

Roadmap DriveNav: (a) parità funzionale con baseline e test offline; (b) overlay POI, ricerca completa per copertura disponibile, fuzzy/admin, download e aggiornamenti regionali; (c) Share Destination da Maps/WhatsApp/geo URI con parsing e conferma, rete solo su consenso per link brevi; (d) preferenze itinerario rapido/breve/bilanciato/evita pedaggi/autostrade, svolte, reroute, voce; (e) limiti e avvisi legali da dati affidabili; (f) traffico opzionale solo dopo valutazione licenze/privacy/costi. Test ogni milestone prima della successiva.

## 6 — DriveMusic: lettore musicale autonomo (decisione 04/12/2026)
DriveWave resta radio live; DriveMusic separata per brani personali, DriveHome resta launcher leggero. MVP: selezione esplicita cartella locale via SAF e URI persistenti, indice metadata e copertine, ricerca, album/artisti, playlist, shuffle/repeat e resume brano, Media3 session/service, offline; USB condizionata alla compatibilità QS8. Nessun accesso completo storage, nessuna cancellazione file sorgente. Integrazione DriveHome via contratto Media3 autenticato con verifica reciproca package/UID/firma, stato reale e comandi ammessi; mini-player unico segue peer effettivamente in riproduzione, audio focus e gestione conflitti, nessun NotificationListener. Animazione playback non spacciata per analisi spettro. Fase successiva cloud Google Drive (interpretazione da confermare), OAuth e scope minimo valutati, scelta esplicita sorgente/cartella, rete/cache offline e revoca consenso; nessuna chiave o account nel launcher. Gate: riproduzione offline, permessi revocati, cartelle/USB mancanti, sleep/wake, cambio Radio/Musica e ritorno alla Home, regressioni DriveWave. Pianificazione approvata; repo, permessi e implementazione da concordare quando si avvia DriveMusic.

### Integrazione TamalutRadio (05/12/2026 — sospesa su richiesta utente)
Non avviare questa integrazione senza una nuova approvazione. TamalutRadio resta esterna; priorità a DriveWave e futuro DriveMusic.

App autonoma esistente IbnKhaldoun-svg/TamalutRadio, com.tamalut.radio, MediaLibraryService TamalutPlaybackService già esportato. Valutare integrazione diretta autenticata Media3 con verifica reciproca package/UID/firma e comandi limitati; preservare Android Auto, servizio e firma esistenti. Mini-player unico segue effettiva riproduzione tra DriveWave, TamalutRadio e futuro DriveMusic; niente listener notifiche o autoplay. Prima test contratto e compatibilità reale, non assumere che servizio esportato basti. Limiti strada DriveNav→DriveHome dopo implementazione fonte verificata/map matching, scadenza del dato e IPC autenticato, senza dati inventati o GPS in background non approvato. Pianificazione, non implementazione.

## Regole
Nessun termine garantito né versioni future prefissate prima di stima tecnica. Una app per funzione quando giustificato, no root, no telemetria, pubblicità o raccolta occulta. Ogni permesso sensibile necessita approvazione specifica. Freeze durante collaudo; pubblicare solo APK firmati in Releases. Stato roadmap e modifiche reali nel PROJECT_CONTEXT.md. Questa decisione autorizza la pianificazione e la modifica della documentazione, non la rimozione di codice o creazione di nuovi repo/app senza ulteriore passaggio concordato.


## Phase I autorizzata — 08/12/2026
Registro operativo corrente: [DRIVE_ECOSYSTEM_PHASE_I.md](DRIVE_ECOSYSTEM_PHASE_I.md). Supera lo stato storico delle versioni, non i vincoli di sicurezza e collaudo. DriveEcosystem privata autorizzata, creazione non disponibile via connettore; questo branch è staging documentale. DriveOBD solo fattibilità.
