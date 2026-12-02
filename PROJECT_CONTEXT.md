# DriveHome — Project Context / registro di continuità
Aggiornato: 2026-12-02 (Europe/Rome). Lingua di lavoro: italiano.
Fonte canonica: repository privato archimede-projects/DriveHome, branch project-context, file PROJECT_CONTEXT.md. Il branch main contiene il codice effettivo; project-context è un registro separato, non una sorgente di codice da compilare o un branch da unire in main.

## Protocollo obbligatorio per ogni nuova chat e ogni scambio
1. Leggere questo file all'inizio di una nuova chat tramite GitHub (ref project-context), non basarsi esclusivamente sulla memoria o su vecchie copie. Verificare anche la situazione corrente di main, release e Actions prima di affermare che una versione è pronta.
2. Interpretare il nuovo messaggio alla luce delle decisioni già prese; non ripetere domande già risolte. Se l'utente dice "Procedi", eseguire il lavoro pertinente autorizzato nel repository, non limitarsi a prometterlo. Non interpretare "Procedi" come autorizzazione indiscriminata ad accessi sensibili.
3. Prima della risposta finale, aggiornare QUESTO stesso file nel branch project-context con la richiesta, le decisioni, i cambiamenti realmente effettuati, eventuali commit/versioni/run, esiti dei test, blocchi, prossima azione. Aggiornare anche se lo scambio è soltanto informativo: annotare sinteticamente il nuovo stato o che nulla è cambiato. Non inventare operazioni. Mantenere una cronologia sintetica e consolidare quando cresce.
4. Usare fetch_file con ref project-context per leggere il blob SHA corrente e update_file con branch project-context e SHA corretto; se conflitto, rileggere e integrare. Non sovrascrivere cambiamenti altrui. Non scrivere il registro in main, per evitare build/release a ogni messaggio.
5. Se il connettore GitHub non è disponibile o l'aggiornamento fallisce, dirlo nella risposta e fornire una patch/testo di aggiornamento da conservare. Non garantire aggiornamenti in chat che non leggono questo file o non hanno accesso al repository. Nessun lavoro in background.
6. Separare codice scritto, compilazione/test automatici confermati, release pubblicata e test sul dispositivo. Non spacciare concept UI o dati dimostrativi per funzionalità reali. Citare commit e link verificati. Non dichiarare una funzione testata se abbiamo soltanto uno screenshot o il codice.
7. Non inserire nel registro password, token, keystore, Base64 privati, indirizzi, dati personali, posizione precisa o elenco delle app private del telefono. È sufficiente registrare decisioni e risultati tecnici.

**Regola di collaudo (richiesta utente 02/12/2026):** durante il collaudo di una versione raccogliere e registrare tutte le osservazioni e i bug senza modificare il codice, avviare build o pubblicare nuove versioni fino alla conferma esplicita dell'utente che il collaudo è terminato e che si può procedere. Una proposta o segnalazione durante il test non è autorizzazione a implementarla. Raggruppare le correzioni in un unico aggiornamento.

