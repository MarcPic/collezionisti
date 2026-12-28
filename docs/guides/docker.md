# Docker e Docker Compose

Indice:

1. [A cosa servono](#1-a-cosa-servono)
2. [I concetti](#2-i-concetti)
3. [Il replica set di MongoDB](#3-il-replica-set-di-mongodb)
4. [I nostri file spiegati](#4-i-nostri-file-spiegati)
5. [Uso quotidiano](#5-uso-quotidiano)
6. [Riferimento dei comandi](#6-riferimento-dei-comandi)
7. [Problemi comuni](#7-problemi-comuni)
8. [Diario del progetto](#8-diario-del-progetto)

I comandi `docker compose` vanno lanciati dalla cartella principale del progetto, dove si trova `compose.yaml`.

## 1. A cosa servono

**Docker** esegue un programma insieme a tutto ciò che gli serve, isolato dal resto del Mac. MongoDB non va installato: si avvia, si ferma e si elimina senza lasciare tracce. La stessa versione gira uguale sul tuo Mac, su quello di un collega e su un server.

**Docker Compose** descrive in un file quali container avviare e come. Senza, dovresti ricordare ogni volta un lungo `docker run` con porte, password e volumi.

## 2. I concetti

### Immagine

Il modello da cui si parte: programma, librerie e impostazioni, in sola lettura. Si scarica da un registro come Docker Hub. `mongo:8.0.40` significa immagine `mongo`, versione `8.0.40`.

Usiamo sempre una versione precisa. Con `latest` lo stesso progetto potrebbe avviare domani un MongoDB diverso da quello di oggi.

### Container

Un'immagine in esecuzione. È **usa e getta**: ciò che scrive al suo interno sparisce quando viene eliminato.

### Volume

Uno spazio gestito da Docker, separato dal container, in cui i dati sopravvivono.

Paragone: il container è un computer, il volume è un disco esterno. Se butti il computer e ne colleghi uno nuovo allo stesso disco, i dati ci sono ancora.

| Azione | Container | Dati nel volume |
|---|---|---|
| `docker compose stop` | Fermo | Restano |
| `docker compose down` | Eliminato | Restano |
| `docker compose down -v` | Eliminato | **Eliminati** |

### Bind mount

Collega una cartella del Mac al container. Lo usiamo per dare a MongoDB gli script di `infra/mongodb`. `:ro` significa sola lettura.

### Porte

Un container ha una rete sua. `127.0.0.1:27017:27017` si legge: indirizzo del Mac, porta del Mac, porta del container. Con `127.0.0.1` il database è raggiungibile solo da questo Mac; senza, potrebbe raggiungerlo anche chi è sulla stessa rete Wi-Fi.

### Healthcheck

"Avviato" non significa "pronto": MongoDB impiega qualche secondo prima di accettare dati. L'healthcheck è un controllo che Docker ripete per saperlo. Il container è `starting`, poi `healthy`, oppure `unhealthy` se i controlli falliscono.

### Un microservizio deve stare in un container?

Sono due cose diverse:

- **microservizio** dice come è diviso il sistema: un programma piccolo, con un compito solo e un database suo;
- **container** dice come il programma viene distribuito e avviato.

Il Catalogo è un microservizio anche quando lo avvii sul Mac con `./mvnw spring-boot:run`. Su un server però lo si mette in un container, così parte uguale ovunque, senza installare Java a mano.

    Mentre sviluppi                       Su un server

    Mac                                   Docker
     +-- Catalogo (./mvnw)                 +-- container Catalogo
     |      | localhost:27017              |      | mongodb:27017
     +-- Docker                            +-- container MongoDB
            +-- container MongoDB

Sul Mac conviene il primo modo: dopo una modifica basta riavviare il programma, senza ricostruire un'immagine.

Tra i due casi **il codice non cambia**, cambia solo l'indirizzo di MongoDB. Dentro un container `localhost` indica il container stesso, non il Mac: gli altri si raggiungono con il loro nome, come `mongodb`. Per questo l'indirizzo sta nella variabile `CATALOG_MONGODB_URI` e non nel codice.

## 3. Il replica set di MongoDB

È un gruppo di MongoDB con gli stessi dati. Uno è il **primario** e riceve le scritture, gli altri le copiano e possono prenderne il posto.

Il nostro ha un nodo solo, quindi **non protegge dai guasti**. Serve per le **transazioni**, che MongoDB non offre su un server singolo. Una transazione raggruppa più modifiche: o riescono tutte, o non ne resta nessuna.

Esempio: Anna scambia una moneta con un manga di Luca. Vanno modificati due documenti. Se il programma si blocca dopo il primo, senza transazione Anna ha perso la moneta e non ha ricevuto nulla.

**Il file chiave.** I nodi di un replica set devono riconoscersi tra loro. Quando l'autenticazione è attiva, MongoDB pretende per questo una chiave condivisa, anche se il nodo è uno solo. Non è la password degli utenti.

## 4. I nostri file spiegati

### `compose.yaml`

| Riga | Significato |
|---|---|
| `image` | Immagine e versione precisa |
| `hostname` | Nome del nodo nel replica set; deve restare stabile |
| `entrypoint` | Primo programma eseguito: il nostro `start.sh` |
| `environment` | Variabili passate al container |
| `ports` | Collegamento tra porta del Mac e porta del container |
| `volumes` | Volume dei dati e cartella degli script |
| `tmpfs` | Cartella in memoria, per evitare un volume inutile creato dall'immagine |
| `healthcheck` | Come e ogni quanto controllare che sia pronto |

Compose legge le variabili dal file `.env`:

- `${NOME:?messaggio}`: obbligatoria; se manca o è vuota, Compose si ferma e mostra il messaggio;
- `${NOME:-27017}`: facoltativa; se manca o è vuota, usa `27017`.

Tempi dell'healthcheck: nei primi 60 secondi (`start_period`) controlla ogni 2 (`start_interval`) e gli errori non contano. Poi controlla ogni 10 (`interval`) e dopo 5 errori di fila (`retries`) il container diventa `unhealthy`.

Il servizio `catalog` ha tre righe in più:

| Riga | Significato |
|---|---|
| `build` | Cartella con il `Dockerfile`: l'immagine la costruiamo noi, non si scarica |
| `profiles: [app]` | Parte solo se lo si nomina. Sul Mac il Catalogo usa la stessa porta 8080, e insieme non possono stare |
| `depends_on` con `service_healthy` | Parte solo quando MongoDB è pronto |

### `services/catalog/Dockerfile`

È la **ricetta** per costruire l'immagine del Catalogo:

    Dockerfile  --docker build-->  immagine  --docker run-->  container
    la ricetta                     il pacchetto pronto        il programma acceso

Per compilare servono Maven, il compilatore e il codice; per eseguire basta Java. Per questo ha **due fasi**, e la prima si butta:

    Fase 1, "build"                    Fase 2, immagine finale
    JDK + Maven + codice               solo Java (JRE)
            |                                 |
       crea app.jar    ---- copia ---->    app.jar

| Istruzione | Significato |
|---|---|
| `FROM immagine AS nome` | Da quale immagine partire. Un secondo `FROM` ricomincia da zero |
| `WORKDIR /app` | Cartella di lavoro, come un `cd` |
| `COPY a b` | Copia dal Mac all'immagine |
| `COPY --from=build a b` | Copia dalla fase chiamata `build` |
| `RUN comando` | Esegue un comando **mentre si costruisce** l'immagine |
| `USER catalog` | Da qui in poi non è più amministratore. Se il programma avesse una falla, i danni sarebbero limitati |
| `EXPOSE 8080` | Dichiara la porta usata: è un'informazione, non la apre |
| `ENTRYPOINT [...]` | Il comando eseguito **quando il container si avvia** |

**L'ordine conta.** Docker conserva il risultato di ogni riga (uno **strato**) e lo riusa finché ciò che copia non cambia. Le librerie si copiano prima del codice perché cambiano di rado: dopo una modifica al codice la ricostruzione richiede pochi secondi invece di riscaricare tutto.

**I test non girano qui** (`-DskipTests`): hanno bisogno di Docker, che dentro una costruzione non c'è. Li esegue la CI subito prima.

### `services/catalog/.dockerignore`

Dice cosa **non** mandare a Docker. Esclude tutto (`*`) e riammette con `!` solo ciò che serve a compilare. Così un file con password non può finire nell'immagine per sbaglio.

### `infra/mongodb/start.sh`

Crea il file chiave e poi passa il controllo all'avvio normale dell'immagine ufficiale. `chmod 400` permette la lettura al solo proprietario: MongoDB rifiuta una chiave leggibile da altri.

### `infra/mongodb/healthcheck.js`

Controlla che il nodo accetti scritture. Al primo avvio crea anche il replica set, perché si può fare solo a database acceso.

### `infra/mongodb/create-users.js`

Crea l'utente `catalog`, con cui il servizio Catalogo entra in MongoDB.

**Perché non usare `admin`?** L'amministratore può leggere e modificare ogni database. Se il Catalogo entrasse come `admin`, un suo errore o una password rubata metterebbero a rischio anche i dati degli altri servizi. È come dare le chiavi di tutto il palazzo a chi lavora in una stanza sola.

L'utente `catalog` ha un solo permesso:

```js
roles: [{ role: "readWrite", db: "catalog" }]
```

- `role: "readWrite"`: può leggere, scrivere e creare indici;
- `db: "catalog"`: ma solo nel database `catalog`. Altrove MongoDB risponde `not authorized`.

Lo script segue tre passi: entra come amministratore, perché solo lui può creare utenti; guarda se l'utente `catalog` esiste; se manca lo crea, altrimenti ne aggiorna password e permessi. Per questo si può rilanciare senza danni.

### `.env` e `.env.example`

`.env` contiene i valori veri ed è escluso da Git. `.env.example` è pubblico e mostra quali variabili servono, senza segreti.

## 5. Uso quotidiano

**La prima volta**, crea `.env` con due password casuali, una per l'amministratore e una per il Catalogo:

```bash
cp .env.example .env
sed -i '' "s/^MONGO_ROOT_PASSWORD=.*/MONGO_ROOT_PASSWORD=$(openssl rand -hex 24)/" .env
sed -i '' "s/^MONGO_CATALOG_PASSWORD=.*/MONGO_CATALOG_PASSWORD=$(openssl rand -hex 24)/" .env
```

`openssl rand -hex 24` genera 48 caratteri casuali e `sed -i ''` li scrive nella riga giusta del file.

**Ogni volta che lavori**, con Docker Desktop acceso:

```bash
docker compose up -d --wait
docker compose ps
```

**Per creare l'utente del Catalogo**, una volta sola:

```bash
echo "MONGO_CATALOG_PASSWORD=$(openssl rand -hex 24)" >> .env
docker compose up -d --wait
docker compose exec mongodb mongosh --quiet --nodb /scripts/create-users.js
```

1. `>>` aggiunge una riga in fondo al file, senza toccare le altre. Attenzione: con un solo `>` il file verrebbe **sostituito** e perderesti le altre password. Se hai creato `.env` con i comandi della prima volta, la password c'è già: salta questo comando.
2. `up` ricrea il container, perché legge le variabili solo quando nasce. I dati restano nel volume.
3. `exec` esegue un comando dentro il container già acceso. `mongosh` è il programma per dare comandi a MongoDB; `--quiet` toglie i messaggi iniziali; `--nodb` non lo collega subito, perché al collegamento pensa lo script.

Deve rispondere `Utente catalog creato`.

Dopo un `docker compose down -v` l'utente sparisce insieme ai dati: rilancia solo il terzo comando, dopo `up`. Per cambiare la password, modifica la riga in `.env` e rilancia il secondo e il terzo: risponderà `Utente catalog aggiornato`.

**Quando hai finito:**

```bash
docker compose down
```

**Per provare il Catalogo in un container**, prima spegni quello sul Mac con `Ctrl + C`. Poi:

```bash
docker compose up -d --build --wait catalog
docker compose logs catalog
docker compose stop catalog
```

1. `up ... catalog` lo avvia, insieme a MongoDB se è spento. `--build` ricostruisce l'immagine con il codice attuale: senza, resterebbe quella vecchia.
2. `logs` mostra i messaggi che sul Mac vedresti nel terminale; con `-f` li segue in diretta.
3. `stop` lo spegne e libera la porta 8080.

Aspetta un paio di secondi prima di chiamarlo: Compose sa che il container è acceso, non che Spring ha finito di partire. Le schede sono quelle di sempre, perché il database è lo stesso.

Serve per controllare che l'immagine funzioni. Per lavorare ogni giorno resta più comodo [avviarlo sul Mac](spring-boot-riferimento.md#avviare-il-catalogo-sul-mac).

**Per guardare i dati con Compass**, crea una connessione con questo indirizzo, mettendo la password scritta in `.env`:

    mongodb://admin:PASSWORD@localhost:27017/?directConnection=true

`directConnection=true` serve perché il nodo si chiama `mongodb`, un nome che esiste solo dentro Docker. Senza, Compass proverebbe a raggiungerlo con quel nome e fallirebbe.

## 6. Riferimento dei comandi

`docker compose COMANDO --help` mostra tutte le opzioni.

### Compose

| Comando | Cosa fa |
|---|---|
| `docker compose up -d` | Crea e avvia i container in sottofondo |
| `docker compose up -d --wait` | In più aspetta che siano `healthy` |
| `docker compose ps` | Mostra i container del progetto; `-a` anche quelli fermi |
| `docker compose logs mongodb` | Mostra i log; `-f` li segue, `--tail 50` limita alle ultime 50 righe |
| `docker compose stop` / `start` | Ferma / riavvia senza eliminare |
| `docker compose restart` | Riavvia, ma **non** rilegge `compose.yaml` e `.env`: per quello serve `up -d` |
| `docker compose down` | Elimina container e rete, tiene i volumi |
| `docker compose down -v` | Elimina **anche i dati** |
| `docker compose exec mongodb bash` | Apre un terminale nel container; si esce con `exit` |
| `docker compose config -q` | Controlla che il file sia valido. Senza `-q` stampa tutto, **password compresa** |

### Docker

| Comando | Cosa fa |
|---|---|
| `docker ps` | Container in esecuzione di tutti i progetti; `-a` anche quelli fermi |
| `docker images` | Immagini scaricate o costruite |
| `docker build -t NOME:VERSIONE CARTELLA` | Costruisce un'immagine dal `Dockerfile` di quella cartella; `-t` le dà il nome |
| `docker volume ls` | Volumi |
| `docker stats` | Memoria e CPU usate, in diretta; si esce con `Ctrl + C` |
| `docker system df` | Spazio occupato sul disco |

I comandi `prune` eliminano ciò che Docker considera inutilizzato, in **tutti** i progetti: leggi bene la richiesta di conferma.

## 7. Problemi comuni

| Sintomo | Causa e soluzione |
|---|---|
| `failed to connect to the docker API` | Docker Desktop è spento: `open -a Docker` |
| `required variable ... is missing a value` | Manca `.env` o una variabile è vuota |
| `port is already allocated` o `address already in use` sulla 27017 | La porta è occupata: cambia `MONGO_PORT` in `.env` |
| Lo stesso errore sulla 8080 | Il Catalogo è già acceso sul Mac: fermalo con `Ctrl + C` |
| Il container del Catalogo risponde con il codice vecchio | Manca `--build`: `docker compose up -d --build --wait catalog` |
| Il Catalogo nel container non trova MongoDB | Nell'indirizzo c'è `localhost`, che lì indica il container stesso: ci vuole `mongodb` |
| Il container resta `unhealthy` | Leggi `docker compose logs --tail 50 mongodb` |
| Il container diventa `unhealthy` dopo un cambio di branch o un merge | Git può eliminare e ricreare `infra/mongodb`: il container resta collegato alla cartella vecchia, ormai vuota, e non trova più lo script di controllo. Ricrealo con `docker compose up -d --force-recreate --wait`; i dati restano nel volume |
| `Authentication failed` con l'utente `catalog` | L'utente non esiste ancora o la password in `.env` è cambiata: `docker compose up -d --wait` e poi rilancia `create-users.js` (sezione 5) |
| `not authorized on ...` | L'utente è entrato, ma non ha il permesso su quel database: `catalog` può usare solo il database `catalog` |
| `Authentication failed` con `admin`, dopo aver cambiato la password in `.env` | L'utente `admin` viene creato solo al primo avvio con volume vuoto. Rimetti la password di prima, oppure, se i dati non servono, `docker compose down -v` e riavvia |

## 8. Diario del progetto

### 28 dicembre 2026: MongoDB in locale

Issue 3, branch `3-mongodb-compose`.

- **Versione 8.0.40**: versione principale matura, supportata fino a ottobre 2029. La 9.0 era uscita da tre mesi.
- **Autenticazione attiva anche in locale**: così l'ambiente somiglia a quello di produzione.
- **Un solo utente amministratore**, per ora. L'utente del Catalogo è arrivato con la issue 7, qui sotto.

Prove fatte: senza `.env` Compose si ferma con un messaggio chiaro; senza login e con password errata l'accesso è negato; una transazione annullata non lascia dati; i dati restano dopo `down` e `up`.

### 28 dicembre 2026: utente del Catalogo

Issue 7, branch `7-create-item`.

- **Un utente per servizio**, invece di usare `admin` per tutti: così è MongoDB a impedire che un servizio legga il database di un altro.
- **Script lanciato a mano**, invece che automatico: serve una volta sola e si vede cosa fa.

Prove fatte su un MongoDB temporaneo: l'utente legge, scrive e crea indici in `catalog`; negli altri database riceve `not authorized`; con la password errata non entra; rilanciando lo script dopo aver cambiato la password, quella vecchia smette di funzionare.

Sul database del progetto l'utente è stato creato con i tre comandi della sezione 5. Controllo finale: entra come `catalog`, ha solo `readWrite` su `catalog`, altrove è respinto.

### 28 dicembre 2026: il Catalogo in un container

Issue 21, branch `21-catalog-container`.

- **Immagine in due fasi**, con versione precisa di Java, la stessa del Mac, e utente senza privilegi. Pesa circa 511 MB.
- **Profilo `app` in Compose**, così il comando di ogni giorno continua ad avviare solo MongoDB.
- **Nessun healthcheck in Compose per il Catalogo**: nessun altro container deve ancora aspettarlo, e nell'immagine non c'è `curl`. L'indirizzo `/actuator/health` esiste già per quando servirà.
- **La CI costruisce l'immagine** a ogni pull request, dopo i test.

Prove fatte: il container crea ed elenca schede; senza `CATALOG_MONGODB_URI` non parte; si spegne in modo ordinato; nella `GET` si ritrovano le schede create quando girava sul Mac.
