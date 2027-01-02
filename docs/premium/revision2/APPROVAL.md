# 02/01/2027 — Premium 2 approvato (solo compilazione/test)
Riferimento approvato: 9061e258cf6c05bb0a6d45f9bfec224abf1117a5. Layout e asset approvati; nessuna autorizzazione alla pubblicazione.
- Perno RPM fisso nella posizione visiva del mockup; ago reale soltanto se RPM valido.
- Popup: eliminata completamente la cornice esterna aggiunta da Compose, superficie semitrasparente alpha 0.88, angoli 16dp, ombra 6dp; originali PNG e composizione 32 maschere invariati; SIMULAZIONE leggibile 16sp.
- GPS stati reale/attesa/off/ultimo dato/permesso/indisponibile; azzerare stato al rilascio del provider. BT stato adattatore locale e audio profilo verificato, solo autorizzazione Android esplicita sul tocco, nessuna scansione, pairing, MAC, rete o polling. OBD assente come collegamento a DriveHome, non attestazione sullo stato fisico dell'adattatore.
- Verifiche previste: unit test incluso 32 maschere, gate privacy e launcher, Direct Boot, cinque profili originali più 768×816, simulazione cinque aperture su 3 profili NWD. Immersive Android soltanto su emulatore debug; non rappresenta una modifica né validazione delle barre OEM fisiche. Nessun dato CAN reale, fallback invariato.
- CI push autorizzata una volta su branch di lavoro; signing/publish esclusi esplicitamente; niente merge o release. Esito comunicato dal proprietario, niente monitoraggio.
