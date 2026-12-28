# Postman

Indice:

1. [A cosa serve](#1-a-cosa-serve)
2. [Inviare una richiesta](#2-inviare-una-richiesta)
3. [Leggere la risposta](#3-leggere-la-risposta)
4. [Problemi comuni](#4-problemi-comuni)
5. [Diario del progetto](#5-diario-del-progetto)

## 1. A cosa serve

Un'API non ha pagine da guardare: riceve richieste HTTP e risponde con dati. Il browser, dalla barra degli indirizzi, sa fare solo richieste `GET`, cioè "leggi". Per creare una scheda serve una `POST` con dei dati dentro.

**Postman** invia qualsiasi richiesta e mostra la risposta. Prende il posto del frontend finché non c'è, così il backend si prova da solo.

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
| `8080` | La porta su cui ascolta Spring |
| `/api/v1/items` | Il percorso scritto in `@RequestMapping` |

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

Ciò che sta dopo il `?` sono i **parametri**, separati da `&`. Postman li mostra anche nella scheda **Params**, dove si possono modificare o spegnere uno per uno.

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
| Manca `name` | `400` |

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

Le schede create prima dei gruppi hanno `coin` e `manga` a `null`: si leggono, ma per modificarle devi aggiungere il gruppo giusto.

| Sbaglio | Risposta | La scheda salvata |
|---|---|---|
| L'`id` non esiste | `404` | Non ne viene creata una nuova |
| Manca un campo obbligatorio | `400` | Resta com'era |

### Eliminare una scheda

Metodo **DELETE**, con l'`id` in fondo all'indirizzo e il **Body** vuoto:

    http://localhost:8080/api/v1/items/ID_COPIATO

La risposta è `204 No Content`, e la parte in basso resta vuota: non è un errore, è "fatto, non c'è altro da mostrare". Rimandando la stessa richiesta ricevi `404`, perché la scheda non c'è più. **Non si può annullare.**

## 3. Leggere la risposta

Guarda prima il numero, poi il testo.

| Codice | Significato |
|---|---|
| `200 OK` | Letto: la risposta contiene ciò che hai chiesto |
| `201 Created` | Creato: la risposta contiene la scheda con il suo `id` |
| `204 No Content` | Fatto, senza niente da mostrare: il corpo è vuoto |
| `400 Bad Request` | I dati inviati sono sbagliati |
| `404 Not Found` | Quello che cerchi non esiste |
| `500 Internal Server Error` | Errore nel servizio: la causa è nel terminale dove gira |

Per vedere la scheda salvata, apri Compass: database `catalog`, raccolta `items`.

Prova sempre anche una richiesta **sbagliata**, per esempio senza `name`: deve ricevere `400`, e nel database non deve arrivare nulla.

## 4. Problemi comuni

| Sintomo | Causa e soluzione |
|---|---|
| `Could not send request` | Il servizio è spento, o la porta è sbagliata |
| `404` con `Nessuna scheda con id` | L'indirizzo è giusto, ma quella scheda non c'è: controlla l'`id` |
| `404` senza quella spiegazione | L'indirizzo è sbagliato: non corrisponde a nessun metodo del controller |
| `405` | L'indirizzo esiste ma non accetta quel metodo: spesso è rimasto `GET` |
| `415` | Il formato è rimasto `Text`: scegli `JSON` |
| `400` con dati che sembrano giusti | Controlla virgole e virgolette del JSON, e che la categoria sia `COIN` o `MANGA`, in maiuscolo |

## 5. Diario del progetto

### 28 dicembre 2026: la prima scheda

Issue 7, branch `7-create-item`. Catalogo avviato sul Mac e collegato al MongoDB di Docker.

- Scheda "2 euro" completa: salvata in `catalog`, raccolta `items`.
- Scheda senza nome: rifiutata, nel database non è arrivato nulla.
- Il motivo del rifiuto compariva solo nel terminale del servizio, non nella risposta: da qui la gestione degli errori.

### 28 dicembre 2026: leggere una scheda

Issue 11, branch `11-read-item`. Letta una scheda con il suo `id`: `200`. Con un `id` inventato: `404` con la spiegazione.

### 28 dicembre 2026: l'elenco

Issue 13, branch `13-list-items`. Provati l'elenco senza parametri, una pagina da una scheda sola e `size=100000`, ridotto a 100.

### 28 dicembre 2026: modificare una scheda

Issue 17, branch `17-update-item`: `PUT /api/v1/items/{id}`. Le prove con Postman sono quelle della sezione [Modificare una scheda](#modificare-una-scheda).

### 28 dicembre 2026: eliminare una scheda

Issue 19, branch `19-delete-item`: `DELETE /api/v1/items/{id}`. Con questa il Catalogo ha tutte le operazioni di base.

### 28 dicembre 2026: cercare per nome

Issue 23, branch `23-search-items`: `GET /api/v1/items/search?name=...`. Provata la ricerca di `euro`.

### 28 dicembre 2026: i dati di monete e manga

Issue 25, branch `25-category-details`: creati una moneta con il paese e un manga con volume ed editore, e provato un volume negativo.
