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
| `docker images` | Immagini scaricate |
| `docker volume ls` | Volumi |
| `docker stats` | Memoria e CPU usate, in diretta; si esce con `Ctrl + C` |
| `docker system df` | Spazio occupato sul disco |

I comandi `prune` eliminano ciò che Docker considera inutilizzato, in **tutti** i progetti: leggi bene la richiesta di conferma.

## 7. Problemi comuni

| Sintomo | Causa e soluzione |
|---|---|
| `failed to connect to the docker API` | Docker Desktop è spento: `open -a Docker` |
| `required variable ... is missing a value` | Manca `.env` o una variabile è vuota |
| `port is already allocated` o `address already in use` | La porta è occupata: cambia `MONGO_PORT` in `.env` |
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
