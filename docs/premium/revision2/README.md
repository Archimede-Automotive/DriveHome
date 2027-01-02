# DriveHome 0.6.3-dev — Revisione grafica Premium 2 (02/01/2027)
Riferimento ufficiale: https://drive.google.com/file/d/14wUttEUrMXC2VNtdsN2GVfXBQvwgVp8p/view. Home precedente NON approvata; popup approvati e lasciati invariati (stessi cinque PNG originali e stesso compositore Kotlin).
## Anteprime statiche 768×1024 mdpi (non screenshot Android)
- [Notte DEMO](notte-demo.jpg), [Giorno DEMO](giorno-demo.jpg)
- [Notte senza dati](notte-senza-dati.jpg), [Giorno senza dati](giorno-senza-dati.jpg)
- [Popup sovrapposto notte](notte-popup-31.jpg), [Popup sovrapposto giorno](giorno-popup-31.jpg)
- [Matrice 32 stati](popup-32.jpg): 0 = nessun popup, bit 1 AS, 2 AD, 4 PS, 8 PD, 16 bagagliaio.
DEMO è illustrazione statica esplicitamente marcata (mappa estratta dal mockup originale, ora, RPM, velocità, limite e media esemplificativi; nessun dato DEMO introdotto nell'APK). Senza dati, nessun valore GPS/RPM/limite inventato, orologio illustrativo, Trip conservato se disponibile. Le proporzioni del popup a 768×1024 sono ricavate dai modificatori Compose: larghezza max 480 dp, meno 32+16 dp = 432 dp immagine, circa 396 dp altezza; simulazione e bordo aggiungono altezza. Le barre OEM, font scale e clipping richiedono screenshot reali.
## Modifiche sorgente
- Rimossa fila preferiti Home, sia Premium sia layout alternativo; non cancellati preferiti o impostazioni persistenti; filtro App e gestione preferiti conservati.
- Budget verticale liberato: mappa 60%, palco contagiri 40%, player più alto. Brand e ora/data leggibili, tachimetro fino a 112 sp, RPM animato solo se valore valido; componenti vettoriali accessibili, indicatori Bluetooth/rete non verificabili neutri (nessun nuovo permesso), temperatura non disponibile. GPS e modo tema reali.
- Casa/Lavoro/Vai ampliati, dock solo icone, player sinistra con controlli più grandi e info/album a destra, azioni non disponibili disabilitate; apertura sorgente conservata.
- Giorno/notte/auto, Direct Boot, GPS reale, IPC DriveNav/DriveCAN, privacy, fallback e priorità restano; nessun provider CAN reale abilitato. ODO e Trip persistenti preservati. La sincronizzazione peer Casa/Lavoro e limite resta dipendente dal contratto autenticato DriveNav.
## Verifiche statiche
32/32 maschere generate replicando l'ordine e i rettangoli di region() in FiestaDoorOverlay.kt; 32 output distinti, limiti pixel validi, cinque singole originali, zero nessun popup, tutte le 31 aperture rappresentate. Ispezione matrice: composizioni leggibili; lievi discontinuità fotografiche possibili (non modificati i PNG/compositore approvato). Non è un test Compose, non valida la priorità camera o IPC su hardware. Le anteprime sono proposte grafiche, non pixel-identiche all'app prima della compilazione.
Gate successivo: approvazione proprietario della Home; aggiornamento del gate geometrico a CINQUE profili senza attenuazioni, verifica font/leggibilità, barra OEM, popup reale e lifecycle via autorizzazione distinta. Nessuna compilazione, CI, merge o release autorizzata.