## Obiettivo e hardware
- DriveHome: launcher Android automobilistico indipendente, no root, per autoradio Hizpo QS8 Tesla Style verticale, configurazione di riferimento 8 GB RAM + 128 GB. Compatibilità firmware non ancora verificata.
- Veicolo: Ford Fiesta VI 5 porte, climatizzatore manuale, plancia grafite/argento con illuminazione rossa. Non simulare funzioni del veicolo non disponibili.
- Dispositivo di collaudo: Samsung Galaxy S25 FE. Alla data 2026-12-02 la QS8 non è ancora arrivata (attesa la settimana successiva secondo l'utente).
- Progetto Archimede Projects. DriveWave già esistente (radio streaming); DriveDash, DriveCare, DriveTrip, DriveControl, DriveAssist, DriveCore sono idee future, non prodotti confermati. Le app devono poter funzionare autonomamente.
- Repository: https://github.com/archimede-projects/DriveHome (main); https://github.com/archimede-projects/DriveWave (codice Android sul branch feature/android-mvp, PR #1 verso main).
- L'utente preferisce delegare sviluppo, verifica, commit e pubblicazione a ChatGPT quando gli strumenti lo permettono. Distribuzione delle APK esclusivamente tramite GitHub Releases (Artifacts solo trasferimento interno CI).

## Identità grafica / UX
- Layout scelto esplicitamente: A — Navigation First. Filosofia Mercedes MBUX Zero Layer: mappa dominante, media sempre accessibile, poche interazioni. Ispirazione verticale Volvo EX30 e Ford SYNC 4A; app drawer Audi; mini-player Tesla; widget BMW/Polestar. Non copiare marchi/loghi OEM.
- Identità originale Fiesta: nero grafite #0E0E10, superfici antracite #1B1C20, argento #B7B9BE, rosso #D32E3E (accenti UI adattati al contrasto #F06470 / #B91C30). Logo D argento con saetta rossa già implementato.
- Tema chiaro/scuro/automatico, quest'ultimo provvisoriamente 07:00–19:00 chiaro. Obiettivo futuro alba/tramonto senza accessi superflui.
- Tre sezioni attuali Home, App, Impostazioni. Future Media/Veicolo solo quando funzionali. Preferire controlli grandi e leggibili, interfaccia pulita, app drawer con icone originali e modalità Modifica, nessuna distrazione durante la guida.
- Home desiderata: mappa reale, posizione e indicazioni se autorizzate, radio con comandi e metadati veri, preferiti, orologio unico, widget opzionali.
- Non confondere apertura di Maps/Waze esterni con incorporamento delle app o navigazione realmente integrata.

## Sicurezza: vincoli non negoziabili
L'utente ha esplicitamente richiesto attenzione alla sicurezza e NON autorizza sottrazione/raccolta indebita di dati. Privacy by design, minimo privilegio, trattamento locale, niente raccolta occulta, pubblicità o telemetria. Ogni nuova autorizzazione sensibile (incluso GPS) richiede spiegazione e approvazione specifica PRIMA di introdurla; l'OK alla strategia ibrida non è consenso GPS o trasmissione della posizione.
- Non disabilitare Play Protect, non suggerire aggiramenti, root o privilegi non necessari.
- DriveHome 0.3.0 ha introdotto NotificationListenerService; Play Protect ha bloccato l'installazione via browser. NON installarla. È ancora presente nello storico delle release; rimozione non eseguita. La 0.3.1 elimina il listener e i prompt di autorizzazione.
- 0.3.1: Media3 IPC esplicito, verifica reciproca del certificato SHA-256 e lato DriveWave anche UID. Nessun nuovo accesso alle notifiche/SMS/contatti/microfono/fotocamera/GPS, nessuna connessione Internet di DriveHome prevista dal manifest. DriveWave usa Internet per lo streaming, e ha già un overlay preesistente; distinguere le due app.
- Solo comandi player necessari per DriveHome; niente invio arbitrario di media. Nessun autoplay aggiunto. Stop standard non equivale ancora allo stopAll proprietario di DriveWave; verificare persistenza stop e ripresa volontaria.
- Non leggere o conservare contenuti delle notifiche, dati sensibili o cronologia di posizione. Non recuperare log contenenti dati privati inutili.
- CI verifica manifest dell'APK per capacità sensibili; 0.4.0 amplia blocco a posizione e storage generale. Non aggirare lint o controlli di sicurezza per far passare build. Non dichiarare audit completo o sicurezza assoluta.
- Cartografia: strategia ibrida online/offline accettata come obiettivo, ma provider/licenze, costi, privacy e dati trasmessi ancora da decidere. Per GPS locale spiegare permesso e scopo; per online spiegare richieste a server e implicazioni privacy. Nessuna autorizzazione implicita.

## Stack e file del codice
Kotlin 2.0.21, Jetpack Compose Material3, AGP 8.7.3, Gradle 8.9, Java 17 in CI, compile/target SDK 35, minSdk 26, Media3 1.5.1. Application ID com.archimede.drivehome e com.archimede.drivewave.
DriveHome single module app, SharedPreferences per tema, preferiti, app nascoste, navigatore. File: app/src/main/java/com/archimede/drivehome/MainActivity.kt, ThemeMode.kt, Navigator.kt, DriveWaveSession.kt, PeerSignature.kt, OfflineMapStore.kt, OfflineNavigationPanel.kt; manifest e strings EN/IT; app/build.gradle.kts; CHANGELOG.md; docs/media-integration.md, docs/offline-navigation.md; .github/workflows/android.yml. DriveWave RadioService.kt e DriveHomeTrust.kt nel branch feature/android-mvp. Verificare nomi e contenuti live prima di modificare.

## Firma e pubblicazione
- DriveHome chiave permanente RSA 4096 JKS alias drivehome, certificato valido 02/12/2026–24/11/2056. Fingerprint pubblico SHA-256 a75e87839f49a5def15ae0b6ead62c6c631bba1b4be4d084d48e4422f887ab24. DriveWave fingerprint verificato dal log della release 0.3.3: 4e5f5b2728262093b1ab3f5105d7ca8c3c600e233e4f7f80c24a3e825cb165d8. Queste impronte sono pubbliche, non chiavi private.
- DriveHome secrets già configurati dall'utente via web: DRIVEHOME_KEYSTORE_BASE64, DRIVEHOME_STORE_PASSWORD, DRIVEHOME_KEY_ALIAS, DRIVEHOME_KEY_PASSWORD. Non richiedere i valori, non rigenerare la chiave. Codespaces gh secret set ha dato 403. Backup locale del keystore NON confermato; ricordare di conservarlo privatamente senza eliminare Codespace prima del backup.
- DriveWave secrets già utilizzati in CI: DRIVEWAVE_KEYSTORE_BASE64, DRIVEWAVE_KEYSTORE_PASSWORD. Alias drivewave.
- DriveHome workflow su push main: testDebugUnitTest, lintDebug, assembleDebug, controllo manifest, firma apksigner e verifica fingerprint, pubblicazione prerelease vX.Y.Z se non esiste già. Incrementare versionCode e versionName quando si pubblica una nuova versione, mantenere application ID e chiave. Un commit documentale su project-context non deve avviare build.
- DriveWave pubblicazione tramite workflow publish-debug.yml in PR #1: rimuovere e rimettere label publish-debug quando necessario, dopo verifica del branch. Non cambiare firma. Releases vX.Y.Z-debug. Non dichiarare pubblicazione prima di verificare asset.
- Download: https://github.com/archimede-projects/DriveHome/releases e https://github.com/archimede-projects/DriveWave/releases. Non usare Artifacts per l'utente. Installare aggiornamenti sopra le versioni esistenti senza disinstallare; se blocco sicurezza, fermarsi e diagnosticare.

## Stato verificato al 02/12/2026
| Versione | Stato | Note |
|---|---|---|
| DriveHome 0.1.0 / code 1 | pubblicata e collaudata su telefono | foundation; Maps/DriveWave esterni, temi, ricerca, preferiti, rotazione OK; sistema riconosce app Home, impostazione effettiva non confermata |
| 0.2.0 / code 2 | pubblicata, installata | icone reali, griglia, navigatori preferiti, app nascoste, contrasto barra stato; preferito Waze confermato successivamente, aggiornamento sopra precedente non esplicitamente confermato |
| 0.3.0 / code 3 | pubblicata, NON USARE | blocco Play Protect per listener notifiche |
| 0.3.1 / code 4 | pubblicata, installata e avviata | collegamento diretto sicuro DriveWave; screenshot mostra Radio Atbir e Radio Sportiva, stato pausa/riproduzione e disponibilità comandi, Waze, logo e griglia compatta. Test effettivo Stop/Play/Pausa e cambio stazione non confermato. Nessun blocco mostrato dopo installazione |
| 0.4.0 / code 5 | CI superata, release pubblicata, installazione in corso | visualizzatore MBTiles raster offline, import da file picker, zoom/spostamento, reset al centro mappa, preferiti 4 colonne, Play/Pausa evidenziato, modifiche settings. Nessuna mappa inclusa, niente GPS o navigazione stradale interna. |
| DriveWave 0.3.4 / code 11 | pubblicata, interoperabilità osservata | certificato reciproco, comandi limitati. Non richiede altro aggiornamento per 0.4.0. |

- DriveHome main HEAD verificato b2dbdb5540b22ec1a2898e93285392ab8ac431c7 (0.4.1, semplificazione comandi media).
- Release precedente DriveHome verificata v0.3.1: https://github.com/archimede-projects/DriveHome/releases/tag/v0.3.1 ; asset DriveHome-0.3.1-test.apk; commit c0a478fd1f71682dbb82d16a4c15aaf5c513fcb7.
- DriveWave branch feature/android-mvp ultimo HEAD noto b90d3544a0061f8af74bca05cf3853f9644e4112; release v0.3.4-debug https://github.com/archimede-projects/DriveWave/releases/tag/v0.3.4-debug.
- Run 0.4.0 fallito https://github.com/archimede-projects/DriveHome/actions/runs/46875255596 ; job build 143439623843; publish skipped. Lint 2 errori, 8 warning. Primo errore MainActivity.kt:101 ProduceStateDoesNotAssignValue. Log disponibile mostra solo il primo errore; individuate due chiamate produceState nel codice (MainActivity e OfflineNavigationPanel). Entrambe sostituite con remember/mutableStateOf + LaunchedEffect, senza soppressione lint. Nuovo commit 9907ad325772f10d04ab313cef143d5210c7270d, run https://github.com/archimede-projects/DriveHome/actions/runs/46877988687 concluso con successo, release v0.4.0 pubblicata con asset DriveHome-0.4.0-test.apk; test sul dispositivo ancora da effettuare.
- L'utente non ha ancora collaudato la QS8; non confermare CAN, retrocamera, comandi al volante, ACC, sospensione/riattivazione, launcher firmware, temperature o sensori. Preservare funzioni originali e non controllare attuatori senza verifica.

## Roadmap e attività aperte, in ordine
1. CI 46877988687 superata e release v0.4.0 pubblicata. Passare al collaudo sul telefono; verificare eventuali warning rilevanti quando disponibili. Verificare che versione non sia già stata pubblicata; se no mantenere 0.4.0/code 5 per la correzione.
2. Collaudo sul S25 FE: installazione aggiornamento, import MBTiles raster PNG/JPEG/WebP (max 256 MiB, TMS, zoom 0–20), file legittimo con attribuzione; nessuna mappa inclusa al momento; test di rimozione, zoom, spostamento, assenza file, file non valido, temi/rotazione. Non fingere una mappa funzionante senza dati.
3. Rendere la mappa pronta all'uso: valutare dati offline legittimi e formato/SDK sostenibile (MapLibre/OSM possibili, non ancora adottati). Non scaricare massivamente tile pubbliche contro policy. Valutare GPS locale opzionale, mappe online con consenso informato, navigazione/ricerca destinazioni e orientamento. L'utente ha accettato l'obiettivo ibrido, non i singoli accessi sensibili.
4. Migliorare mini-player: stop completo rispettando arresto volontario, cambio stazione, loghi reali (attualmente fallback DriveWave), evitare overlay flottante DriveWave quando DriveHome visibile tramite IPC autenticato, non aggiungere accessi privilegiati. Test Play/Pausa/Stop/prev/next reali, senza autoplay.
5. UI: verificare titolo Tema ancora non visibile nelle schermate 0.3.1, miglioramenti compatti, navigatore scelto persistente, preferiti/nascondi, modalità landscape.
6. 0.5.0 Smart Widgets (meteo, personalizzazione), 0.6.0 Vehicle Hub (OBD e hardware previa verifica), 0.7.0 Drive Ecosystem, 0.8.0 Automotive Optimization, 0.9.0 Beta, 1.0.0 Stable. Roadmap flessibile: completare priorità navigazione prima dei widget se necessario. Nessuna data promessa.
7. Quando arriva QS8: test a vettura ferma, installazione, ripristino launcher OEM, dimensioni/orientamento, comandi volanti, audio, retrocamera, sospensione/ACC, compatibilità firmware e CAN in sola lettura ove possibile. Non simulare stati e non modificare sicurezza veicolo senza autorizzazione.

## Cronologia sintetica
- 02/12/2026: inizializzazione 0.1.0, scelta Navigation First e palette Fiesta/Mercedes; configurazione chiave e GitHub Secrets; errore YAML del workflow corretto; release pubblicata.
- 02/12/2026: test telefono, 0.2.0 Premium UI, griglia e navigatore preferito; ricerca benchmark dei sistemi OEM; 0.3.0 mini-player e griglia compatta.
- 02/12/2026: Play Protect blocca 0.3.0; utente impone privacy. 0.3.1 e DriveWave 0.3.4 rimuovono listener e introducono verifica reciproca. Screenshot confermano visualizzazione reale delle emittenti.
- 02/12/2026: 0.4.0 implementata con mappa locale MBTiles, senza GPS/internet. Utente chiede spiegazione mappa offline e accetta direzione ibrida; build successivamente verificata fallita.
- 02/12/2026: utente richiede file di continuità aggiornato a ogni messaggio/risposta. Creato registro dedicato su branch project-context. Nessuna correzione 0.4.0 effettuata in questo scambio.

- 02/12/2026: confermata la lingua italiana del registro e della conversazione; riferimento «4» poi chiarito dall'utente: intendeva la compilazione fallita della 0.4.0. Nessun cambiamento al codice in questo scambio; correzione 0.4.0 ancora prioritaria.

- 02/12/2026: utente chiarisce fallimento 0.4.0. Corrette entrambe le chiamate produceState con stato esplicito e LaunchedEffect, lavoro su main; avviata nuova CI 46877988687. Nessun nuovo permesso, nessun cambio versione o firma. Pubblicazione da verificare; ultima release ancora 0.3.1.

- 02/12/2026: verificati run 46877988687 concluso con successo e release https://github.com/archimede-projects/DriveHome/releases/tag/v0.4.0 (commit 9907ad325772f10d04ab313cef143d5210c7270d, asset DriveHome-0.4.0-test.apk). Utente sta installando e chiede cosa testare. Checklist: aggiornamento senza rimozione, Play Protect e assenza nuove autorizzazioni sensibili, Home con mappa non importata e selettore file (annullamento senza crash), Waze/Maps preferito, DriveWave 0.3.4 e comandi veri Play/Pausa/Stop/prev/next, preferiti, tema e rotazione. Test con MBTiles raster legittimo solo se disponibile: import, pan, zoom, reset, rimozione e persistenza; nessun file incluso, GPS e percorso interno assenti. Esiti sul telefono non ancora ricevuti. Non è stato modificato il codice in questo scambio.

- 02/12/2026: screenshot utente conferma avvio 0.4.0, Waze selezionato, mappa non importata, Radio Sportiva visualizzata e nuovo Play/Pausa. Utente ritiene Stop superfluo e preferisce Play/Pausa. Interpretazione: eliminare Stop dalla Home, conservare precedente/successiva. Implementato in 0.4.1 (versionCode 6), commit b2dbdb5540b22ec1a2898e93285392ab8ac431c7. Nessun cambio a permessi, firma o DriveWave. CI 46880007770 stato in_progress, esito da verificare. Release 0.4.1 non ancora confermata. Preferiti parzialmente fuori area visibile nello screenshot: da verificare layout/scroll. Non confermare test dei comandi radio sulla base del solo screenshot.

- 02/12/2026: utente segnala che si doveva attendere fine collaudo prima di implementare la rimozione Stop. Decisione vincolante: continuare a testare 0.4.0, non installare ancora 0.4.1; raccogliere tutte le osservazioni e attendere esplicita conferma di fine collaudo prima di ulteriori modifiche/build. Stop da eliminare già implementato in 0.4.1, nessun altro intervento sul codice in questo scambio. Test residui: Play/Pausa, precedente/successiva, preferiti, modalità Modifica, Waze/Maps, annullamento import, tema chiaro/scuro, rotazione e persistenza. Cartografia effettiva non testabile senza MBTiles.

- 02/12/2026: utente chiede la sequenza pratica dei test residui sulla 0.4.0. Piano: a vettura ferma/sul Samsung, Play/Pausa e ripresa, precedente/successiva con playlist disponibile, comportamento al rientro da DriveWave, Waze/Maps e persistenza selezione, import mappa/annullamento senza crash (mappa reale rinviata finché non c'è MBTiles), preferiti e nascondi/ripristina in Modifica, tema chiaro/scuro/automatico (fasce orarie attuali), rotazione e riavvio app. Stop da rimuovere già registrato; non serve ripetere test Stop. Raccogliere OK/KO e screenshot; nessun intervento sul codice o nuova build in questo scambio, attendere fine collaudo esplicita.

## Prompt da incollare in nuova chat
Leggi integralmente il file PROJECT_CONTEXT.md del branch project-context nel repository privato archimede-projects/DriveHome su GitHub: https://github.com/archimede-projects/DriveHome/blob/project-context/PROJECT_CONTEXT.md . È il registro canonico del progetto. Segui il protocollo, verifica lo stato reale, riprendi dall'ultima attività e aggiorna lo stesso file prima di ogni risposta finale, anche per scambi informativi. Non introdurre permessi sensibili senza mia approvazione specifica. Usa GitHub Releases per gli APK, mai chiedermi di scaricare Artifacts.
