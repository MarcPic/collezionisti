# 002: Un gruppo di campi per categoria

Data: 28 dicembre 2026. Stato: accettata.

## Contesto

Alcuni dati valgono solo per una categoria: il paese per una moneta, il volume e l'editore per un manga.
Senza questi dati, i 2 euro del 2015 di Italia e Germania sono due schede indistinguibili.

## Scelta

Ogni categoria ha il proprio gruppo di campi dentro la scheda:

    { "name": "2 euro", "category": "COIN", "coin": { "country": "Italia" } }
    { "name": "One Piece 1", "category": "MANGA", "manga": { "volume": 1, "publisher": "Star Comics" } }

Alternative scartate:

- **Tutti i campi insieme nella scheda:** più veloce, ma metà resterebbe sempre vuota e non si capirebbe a quale categoria appartengono.
- **Un tipo per categoria, `Coin` e `Manga` figli di `CatalogItem`:** renderebbe impossibile una moneta con dati da manga, ma moneta e manga si comportano allo stesso modo e cambiano solo i dati. Avrebbe ripetuto i campi comuni e diviso anche richieste e risposte.
- **Campi liberi, nome e valore a piacere:** più flessibile, ma non si possono controllare né cercare in modo affidabile.

## Conseguenze

- Il servizio deve controllare che il gruppo corrisponda alla categoria: una moneta ha `coin`, un manga ha `manga`.
- Una categoria nuova richiede un gruppo nuovo, quindi una modifica al codice.
- Le schede salvate prima di questa scelta non hanno il gruppo: si leggono, ma vanno completate quando si modificano.
