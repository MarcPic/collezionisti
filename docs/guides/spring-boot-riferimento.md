# Spring Boot: guida di riferimento

Da consultare quando serve, non da leggere tutta di seguito. **Se non conosci Spring parti da [Spring Boot, passo dopo passo](spring-boot.md).**

L'esempio è una piccola API di **libri**, più completa di quella della guida passo passo.

Indice:

1. [L'idea generale](#1-lidea-generale)
2. [Il Java che serve](#2-il-java-che-serve)
3. [HTTP, REST e JSON](#3-http-rest-e-json)
4. [Il cuore di Spring: bean e iniezione delle dipendenze](#4-il-cuore-di-spring-bean-e-iniezione-delle-dipendenze)
5. [I file generati, uno per uno](#5-i-file-generati-uno-per-uno)
6. [Il viaggio di una richiesta](#6-il-viaggio-di-una-richiesta)
7. [Esempio completo: un'API di libri](#7-esempio-completo-unapi-di-libri)
8. [La configurazione](#8-la-configurazione)
9. [I test](#9-i-test)
10. [Leggere gli errori](#10-leggere-gli-errori)
11. [Tabella delle annotazioni](#11-tabella-delle-annotazioni)
12. [Verifica se hai capito](#12-verifica-se-hai-capito)
13. [Diario del progetto](#13-diario-del-progetto)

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

## 2. Il Java che serve

È un riassunto: la spiegazione completa è nella [guida Java](java.md).

### Package

Una cartella che raggruppa classi collegate. `it.collezionisti.catalog` corrisponde a `it/collezionisti/catalog`. `import` permette di usare classi di altri package.

### Classi, campi e costruttori

```java
class Greeter {

    private final String greeting;

    Greeter(String greeting) {
        this.greeting = greeting;
    }

    String greet(String name) {
        return greeting + ", " + name;
    }
}
```

- `greeting` è un **campo**: un dato che l'oggetto conserva.
- `Greeter(String greeting)` è il **costruttore**: viene eseguito quando scrivi `new Greeter("Ciao")`.
- `private` significa visibile solo nella classe; `final` che non cambia più dopo la costruzione.
- Senza `public` o `private`, classe e metodi sono visibili solo nello stesso package. È una buona scelta predefinita: mostra solo ciò che serve.

### Record

Una classe che contiene solo dati e non cambia dopo la creazione:

```java
record Point(int x, int y) {
}
```

Java genera da solo costruttore, metodi di lettura e confronto. I valori si leggono con `point.x()`, non con `getX()`.

### Interfacce

Un elenco di operazioni, senza dire come sono realizzate. Chi la usa sa **cosa** può chiedere e non si preoccupa del **come**.

### Generics

`List<Book>` si legge "lista di libri". Il tipo tra `< >` dice al compilatore cosa c'è dentro, così gli errori emergono prima di eseguire il programma.

### Optional

`Optional<Book>` è una scatola che può contenere un libro oppure essere vuota. Obbliga a gestire il caso "non trovato":

```java
repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
```

Se c'è il libro lo restituisce, altrimenti lancia l'errore. `() -> ...` è una **lambda**: una piccola funzione, eseguita solo se serve.

### Eccezioni

Un'eccezione interrompe il lavoro e segnala un problema. `throw` la lancia; risale da un metodo all'altro finché qualcuno la gestisce.

### Annotazioni

Le parole con `@`, come `@Service`. Sono **etichette**: da sole non fanno nulla, ma Spring le legge e si comporta di conseguenza. È come scrivere "fragile" su un pacco: la scritta non lo protegge, ma il corriere sa come trattarlo.

## 3. HTTP, REST e JSON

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

## 4. Il cuore di Spring: bean e iniezione delle dipendenze

È il concetto più importante della guida.

Un controller ha bisogno di un service, che ha bisogno di un repository. Senza Spring dovresti costruire tutto a mano, nell'ordine giusto:

```java
BookRepository repository = new MongoBookRepository(connection);
BookService service = new BookService(repository);
BookController controller = new BookController(service);
```

Con decine di classi diventa ingestibile. Con Spring ogni classe **dichiara cosa le serve** nel costruttore:

```java
@Service
class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }
}
```

All'avvio Spring:

1. cerca le classi con etichette come `@Service` e `@RestController`;
2. guarda cosa chiedono i costruttori;
3. le crea nell'ordine giusto, passando a ognuna ciò che le serve.

Il vocabolario:

- **Bean**: un oggetto creato e conservato da Spring. Di norma ne esiste uno solo per tipo, usato da tutti.
- **Contesto** (application context): il contenitore di tutti i bean.
- **Iniezione delle dipendenze**: ricevere dall'esterno ciò che serve, invece di costruirlo con `new`.

Paragone: un cuoco non coltiva i pomodori. Dichiara gli ingredienti, e la cucina glieli fa trovare pronti.

**Il vantaggio concreto** si vede nei test: puoi passare a `BookService` un repository finto e provare le regole senza database.

**Cosa non deve essere un bean:** i dati. `Book` è un record normale e si crea con `new`, perché ne esistono tanti e diversi.

**Attenzione:** un bean è condiviso da tutte le richieste contemporanee. Non salvarci dati di un singolo utente: finirebbero mescolati. Nei campi solo dipendenze `final`.

## 5. I file generati, uno per uno

Sono quelli in `services/catalog`. Per `pom.xml` e `mvnw` vedi la [guida Maven](maven.md).

### `CatalogApplication.java`

```java
@SpringBootApplication
public class CatalogApplication {

    public static void main(String[] args) {
        SpringApplication.run(CatalogApplication.class, args);
    }
}
```

`main` è il punto da cui parte ogni programma Java. `SpringApplication.run` avvia Spring, crea i bean e accende il server.

`@SpringBootApplication` attiva l'autoconfigurazione e la ricerca dei bean **nel suo package e in quelli sotto**. Una classe fuori da `it.collezionisti.catalog` non verrebbe trovata.

### `application.yaml`

La configurazione. In YAML i livelli si indicano con i rientri, fatti con spazi e mai con tabulazioni:

```yaml
spring:
  application:
    name: catalog
```

Equivale alla proprietà `spring.application.name=catalog`.

### `CatalogApplicationTests.java`

Contiene un test vuoto, `contextLoads`. Sembra inutile, ma avvia l'intera applicazione: se manca un bean o la configurazione è sbagliata, fallisce.

### `TestcontainersConfiguration.java`

Avvia un MongoDB temporaneo in Docker per i test. `@Bean` indica un metodo che costruisce un bean, utile quando la classe non è nostra. `@ServiceConnection` dice a Spring Boot di collegarsi a quel container, senza scrivere indirizzi a mano.

### `TestCatalogApplication.java`

Un avvio alternativo per provare il servizio con il MongoDB temporaneo: `./mvnw spring-boot:test-run`. I dati spariscono alla chiusura.

## 6. Il viaggio di una richiesta

    Postman
       | POST /api/v1/books   { "title": "...", "year": 1980 }
       v
    Server web (Tomcat)       riceve la richiesta
       v
    Spring MVC                trova il metodo giusto, JSON -> CreateBookRequest, controlla i dati
       v
    BookController            HTTP: cosa è arrivato, cosa rispondo
       v
    BookService               regole dell'applicazione
       v
    BookRepository            lettura e scrittura
       v
    MongoDB

La risposta fa il percorso inverso. Ogni livello conosce **solo quello subito sotto**:

| Livello | Si occupa di | Non deve |
|---|---|---|
| Controller | HTTP: percorsi, codici, conversioni | Contenere regole |
| Service | Regole | Sapere che esiste HTTP |
| Repository | Dati | Contenere regole |

Così, se cambia il database, il controller non se ne accorge. E sai sempre dove cercare un errore.

## 7. Esempio completo: un'API di libri

Tutti i file stanno nel package `it.esempio.library.book`: sono raggruppati per **funzionalità**, non in cartelle `controllers`, `services`, `repositories`. Per capire i libri apri una cartella sola.

    it/esempio/library/
        LibraryApplication.java
        LibraryProperties.java
        book/
            Book.java                  il documento salvato
            BookRepository.java        l'accesso ai dati
            CreateBookRequest.java     ciò che riceviamo
            BookResponse.java          ciò che rispondiamo
            BookService.java           le regole
            BookController.java        le API
            BookNotFoundException.java un errore nostro
            BookExceptionHandler.java  da errore Java a risposta HTTP

Nei riquadri mancano le righe `package` e `import`: in VS Code `import` si aggiunge da solo mentre scrivi, oppure con `Shift + Option + O`.

### 7.1 Il documento

```java
@Document("books")
record Book(@Id String id, String title, Integer year) {
}
```

- `@Document("books")`: si salva nella collection `books`. Senza nome, Spring ne ricaverebbe uno dalla classe.
- `@Id`: il campo identificatore. Se è `null` al salvataggio, lo genera MongoDB.
- `Integer` e non `int` per `year`, perché `Integer` può essere `null`, cioè sconosciuto. Un `int` varrebbe 0, che sembra un anno vero.

### 7.2 Il repository

```java
interface BookRepository extends MongoRepository<Book, String> {

    List<Book> findByYear(Integer year);
}
```

È un'interfaccia e **non scriviamo l'implementazione**: la crea Spring Data all'avvio. `MongoRepository<Book, String>` si legge "archivio di `Book` con identificatore `String`" e offre già:

| Metodo | Cosa fa |
|---|---|
| `save(book)` | Crea o sostituisce |
| `findById(id)` | Cerca per identificatore, restituisce un `Optional` |
| `findAll()` | Restituisce tutto: rischioso se i dati sono tanti |
| `deleteById(id)` | Elimina |
| `count()` | Conta |

`findByYear` è un **metodo derivato**: Spring Data legge il nome e costruisce la ricerca. Se sbagli il nome del campo, l'applicazione non parte.

### 7.3 Ciò che entra e ciò che esce

```java
record CreateBookRequest(@NotBlank String title, @Positive Integer year) {
}
```

```java
record BookResponse(String id, String title, Integer year) {

    static BookResponse from(Book book) {
        return new BookResponse(book.id(), book.title(), book.year());
    }
}
```

Oggetti così si chiamano **DTO** (Data Transfer Object): servono solo a trasportare dati. Perché non usare `Book` ovunque?

- In ingresso, un utente potrebbe inviare campi che non deve decidere, come `id`.
- In uscita, un campo interno aggiunto domani a `Book` finirebbe pubblico senza accorgersene.
- Puoi cambiare il database senza rompere chi usa l'API.

Le regole di validazione più usate:

| Annotazione | Regola |
|---|---|
| `@NotNull` | Deve esserci |
| `@NotBlank` | Testo presente e non fatto solo di spazi |
| `@Size(max = 100)` | Lunghezza massima |
| `@Positive` | Maggiore di zero |
| `@PositiveOrZero` | Zero o maggiore |
| `@Min(1)`, `@Max(10)` | Limiti numerici |
| `@Valid` | Controlla anche l'oggetto contenuto |

`@Positive` da sola **accetta `null`**: controlla il valore solo se c'è. Per questo l'anno è facoltativo. Per renderlo obbligatorio servirebbe anche `@NotNull`.

**Un oggetto dentro la richiesta** viene controllato solo se il suo campo ha `@Valid`. Se lo dimentichi il programma si compila, ma le regole al suo interno non valgono. Nel Catalogo:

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

**Scrivi sempre `message`.** Senza, chi chiama riceve un testo generico come `must not be blank`, che non dice quale campo è sbagliato.

### 7.4 Il service

```java
@Service
class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }

    Book create(CreateBookRequest request) {
        Book book = new Book(null, request.title().strip(), request.year());
        return repository.save(book);
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }
}
```

- `create` applica una regola, cioè toglie gli spazi attorno al titolo, e salva. Passa `null` come `id` perché lo genera MongoDB.
- `save` restituisce il libro **con l'id assegnato**: va usato quello, non l'oggetto di partenza.
- `findById` trasforma "non trovato" in un errore con un nome chiaro.
- Non compare nulla di HTTP: niente codici 404 qui.

### 7.5 Il controller

```java
@RestController
@RequestMapping("/api/v1/books")
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<BookResponse> create(@Valid @RequestBody CreateBookRequest request) {
        Book book = service.create(request);
        URI location = URI.create("/api/v1/books/" + book.id());
        return ResponseEntity.created(location).body(BookResponse.from(book));
    }

    @GetMapping("/{id}")
    BookResponse findById(@PathVariable String id) {
        return BookResponse.from(service.findById(id));
    }
}
```

- `@RestController`: risponde a richieste HTTP, e ciò che i metodi restituiscono diventa JSON.
- `@RequestMapping`: inizio comune dei percorsi.
- `@PostMapping`, `@GetMapping("/{id}")`: metodo HTTP e resto del percorso.
- `@RequestBody`: trasforma il JSON in `CreateBookRequest`.
- `@Valid`: controlla le regole. **Senza, `@NotBlank` non ha effetto.** Se i dati sono sbagliati, il metodo non viene nemmeno eseguito.
- `@PathVariable`: prende `42` da `/api/v1/books/42`.
- `ResponseEntity` serve per decidere codice e intestazioni. `created` risponde `201` e aggiunge `Location`, l'indirizzo del nuovo libro. Quando basta un `200`, si restituisce direttamente l'oggetto.

### 7.6 Gli errori

```java
class BookNotFoundException extends RuntimeException {

    BookNotFoundException(String id) {
        super("Book not found: " + id);
    }
}
```

```java
@RestControllerAdvice
class BookExceptionHandler {

    @ExceptionHandler
    ProblemDetail handle(BookNotFoundException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, exception.getMessage());
    }
}
```

`@RestControllerAdvice` intercetta gli errori dei controller, ed `@ExceptionHandler` dice quale gestisce, in base al parametro. È l'unico punto che traduce "libro non trovato" in `404`.

`ProblemDetail` è il formato standard degli errori (RFC 9457). Con `spring.mvc.problemdetails.enabled: true` anche gli errori di Spring lo usano.

### 7.7 Provarlo

Risposte reali dell'esempio. In `curl`, `-i` mostra anche le intestazioni, `-H` ne aggiunge una e `-d` indica il corpo, che rende la richiesta un `POST`.

```bash
curl -i http://localhost:8080/api/v1/books \
  -H 'Content-Type: application/json' \
  -d '{"title":"Il nome della rosa","year":1980}'
```

    HTTP/1.1 201
    Location: /api/v1/books/6b321e036c4a87f7ed995bec
    Content-Type: application/json

    {"id":"6b321e036c4a87f7ed995bec","title":"Il nome della rosa","year":1980}

| Richiesta | Risposta |
|---|---|
| Senza titolo | `{"detail":"Invalid request content.","status":400,"title":"Bad Request"}` |
| `GET` di un libro che non esiste | `{"detail":"Book not found: 42","status":404,"title":"Not Found"}` |
| `DELETE`, che non abbiamo scritto | `{"detail":"Method 'DELETE' is not supported.","status":405,"title":"Method Not Allowed"}` |

Nel primo caso la risposta non dice **quale** campo è sbagliato: è il comportamento predefinito, migliorabile in `@RestControllerAdvice`.

In MongoDB il documento contiene anche `_class`, aggiunto da Spring Data per ricordare la classe Java:

```json
{ "_id": "6b321e036c4a87f7ed995bec", "title": "Il nome della rosa", "year": 1980, "_class": "it.esempio.library.book.Book" }
```

## 8. La configurazione

```yaml
spring:
  application:
    name: library
  mongodb:
    uri: ${MONGODB_URI}
  mvc:
    problemdetails:
      enabled: true

library:
  max-loan-days: ${MAX_LOAN_DAYS:30}
```

- `${MONGODB_URI}`: obbligatoria, viene da una variabile d'ambiente.
- `${MAX_LOAN_DAYS:30}`: facoltativa, dopo i due punti c'è il valore predefinito.

Il codice non cambia tra il tuo Mac e un server: cambiano solo le variabili.

Per ogni proprietà esiste anche una variabile con lo stesso nome in maiuscolo, con `_` al posto dei punti e senza trattini. `SERVER_PORT=9090` cambia la porta, che di norma è 8080. Le variabili d'ambiente **vincono** su `application.yaml`.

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

Se risponde `Port 8080 was already in use`, il Catalogo è ancora acceso in un altro terminale: trovalo e premi lì `Ctrl + C`.

### Impostazioni nostre

Le impostazioni nostre si leggono con una classe dedicata:

```java
@Validated
@ConfigurationProperties("library")
public record LibraryProperties(@Positive int maxLoanDays) {
}
```

`library.max-loan-days` diventa `maxLoanDays`. `@Validated` controlla i valori all'avvio, e `@ConfigurationPropertiesScan` sulla classe principale fa trovare queste classi a Spring:

```java
@SpringBootApplication
@ConfigurationPropertiesScan
public class LibraryApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibraryApplication.class, args);
    }
}
```

Per usarle basta chiedere `LibraryProperties` nel costruttore, come qualsiasi altro bean.

**Actuator** aggiunge `http://localhost:8080/actuator/health`, che risponde se il servizio sta bene:

    {"groups":["liveness","readiness"],"status":"UP"}

## 9. I test

| Tipo | Cosa avvia | Velocità | Per cosa |
|---|---|---|---|
| Unitario | Solo la classe | Millisecondi | Regole e casi particolari |
| Di integrazione | Tutto, con un MongoDB vero | Secondi | Verificare che i pezzi lavorino insieme |

Ogni test ha tre parti: **preparo, eseguo, controllo**. Il nome descrive il comportamento atteso.

### Unitario

```java
class BookServiceTest {

    private final BookRepository repository = mock(BookRepository.class);
    private final BookService service = new BookService(repository);

    @Test
    void removesSpacesAroundTheTitle() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));

        Book book = service.create(new CreateBookRequest("  Il nome della rosa ", 1980));

        assertThat(book.title()).isEqualTo("Il nome della rosa");
    }

    @Test
    void failsWhenTheBookDoesNotExist() {
        when(repository.findById("42")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById("42"))
                .isInstanceOf(BookNotFoundException.class);
    }
}
```

- Non c'è Spring: `BookService` si crea con `new`. È possibile perché riceve tutto dal costruttore.
- `mock(...)` crea un repository finto e `when(...)` decide cosa risponde.
- `assertThat` controlla il risultato, `assertThatThrownBy` controlla che venga lanciato un errore.

Il repository finto va bene per provare le regole. Per sapere se i dati vengono davvero salvati serve il test di integrazione.

### Di integrazione

```java
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class BookApiTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private BookRepository repository;

    @Test
    void savesABook() {
        assertThat(mvc.post().uri("/api/v1/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        { "title": "Il nome della rosa", "year": 1980 }
                        """))
                .hasStatus(HttpStatus.CREATED)
                .bodyJson().extractingPath("$.title").isEqualTo("Il nome della rosa");

        assertThat(repository.findByYear(1980)).hasSize(1);
    }

    @Test
    void rejectsABookWithoutTitle() {
        assertThat(mvc.post().uri("/api/v1/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{ \"year\": 1980 }"))
                .hasStatus(HttpStatus.BAD_REQUEST);
    }

    @Test
    void returns404ForAnUnknownBook() {
        assertThat(mvc.get().uri("/api/v1/books/42"))
                .hasStatus(HttpStatus.NOT_FOUND);
    }
}
```

- `@SpringBootTest` avvia tutta l'applicazione.
- `@Import(TestcontainersConfiguration.class)` le dà il MongoDB temporaneo.
- `MockMvcTester` invia richieste ai controller senza passare dalla rete.
- `@Autowired` chiede un bean a Spring. Nel codice dell'applicazione usiamo il costruttore; nei test è accettato.
- `"""` apre e chiude un testo su più righe.

I test non devono dipendere l'uno dall'altro né dall'ordine. Se condividono dati, vanno puliti prima di ogni test, in un metodo con `@BeforeEach`.

## 10. Leggere gli errori

Quando un'eccezione non è gestita, Java stampa lo **stack trace**: l'elenco dei metodi attraversati. È lungo, ma si legge così:

1. cerca l'**ultimo** `Caused by:`, che di solito è la causa vera;
2. cerca la prima riga che contiene il **tuo** package, `it.collezionisti`: è il punto del tuo codice coinvolto.

A volte Spring Boot spiega il problema in modo chiaro. Con `MAX_LOAN_DAYS=-5`:

    APPLICATION FAILED TO START

    Property: library.maxLoanDays
    Value: "-5"
    Reason: deve essere superiore a 0

Errori frequenti:

| Sintomo | Causa probabile |
|---|---|
| `The connection string is invalid` all'avvio | Manca la variabile con l'indirizzo di MongoDB: Spring usa il testo `${MONGODB_URI}` così com'è. Per il Catalogo: [caricare `.env`](#avviare-il-catalogo-sul-mac) |
| `required a bean of type ... that could not be found` | Manca l'annotazione, o la classe è fuori dal package principale |
| `No property ... found for type ...` | Nome di campo sbagliato in un metodo derivato del repository |
| `Port 8080 was already in use` | Un'altra applicazione, o un avvio precedente, usa la porta |
| Risposta `404` su un indirizzo che esiste | Percorso o versione sbagliati, o classe senza `@RestController` |
| Risposta `415` | Manca l'intestazione `Content-Type: application/json` |
| Dati sbagliati accettati | Manca `@Valid` nel controller |

## 11. Tabella delle annotazioni

| Annotazione | Dove | Significato |
|---|---|---|
| `@SpringBootApplication` | Classe principale | Avvia autoconfigurazione e ricerca dei bean |
| `@RestController` | Classe | Risponde a richieste HTTP con JSON |
| `@RequestMapping` | Classe | Inizio comune dei percorsi |
| `@GetMapping`, `@PostMapping`, `@PutMapping`, `@DeleteMapping` | Metodo | Quale richiesta gestisce |
| `@RequestBody` | Parametro | Il corpo della richiesta |
| `@PathVariable` | Parametro | Un pezzo del percorso |
| `@RequestParam` | Parametro | Un valore dopo `?`, come `?year=1980` |
| `@Valid` | Parametro | Applica le regole di validazione |
| `@RestControllerAdvice` | Classe | Gestisce gli errori dei controller |
| `@ExceptionHandler` | Metodo | Gestisce un tipo di errore |
| `@Service` | Classe | Bean con le regole dell'applicazione |
| `@Component` | Classe | Bean generico |
| `@Configuration` | Classe | Contiene metodi `@Bean` |
| `@Bean` | Metodo | Costruisce un bean |
| `@ConfigurationProperties` | Classe | Legge un gruppo di impostazioni |
| `@Document` | Classe | Documento MongoDB |
| `@Id` | Campo | Identificatore |
| `@Test` | Metodo | Un test |
| `@SpringBootTest` | Classe di test | Avvia tutta l'applicazione |

## 12. Verifica se hai capito

Rispondi prima di aprire le soluzioni.

1. Perché `BookController` non scrive `new BookService(...)`?
2. Dove metteresti la regola "non si possono salvare due libri con lo stesso titolo e anno"?
3. Cosa succede se tolgo `@Valid`?
4. Perché esistono sia `Book` sia `BookResponse`?
5. Chi scrive il codice di `BookRepository`?

<details>
<summary>Soluzioni</summary>

1. Lo riceve da Spring nel costruttore. Così non deve sapere come si costruisce, e nei test si può sostituire.
2. Nel service, perché è una regola dell'applicazione. Con richieste contemporanee serve anche un indice unico in MongoDB: due richieste potrebbero controllare nello stesso istante e salvare entrambe.
3. Le regole come `@NotBlank` non vengono controllate e un libro senza titolo arriva al service.
4. `Book` è la forma salvata nel database, `BookResponse` quella mostrata fuori. Separandoli si può cambiare l'uno senza rompere l'altro.
5. Spring Data, all'avvio, partendo dall'interfaccia.

</details>

Per approfondire: [documentazione di Spring Boot](https://docs.spring.io/spring-boot/) e [guide ufficiali](https://spring.io/guides).

## 13. Diario del progetto

### 28 dicembre 2026: nasce il servizio Catalogo

Issue 5, branch `5-catalog-project`. Versioni: Spring Boot 4.2.1, Java 25.

- Progetto generato con start.spring.io: comandi nella [guida Maven](maven.md#8-diario-del-progetto).
- In `TestcontainersConfiguration.java` l'immagine era `mongo:latest`. L'abbiamo cambiata in `mongo:8.0.40`, come in `compose.yaml`, così i test usano la stessa versione dell'ambiente locale.
- Per ora il servizio si avvia nei test ma non ha ancora nessuna API.

**Esercizio sui libri.** Prima di scrivere il Catalogo abbiamo fatto pratica con un progetto a parte, seguendo la [guida passo dopo passo](spring-boot.md): un limite alla lunghezza del titolo e il conteggio dei libri. L'errore trovato nella review: la lunghezza veniva misurata **prima** di togliere gli spazi, quindi un titolo valido poteva essere rifiutato. La regola va applicata allo stesso valore che si salva.

L'esempio dei libri di questa guida è stato compilato ed eseguito con le stesse versioni. Non fa parte del progetto.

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
