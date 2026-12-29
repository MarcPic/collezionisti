# Postman

Indice:

1. [A cosa serve](#1-a-cosa-serve)
2. [Inviare una richiesta](#2-inviare-una-richiesta)
3. [Leggere la risposta](#3-leggere-la-risposta)
4. [Problemi comuni](#4-problemi-comuni)
5. [Diario del progetto](#5-diario-del-progetto)

## 1. A cosa serve

**Il problema.** Il progetto è una piattaforma per collezionisti. Il **Catalogo** è il servizio che conserva le **schede**: ognuna descrive un pezzo, per esempio la moneta da 2 euro del 2015. Per ora esiste solo questa parte, che lavora dietro le quinte (il **backend**). Le pagine per l'utente (il **frontend**) arriveranno dopo. Come si prova un servizio senza pagine?

**L'idea.** Il Catalogo ha un'**API**: un elenco di richieste che accetta, inviate in **HTTP**, lo stesso modo in cui il browser parla con i siti. **Postman** è un programma che invia queste richieste e mostra le risposte.

    Postman  ── richiesta: metodo + indirizzo + dati ──>  Catalogo ──> database
             <────── risposta: codice + dati ───────────

Il browser non basta: dalla barra degli indirizzi sa fare solo richieste `GET`, cioè "leggi". Per creare una scheda serve una `POST`. Cosa sono i metodi e i codici è spiegato in [HTTP, REST e JSON](spring-boot-riferimento.md#2-http-rest-e-json).

L'installazione è nella [preparazione del Mac](preparazione-mac.md#6-compass-e-postman). Con un account, Postman copia le richieste sul proprio cloud: non salvarci password o token reali.

## 2. Inviare una richiesta

Prima avvia il servizio: [avviare il Catalogo](spring-boot-riferimento.md#avviare-il-catalogo-sul-mac).

Esempio: creare una scheda.

1. **New**, poi **HTTP** (oppure il `+` in alto).
2. A sinistra dell'indirizzo scegli il metodo: **POST**.
3. Scrivi l'indirizzo: `http://localhost:8080/api/v1/items`
4. Apri **Body**, scegli **raw** e poi **JSON** al posto di `Text`.
5. Incolla i dati e premi **Send**:

```json
{
  "name": "2 euro",
  "category": "COIN",
  "year": 2015,
  "originalValue": {
    "amount": 2,
    "currency": "euro"
  },
  "coin": {
    "country": "Italia"
  }
}
```

In basso compare `201 Created` con la scheda salvata. L'`id` lo assegna il database, quindi il tuo sarà diverso:

```json
{
  "id": "6b338afff606e6cd0487d9f9",
  "name": "2 euro",
  "category": "COIN",
  "year": 2015,
  "originalValue": { "amount": 2, "currency": "euro" },
  "coin": { "country": "Italia" },
  "manga": null
}
```

I campi che puoi mandare:

| Campo | Obbligatorio | Regola |
|---|---|---|
| `name` | Sì | Non vuoto |
| `category` | Sì | `COIN` (moneta) o `MANGA`, in maiuscolo |
| `year` | No | Un numero intero |
| `originalValue` | Sì | Il **valore originale**: quello scritto sulla moneta o il prezzo di copertina del manga, non quanto vale oggi. `amount` è maggiore di zero, `currency` non è vuota |
| `coin` | Solo per le monete | `country` non è vuoto |
| `manga` | Solo per i manga | `volume` è 0 o più, `publisher` non è vuoto |

Ogni categoria vuole il proprio gruppo di dati, e solo quello. Una moneta ha `coin`, come qui sopra. Un manga ha `manga`:

```json
{
  "name": "One Piece 1",
  "category": "MANGA",
  "originalValue": {
    "amount": 5.20,
    "currency": "euro"
  },
  "manga": {
    "volume": 1,
    "publisher": "Star Comics"
  }
}
```

Se il gruppo manca, o è quello dell'altra categoria, la risposta è `400`:

```json
{ "detail": "Una moneta richiede solo il gruppo coin, un manga solo il gruppo manga", "status": 400, "title": "Bad Request" }
```

Le parti dell'indirizzo:

| Parte | Significato |
|---|---|
| `localhost` | Questo Mac |
| `8080` | La **porta**: il numero che indica quale programma del Mac riceve la richiesta, qui il Catalogo |
| `/api/v1/items` | Il percorso: su cosa agire, cioè le schede |

Scegliere **JSON** non cambia solo i colori: aggiunge l'intestazione `Content-Type: application/json`, che dice al servizio come leggere i dati.

### Leggere una scheda

1. Crea una scheda come sopra e copia l'`id` dalla risposta, senza virgolette.
2. Apri una nuova richiesta con il `+` e lascia il metodo **GET**.
3. Metti l'`id` in fondo all'indirizzo e premi **Send**:

```
http://localhost:8080/api/v1/items/ID_COPIATO
```

Il **Body** resta vuoto: per leggere basta l'indirizzo. La risposta è `200 OK` con la scheda. Con un `id` inventato, per esempio `42`, è `404`:

```json
{ "detail": "Nessuna scheda con id: 42", "status": 404, "title": "Not Found" }
```

### Leggere l'elenco

Una `GET` all'indirizzo senza `id` restituisce le schede in ordine di nome, **una pagina per volta**:

| Indirizzo | Cosa ricevi |
|---|---|
| `http://localhost:8080/api/v1/items` | La prima pagina, con 20 schede al massimo |
| `http://localhost:8080/api/v1/items?page=1` | La seconda pagina: si parte da 0 |
| `http://localhost:8080/api/v1/items?page=0&size=5` | La prima pagina, da 5 schede |

Ciò che sta dopo il `?` sono i **parametri**, separati da `&`. Postman li mostra anche nel riquadro **Params**, sotto l'indirizzo, dove si possono modificare o spegnere uno per uno.

```json
{
  "content": [ { "id": "...", "name": "2 euro" } ],
  "page": { "size": 5, "number": 0, "totalElements": 1, "totalPages": 1 }
}
```

`content` contiene le schede (qui accorciate), `page` dice dove sei: grandezza, numero della pagina, schede in tutto e pagine in tutto. `size` non supera mai 100, anche se ne chiedi di più. Perché le pagine esistono è spiegato nel [passo 22](spring-boot-parte-3.md#passo-22-diecimila-libri).

### Cercare per nome

    http://localhost:8080/api/v1/items/search?name=euro

Trova le schede che hanno quel testo **in qualsiasi punto** del nome, senza badare a maiuscole e spazi ai lati: `euro` trova sia "2 euro" sia "1 Euro". La risposta ha la stessa forma dell'elenco, e accetta anche `page` e `size`:

    http://localhost:8080/api/v1/items/search?name=euro&page=0&size=5

| Caso | Risposta |
|---|---|
| Nessuna scheda corrisponde | `200` con `content` vuoto: cercare e non trovare non è un errore |
| Manca `name` | `400`, senza `detail`: questa risposta la scrive Spring, non il Catalogo |

### Modificare una scheda

1. Copia l'`id` della scheda da correggere.
2. Nuova richiesta con il metodo **PUT**, e l'`id` in fondo all'indirizzo: `http://localhost:8080/api/v1/items/ID_COPIATO`
3. In **Body** → **raw** → **JSON** metti la scheda **intera**, con le correzioni. Poi **Send**.

La risposta è `200 OK` con la scheda aggiornata.

`PUT` vuol dire **sostituisci**, non "cambia solo questo campo". Ciò che non mandi va perso:

    scheda salvata            PUT                        risultato
    name: "2 eruo"            name: "2 euro"             name: "2 euro"
    year: 2015                (senza year)               year: null

Per non perdere nulla: leggi la scheda con una `GET`, copia la risposta nel Body, correggi ciò che serve. L'`id` nel Body viene ignorato: conta quello nell'indirizzo.

Se trovi una scheda con `coin` e `manga` entrambi `null`, è stata creata quando questi dati non esistevano ancora. Si legge, ma per modificarla devi aggiungere il gruppo giusto.

| Sbaglio | Risposta | La scheda salvata |
|---|---|---|
| L'`id` non esiste | `404` | Non ne viene creata una nuova |
| Manca un campo obbligatorio | `400` | Resta com'era |

### Eliminare una scheda

Metodo **DELETE**, con l'`id` in fondo all'indirizzo e il **Body** vuoto:

    http://localhost:8080/api/v1/items/ID_COPIATO

La risposta è `204 No Content`, e la parte in basso resta vuota: non è un errore, è "fatto, non c'è altro da mostrare". Rimandando la stessa richiesta ricevi `404`, perché la scheda non c'è più. **Non si può annullare.**

### Salvare le richieste

Per non riscrivere ogni volta indirizzo e JSON, premi `Cmd + S` su una richiesta: Postman chiede in quale **collection** metterla, cioè in quale cartella di richieste. Una sola, per esempio `Catalogo`, basta per tutte. Non è la collection di MongoDB, che contiene dati.

## 3. Leggere la risposta

Guarda prima il numero, poi il testo.

| Codice | Significato |
|---|---|
| `200 OK` | Letto: la risposta contiene ciò che hai chiesto |
| `201 Created` | Creato: la risposta contiene la scheda con il suo `id` |
| `204 No Content` | Fatto, senza niente da mostrare: il corpo è vuoto |
| `400 Bad Request` | I dati inviati sono sbagliati: se c'è `detail`, dice cosa correggere |
| `404 Not Found` | Quello che cerchi non esiste |
| `500 Internal Server Error` | Errore nel servizio: la causa è nel terminale dove gira |

Per vedere la scheda salvata usa **Compass**, il programma che mostra i dati di MongoDB, il nostro database. Collegati con l'indirizzo in [Uso quotidiano](docker.md#5-uso-quotidiano) della guida Docker, poi apri il database `catalog` e la raccolta (*collection*) `items`.

Prova sempre anche una richiesta **sbagliata**, per esempio senza `name`: deve ricevere `400`, e nel database non deve arrivare nulla.

## 4. Problemi comuni

| Sintomo | Causa e soluzione |
|---|---|
| La richiesta resta ferma circa 30 secondi, poi `500` | MongoDB è spento: dalla cartella `collezionisti` lancia `docker compose up -d --wait` |
| `Could not send request` | Il servizio è spento, o la porta è sbagliata |
| `404` con `Nessuna scheda con id` | Guarda l'`id` nel messaggio. Se è quello che volevi, la scheda non c'è. Se è un'altra parola, come `serch` o `ID_COPIATO`, l'indirizzo è scritto male |
| `404` senza quella spiegazione | L'indirizzo è sbagliato: confrontalo con quelli di questa guida |
| `405` | L'indirizzo esiste ma non accetta quel metodo: con `PUT` e `DELETE` spesso manca l'`id` in fondo, con `POST` l'`id` è di troppo |
| `200` con un elenco, invece di `201` | Il metodo è rimasto `GET`, quindi non hai creato niente: scegli `POST` |
| `415` | Il formato è rimasto `Text`: scegli `JSON` |
| `400` con `La richiesta non è leggibile` | Controlla virgole e virgolette, e che la categoria sia `COIN` o `MANGA` |

## 5. Diario del progetto

### 28 dicembre 2026: tutte le operazioni del Catalogo

Provate man mano che nascevano: creare, leggere, elencare, modificare, eliminare, cercare per nome, e i dati di monete e manga. Per ognuna, una richiesta giusta e una sbagliata. Le scelte e gli errori fatti sono nel [diario di Spring Boot](spring-boot-riferimento.md#10-diario-del-progetto).

All'inizio il motivo di un `400` compariva solo nel terminale del servizio, non nella risposta: da qui è nata la gestione degli errori.

### 29 dicembre 2026: guida riletta dal revisore

Il [revisore delle guide](../../.claude/agents/revisore-guide.md) ha trovato nove punti poco chiari, tutti corretti. Uno era sbagliato: il `405` non arriva quando il metodo resta `GET`.
