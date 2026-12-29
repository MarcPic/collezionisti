# Spring Boot: guida di riferimento

Da consultare quando serve, non da leggere tutta di seguito: raccoglie com'è fatto il nostro Catalogo, come si avvia, gli errori frequenti e la mappa delle annotazioni.

**Se non conosci Spring parti da [Spring Boot, passo dopo passo](spring-boot.md)**, che spiega i concetti uno alla volta.

Indice:

1. [L'idea generale](#1-lidea-generale)
2. [HTTP, REST e JSON](#2-http-rest-e-json)
3. [I file del Catalogo](#3-i-file-del-catalogo)
4. [Il viaggio di una richiesta](#4-il-viaggio-di-una-richiesta)
5. [I controlli sui dati](#5-i-controlli-sui-dati)
6. [La configurazione](#6-la-configurazione)
7. [I test](#7-i-test)
8. [Leggere gli errori](#8-leggere-gli-errori)
9. [La mappa di Spring](#9-la-mappa-di-spring)
10. [Diario del progetto](#10-diario-del-progetto)

## 1. L'idea generale

Un servizio backend è un programma sempre acceso che aspetta richieste. Per esempio: "salva questo libro". Per rispondere deve:

1. ascoltare su una porta di rete;
2. capire la richiesta e trasformare il JSON in oggetti Java;
3. controllare che i dati siano validi;
4. applicare le regole dell'applicazione;
5. leggere o scrivere nel database;
6. trasformare il risultato in JSON e rispondere.

Solo il punto 4 è davvero **tuo**. Gli altri sono uguali in quasi tutti i programmi, e li fa Spring.

- **Spring Framework** è l'insieme di strumenti che risolve questi problemi comuni.
- **Spring Boot** lo rende pronto all'uso. Guarda quali librerie hai in `pom.xml` e le configura con valori sensati: c'è la libreria web, quindi avvia un server; c'è quella di MongoDB, quindi prepara il collegamento. Si chiama **autoconfigurazione**.

Un framework è diverso da una libreria: una libreria la chiami tu, mentre un framework **chiama lui il tuo codice** al momento giusto. Per questo vedrai metodi che nessuno sembra chiamare: li chiama Spring.

## 2. HTTP, REST e JSON

**HTTP** è il modo in cui browser e server si parlano. Una richiesta contiene:

- un **metodo**, cioè l'azione;
- un **percorso**, cioè su cosa agire: `/api/v1/books`;
- delle **intestazioni** (header), per esempio "ti mando JSON";
- a volte un **corpo** (body) con i dati.

| Metodo | Uso | Esempio |
|---|---|---|
| `GET` | Leggere | `GET /api/v1/books/42` |
| `POST` | Creare | `POST /api/v1/books` |
| `PUT` | Sostituire | `PUT /api/v1/books/42` |
| `PATCH` | Modificare in parte | `PATCH /api/v1/books/42` |
| `DELETE` | Eliminare | `DELETE /api/v1/books/42` |

La risposta ha un **codice di stato**:

| Codice | Significato |
|---|---|
| `200 OK` | Riuscita |
| `201 Created` | Creato |
| `204 No Content` | Riuscita, senza niente da restituire |
| `400 Bad Request` | Dati sbagliati |
| `401 Unauthorized` | Non hai fatto il login |
| `403 Forbidden` | Hai fatto il login ma non puoi farlo |
| `404 Not Found` | Non esiste |
| `409 Conflict` | In contrasto con la situazione attuale, per esempio un doppione |
| `500 Internal Server Error` | Errore del server |

Quelli che iniziano con 4 sono errori di chi chiede, quelli con 5 di chi risponde.

**REST** è uno stile per organizzare le API: i percorsi sono **cose** al plurale (`/books`), i metodi sono le **azioni**. Quindi `POST /books`, non `/createBook`. `v1` è la versione: se un giorno l'API cambierà in modo incompatibile, nascerà `v2` senza rompere chi usa la prima.

**JSON** è il formato dei dati:

```json
{ "title": "Il nome della rosa", "year": 1980 }
```

## 3. I file del Catalogo

Tutto sta in `services/catalog`. Per `pom.xml` e `mvnw` vedi la [guida Maven](maven.md), per il `Dockerfile` la [guida Docker](docker.md).

    src/main/java/it/collezionisti/catalog/
        CatalogApplication.java               l'avvio
        item/                                 tutto ciò che riguarda le schede
            CatalogItemController.java        HTTP: indirizzi e risposte
            CatalogItemService.java           le regole
            CatalogItemRepository.java        l'accesso a MongoDB
            CatalogItem.java                  la scheda salvata
            CatalogItemRequest.java           ciò che arriva, con i controlli
            CatalogItemResponse.java          ciò che rispondiamo
            Category.java                     moneta o manga
            OriginalValue.java                importo e valuta
            CoinDetails.java                  i dati delle monete
            MangaDetails.java                 i dati dei manga
            CatalogItemNotFoundException.java   errore: la scheda non c'è
            InvalidCatalogItemException.java    errore: dati in contrasto tra loro
            CatalogItemExceptionHandler.java    trasforma gli errori in risposte
    src/main/resources/
        application.yaml                      la configurazione
    src/test/java/it/collezionisti/catalog/   i test

I file sono raggruppati per **funzionalità**, non in cartelle `controllers`, `services`, `repositories`: per capire le schede si apre una cartella sola.

### `CatalogApplication.java`

`main` è il punto da cui parte ogni programma Java. `SpringApplication.run` avvia Spring, crea i bean e accende il server.

`@SpringBootApplication` attiva l'autoconfigurazione e la ricerca dei bean **nel suo package e in quelli sotto**. Una classe fuori da `it.collezionisti.catalog` non verrebbe trovata.

### `application.yaml`

È scritto in YAML, dove i livelli si indicano con i rientri, fatti con spazi e mai con tabulazioni:

```yaml
spring:
  application:
    name: catalog
```

Equivale alla proprietà `spring.application.name=catalog`. Il contenuto completo è nella [sezione 6](#6-la-configurazione).

### I file che servono ai test

- **`TestcontainersConfiguration`** avvia un MongoDB temporaneo in Docker. `@TestConfiguration` indica una configurazione usata solo dai test: chi la vuole scrive `@Import(TestcontainersConfiguration.class)`. `@ServiceConnection` dice a Spring Boot di collegarsi a quel container, senza scrivere indirizzi a mano.
- **`CatalogApplicationTests`** contiene un test vuoto, `contextLoads`. Sembra inutile, ma avvia l'intera applicazione: se manca un bean o la configurazione è sbagliata, fallisce.
- **`TestCatalogApplication`** è un avvio alternativo, con il MongoDB temporaneo: `./mvnw spring-boot:test-run`, da `services/catalog`. I dati spariscono alla chiusura.

## 4. Il viaggio di una richiesta

    Postman
       | POST /api/v1/items   { "name": "2 euro", ... }
       v
    Server web (Tomcat)         riceve la richiesta
       v
    Spring MVC                  trova il metodo giusto, JSON -> CatalogItemRequest, controlla i campi
       v
    CatalogItemController       HTTP: cosa è arrivato, cosa rispondo
       v
    CatalogItemService          regole dell'applicazione
       v
    CatalogItemRepository       lettura e scrittura
       v
    MongoDB

La risposta fa il percorso inverso. Ogni livello conosce **solo quello subito sotto**: di cosa si occupa ognuno è nel [passo 2](spring-boot.md#passo-2-dividere-i-compiti), perché ci sono tre oggetti per la stessa scheda nel [passo 11](spring-boot.md#passo-11-controllare-ciò-che-arriva).

**Le risposte di errore** scritte da noi hanno il formato `ProblemDetail` (`detail`, `status`, `title`). Quelle che Spring produce da solo, per esempio il `405` di un metodo che non esiste, hanno invece `timestamp`, `status`, `error` e `path`.

## 5. I controlli sui dati

Le regole più usate sono nella tabella del [passo 11](spring-boot.md#passo-11-controllare-ciò-che-arriva). Nel Catalogo ci sono due casi in più.

**Un oggetto dentro la richiesta** viene controllato solo se il suo campo ha `@Valid`. Se lo dimentichi il programma si compila, ma le regole al suo interno non valgono:

```java
record CatalogItemRequest(
        ...
        @Valid CoinDetails coin,
        @Valid MangaDetails manga) {
}
```

Qui `@NotNull` manca apposta: un manga non ha `coin`. Se il campo è `null`, `@Valid` non controlla niente.

**Una regola che riguarda più campi insieme** va nel service. "Una moneta deve avere `coin`" dipende da `category`, `coin` e `manga`, mentre un'annotazione guarda solo il campo su cui è scritta. Il metodo `checkDetails` di `CatalogItemService` lancia `InvalidCatalogItemException`, e `CatalogItemExceptionHandler` la trasforma in `400`:

    richiesta → @Valid: ogni campo → service: i campi tra loro → database
                  se no, 400            se no, 400

## 6. La configurazione

L'`application.yaml` del Catalogo:

```yaml
spring:
  application:
    name: catalog
  mongodb:
    uri: ${CATALOG_MONGODB_URI}
  data:
    web:
      pageable:
        max-page-size: 100
```

- `name`: il nome del servizio, che compare nei log.
- `uri`: l'indirizzo di MongoDB. `${CATALOG_MONGODB_URI}` lo prende da una variabile d'ambiente, perché cambia da un computer all'altro e contiene una password.
- `max-page-size`: quante schede al massimo in una pagina ([passo 22](spring-boot-parte-3.md#passo-22-diecimila-libri)).

`${CATALOG_MONGODB_URI}` è obbligatoria. Con i due punti si dà un valore predefinito, e la variabile diventa facoltativa: `${NOME:valore}`.

Per ogni proprietà esiste anche una variabile con lo stesso nome in maiuscolo, con `_` al posto dei punti e senza trattini. `SERVER_PORT=9090` cambia la porta, che di norma è 8080. Le variabili d'ambiente **vincono** su `application.yaml`.

Le impostazioni inventate da noi si leggono con una classe `@ConfigurationProperties`: come si fa è nel [passo 13](spring-boot.md#passo-13-cambiare-un-valore-senza-toccare-il-codice). Il Catalogo per ora non ne ha.

### Avviare il Catalogo sul Mac

Serve MongoDB acceso con l'utente `catalog` già creato ([guida Docker](docker.md#5-uso-quotidiano)). In `.env` dev'esserci la riga `CATALOG_MONGODB_URI`, copiata da `.env.example`.

Spring legge le variabili d'ambiente, ma **non** apre il file `.env`: quello lo legge da solo soltanto Docker Compose. Quindi prima si caricano le variabili nel terminale, poi si avvia. Dalla cartella `services/catalog`:

```bash
set -a; source ../../.env; set +a
./mvnw spring-boot:run
```

- `source` esegue le righe del file nel terminale: ogni `NOME=valore` diventa una variabile.
- Una variabile normale però resta nel terminale. `set -a` fa in modo che le variabili create da lì in poi passino anche ai programmi avviati; `set +a` torna al comportamento normale.
- Vale solo per quel terminale: se ne apri un altro, o se cambi `.env`, rilancia la prima riga.

È pronto quando compare `Started CatalogApplication`. Si ferma con `Ctrl + C`.

**Riavviarlo dopo una modifica.** Il programma legge il codice solo quando parte: finché non lo riavvii, risponde con quello vecchio.

1. Nel terminale dove è acceso premi `Ctrl + C`.
2. Nello stesso terminale rilancia `./mvnw spring-boot:run`. Le variabili ci sono ancora: `source` serve di nuovo solo in un terminale nuovo, o se hai cambiato `.env`.

Se risponde `Port 8080 was already in use`, la porta è occupata dal Catalogo o dal progetto `libri` in un altro terminale (premi lì `Ctrl + C`), oppure dal Catalogo in Docker (`docker compose stop catalog` dalla cartella del progetto).

### Il Catalogo sta bene?

La libreria **Actuator** aggiunge un indirizzo che lo dice, `http://localhost:8080/actuator/health`:

    {"groups":["liveness","readiness"],"status":"UP"}

Lo usano Docker e, più avanti, Kubernetes per capire se il servizio funziona ([passo 29](spring-boot-parte-3.md#passo-29-guardare-dentro-un-programma-acceso)).

## 7. I test

Come si scrivono è nel [passo 14](spring-boot.md#passo-14-farsi-controllare-dai-test). Quelli del Catalogo:

| File | Cosa prova | Cosa accende |
|---|---|---|
| `CatalogItemServiceTest` | Le regole del service, con un repository finto | Niente: millisecondi |
| `CatalogItemApiTest` | Le API, dalla richiesta al database | Tutto, con un MongoDB temporaneo |
| `ApiDocumentationTest` | Il [manuale delle API](openapi.md) | Tutto |
| `CatalogApplicationTests` | Che il servizio si avvii | Tutto |

Dalla cartella `services/catalog`, con Docker Desktop acceso:

```bash
./mvnw verify
./mvnw test -Dtest=CatalogItemServiceTest
```

Il primo li esegue tutti, ed è quello da lanciare prima di ogni pull request. Il secondo solo quelli di una classe, comodo mentre lavori: `CatalogItemServiceTest` non ha bisogno di Docker.

I test non devono dipendere l'uno dall'altro né dall'ordine: se condividono dati, vanno puliti prima di ogni test, in un metodo con `@BeforeEach`.

## 8. Leggere gli errori

Come si legge un errore lungo è spiegato nel [passo 15](spring-boot.md#il-metodo-in-tre-mosse). Nel Catalogo il package da cercare è `it.collezionisti`.

| Sintomo | Causa probabile |
|---|---|
| `The connection string is invalid` all'avvio | Manca la variabile con l'indirizzo di MongoDB, e Spring usa il testo `${CATALOG_MONGODB_URI}` così com'è: [carica `.env`](#avviare-il-catalogo-sul-mac) |
| La richiesta resta ferma 30 secondi, poi `500` e `MongoTimeoutException` | MongoDB è spento: `docker compose up -d --wait` |
| `Port 8080 was already in use` | La porta è occupata: [come liberarla](#avviare-il-catalogo-sul-mac) |
| `required a bean of type ... that could not be found` | Manca l'annotazione, o la classe è fuori dal package principale |
| `No property ... found for type ...` | Nome di campo sbagliato in un metodo del repository |
| `Ambiguous mapping` all'avvio | Due metodi rispondono allo stesso indirizzo |
| Risposta `404` su un indirizzo che esiste | Percorso o versione sbagliati, o classe senza `@RestController` |
| Risposta `415` | Manca l'intestazione `Content-Type: application/json` |
| Dati sbagliati accettati | Manca `@Valid`, nel controller o su un oggetto contenuto |

## 9. La mappa di Spring

Gli elementi principali, con il passo in cui sono spiegati: da 1 a 16 nella [prima guida](spring-boot.md), da 17 a 30 nella [terza parte](spring-boot-parte-3.md).

### Creare e collegare gli oggetti

| Elemento | A cosa serve | Passo |
|---|---|---|
| `@SpringBootApplication` | Punto di partenza | 4 |
| `@Service`, `@Repository`, `@Component` | Crea un bean da una classe nostra | 3, 18 |
| `@Configuration`, `@Bean` | Crea un bean da una classe non nostra | 17 |
| `@Primary`, `@Qualifier` | Sceglie tra più bean | 19 |
| `@Profile` | Crea il bean solo in certi ambienti | 18 |
| `ApplicationRunner` | Esegue qualcosa all'avvio | 18 |
| `@ConfigurationProperties`, `@ConfigurationPropertiesScan` | Legge la configurazione | 13 |
| `@ConditionalOn...` | Come decide l'autoconfigurazione | 29 |

### Web

| Elemento | A cosa serve | Passo |
|---|---|---|
| `@RestController`, `@RequestMapping` | Risponde alle richieste | 4, 8 |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping` | Quale richiesta | 4, 16, 20 |
| `@RequestBody`, `@PathVariable`, `@RequestParam` | Legge i dati della richiesta | 4, 10 |
| `@ResponseStatus`, `ResponseEntity` | Decide la risposta | 4, 12 |
| `@Valid`, `@NotNull`, `@NotBlank`, `@Positive`, `@PositiveOrZero`, `@Size` | Controlla i dati | 11 |
| `@NotEmpty` | La lista deve avere almeno un elemento | 23 |
| `@RestControllerAdvice`, `@ExceptionHandler`, `ProblemDetail` | Gestisce gli errori | 12 |
| `RestClient` | Chiama altri servizi | 26 |
| `@ParameterObject` | È di springdoc, non di Spring: nel manuale delle API mostra i parametri di `Pageable` uno per uno | [guida OpenAPI](openapi.md) |

### Dati

| Elemento | A cosa serve | Passo |
|---|---|---|
| `MongoRepository`, `findBy...` | Legge e scrive | 9, 10 |
| `@Document`, `@Id` | Descrive ciò che si salva | 9 |
| `@Version` | Impedisce di sovrascrivere modifiche altrui | 20 |
| `@CompoundIndex` | Impedisce i doppioni | 21 |
| `Pageable`, `Page`, `@PageableDefault` | Un pezzo alla volta | 22 |
| `@Transactional` | O tutto o niente | 23 |

### Lavori, eventi, sicurezza, controllo

| Elemento | A cosa serve | Passo |
|---|---|---|
| `ApplicationEventPublisher`, `@EventListener`, `@TransactionalEventListener` | Annunciare fatti | 24 |
| `@EnableScheduling`, `@Scheduled` | Lavori ripetuti | 25 |
| `SecurityFilterChain` | Chi può fare cosa | 27 |
| `Logger` | Scrivere cosa succede | 18 |
| Actuator | Stato di salute e misure | 29 |

### Test

| Elemento | A cosa serve | Passo |
|---|---|---|
| `@Test`, `@BeforeEach`, `mock` | Test senza Spring | 14 |
| `@SpringBootTest`, `@ServiceConnection`, `@AutoConfigureMockMvc` | Test di tutto, con un database vero | 14 |
| `@Autowired` | Chiede un bean, nei test | 14 |
| `@TestConfiguration`, `@Import` | Una configurazione per i test, e come usarla | [sezione 3](#3-i-file-del-catalogo) |
| `@WebMvcTest`, `@DataMongoTest`, `@RestClientTest` | Test di una parte | 28 |
| `@MockitoBean` | Un bean finto | 28 |
| `@WithMockUser` | Finge l'accesso | 27 |

### Altri che potresti incontrare

Non li abbiamo usati, ma nel codice di un'azienda si vedono. Basta riconoscerli:

| Elemento | Significato |
|---|---|
| `@Autowired` su un campo | Modo più vecchio di ricevere un bean. Meglio il costruttore |
| `@Value("${nome}")` | Legge una sola impostazione. Se sono di più, meglio `@ConfigurationProperties` |
| `@PostConstruct`, `@PreDestroy` | Eseguono un metodo dopo la creazione del bean, o prima dello spegnimento |
| `@Scope` | Cambia quanti oggetti crea Spring. Quasi sempre va bene uno solo |
| `@PatchMapping` | Modifica solo alcuni campi |
| `@RequestHeader` | Legge un'intestazione della richiesta |
| `@Query` | Scrive a mano una ricerca, quando il nome del metodo sarebbe troppo lungo |
| `MongoTemplate` | Operazioni su MongoDB che un repository non copre |
| `@CreatedDate`, `@LastModifiedDate` | Date riempite da sole. Vanno accese con `@EnableMongoAuditing` |
| `@Async` | Esegue il metodo in parallelo, senza far aspettare chi chiama. Va accesa con `@EnableAsync` |
| `@Cacheable` | Ricorda il risultato di un metodo. Va accesa con `@EnableCaching` |
| `@PreAuthorize` | Regola di sicurezza sopra un singolo metodo. Va accesa con `@EnableMethodSecurity` |
| `@Entity`, `JpaRepository` | Gli equivalenti di `@Document` e `MongoRepository` per i database SQL: molto comuni in azienda |
| `@Controller` | Come `@RestController`, ma per restituire pagine HTML |

### Ciò che impareremo nel progetto

Questi argomenti hanno senso solo con più servizi. Avranno la loro parte di guida quando ci arriveremo:

| Argomento | Fase |
|---|---|
| Login con Keycloak, JWT, gateway | 2 |
| Riprovare e isolare i guasti tra servizi | 3 |
| Messaggi con RabbitMQ, outbox, saga | 4 |
| Tracing e raccolta delle metriche | 5 |

Per approfondire: [documentazione di Spring Boot](https://docs.spring.io/spring-boot/) e [guide ufficiali](https://spring.io/guides).

## 10. Diario del progetto

### 28 dicembre 2026: nasce il servizio Catalogo

Issue 5, branch `5-catalog-project`. Versioni: Spring Boot 4.2.1, Java 25.

- Progetto generato con start.spring.io: comandi nella [guida Maven](maven.md#8-diario-del-progetto).
- In `TestcontainersConfiguration.java` l'immagine era `mongo:latest`. L'abbiamo cambiata in `mongo:8.0.40`, come in `compose.yaml`, così i test usano la stessa versione dell'ambiente locale.
- Per ora il servizio si avvia nei test ma non ha ancora nessuna API.

**Esercizio sui libri.** Prima di scrivere il Catalogo abbiamo fatto pratica con un progetto a parte, seguendo la [guida passo dopo passo](spring-boot.md): un limite alla lunghezza del titolo e il conteggio dei libri. L'errore trovato nella review: la lunghezza veniva misurata **prima** di togliere gli spazi, quindi un titolo valido poteva essere rifiutato. La regola va applicata allo stesso valore che si salva.

### 28 dicembre 2026: creare una scheda

Issue 7, branch `7-create-item`. È la prima API del Catalogo: `POST /api/v1/items`.

- **Obbligatori** nome, categoria e valore originale; l'anno è facoltativo, perché di molti pezzi non si conosce.
- **`BigDecimal` per l'importo**: i numeri con la virgola di tipo `double` sono approssimati, e per il denaro non va bene.
- **`Integer` per l'anno**: con `java.time.Year` il salvataggio falliva, perché MongoDB non conosce quel tipo.
- **Valuta come testo libero**: una moneta può valere in "euro" ma anche in "denario".
- **Errori spiegati** da `CatalogItemExceptionHandler`, sia per i dati sbagliati sia per il JSON illeggibile.
- **Connessione** tramite `CATALOG_MONGODB_URI`, con l'utente `catalog` ([guida Docker](docker.md#8-diario-del-progetto)).

I test: `CatalogItemServiceTest` controlla la regola degli spazi con un repository finto; `CatalogItemApiTest` manda richieste vere e controlla cosa arriva in un MongoDB temporaneo. Togliendo apposta `.strip()`, `@Valid` o la gestione degli errori, i test falliscono: quindi si accorgono di questi sbagli.

`TestcontainersConfiguration` è diventata `public`, perché la usa anche il package `item`.

### 28 dicembre 2026: leggere una scheda

Issue 11, branch `11-read-item`: `GET /api/v1/items/{id}`.

- **`200`** con la scheda, oppure **`404`** con l'id cercato nella spiegazione.
- **L'errore ha un nome suo**, `CatalogItemNotFoundException`: lo lancia il service, lo trasforma in risposta `CatalogItemExceptionHandler`. Prima di gestirlo, la risposta era `500`, come se il servizio fosse rotto.
- **Due errori fatti e corretti:** restituire direttamente l'`Optional` ([guida Java](java.md#9-optional)) e usare `@RequestParam` al posto di `@PathVariable` ([passo 10](spring-boot.md#da-dove-arriva-il-dato)).

I test nuovi sono due, uno per la scheda che esiste e uno per quella che non c'è. Rimettendo `@RequestParam` falliscono entrambi; togliendo la gestione dell'errore fallisce il secondo.

### 28 dicembre 2026: elencare le schede

Issue 13, branch `13-list-items`: `GET /api/v1/items`, con `page` e `size` facoltativi.

- **Pagine da 20 schede**, al massimo 100: il limite predefinito di Spring, 2000, è troppo alto per un elenco da mostrare. Si cambia in `application.yaml`, con `spring.data.web.pageable.max-page-size`.
- **Ordine per nome e poi per id**: due schede possono avere lo stesso nome, e senza un secondo criterio potrebbero scambiarsi di posto tra una pagina e l'altra.
- **Un'operazione per riga** nel controller: la prima versione, più corta, era difficile da leggere.
- **Errore fatto e corretto:** chiamare `findAll()` senza passare `pageable`, che restituisce sempre tutto ([passo 22](spring-boot-parte-3.md#passo-22-diecimila-libri)).

I test nuovi sono tre: pagine in ordine, elenco vuoto, limite. Togliendo l'ordine fallisce il primo, togliendo il limite fallisce il terzo.

**Schede doppie:** si può creare due volte la stessa scheda, ed è una scelta. Quando l'abbiamo decisa la scheda non aveva il paese né il volume, quindi una regola avrebbe bloccato anche schede valide, come i 2 euro del 2015 di Italia e Germania. Ora quei dati ci sono (issue 25) e una regola sarebbe possibile, ma per ora non serve. Se ne crei una per sbaglio, eliminala.

### 28 dicembre 2026: modificare una scheda

Issue 17, branch `17-update-item`: `PUT /api/v1/items/{id}`. Codice e test scritti da Claude, su richiesta.

- **`PUT` sostituisce tutta la scheda.** L'alternativa, `PATCH`, cambia solo i campi inviati, ma deve distinguere "campo non mandato" da "campo da svuotare". `PUT` è più semplice e riusa `CatalogItemRequest` con i suoi controlli.
- **`save` crea o sostituisce in base all'id:**

        save(id null)       -->  scheda nuova, l'id lo assegna MongoDB
        save(id presente)   -->  sostituisce la scheda con quell'id;
                                 se non c'è, la crea

- Per quell'ultimo caso il service chiama prima `findById(id)`, che lancia l'errore `404`. Senza, un `PUT` con un id inventato creerebbe una scheda.
- **`toItem`** è un metodo privato usato sia da `create` sia da `update`: la regola degli spazi nel nome sta in un punto solo.

I test nuovi sono tre: scheda sostituita, id sconosciuto, dati sbagliati. Togliendo il controllo dell'esistenza fallisce il secondo; salvando con un id nuovo fallisce il primo.

### 28 dicembre 2026: eliminare una scheda

Issue 19, branch `19-delete-item`: `DELETE /api/v1/items/{id}`. Il Catalogo ora ha tutte le operazioni di base, dette **CRUD**: *Create, Read, Update, Delete*.

| Operazione | Richiesta | Risposta |
|---|---|---|
| Creare | `POST /api/v1/items` | `201` |
| Leggere | `GET /api/v1/items/{id}`, `GET /api/v1/items` | `200` |
| Modificare | `PUT /api/v1/items/{id}` | `200` |
| Eliminare | `DELETE /api/v1/items/{id}` | `204` |

- **`204 No Content`** invece di `200`: dice a chi chiama di non aspettarsi dati. Un metodo `void` senza `@ResponseStatus` risponderebbe `200`.
- **Prima si controlla che la scheda esista:** `deleteById` con un id inventato non fa niente e non segnala nulla. Senza controllo risponderemmo "eliminata" per una scheda mai esistita.

I test nuovi sono due. Togliendo il controllo fallisce `keepsOtherItemsWhenDeletingAnUnknownOne`; togliendo `deleteById` fallisce `deletesAnItem`.

Da decidere nella fase 3: cosa succede se si elimina una scheda che qualcuno ha nella propria collezione.

### 28 dicembre 2026: cercare per nome

Issue 23, branch `23-search-items`: `GET /api/v1/items/search?name=...`.

- **Cerca MongoDB, non Java.** La prima versione leggeva tutte le schede e le filtrava con un ciclo `for`: con diecimila schede ne avrebbe scartate quasi tutte. Ora basta il nome del metodo nel repository ([passo 10](spring-boot.md#la-ricerca)).
- **Un metodo e un indirizzo suoi**, `/search`, invece di un filtro facoltativo su `/items`. Il filtro è altrettanto valido, ma due metodi che fanno una cosa sola sono più facili da leggere.
- **Errori fatti e corretti:** `findByName` cerca il nome esattamente uguale, per cercarne una parte serve `Containing`; `/{name}` accanto a `/{id}` rompe la lettura per id ([passo 10](spring-boot.md#da-dove-arriva-il-dato)).

I test nuovi sono quattro: parte del nome, nessun risultato, pagine, `name` mancante.

### 28 dicembre 2026: i dati di monete e manga

Issue 25, branch `25-category-details`. Una moneta ha `coin` con il paese, un manga ha `manga` con volume ed editore.

- **Gruppi e non "figli":** confronto nella [decisione 002](../decisions/002-campi-specifici-per-categoria.md), concetto spiegato in [Java](java.md#è-un-oppure-ha-un).
- **Il volume accetta lo zero:** esistono manga con il volume 0, quindi `@PositiveOrZero` e non `@Positive`.
- **Schede già salvate:** si leggono ancora, con `coin` e `manga` a `null`. MongoDB non obbliga i documenti ad avere tutti gli stessi campi.
- **Errori fatti e corretti:** mancava `@Valid` sui gruppi, e un paese vuoto veniva accettato. Nella regola c'era `!validCoin || !validManga`: una scheda non è mai moneta e manga insieme, quindi una delle due parti è sempre vera e ogni scheda veniva rifiutata. Serve `&&`: errore solo se non è **né** una moneta valida **né** un manga valido.

I test sono 28, sette più di prima. Togliendo `@Valid`, il controllo in `update` o il divieto del gruppo in più, almeno uno fallisce.
