# Spring Boot, passo dopo passo: terza parte

Continua [Spring Boot, passo dopo passo](spring-boot.md), dal passo 17. Parti da qui solo quando i passi da 1 a 16 ti sono chiari: il progetto `libri` è già al punto giusto.

Il metodo è lo stesso: un problema, lo strumento che lo risolve, una prova.

| Passo | Problema | Strumento |
|---|---|---|
| [17](#passo-17-dare-a-spring-un-oggetto-non-nostro) | Serve l'ora, ma nei test deve essere fissa | `@Configuration`, `@Bean` |
| [18](#passo-18-comportarsi-diversamente-in-sviluppo) | Libri di esempio solo sul mio Mac | Profili, avvio, log |
| [19](#passo-19-due-classi-per-lo-stesso-ruolo) | Due classi vanno bene: quale sceglie Spring? | `@Component`, `@Primary`, `@Qualifier` |
| [20](#passo-20-due-persone-modificano-lo-stesso-libro) | Una modifica cancella quella di un altro | `@PutMapping`, `@Version` |
| [21](#passo-21-niente-doppioni) | Lo stesso libro inserito due volte | Indice unico |
| [22](#passo-22-diecimila-libri) | L'elenco è troppo lungo | `Pageable` |
| [23](#passo-23-o-tutto-o-niente) | Un'importazione si ferma a metà | `@Transactional` |
| [24](#passo-24-avvisare-senza-conoscere-chi-ascolta) | Il service deve conoscere tutti | Eventi |
| [25](#passo-25-fare-qualcosa-ogni-minuto) | Un lavoro che si ripete da solo | `@Scheduled` |
| [26](#passo-26-chiamare-un-altro-servizio) | I dati li ha un altro servizio | `RestClient` |
| [27](#passo-27-chi-può-fare-cosa) | Chiunque può cancellare tutto | Spring Security |
| [28](#passo-28-test-più-mirati) | I test completi sono lenti | Test di una sola parte |
| [29](#passo-29-guardare-dentro-un-programma-acceso) | Sta bene? E chi l'ha configurato? | Actuator, autoconfigurazione |
| [30](#passo-30-verifica-finale) | Ho capito davvero? | Domande |

La [mappa di tutti gli elementi](spring-boot-riferimento.md#9-la-mappa-di-spring), con il passo in cui sono spiegati, è nella guida di riferimento.

**Se ti sembra tanto:** i passi 17, 18, 20, 22, 23 e 27 sono i più importanti per il nostro progetto. Gli altri puoi leggerli e tornarci quando servono.

**Dove vanno i file nuovi.** Quelli che riguardano i libri nel package `book`, le configurazioni generali accanto a `LibriApplication`:

    src/main/java/it/esempio/libri/
        LibriApplication.java
        TimeConfiguration.java          passo 17
        TransactionConfiguration.java   passo 23
        SchedulingConfiguration.java    passo 25
        SecurityConfiguration.java      passo 27
        book/                           tutto ciò che parla di libri
        rating/                         passo 26: i voti, chiesti a un altro servizio
    src/main/resources/
        application.yaml
        application-dev.yaml            passo 18

Nei riquadri del testo mancano `package` e `import`; i **File completi** li hanno. Quando un file esisteva già, accanto al nome c'è scritto cosa cambia. Se VS Code propone più classi con lo stesso nome, scegli queste:

| Classe | Package |
|---|---|
| `Clock` | `java.time` |
| `Logger`, `LoggerFactory` | `org.slf4j` |
| `Version` | `org.springframework.data.annotation` |
| `Page`, `Pageable` | `org.springframework.data.domain` |
| `Transactional` | `org.springframework.transaction.annotation` |
| `Customizer` | `org.springframework.security.config` |

## Preparazione

Le transazioni del passo 23 richiedono un MongoDB avviato come **replica set**, come quello dei collezionisti: un gruppo di MongoDB che tengono gli stessi dati, qui formato da uno solo ([perché serve](docker.md#3-il-replica-set-di-mongodb)). Ricreiamo ora quello di prova. **Cancella i libri di prova salvati finora.**

```bash
docker rm -f libri-mongo
docker run -d --name libri-mongo -p 127.0.0.1:27018:27017 mongo:8.0.40 --replSet rs0
```

`rm -f` elimina il container anche se è acceso. `--replSet rs0` è un'opzione di MongoDB: "fai parte del gruppo `rs0`".

Aspetta qualche secondo che MongoDB si avvii, poi:

```bash
docker exec libri-mongo mongosh --quiet --eval 'rs.initiate({_id: "rs0", members: [{_id: 0, host: "localhost:27017"}]})'
```

`rs.initiate` crea il gruppo e indica chi ne fa parte. La risposta deve contenere `ok: 1`. Se invece compare un errore di connessione, MongoDB non era ancora pronto: ripeti il comando.

In `application.yaml` cambia l'indirizzo, aggiungendo la parte finale, che significa "collegati proprio a questo, senza cercare gli altri del gruppo":

```yaml
    uri: ${MONGODB_URI:mongodb://localhost:27018/libri?directConnection=true}
```

**Per svuotare i libri**, quando un passo lo chiede:

```bash
docker exec libri-mongo mongosh --quiet libri --eval 'db.books.deleteMany({})'
```

## Passo 17: dare a Spring un oggetto non nostro

**Il problema.** Vogliamo ricordare quando un libro è stato aggiunto. Basterebbe scrivere `Instant.now()` nel service. Ma come si prova in un test, se l'ora cambia ogni volta?

**L'idea.** Il service non guarda l'orologio da solo: **lo riceve**, come riceve il repository. Nel programma gli diamo un orologio vero, nei test uno fermo.

Java ha già la classe adatta, `Clock`. Ma non possiamo scriverci sopra `@Service`: non è nostra. Per questi casi c'è un altro modo di creare un bean:

```java
@Configuration
class TimeConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
```

- `@Configuration`: questa classe contiene istruzioni per creare bean.
- `@Bean`: esegui questo metodo **una volta** e conserva ciò che restituisce. Da adesso chi chiede un `Clock` riceve questo.

| La classe è... | Si usa |
|---|---|
| Nostra | `@Service`, `@Component`... sopra la classe |
| Di una libreria | Un metodo `@Bean` in una classe `@Configuration` |

Nel service si aggiunge `Clock clock` al costruttore e si usa `clock.instant()`. Nel test:

```java
Clock.fixed(NOW, ZoneOffset.UTC)
```

è un orologio fermo a un istante scelto da noi.

### Un bean è uno solo, per tutti

Spring crea **un** `BookService`, usato da tutte le richieste, anche contemporanee. Questo modo si chiama **singleton**. La conseguenza è una regola importante:

```java
@Service
class BookService {
    private String lastTitle; // SBAGLIATO
```

Se Anna e Luca aggiungono un libro nello stesso momento, `lastTitle` è condiviso, e Anna può ritrovarsi il titolo di Luca. **Nei campi di un bean metti solo ciò che non cambia**: altri bean e configurazione. I dati della richiesta restano nei parametri e nelle variabili dei metodi.

<details>
<summary>File completi</summary>

`TimeConfiguration.java`

```java
package it.esempio.libri;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
class TimeConfiguration {

    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
```

`book/Book.java` — cambia: il campo `addedAt`

```java
package it.esempio.libri.book;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("books")
record Book(@Id String id, String title, Integer year, Instant addedAt) {
}
```

`book/BookResponse.java` — cambia: il campo `addedAt`

```java
package it.esempio.libri.book;

import java.time.Instant;

record BookResponse(String id, String title, Integer year, Instant addedAt) {

    static BookResponse from(Book book) {
        return new BookResponse(book.id(), book.title(), book.year(), book.addedAt());
    }
}
```

`book/BookService.java` — cambia: `clock` nel costruttore e in `add` (`delete` è del passo 16)

```java
package it.esempio.libri.book;

import java.time.Clock;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private final BookRepository repository;
    private final BookProperties properties;
    private final Clock clock;

    BookService(BookRepository repository, BookProperties properties, Clock clock) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
    }

    Book add(AddBookRequest request) {
        String cleanTitle = request.title().strip();
        if (cleanTitle.length() > properties.maxTitleLength()) {
            throw new InvalidBookException(
                    "Il titolo può avere al massimo " + properties.maxTitleLength() + " caratteri");
        }
        return repository.save(new Book(null, cleanTitle, request.year(), clock.instant()));
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    List<Book> search(String text) {
        return repository.findByTitleContainingIgnoreCase(text);
    }

    void delete(String id) {
        Book book = findById(id);
        repository.delete(book);
    }

    long count() {
        return repository.count();
    }
}
```

`book/BookServiceTest.java` — cambia: `Clock.fixed` nel costruttore e il test sull'ora

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    private final BookRepository repository = mock(BookRepository.class);
    private final BookService service = new BookService(
            repository, new BookProperties(10), Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void repositoryReturnsWhatItReceives() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void removesSpacesAroundTheTitle() {
        Book book = service.add(new AddBookRequest("  Dune ", 1965));

        assertThat(book.title()).isEqualTo("Dune");
    }

    @Test
    void doesNotCountSpacesAroundTheTitle() {
        Book book = service.add(new AddBookRequest("  1234567890  ", null));

        assertThat(book.title()).isEqualTo("1234567890");
    }

    @Test
    void rejectsATitleThatIsTooLong() {
        AddBookRequest request = new AddBookRequest("12345678901", null);

        assertThatThrownBy(() -> service.add(request))
                .isInstanceOf(InvalidBookException.class);
    }

    @Test
    void remembersWhenTheBookWasAdded() {
        Book book = service.add(new AddBookRequest("Dune", 1965));

        assertThat(book.addedAt()).isEqualTo(NOW);
    }
}
```

`book/BookApiTest.java` — cambia: `null` per il campo nuovo, e i due test del passo 16

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookApiTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0.40");

    @Autowired
    private MockMvcTester http;

    @Autowired
    private BookRepository repository;

    @BeforeEach
    void startWithoutBooks() {
        repository.deleteAll();
    }

    @Test
    void savesABook() {
        assertThat(http.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"Dune\", \"year\": 1965}"))
                .hasStatus(201);

        assertThat(repository.findAll())
                .extracting(Book::title)
                .containsExactly("Dune");
    }

    @Test
    void rejectsABookWithoutTitle() {
        assertThat(http.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"year\": 1965}"))
                .hasStatus(400);

        assertThat(repository.count()).isZero();
    }

    @Test
    void answers404ForAnUnknownBook() {
        assertThat(http.get().uri("/books/does-not-exist")).hasStatus(404);
    }

    @Test
    void deletesABook() {
        Book book = repository.save(new Book(null, "Dune", 1965, null));

        assertThat(http.delete().uri("/books/" + book.id())).hasStatus(204);

        assertThat(repository.count()).isZero();
    }

    @Test
    void answers404WhenDeletingAnUnknownBook() {
        assertThat(http.delete().uri("/books/does-not-exist")).hasStatus(404);
    }
}
```

</details>

In `BookApiTest` cambia solo il punto in cui si crea un `Book`: c'è un `null` in più, per il nuovo campo.

**Prova:** aggiungi un libro. Nella risposta compare `"addedAt":"2026-12-28T09:58:26.909948Z"`. La `Z` finale indica l'ora universale (UTC): si salva sempre quella, e la si converte nell'ora locale solo quando la si mostra.

## Passo 18: comportarsi diversamente in sviluppo

**Il problema.** Quando sviluppi è comodo avere già qualche libro. In produzione sarebbe un disastro trovarsi dati finti.

**L'idea.** I **profili**: nomi che accendono pezzi di programma o di configurazione. Noi creiamo il profilo `dev`.

```java
@Component
@Profile("dev")
class SampleBooks implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleBooks.class);

    private final BookService service;

    SampleBooks(BookService service) {
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        if (service.count() > 0) {
            log.info("Ci sono già dei libri: non aggiungo esempi");
            return;
        }
        service.add(new AddBookRequest("Dune", 1965));
        service.add(new AddBookRequest("Emma", 1815));
        log.info("Aggiunti i libri di esempio");
    }
}
```

- `@Component`: bean generico, per le classi che non sono né service, né repository, né controller.
- `@Profile("dev")`: crealo **solo** se il profilo `dev` è attivo. Altrimenti è come se la classe non esistesse.
- `ApplicationRunner`: il metodo `run` viene eseguito una volta, appena il programma è pronto.

### I log

`System.out.println` va bene per giocare. Un programma vero usa un **logger**, che aggiunge data e classe e permette di scegliere **quanto** scrivere:

| Livello | Per cosa |
|---|---|
| `error` | Qualcosa è fallito e va guardato |
| `warn` | Strano, ma si va avanti |
| `info` | Fatti normali importanti |
| `debug` | Dettagli per chi sviluppa, di norma nascosti |

```java
log.debug("Salvato il libro {} con id {}", book.title(), book.id());
```

Ogni `{}` viene sostituito da un valore, in ordine. **Mai scrivere nei log password, token o dati personali.**

Anche la configurazione può dipendere dal profilo. Il file `application-dev.yaml` viene letto solo con `dev` attivo, e si aggiunge a quello normale:

```yaml
logging:
  level:
    it.esempio.libri: debug
```

<details>
<summary>File completi</summary>

`book/SampleBooks.java`

```java
package it.esempio.libri.book;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("dev")
class SampleBooks implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleBooks.class);

    private final BookService service;

    SampleBooks(BookService service) {
        this.service = service;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        if (service.count() > 0) {
            log.info("Ci sono già dei libri: non aggiungo esempi");
            return;
        }
        service.add(new AddBookRequest("Dune", 1965));
        service.add(new AddBookRequest("Emma", 1815));
        log.info("Aggiunti i libri di esempio");
    }
}
```

`book/BookService.java` — cambia: il `log`, usato in `add`

```java
package it.esempio.libri.book;

import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final BookRepository repository;
    private final BookProperties properties;
    private final Clock clock;

    BookService(BookRepository repository, BookProperties properties, Clock clock) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
    }

    Book add(AddBookRequest request) {
        String cleanTitle = request.title().strip();
        if (cleanTitle.length() > properties.maxTitleLength()) {
            throw new InvalidBookException(
                    "Il titolo può avere al massimo " + properties.maxTitleLength() + " caratteri");
        }
        Book book = repository.save(new Book(null, cleanTitle, request.year(), clock.instant()));
        log.debug("Salvato il libro {} con id {}", book.title(), book.id());
        return book;
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    List<Book> search(String text) {
        return repository.findByTitleContainingIgnoreCase(text);
    }

    void delete(String id) {
        Book book = findById(id);
        repository.delete(book);
    }

    long count() {
        return repository.count();
    }
}
```

</details>

**Prova:** svuota i libri, poi avvia con il profilo:

```bash
SPRING_PROFILES_ACTIVE=dev ./mvnw spring-boot:run
```

    INFO  ... The following 1 profile is active: "dev"
    DEBUG ... Salvato il libro Dune con id 6b3232c2b7059f509752f421
    DEBUG ... Salvato il libro Emma con id 6b3232c2b7059f509752f422
    INFO  ... Aggiunti i libri di esempio

Senza `SPRING_PROFILES_ACTIVE=dev` quelle righe non ci sono, e nemmeno i libri.

## Passo 19: due classi per lo stesso ruolo

**Il problema.** Quando arriva un libro vogliamo avvisare qualcuno, via email e in bacheca. Definiamo il ruolo con un'interfaccia:

```java
interface BookNotifier {

    void bookAdded(Book book);
}
```

E due classi che lo svolgono. Le email qui sono finte, scriviamo solo un log:

```java
@Component
class EmailNotifier implements BookNotifier {

    private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);

    @Override
    public void bookAdded(Book book) {
        log.info("Email simulata: è arrivato {}", book.title());
    }
}
```

`NoticeBoardNotifier` è uguale, con un altro messaggio.

Ora il service chiede un `BookNotifier` nel costruttore. **Quale riceve?** Provaci: Spring non parte.

    Parameter 3 of constructor in it.esempio.libri.book.BookService required a single bean, but 2 were found:
        - emailNotifier
        - noticeBoardNotifier

Non tira a indovinare. Bisogna dirglielo, e ci sono tre modi:

| Voglio... | Scrivo |
|---|---|
| Una preferita, salvo eccezioni | `@Primary` sopra quella classe |
| Una precisa, in questo punto | `@Qualifier("emailNotifier")` prima del parametro |
| **Tutte** | `List<BookNotifier>` come parametro |

Il nome tra virgolette è quello del bean: la classe con l'iniziale minuscola.

A noi servono tutte:

```java
notifiers.forEach(notifier -> notifier.bookAdded(book));
```

Il vantaggio: per aggiungere un avviso via SMS basterà scrivere una nuova classe. Il service non si tocca.

<details>
<summary>File completi</summary>

`book/BookNotifier.java`

```java
package it.esempio.libri.book;

interface BookNotifier {

    void bookAdded(Book book);
}
```

`book/EmailNotifier.java`

```java
package it.esempio.libri.book;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class EmailNotifier implements BookNotifier {

    private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);

    @Override
    public void bookAdded(Book book) {
        log.info("Email simulata: è arrivato {}", book.title());
    }
}
```

`book/NoticeBoardNotifier.java`

```java
package it.esempio.libri.book;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
class NoticeBoardNotifier implements BookNotifier {

    private static final Logger log = LoggerFactory.getLogger(NoticeBoardNotifier.class);

    @Override
    public void bookAdded(Book book) {
        log.info("Bacheca: nuovo libro {}", book.title());
    }
}
```

`book/BookService.java` — cambia: `notifiers` nel costruttore e in `add`

```java
package it.esempio.libri.book;

import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final BookRepository repository;
    private final BookProperties properties;
    private final Clock clock;
    private final List<BookNotifier> notifiers;

    BookService(
            BookRepository repository,
            BookProperties properties,
            Clock clock,
            List<BookNotifier> notifiers) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.notifiers = notifiers;
    }

    Book add(AddBookRequest request) {
        String cleanTitle = request.title().strip();
        if (cleanTitle.length() > properties.maxTitleLength()) {
            throw new InvalidBookException(
                    "Il titolo può avere al massimo " + properties.maxTitleLength() + " caratteri");
        }
        Book book = repository.save(new Book(null, cleanTitle, request.year(), clock.instant()));
        log.debug("Salvato il libro {} con id {}", book.title(), book.id());
        notifiers.forEach(notifier -> notifier.bookAdded(book));
        return book;
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    List<Book> search(String text) {
        return repository.findByTitleContainingIgnoreCase(text);
    }

    void delete(String id) {
        Book book = findById(id);
        repository.delete(book);
    }

    long count() {
        return repository.count();
    }
}
```

`book/BookServiceTest.java` — cambia: `List.of()` nel costruttore: nessuno da avvisare

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    private final BookRepository repository = mock(BookRepository.class);
    private final BookService service = new BookService(
            repository, new BookProperties(10), Clock.fixed(NOW, ZoneOffset.UTC), List.of());

    @BeforeEach
    void repositoryReturnsWhatItReceives() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void removesSpacesAroundTheTitle() {
        Book book = service.add(new AddBookRequest("  Dune ", 1965));

        assertThat(book.title()).isEqualTo("Dune");
    }

    @Test
    void doesNotCountSpacesAroundTheTitle() {
        Book book = service.add(new AddBookRequest("  1234567890  ", null));

        assertThat(book.title()).isEqualTo("1234567890");
    }

    @Test
    void rejectsATitleThatIsTooLong() {
        AddBookRequest request = new AddBookRequest("12345678901", null);

        assertThatThrownBy(() -> service.add(request))
                .isInstanceOf(InvalidBookException.class);
    }

    @Test
    void remembersWhenTheBookWasAdded() {
        Book book = service.add(new AddBookRequest("Dune", 1965));

        assertThat(book.addedAt()).isEqualTo(NOW);
    }
}
```

</details>

**Prova:** aggiungi un libro e guarda i log.

    EmailNotifier       : Email simulata: è arrivato Dune
    NoticeBoardNotifier : Bacheca: nuovo libro Dune

## Passo 20: due persone modificano lo stesso libro

**Il problema.** Anna e Luca aprono lo stesso libro. Anna corregge il titolo e salva. Luca, che ha ancora davanti la versione vecchia, cambia l'anno e salva. **La correzione di Anna è sparita**, e nessuno se n'è accorto.

    Anna                      Database                    Luca
    legge "Dun", 1965   <--   "Dun", 1965         -->     legge "Dun", 1965
    salva "Dune", 1965  -->   "Dune", 1965
                              "Dun", 1966         <--     salva "Dun", 1966

**L'idea.** Ogni libro ha un numero di versione che aumenta a ogni modifica. Chi modifica dice da quale versione è partito. Se nel frattempo è cambiata, la modifica viene rifiutata. Si chiama **blocco ottimistico**.

```java
@Document("books")
record Book(@Id String id, String title, Integer year, Instant addedAt, @Version Long version) {
}
```

`@Version`: il numero lo gestisce Spring Data. A ogni salvataggio controlla che sia ancora quello nel database, e lo aumenta.

Nell'esempio Anna e Luca partono dalla versione 0. Anna salva e la versione diventa 1; Luca salva dicendo ancora 0, e viene fermato.

Per modificare si usa `PUT`, che sostituisce i dati di un libro esistente:

```java
@PutMapping("/{id}")
BookResponse update(@PathVariable String id, @Valid @RequestBody UpdateBookRequest request) {
    return BookResponse.from(service.update(id, request));
}
```

```java
Book update(String id, UpdateBookRequest request) {
    Book current = findById(id);
    String title = validTitle(request.title());
    return repository.save(new Book(
            current.id(), title, request.year(), current.addedAt(), request.version()));
}
```

Nota `current.addedAt()`: la data di inserimento la prendiamo dal database, non da chi fa la richiesta.

Se la versione non corrisponde, Spring Data lancia `OptimisticLockingFailureException`. La trasformiamo in `409`, cioè "in conflitto con la situazione attuale":

```java
@ExceptionHandler
ProblemDetail changedByOthers(OptimisticLockingFailureException error) {
    return ProblemDetail.forStatusAndDetail(
            HttpStatus.CONFLICT, "Il libro è stato modificato da qualcun altro: rileggilo e riprova");
}
```

Un'altra novità: il controllo del titolo serve sia ad `add` sia a `update`. Invece di copiarlo l'abbiamo messo in un metodo privato, `validTitle`.

<details>
<summary>File completi</summary>

`book/Book.java`

```java
package it.esempio.libri.book;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("books")
record Book(@Id String id, String title, Integer year, Instant addedAt, @Version Long version) {
}
```

`book/UpdateBookRequest.java`

```java
package it.esempio.libri.book;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

record UpdateBookRequest(
        @NotBlank(message = "Il titolo è obbligatorio") String title,
        @Positive(message = "L'anno deve essere maggiore di zero") Integer year,
        @NotNull(message = "La versione è obbligatoria") Long version) {
}
```

`book/BookResponse.java` — cambia: il campo `version`

```java
package it.esempio.libri.book;

import java.time.Instant;

record BookResponse(String id, String title, Integer year, Instant addedAt, Long version) {

    static BookResponse from(Book book) {
        return new BookResponse(
                book.id(), book.title(), book.year(), book.addedAt(), book.version());
    }
}
```

`book/BookService.java` — cambia: nuovi `update` e `validTitle`

```java
package it.esempio.libri.book;

import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final BookRepository repository;
    private final BookProperties properties;
    private final Clock clock;
    private final List<BookNotifier> notifiers;

    BookService(
            BookRepository repository,
            BookProperties properties,
            Clock clock,
            List<BookNotifier> notifiers) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.notifiers = notifiers;
    }

    Book add(AddBookRequest request) {
        String title = validTitle(request.title());
        Book book = repository.save(new Book(null, title, request.year(), clock.instant(), null));
        log.debug("Salvato il libro {} con id {}", book.title(), book.id());
        notifiers.forEach(notifier -> notifier.bookAdded(book));
        return book;
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    List<Book> search(String text) {
        return repository.findByTitleContainingIgnoreCase(text);
    }

    Book update(String id, UpdateBookRequest request) {
        Book current = findById(id);
        String title = validTitle(request.title());
        return repository.save(new Book(
                current.id(), title, request.year(), current.addedAt(), request.version()));
    }

    void delete(String id) {
        Book book = findById(id);
        repository.delete(book);
    }

    long count() {
        return repository.count();
    }

    private String validTitle(String title) {
        String cleanTitle = title.strip();
        if (cleanTitle.length() > properties.maxTitleLength()) {
            throw new InvalidBookException(
                    "Il titolo può avere al massimo " + properties.maxTitleLength() + " caratteri");
        }
        return cleanTitle;
    }
}
```

`book/BookController.java` — cambia: nuovo `update`

```java
package it.esempio.libri.book;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books")
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BookResponse add(@Valid @RequestBody AddBookRequest request) {
        return BookResponse.from(service.add(request));
    }

    @GetMapping
    List<BookResponse> search(@RequestParam(defaultValue = "") String title) {
        return service.search(title).stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    BookResponse findById(@PathVariable String id) {
        return BookResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    BookResponse update(@PathVariable String id, @Valid @RequestBody UpdateBookRequest request) {
        return BookResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String id) {
        service.delete(id);
    }

    @GetMapping("/count")
    long count() {
        return service.count();
    }
}
```

`book/BookExceptionHandler.java` — cambia: nuovo `changedByOthers`

```java
package it.esempio.libri.book;

import java.util.stream.Collectors;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class BookExceptionHandler {

    @ExceptionHandler
    ProblemDetail notFound(BookNotFoundException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }

    @ExceptionHandler
    ProblemDetail invalidBook(InvalidBookException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler
    ProblemDetail changedByOthers(OptimisticLockingFailureException error) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Il libro è stato modificato da qualcun altro: rileggilo e riprova");
    }

    @ExceptionHandler
    ProblemDetail invalidRequest(MethodArgumentNotValidException error) {
        String messages = error.getFieldErrors().stream()
                .map(fieldError -> fieldError.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(". "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, messages);
    }
}
```

`book/BookApiTest.java` — cambia: nuovo `rejectsAnUpdateBasedOnAnOldVersion`

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookApiTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0.40");

    @Autowired
    private MockMvcTester http;

    @Autowired
    private BookRepository repository;

    @BeforeEach
    void startWithoutBooks() {
        repository.deleteAll();
    }

    @Test
    void savesABook() {
        assertThat(http.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"Dune\", \"year\": 1965}"))
                .hasStatus(201);

        assertThat(repository.findAll())
                .extracting(Book::title)
                .containsExactly("Dune");
    }

    @Test
    void rejectsABookWithoutTitle() {
        assertThat(http.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"year\": 1965}"))
                .hasStatus(400);

        assertThat(repository.count()).isZero();
    }

    @Test
    void answers404ForAnUnknownBook() {
        assertThat(http.get().uri("/books/does-not-exist")).hasStatus(404);
    }

    @Test
    void deletesABook() {
        Book book = repository.save(new Book(null, "Dune", 1965, null, null));

        assertThat(http.delete().uri("/books/" + book.id())).hasStatus(204);

        assertThat(repository.count()).isZero();
    }

    @Test
    void answers404WhenDeletingAnUnknownBook() {
        assertThat(http.delete().uri("/books/does-not-exist")).hasStatus(404);
    }

    @Test
    void rejectsAnUpdateBasedOnAnOldVersion() {
        Book book = repository.save(new Book(null, "Dune", 1965, null, null));
        String update = "{\"title\": \"Dune 2\", \"version\": " + book.version() + "}";

        assertThat(http.put().uri("/books/" + book.id())
                .contentType(MediaType.APPLICATION_JSON).content(update)).hasStatus(200);
        assertThat(http.put().uri("/books/" + book.id())
                .contentType(MediaType.APPLICATION_JSON).content(update)).hasStatus(409);
    }
}
```

</details>

**Prova:** svuota i libri, aggiungine uno e leggi il suo `id` e `"version":0`. Poi lancia **due volte** lo stesso comando:

```bash
curl -i -X PUT http://localhost:8080/books/ID-DEL-LIBRO \
  -H 'Content-Type: application/json' \
  -d '{"title": "Dune", "year": 1965, "version": 0}'
```

La prima volta risponde `200` e la versione diventa 1. La seconda:

    {"detail":"Il libro è stato modificato da qualcun altro: rileggilo e riprova","status":409,"title":"Conflict"}

## Passo 21: niente doppioni

**Il problema.** Possiamo aggiungere Dune cento volte.

La prima idea è controllare nel service: "esiste già? Se no, salva". Ma se due richieste arrivano **nello stesso istante**, entrambe controllano, entrambe non trovano nulla ed entrambe salvano.

**L'idea.** L'unico che vede tutto è il database: la regola la fa rispettare lui, con un **indice unico**.

```java
@Document("books")
@CompoundIndex(name = "unique_title_year", def = "{'title': 1, 'year': 1}", unique = true)
record Book(
```

Significa: non possono esistere due libri con lo stesso titolo **e** lo stesso anno. Un indice serve anche a cercare in fretta, come quello in fondo a un libro.

Gli indici non vengono creati da soli. In `application.yaml`:

```yaml
spring:
  data:
    mongodb:
      auto-index-creation: true
```

In un'azienda, con database grandi, spesso si creano a parte: costruire un indice su milioni di documenti può richiedere molto tempo.

Se il libro c'è già arriva `DuplicateKeyException`, che diventa anch'essa un `409`.

**Una conseguenza sui test.** Ora il programma contatta MongoDB già all'avvio. Elimina `LibriApplicationTests`, il test vuoto generato all'inizio: non ha un database e fallirebbe. `BookApiTest` avvia già tutta l'applicazione, quindi non perdiamo nulla.

<details>
<summary>File completi</summary>

`book/Book.java` — cambia: l'etichetta `@CompoundIndex`

```java
package it.esempio.libri.book;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Version;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("books")
@CompoundIndex(name = "unique_title_year", def = "{'title': 1, 'year': 1}", unique = true)
record Book(@Id String id, String title, Integer year, Instant addedAt, @Version Long version) {
}
```

`book/BookExceptionHandler.java` — cambia: nuovo `duplicate`

```java
package it.esempio.libri.book;

import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class BookExceptionHandler {

    @ExceptionHandler
    ProblemDetail notFound(BookNotFoundException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }

    @ExceptionHandler
    ProblemDetail invalidBook(InvalidBookException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler
    ProblemDetail duplicate(DuplicateKeyException error) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Esiste già un libro con lo stesso titolo e anno");
    }

    @ExceptionHandler
    ProblemDetail changedByOthers(OptimisticLockingFailureException error) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Il libro è stato modificato da qualcun altro: rileggilo e riprova");
    }

    @ExceptionHandler
    ProblemDetail invalidRequest(MethodArgumentNotValidException error) {
        String messages = error.getFieldErrors().stream()
                .map(fieldError -> fieldError.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(". "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, messages);
    }
}
```

`application.yaml`

```yaml
spring:
  application:
    name: libri
  mongodb:
    uri: ${MONGODB_URI:mongodb://localhost:27018/libri?directConnection=true}
  data:
    mongodb:
      auto-index-creation: true

books:
  max-title-length: ${MAX_TITLE_LENGTH:50}
```

</details>

**Prova:** svuota i libri **prima di avviare**. Se ci fossero già doppioni, l'indice non si potrebbe creare. Poi aggiungi due volte lo stesso libro:

    {"detail":"Esiste già un libro con lo stesso titolo e anno","status":409,"title":"Conflict"}

## Passo 22: diecimila libri

**Il problema.** `GET /books` restituisce tutto. Con diecimila libri è lento per il database, per la rete e per chi legge.

**L'idea.** Un pezzo alla volta: le **pagine**. Chi guarda un elenco vede poche righe per volta: inutile leggerne e spedirne diecimila.

**Chi decide quale pagina?** Chi fa la richiesta, scrivendolo nell'indirizzo. Ogni richiesta riceve **una pagina sola**, e la successiva si chiede solo se serve:

    Utente                       Frontend                        Servizio
    apre l'elenco        -->     GET /books?page=0&size=20  -->  libri 1-20
    preme "Avanti"       -->     GET /books?page=1&size=20  -->  libri 21-40
    trova il libro       -->     nessun'altra richiesta

- `page` è il numero della pagina e parte da 0; `size` è quanti libri contiene.
- Senza `page` e `size` si riceve la prima pagina, con la grandezza predefinita.
- La risposta contiene anche `totalPages`: così il frontend sa quante pagine esistono e quando nascondere "Avanti".
- Una pagina oltre l'ultima non è un errore: l'elenco è vuoto.

Il servizio non ricorda a che pagina eri: ogni richiesta dice tutto ciò che serve. Per questo può rispondere anche un'altra copia del servizio, o lo stesso dopo un riavvio.

Nel repository cambia una riga:

```java
Page<Book> findByTitleContainingIgnoreCase(String text, Pageable pageable);
```

- `Pageable` è la domanda: quale pagina, quanto grande, in che ordine.
- `Page` è la risposta: i libri di quella pagina, più il totale.

Anche `findAll` esiste in due versioni, con lo stesso nome ma parametri diversi:

| Chiamata | Restituisce |
|---|---|
| `repository.findAll()` | `List<Book>`: **tutti** i libri |
| `repository.findAll(pageable)` | `Page<Book>`: solo la pagina chiesta, più il totale |

**Il `Pageable` è obbligatorio?** No, vale lo stesso anche per i metodi scritti da noi: Spring accetta entrambe le forme.

| Metodo | Va bene quando |
|---|---|
| `List<Book> findByYear(int year)` | I risultati sono pochi per natura |
| `Page<Book> findByYear(int year, Pageable pageable)` | I risultati possono crescere senza limite |

Una ricerca sembra dare pochi risultati, ma chi cerca "a" li trova quasi tutti: per questo anche le ricerche sono divise in pagine.

**Errore comune:** ricevere un `Pageable` e poi chiamare `findAll()` senza passarlo. Il codice si compila, ma la domanda viene ignorata e si leggono sempre tutti i libri.

Nel controller basta chiedere un `Pageable`, e Spring lo costruisce leggendo l'indirizzo:

```java
@GetMapping
PagedModel<BookResponse> search(
        @RequestParam(defaultValue = "") String title,
        @PageableDefault(size = 20, sort = {"title", "id"}) Pageable pageable) {
    return new PagedModel<>(service.search(title, pageable).map(BookResponse::from));
}
```

L'ultima riga fa tre cose insieme. Scritta un'operazione alla volta è uguale, e più facile da leggere:

```java
Page<Book> books = service.search(title, pageable);
Page<BookResponse> responses = books.map(book -> BookResponse.from(book));
return new PagedModel<>(responses);
```

1. Chiede la pagina al service.
2. Trasforma ogni libro in risposta. `map` vuol dire "fai la stessa cosa su ogni elemento":

        books       [ libro A,     libro B   ]
                         |            |
                      from(A)      from(B)
                         |            |
        responses   [ risposta A,  risposta B ]

   `book -> BookResponse.from(book)` si legge "prendi un libro, chiamalo `book`, trasformalo con `from`". `BookResponse::from` è la forma breve della stessa cosa.
3. Dà al JSON una forma stabile, con i libri in `content` e i totali in `page`.

`@PageableDefault` dice cosa usare se chi chiama non specifica nulla. Se la scrivi, indica anche `size`: senza, vale 10 e non i 20 che Spring usa quando l'etichetta non c'è.

**Perché serve un ordine?** Senza, MongoDB non garantisce in che ordine arrivano i libri: tra una pagina e l'altra uno potrebbe comparire due volte e un altro mai. E due libri possono avere lo stesso titolo e anni diversi: per questo c'è un secondo criterio, che non si ripete mai, l'id.

**Abbassa il limite.** Spring accetta pagine fino a 2000 elementi, troppi per un elenco da mostrare:

```yaml
spring:
  data:
    web:
      pageable:
        max-page-size: 100
```

<details>
<summary>File completi</summary>

`book/BookRepository.java` — cambia: `search` ora lavora a pagine

```java
package it.esempio.libri.book;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

interface BookRepository extends MongoRepository<Book, String> {

    Page<Book> findByTitleContainingIgnoreCase(String text, Pageable pageable);
}
```

`book/BookService.java` — cambia: `search`

```java
package it.esempio.libri.book;

import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final BookRepository repository;
    private final BookProperties properties;
    private final Clock clock;
    private final List<BookNotifier> notifiers;

    BookService(
            BookRepository repository,
            BookProperties properties,
            Clock clock,
            List<BookNotifier> notifiers) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.notifiers = notifiers;
    }

    Book add(AddBookRequest request) {
        String title = validTitle(request.title());
        Book book = repository.save(new Book(null, title, request.year(), clock.instant(), null));
        log.debug("Salvato il libro {} con id {}", book.title(), book.id());
        notifiers.forEach(notifier -> notifier.bookAdded(book));
        return book;
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    Page<Book> search(String text, Pageable pageable) {
        return repository.findByTitleContainingIgnoreCase(text, pageable);
    }

    Book update(String id, UpdateBookRequest request) {
        Book current = findById(id);
        String title = validTitle(request.title());
        return repository.save(new Book(
                current.id(), title, request.year(), current.addedAt(), request.version()));
    }

    void delete(String id) {
        Book book = findById(id);
        repository.delete(book);
    }

    long count() {
        return repository.count();
    }

    private String validTitle(String title) {
        String cleanTitle = title.strip();
        if (cleanTitle.length() > properties.maxTitleLength()) {
            throw new InvalidBookException(
                    "Il titolo può avere al massimo " + properties.maxTitleLength() + " caratteri");
        }
        return cleanTitle;
    }
}
```

`book/BookController.java` — cambia: `search`

```java
package it.esempio.libri.book;

import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books")
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BookResponse add(@Valid @RequestBody AddBookRequest request) {
        return BookResponse.from(service.add(request));
    }

    @GetMapping
    PagedModel<BookResponse> search(
            @RequestParam(defaultValue = "") String title,
            @PageableDefault(size = 20, sort = {"title", "id"}) Pageable pageable) {
        return new PagedModel<>(service.search(title, pageable).map(BookResponse::from));
    }

    @GetMapping("/{id}")
    BookResponse findById(@PathVariable String id) {
        return BookResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    BookResponse update(@PathVariable String id, @Valid @RequestBody UpdateBookRequest request) {
        return BookResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String id) {
        service.delete(id);
    }

    @GetMapping("/count")
    long count() {
        return service.count();
    }
}
```

`application.yaml`

```yaml
spring:
  application:
    name: libri
  mongodb:
    uri: ${MONGODB_URI:mongodb://localhost:27018/libri?directConnection=true}
  data:
    mongodb:
      auto-index-creation: true
    web:
      pageable:
        max-page-size: 100

books:
  max-title-length: ${MAX_TITLE_LENGTH:50}
```

</details>

**Prova**, dopo aver aggiunto tre libri:

```bash
curl 'http://localhost:8080/books?page=0&size=2'
curl 'http://localhost:8080/books?sort=year,desc'
```

    {"content":[ ...due libri... ],"page":{"size":2,"number":0,"totalElements":3,"totalPages":2}}

La prima pagina è la **0**.

## Passo 23: o tutto o niente

**Il problema.** Aggiungiamo `POST /books/import`, che salva una lista di libri. Proviamo con Dune, Emma e di nuovo Dune. Il terzo è un doppione e viene rifiutato, ma i primi due **sono già salvati**:

    importazione: 409
    libri salvati: 2

Chi ha fatto la richiesta ha ricevuto un errore, eppure metà del lavoro è rimasta. Se riprova, fallisce subito perché Dune c'è già.

I libri arrivano in un oggetto nuovo, `ImportBooksRequest`. `List<@Valid AddBookRequest>` significa "controlla anche ogni libro della lista":

```java
record ImportBooksRequest(@NotEmpty(message = "Serve almeno un libro") List<@Valid AddBookRequest> books) {
}
```

**L'idea.** Una **transazione**: più operazioni che valgono come una sola. O riescono tutte, o si annullano tutte.

```java
@Transactional
List<Book> addAll(List<AddBookRequest> requests) {
    return requests.stream()
            .map(this::add)
            .toList();
}
```

Basta `@Transactional`. Se il metodo finisce bene, le modifiche diventano definitive (**commit**). Se esce un'eccezione, si annullano (**rollback**).

Con MongoDB bisogna anche creare il bean che le gestisce:

```java
@Configuration
class TransactionConfiguration {

    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory databaseFactory) {
        return new MongoTransactionManager(databaseFactory);
    }
}
```

Ora, con gli stessi tre libri:

    importazione: 409
    libri salvati: 0

**Anche i test hanno bisogno di un replica set.** In `BookApiTest` il MongoDB temporaneo si crea così:

```java
static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0.40").withReplicaSet();
```

### Come fa un'etichetta a fare tutto questo?

`@Transactional` da sola non fa nulla, come tutte le etichette. All'avvio Spring la vede e **mette un oggetto davanti** al tuo service, chiamato **proxy**. Chi ha chiesto un `BookService` riceve in realtà il proxy:

    Controller --> proxy --> BookService
                    |
                    apre la transazione
                    chiama il tuo metodo
                    conferma, oppure annulla

È come un portiere: chi entra passa da lui. Lo stesso trucco è usato da `@Async`, `@Cacheable` e `@PreAuthorize`.

Da qui nascono due trappole famose:

1. **Chiamarsi da soli.** Se un metodo di `BookService` ne chiama un altro **della stessa classe**, non passa dal portiere, e l'etichetta del secondo viene ignorata. Qui non è un problema: `addAll` ha già aperto la transazione prima di chiamare `add`.
2. **Quali errori annullano.** Di norma solo le `RuntimeException`. Le nostre lo sono tutte.

E un limite: la transazione riguarda **un solo database**. Tra due servizi diversi non funziona. È il problema degli scambi nella fase 4, e lì useremo una **saga**.

<details>
<summary>File completi</summary>

`TransactionConfiguration.java`

```java
package it.esempio.libri;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.MongoTransactionManager;

@Configuration
class TransactionConfiguration {

    @Bean
    MongoTransactionManager transactionManager(MongoDatabaseFactory databaseFactory) {
        return new MongoTransactionManager(databaseFactory);
    }
}
```

`book/ImportBooksRequest.java`

```java
package it.esempio.libri.book;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import java.util.List;

record ImportBooksRequest(@NotEmpty(message = "Serve almeno un libro") List<@Valid AddBookRequest> books) {
}
```

`book/BookService.java` — cambia: nuovo `addAll`

```java
package it.esempio.libri.book;

import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final BookRepository repository;
    private final BookProperties properties;
    private final Clock clock;
    private final List<BookNotifier> notifiers;

    BookService(
            BookRepository repository,
            BookProperties properties,
            Clock clock,
            List<BookNotifier> notifiers) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.notifiers = notifiers;
    }

    Book add(AddBookRequest request) {
        String title = validTitle(request.title());
        Book book = repository.save(new Book(null, title, request.year(), clock.instant(), null));
        log.debug("Salvato il libro {} con id {}", book.title(), book.id());
        notifiers.forEach(notifier -> notifier.bookAdded(book));
        return book;
    }

    @Transactional
    List<Book> addAll(List<AddBookRequest> requests) {
        return requests.stream()
                .map(this::add)
                .toList();
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    Page<Book> search(String text, Pageable pageable) {
        return repository.findByTitleContainingIgnoreCase(text, pageable);
    }

    Book update(String id, UpdateBookRequest request) {
        Book current = findById(id);
        String title = validTitle(request.title());
        return repository.save(new Book(
                current.id(), title, request.year(), current.addedAt(), request.version()));
    }

    void delete(String id) {
        Book book = findById(id);
        repository.delete(book);
    }

    long count() {
        return repository.count();
    }

    private String validTitle(String title) {
        String cleanTitle = title.strip();
        if (cleanTitle.length() > properties.maxTitleLength()) {
            throw new InvalidBookException(
                    "Il titolo può avere al massimo " + properties.maxTitleLength() + " caratteri");
        }
        return cleanTitle;
    }
}
```

`book/BookController.java` — cambia: nuovo `addAll`

```java
package it.esempio.libri.book;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books")
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BookResponse add(@Valid @RequestBody AddBookRequest request) {
        return BookResponse.from(service.add(request));
    }

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.CREATED)
    List<BookResponse> addAll(@Valid @RequestBody ImportBooksRequest request) {
        return service.addAll(request.books()).stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping
    PagedModel<BookResponse> search(
            @RequestParam(defaultValue = "") String title,
            @PageableDefault(size = 20, sort = {"title", "id"}) Pageable pageable) {
        return new PagedModel<>(service.search(title, pageable).map(BookResponse::from));
    }

    @GetMapping("/{id}")
    BookResponse findById(@PathVariable String id) {
        return BookResponse.from(service.findById(id));
    }

    @PutMapping("/{id}")
    BookResponse update(@PathVariable String id, @Valid @RequestBody UpdateBookRequest request) {
        return BookResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String id) {
        service.delete(id);
    }

    @GetMapping("/count")
    long count() {
        return service.count();
    }
}
```

`book/BookApiTest.java` — cambia: `withReplicaSet()` e il test sull'importazione

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
class BookApiTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0.40").withReplicaSet();

    @Autowired
    private MockMvcTester http;

    @Autowired
    private BookRepository repository;

    @BeforeEach
    void startWithoutBooks() {
        repository.deleteAll();
    }

    @Test
    void savesABook() {
        assertThat(http.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"Dune\", \"year\": 1965}"))
                .hasStatus(201);

        assertThat(repository.findAll())
                .extracting(Book::title)
                .containsExactly("Dune");
    }

    @Test
    void rejectsABookWithoutTitle() {
        assertThat(http.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"year\": 1965}"))
                .hasStatus(400);

        assertThat(repository.count()).isZero();
    }

    @Test
    void answers404ForAnUnknownBook() {
        assertThat(http.get().uri("/books/does-not-exist")).hasStatus(404);
    }

    @Test
    void deletesABook() {
        Book book = repository.save(new Book(null, "Dune", 1965, null, null));

        assertThat(http.delete().uri("/books/" + book.id())).hasStatus(204);

        assertThat(repository.count()).isZero();
    }

    @Test
    void answers404WhenDeletingAnUnknownBook() {
        assertThat(http.delete().uri("/books/does-not-exist")).hasStatus(404);
    }

    @Test
    void rejectsAnUpdateBasedOnAnOldVersion() {
        Book book = repository.save(new Book(null, "Dune", 1965, null, null));
        String update = "{\"title\": \"Dune 2\", \"version\": " + book.version() + "}";

        assertThat(http.put().uri("/books/" + book.id())
                .contentType(MediaType.APPLICATION_JSON).content(update)).hasStatus(200);
        assertThat(http.put().uri("/books/" + book.id())
                .contentType(MediaType.APPLICATION_JSON).content(update)).hasStatus(409);
    }

    @Test
    void importsAllBooksOrNone() {
        assertThat(http.post().uri("/books/import")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"books": [{"title": "Dune"}, {"title": "Emma"}, {"title": "Dune"}]}
                        """))
                .hasStatus(409);

        assertThat(repository.count()).isZero();
    }
}
```

</details>

**Prova:** svuota i libri, poi:

```bash
curl -i http://localhost:8080/books/import \
  -H 'Content-Type: application/json' \
  -d '{"books": [{"title": "Dune"}, {"title": "Emma"}, {"title": "Dune"}]}'
curl http://localhost:8080/books/count
```

Poi togli `@Transactional`, riavvia, svuota i libri e ripeti: i libri salvati diventano 2. **Rimetti `@Transactional`** prima di continuare.

Se vedi `Transaction numbers are only allowed on a replica set member`, il tuo MongoDB non è un replica set: rifai la [preparazione](#preparazione).

## Passo 24: avvisare senza conoscere chi ascolta

**Il problema.** Guarda i log dopo l'importazione fallita del passo precedente:

    Email simulata: è arrivato Dune
    Email simulata: è arrivato Emma

**Abbiamo avvisato di libri che non esistono.** La transazione annulla i dati, non le email già partite.

C'è anche un secondo difetto: il service si occupa degli avvisi, che non sono una sua regola.

**L'idea.** Il service **annuncia un fatto**: "è stato aggiunto un libro". Non sa chi ascolta. Il fatto è un **evento**, un semplice record con il verbo al passato:

```java
record BookAdded(String bookId, String title) {
}
```

Il service lo pubblica con `ApplicationEventPublisher`, un bean che Spring mette già a disposizione:

```java
events.publishEvent(new BookAdded(book.id(), book.title()));
```

E chi è interessato ascolta:

```java
@Component
class EmailNotifier {

    private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);

    @TransactionalEventListener
    void bookAdded(BookAdded event) {
        log.info("Email simulata: è arrivato {}", event.title());
    }
}
```

`@TransactionalEventListener` esegue il metodo **solo dopo che la transazione è riuscita**. Se viene annullata, l'evento si perde: è proprio ciò che vogliamo.

| Etichetta | Quando ascolta |
|---|---|
| `@EventListener` | Subito, anche se poi la transazione viene annullata |
| `@TransactionalEventListener` | Solo a transazione confermata |

Il secondo richiede che una transazione ci sia: per questo anche `add` ora ha `@Transactional`. L'interfaccia `BookNotifier` non serve più e si elimina.

Questi eventi vivono **dentro** un programma: se si spegne nel momento sbagliato, si perdono. Tra servizi diversi useremo RabbitMQ, nella fase 4. L'idea è la stessa.

<details>
<summary>File completi</summary>

`book/BookAdded.java`

```java
package it.esempio.libri.book;

record BookAdded(String bookId, String title) {
}
```

`book/EmailNotifier.java`

```java
package it.esempio.libri.book;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class EmailNotifier {

    private static final Logger log = LoggerFactory.getLogger(EmailNotifier.class);

    @TransactionalEventListener
    void bookAdded(BookAdded event) {
        log.info("Email simulata: è arrivato {}", event.title());
    }
}
```

`book/NoticeBoardNotifier.java` — cambia: ascolta un evento, senza interfaccia

```java
package it.esempio.libri.book;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
class NoticeBoardNotifier {

    private static final Logger log = LoggerFactory.getLogger(NoticeBoardNotifier.class);

    @TransactionalEventListener
    void bookAdded(BookAdded event) {
        log.info("Bacheca: nuovo libro {}", event.title());
    }
}
```

`book/BookService.java` — cambia: `events` al posto di `notifiers`; `@Transactional` su `add`

```java
package it.esempio.libri.book;

import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class BookService {

    private static final Logger log = LoggerFactory.getLogger(BookService.class);

    private final BookRepository repository;
    private final BookProperties properties;
    private final Clock clock;
    private final ApplicationEventPublisher events;

    BookService(
            BookRepository repository,
            BookProperties properties,
            Clock clock,
            ApplicationEventPublisher events) {
        this.repository = repository;
        this.properties = properties;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    Book add(AddBookRequest request) {
        String title = validTitle(request.title());
        Book book = repository.save(new Book(null, title, request.year(), clock.instant(), null));
        log.debug("Salvato il libro {} con id {}", book.title(), book.id());
        events.publishEvent(new BookAdded(book.id(), book.title()));
        return book;
    }

    @Transactional
    List<Book> addAll(List<AddBookRequest> requests) {
        return requests.stream()
                .map(this::add)
                .toList();
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    Page<Book> search(String text, Pageable pageable) {
        return repository.findByTitleContainingIgnoreCase(text, pageable);
    }

    Book update(String id, UpdateBookRequest request) {
        Book current = findById(id);
        String title = validTitle(request.title());
        return repository.save(new Book(
                current.id(), title, request.year(), current.addedAt(), request.version()));
    }

    void delete(String id) {
        Book book = findById(id);
        repository.delete(book);
    }

    long count() {
        return repository.count();
    }

    private String validTitle(String title) {
        String cleanTitle = title.strip();
        if (cleanTitle.length() > properties.maxTitleLength()) {
            throw new InvalidBookException(
                    "Il titolo può avere al massimo " + properties.maxTitleLength() + " caratteri");
        }
        return cleanTitle;
    }
}
```

`book/BookServiceTest.java` — cambia: `event -> { }`: un annuncio che nessuno ascolta

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookServiceTest {

    private static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");

    private final BookRepository repository = mock(BookRepository.class);
    private final BookService service = new BookService(
            repository, new BookProperties(10), Clock.fixed(NOW, ZoneOffset.UTC), event -> { });

    @BeforeEach
    void repositoryReturnsWhatItReceives() {
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test
    void removesSpacesAroundTheTitle() {
        Book book = service.add(new AddBookRequest("  Dune ", 1965));

        assertThat(book.title()).isEqualTo("Dune");
    }

    @Test
    void doesNotCountSpacesAroundTheTitle() {
        Book book = service.add(new AddBookRequest("  1234567890  ", null));

        assertThat(book.title()).isEqualTo("1234567890");
    }

    @Test
    void rejectsATitleThatIsTooLong() {
        AddBookRequest request = new AddBookRequest("12345678901", null);

        assertThatThrownBy(() -> service.add(request))
                .isInstanceOf(InvalidBookException.class);
    }

    @Test
    void remembersWhenTheBookWasAdded() {
        Book book = service.add(new AddBookRequest("Dune", 1965));

        assertThat(book.addedAt()).isEqualTo(NOW);
    }
}
```

</details>

**Prova:** svuota i libri e ripeti l'importazione sbagliata: nessun avviso. Aggiungi un libro valido: gli avvisi arrivano.

## Passo 25: fare qualcosa ogni minuto

**Il problema.** Vogliamo scrivere nei log quanti libri ci sono, a intervalli regolari, senza che nessuno lo chieda.

Si accende la funzione una volta:

```java
@Configuration
@EnableScheduling
class SchedulingConfiguration {
}
```

E si etichetta il metodo:

```java
@Component
class BookReport {

    private static final Logger log = LoggerFactory.getLogger(BookReport.class);

    private final BookService service;

    BookReport(BookService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${books.report-interval}")
    void logHowManyBooks() {
        log.info("Libri salvati: {}", service.count());
    }
}
```

`fixedDelayString` è la pausa tra la fine di un'esecuzione e l'inizio della successiva. Il valore viene da `application.yaml`. Aggiungi la riga **sotto `books:`, che c'è già**: se lo scrivi due volte il programma non parte, con l'errore `found duplicate key books`.

```yaml
books:
  max-title-length: ${MAX_TITLE_LENGTH:50}
  report-interval: ${REPORT_INTERVAL:PT1M}
```

`PT1M` è il formato standard delle durate: un minuto. `PT10S` sono dieci secondi. Per orari precisi c'è `cron`: `@Scheduled(cron = "0 0 3 * * *")` significa ogni notte alle 3.

**Attenzione:** se il programma gira in tre copie, il lavoro parte **tre volte**. Per un log va bene, per l'invio di una fattura no.

<details>
<summary>File completi</summary>

`SchedulingConfiguration.java`

```java
package it.esempio.libri;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
class SchedulingConfiguration {
}
```

`book/BookReport.java`

```java
package it.esempio.libri.book;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
class BookReport {

    private static final Logger log = LoggerFactory.getLogger(BookReport.class);

    private final BookService service;

    BookReport(BookService service) {
        this.service = service;
    }

    @Scheduled(fixedDelayString = "${books.report-interval}")
    void logHowManyBooks() {
        log.info("Libri salvati: {}", service.count());
    }
}
```

</details>

**Prova:** `REPORT_INTERVAL=PT5S ./mvnw spring-boot:run`

    [scheduling-1] BookReport : Libri salvati: 2

## Passo 26: chiamare un altro servizio

**Il problema.** I voti dei libri li ha un altro servizio. Nel nostro progetto succederà lo stesso: Collezioni chiederà le schede a Catalogo.

Un altro servizio può essere **spento, lento o rispondere male**. Il codice che lo chiama deve aspettarselo.

**La libreria** in `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-restclient</artifactId>
</dependency>
```

**Il client**, in un package suo (`it.esempio.libri.rating`), perché i voti sono un argomento diverso dai libri:

```java
@Component
public class RatingClient {

    private final RestClient client;

    RatingClient(RestClient.Builder builder, RatingProperties properties) {
        this.client = builder.baseUrl(properties.url()).build();
    }

    public Rating findByTitle(String title) {
        try {
            return client.get()
                    .uri("/{title}.json", title)
                    .retrieve()
                    .body(Rating.class);
        } catch (HttpClientErrorException.NotFound error) {
            return new Rating(null);
        } catch (RestClientException error) {
            throw new RatingUnavailableException(error);
        }
    }
}
```

- `RestClient` invia richieste HTTP. `RestClient.Builder` lo fornisce Spring, già configurato.
- `.uri("/{title}.json", title)`: il titolo prende il posto di `{title}`, con spazi e simboli convertiti nel modo giusto. **Non incollare mai i testi a mano** con `+`.
- `.retrieve().body(Rating.class)`: invia, e trasforma il JSON ricevuto in un `Rating`.
- Un `404` significa "nessun voto" ed è normale. Tutto il resto è un problema, e diventa un errore nostro.

Le classi usate da altri package sono `public`, le altre no.

**Il controller** offre il voto a chi usa la nostra API: legge il titolo dal nostro database, poi chiede il voto all'altro servizio.

```java
@GetMapping("/{id}/rating")
Rating rating(@PathVariable String id) {
    return ratings.findByTitle(service.findById(id).title());
}
```

    GET /books/6b32.../rating
            |
    BookController --> BookService --> MongoDB            "Dune"
            |
            +--------> RatingClient --> servizio dei voti  {"stars": 5}
                            |
                            | spento, lento o con un errore
                            v
                  RatingUnavailableException
                            |
                  BookExceptionHandler --> 503

`503` significa "servizio non disponibile": il libro c'è e la richiesta è giusta, manca chi conosce il voto.

**Il tempo massimo**, che è la parte più importante:

```yaml
spring:
  http:
    clients:
      connect-timeout: 1s
      read-timeout: 2s

ratings:
  url: ${RATINGS_URL:http://localhost:8090}
```

Senza un limite, se l'altro servizio non risponde le nostre richieste restano appese. Si accumulano, e alla fine si blocca **anche il nostro**. È così che un guasto si propaga da un servizio all'altro.

<details>
<summary>File completi</summary>

`rating/RatingClient.java`

```java
package it.esempio.libri.rating;

import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class RatingClient {

    private final RestClient client;

    RatingClient(RestClient.Builder builder, RatingProperties properties) {
        this.client = builder.baseUrl(properties.url()).build();
    }

    public Rating findByTitle(String title) {
        try {
            return client.get()
                    .uri("/{title}.json", title)
                    .retrieve()
                    .body(Rating.class);
        } catch (HttpClientErrorException.NotFound error) {
            return new Rating(null);
        } catch (RestClientException error) {
            throw new RatingUnavailableException(error);
        }
    }
}
```

`rating/Rating.java`

```java
package it.esempio.libri.rating;

public record Rating(Integer stars) {
}
```

`rating/RatingProperties.java`

```java
package it.esempio.libri.rating;

import jakarta.validation.constraints.NotNull;
import java.net.URI;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("ratings")
record RatingProperties(@NotNull URI url) {
}
```

`rating/RatingUnavailableException.java`

```java
package it.esempio.libri.rating;

public class RatingUnavailableException extends RuntimeException {

    RatingUnavailableException(Throwable cause) {
        super("Il servizio dei voti non risponde", cause);
    }
}
```

`book/BookController.java` — cambia: `ratings` nel costruttore e nuovo `rating`

```java
package it.esempio.libri.book;

import it.esempio.libri.rating.Rating;
import it.esempio.libri.rating.RatingClient;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books")
class BookController {

    private final BookService service;
    private final RatingClient ratings;

    BookController(BookService service, RatingClient ratings) {
        this.service = service;
        this.ratings = ratings;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    BookResponse add(@Valid @RequestBody AddBookRequest request) {
        return BookResponse.from(service.add(request));
    }

    @PostMapping("/import")
    @ResponseStatus(HttpStatus.CREATED)
    List<BookResponse> addAll(@Valid @RequestBody ImportBooksRequest request) {
        return service.addAll(request.books()).stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping
    PagedModel<BookResponse> search(
            @RequestParam(defaultValue = "") String title,
            @PageableDefault(size = 20, sort = {"title", "id"}) Pageable pageable) {
        return new PagedModel<>(service.search(title, pageable).map(BookResponse::from));
    }

    @GetMapping("/{id}")
    BookResponse findById(@PathVariable String id) {
        return BookResponse.from(service.findById(id));
    }

    @GetMapping("/{id}/rating")
    Rating rating(@PathVariable String id) {
        return ratings.findByTitle(service.findById(id).title());
    }

    @PutMapping("/{id}")
    BookResponse update(@PathVariable String id, @Valid @RequestBody UpdateBookRequest request) {
        return BookResponse.from(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable String id) {
        service.delete(id);
    }

    @GetMapping("/count")
    long count() {
        return service.count();
    }
}
```

`book/BookExceptionHandler.java` — cambia: nuovo `ratingUnavailable`

```java
package it.esempio.libri.book;

import it.esempio.libri.rating.RatingUnavailableException;
import java.util.stream.Collectors;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class BookExceptionHandler {

    @ExceptionHandler
    ProblemDetail notFound(BookNotFoundException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
    }

    @ExceptionHandler
    ProblemDetail invalidBook(InvalidBookException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, error.getMessage());
    }

    @ExceptionHandler
    ProblemDetail duplicate(DuplicateKeyException error) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Esiste già un libro con lo stesso titolo e anno");
    }

    @ExceptionHandler
    ProblemDetail changedByOthers(OptimisticLockingFailureException error) {
        return ProblemDetail.forStatusAndDetail(
                HttpStatus.CONFLICT, "Il libro è stato modificato da qualcun altro: rileggilo e riprova");
    }

    @ExceptionHandler
    ProblemDetail ratingUnavailable(RatingUnavailableException error) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, error.getMessage());
    }

    @ExceptionHandler
    ProblemDetail invalidRequest(MethodArgumentNotValidException error) {
        String messages = error.getFieldErrors().stream()
                .map(fieldError -> fieldError.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(". "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, messages);
    }
}
```

`application.yaml`

```yaml
spring:
  application:
    name: libri
  mongodb:
    uri: ${MONGODB_URI:mongodb://localhost:27018/libri?directConnection=true}
  data:
    mongodb:
      auto-index-creation: true
    web:
      pageable:
        max-page-size: 100
  http:
    clients:
      connect-timeout: 1s
      read-timeout: 2s

ratings:
  url: ${RATINGS_URL:http://localhost:8090}

books:
  max-title-length: ${MAX_TITLE_LENGTH:50}
  report-interval: ${REPORT_INTERVAL:PT1M}
```

</details>

**Prova.** Come servizio dei voti usiamo un piccolo server incluso in Java, che pubblica dei file:

```bash
mkdir -p ~/Desktop/voti
echo '{"stars": 5}' > ~/Desktop/voti/Dune.json
jwebserver -p 8090 -d ~/Desktop/voti
```

In un altro terminale, con l'id di Dune (se non c'è, aggiungilo):

```bash
curl http://localhost:8080/books/ID-DEL-LIBRO/rating
```

    {"stars":5}

Ora ferma `jwebserver` con `Ctrl + C` e ripeti:

    {"detail":"Il servizio dei voti non risponde","status":503,"title":"Service Unavailable"}

Il resto del programma continua a funzionare. Provando con un servizio che accetta la richiesta e non risponde mai, l'errore arriva dopo 2 secondi, come da configurazione.

## Passo 27: chi può fare cosa

**Il problema.** Chiunque raggiunga il programma può cancellare tutti i libri.

Due parole da distinguere:

| Parola | Domanda | Se fallisce |
|---|---|---|
| **Autenticazione** | Chi sei? | `401` |
| **Autorizzazione** | Puoi farlo? | `403` |

**Le librerie** in `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security-test</artifactId>
    <scope>test</scope>
</dependency>
```

Riavvia **senza scrivere altro**: con `curl` ogni richiesta risponde `401`, anche le letture. Il browser invece viene mandato a una pagina di accesso, preparata da Spring. Spring Security parte dalla posizione più prudente, tutto chiuso, e apri tu ciò che serve.

```java
@Configuration
class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.GET, "/books/**").permitAll()
                        .requestMatchers("/books/**").hasRole("LIBRARIAN")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .build();
    }
}
```

Le regole si leggono **dall'alto in basso, e vale la prima che corrisponde**:

1. leggere i libri: tutti;
2. ogni altra operazione sui libri: solo chi ha il ruolo `LIBRARIAN`;
3. tutto il resto: chiunque abbia fatto l'accesso.

Le altre righe:

- `httpBasic`: nome e password inviati a ogni richiesta. Va bene per esercitarsi.
- `STATELESS`: il server non ricorda chi sei tra una richiesta e l'altra.
- `csrf` disattivato: è una difesa per i siti che riconoscono l'utente da un **cookie**, e qui non ce ne sono. **Non copiare questa riga senza pensarci**: il nostro gateway userà i cookie, e lì servirà attiva.

### Dove avviene il controllo

Prima del controller. Le richieste attraversano una serie di **filtri**, e Spring Security è uno di questi:

    richiesta --> filtri (sicurezza) --> Controller --> Service --> Repository
                     |
                     se non puoi, si ferma qui: 401 o 403

### Un utente di prova

```yaml
spring:
  security:
    user:
      name: anna
      roles: LIBRARIAN
```

La password non è scritta da nessuna parte: Spring ne genera una casuale a ogni avvio e la mostra nei log.

    Using generated security password: ...

In `BookApiTest` un'etichetta finge l'accesso: `@WithMockUser(roles = "LIBRARIAN")`. Al contrario, `@WithAnonymousUser` prova la richiesta di chi non ha fatto l'accesso.

<details>
<summary>File completi</summary>

`SecurityConfiguration.java`

```java
package it.esempio.libri;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.GET, "/books/**").permitAll()
                        .requestMatchers("/books/**").hasRole("LIBRARIAN")
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .build();
    }
}
```

`book/BookApiTest.java` — cambia: le etichette sugli utenti e i due test su `401` e `403`

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithAnonymousUser;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@WithMockUser(roles = "LIBRARIAN")
class BookApiTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0.40").withReplicaSet();

    @Autowired
    private MockMvcTester http;

    @Autowired
    private BookRepository repository;

    @BeforeEach
    void startWithoutBooks() {
        repository.deleteAll();
    }

    @Test
    void savesABook() {
        assertThat(http.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"title\": \"Dune\", \"year\": 1965}"))
                .hasStatus(201);

        assertThat(repository.findAll())
                .extracting(Book::title)
                .containsExactly("Dune");
    }

    @Test
    void rejectsABookWithoutTitle() {
        assertThat(http.post().uri("/books")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"year\": 1965}"))
                .hasStatus(400);

        assertThat(repository.count()).isZero();
    }

    @Test
    void answers404ForAnUnknownBook() {
        assertThat(http.get().uri("/books/does-not-exist")).hasStatus(404);
    }

    @Test
    void deletesABook() {
        Book book = repository.save(new Book(null, "Dune", 1965, null, null));

        assertThat(http.delete().uri("/books/" + book.id())).hasStatus(204);

        assertThat(repository.count()).isZero();
    }

    @Test
    void answers404WhenDeletingAnUnknownBook() {
        assertThat(http.delete().uri("/books/does-not-exist")).hasStatus(404);
    }

    @Test
    void rejectsAnUpdateBasedOnAnOldVersion() {
        Book book = repository.save(new Book(null, "Dune", 1965, null, null));
        String update = "{\"title\": \"Dune 2\", \"version\": " + book.version() + "}";

        assertThat(http.put().uri("/books/" + book.id())
                .contentType(MediaType.APPLICATION_JSON).content(update)).hasStatus(200);
        assertThat(http.put().uri("/books/" + book.id())
                .contentType(MediaType.APPLICATION_JSON).content(update)).hasStatus(409);
    }

    @Test
    void importsAllBooksOrNone() {
        assertThat(http.post().uri("/books/import")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"books": [{"title": "Dune"}, {"title": "Emma"}, {"title": "Dune"}]}
                        """))
                .hasStatus(409);

        assertThat(repository.count()).isZero();
    }

    @Test
    @WithAnonymousUser
    void asksWhoYouAreBeforeDeleting() {
        assertThat(http.delete().uri("/books/42")).hasStatus(401);
    }

    @Test
    @WithMockUser(roles = "READER")
    void doesNotLetAReaderDelete() {
        assertThat(http.delete().uri("/books/42")).hasStatus(403);
    }
}
```

`application.yaml`

```yaml
spring:
  application:
    name: libri
  mongodb:
    uri: ${MONGODB_URI:mongodb://localhost:27018/libri?directConnection=true}
  data:
    mongodb:
      auto-index-creation: true
    web:
      pageable:
        max-page-size: 100
  security:
    user:
      name: anna
      roles: LIBRARIAN
  http:
    clients:
      connect-timeout: 1s
      read-timeout: 2s

ratings:
  url: ${RATINGS_URL:http://localhost:8090}

books:
  max-title-length: ${MAX_TITLE_LENGTH:50}
  report-interval: ${REPORT_INTERVAL:PT1M}
```

</details>

**Prova:** svuota i libri, poi lancia i due comandi, con la password letta nei log al posto di `PASSWORD`. L'opzione `-u nome:password` di `curl` è l'accesso:

```bash
curl -i http://localhost:8080/books \
  -H 'Content-Type: application/json' -d '{"title": "Dune"}'
curl -i -u anna:PASSWORD http://localhost:8080/books \
  -H 'Content-Type: application/json' -d '{"title": "Dune"}'
```

La prima risponde `401`, la seconda `201`.

**Nel progetto vero** gli utenti staranno in Keycloak e al posto della password arriverà un token firmato, il JWT. Cambierà il modo di dire *chi sei*; le regole su *cosa puoi fare* si scrivono come qui.

## Passo 28: test più mirati

**Il problema.** `BookApiTest` accende tutto. Con centinaia di test così, si aspetta parecchio.

**L'idea.** Accendere **solo la parte** che si vuole provare:

| Etichetta | Accende | Per provare |
|---|---|---|
| nessuna | Niente Spring | Regole del service |
| `@WebMvcTest` | Controller e gestione degli errori | Risposte HTTP |
| `@DataMongoTest` | Repository | Ricerche sul database |
| `@RestClientTest` | Client HTTP, con un server finto | Chiamate ad altri servizi |
| `@SpringBootTest` | Tutto | Che i pezzi stiano insieme |

**Le librerie** in `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-mongodb-test</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-restclient-test</artifactId>
    <scope>test</scope>
</dependency>
```

**Solo il controller:**

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import it.esempio.libri.rating.RatingClient;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

@WebMvcTest(BookController.class)
@WithMockUser
class BookControllerTest {

    @Autowired
    private MockMvcTester http;

    @MockitoBean
    private BookService service;

    @MockitoBean
    private RatingClient ratings;

    @Test
    void showsTheReasonWhenABookIsMissing() {
        when(service.findById("42")).thenThrow(new BookNotFoundException("42"));

        assertThat(http.get().uri("/books/42"))
                .hasStatus(404)
                .bodyJson().extractingPath("$.detail").isEqualTo("Nessun libro con id 42");
    }
}
```

`@MockitoBean` mette tra i bean di Spring un service finto. È il `mock` del passo 14, ma consegnato da Spring al controller.

**Attenzione: qui le nostre regole di accesso non valgono.** `@WebMvcTest` accende la sicurezza predefinita di Spring, ma non carica `SecurityConfiguration`: un utente senza ruolo riuscirebbe a cancellare un libro. Le regole si provano in `BookApiTest`, oppure rendendo `SecurityConfiguration` `public` e aggiungendo `@Import(SecurityConfiguration.class)` alla classe di test: così la stessa richiesta riceve `403`.

**Solo il repository**, con un MongoDB vero, perché vogliamo sapere se la ricerca funziona davvero:

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.mongodb.test.autoconfigure.DataMongoTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.mongodb.MongoDBContainer;

@DataMongoTest
@Testcontainers
class BookRepositoryTest {

    @Container
    @ServiceConnection
    static MongoDBContainer mongo = new MongoDBContainer("mongo:8.0.40");

    @Autowired
    private BookRepository repository;

    @Test
    void searchesIgnoringUpperAndLowerCase() {
        repository.save(new Book(null, "Dune", 1965, null, null));
        repository.save(new Book(null, "Emma", 1815, null, null));

        Page<Book> found = repository.findByTitleContainingIgnoreCase("DU", PageRequest.of(0, 10));

        assertThat(found).extracting(Book::title).containsExactly("Dune");
    }
}
```

**Solo il client HTTP:**

```java
package it.esempio.libri.rating;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;

@RestClientTest(value = RatingClient.class, properties = "ratings.url=http://ratings")
@EnableConfigurationProperties(RatingProperties.class)
class RatingClientTest {

    @Autowired
    private RatingClient client;

    @Autowired
    private MockRestServiceServer server;

    @Test
    void readsTheStars() {
        server.expect(requestTo("http://ratings/Dune.json"))
                .andRespond(withSuccess("{\"stars\": 5}", MediaType.APPLICATION_JSON));

        assertThat(client.findByTitle("Dune").stars()).isEqualTo(5);
    }

    @Test
    void reportsThatTheServiceIsUnavailable() {
        server.expect(requestTo("http://ratings/Dune.json")).andRespond(withServerError());

        assertThatThrownBy(() -> client.findByTitle("Dune"))
                .isInstanceOf(RatingUnavailableException.class);
    }
}
```

`MockRestServiceServer` fa la parte dell'altro servizio. `@EnableConfigurationProperties` aggiunge a mano `RatingProperties`, che in un test così ridotto Spring non caricherebbe.

**Prova:** `./mvnw verify`. In totale sono 17 test.

## Passo 29: guardare dentro un programma acceso

### Sta bene?

**Il problema.** Il programma gira su un server. Come si sa se funziona, senza aprire i log?

Con **Actuator**, che aggiunge indirizzi di servizio:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-actuator</artifactId>
</dependency>
```

```yaml
management:
  endpoints:
    web:
      exposure:
        include: health,metrics
```

| Indirizzo | Dice |
|---|---|
| `/actuator/health` | Se il programma sta bene |
| `/actuator/metrics` | Quante richieste, quanto tempo, quanta memoria |

`health` deve essere aperto a tutti, perché lo interrogano Docker e Kubernetes. In `SecurityConfiguration` serve quindi una regola in più, **prima** di `anyRequest()`:

```java
.requestMatchers("/actuator/health").permitAll()
```

`metrics` invece richiede l'accesso. **Esponi solo ciò che serve**: alcuni di questi indirizzi rivelano dettagli interni.

<details>
<summary>File completi</summary>

`SecurityConfiguration.java`

```java
package it.esempio.libri;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) {
        return http
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(HttpMethod.GET, "/books/**").permitAll()
                        .requestMatchers("/books/**").hasRole("LIBRARIAN")
                        .requestMatchers("/actuator/health").permitAll()
                        .anyRequest().authenticated())
                .httpBasic(Customizer.withDefaults())
                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(csrf -> csrf.disable())
                .build();
    }
}
```

`application.yaml`

```yaml
spring:
  application:
    name: libri
  mongodb:
    uri: ${MONGODB_URI:mongodb://localhost:27018/libri?directConnection=true}
  data:
    mongodb:
      auto-index-creation: true
    web:
      pageable:
        max-page-size: 100
  security:
    user:
      name: anna
      roles: LIBRARIAN
  http:
    clients:
      connect-timeout: 1s
      read-timeout: 2s

ratings:
  url: ${RATINGS_URL:http://localhost:8090}

books:
  max-title-length: ${MAX_TITLE_LENGTH:50}
  report-interval: ${REPORT_INTERVAL:PT1M}

management:
  endpoints:
    web:
      exposure:
        include: health,metrics
```

</details>

```bash
curl http://localhost:8080/actuator/health
```

    {"groups":["liveness","readiness"],"status":"UP"}

### Chi l'ha configurato?

Hai aggiunto la libreria di MongoDB, e il collegamento era pronto. Non è magia: Spring Boot contiene centinaia di classi `@Configuration`, come quelle che hai scritto tu, ognuna con una **condizione**:

- `@ConditionalOnClass`: solo se questa libreria è presente;
- `@ConditionalOnMissingBean`: solo se **tu** non ne hai creato uno tuo;
- `@ConditionalOnProperty`: solo se c'è questa impostazione.

La seconda spiega una cosa importante: **ciò che scrivi tu vince**. Quando hai creato la tua `SecurityFilterChain`, quella predefinita si è fatta da parte.

Per vedere tutte le decisioni prese:

```bash
DEBUG=true ./mvnw spring-boot:run
```

    CONDITIONS EVALUATION REPORT

    DataMongoAutoConfiguration matched:
       - @ConditionalOnClass found required classes 'com.mongodb.client.MongoClient', ...

"L'ho attivata perché ho trovato la libreria di MongoDB."

## Passo 30: verifica finale

Rispondi **a voce o per iscritto prima** di aprire le soluzioni. Se una non ti viene, torna al passo indicato: è normale.

1. Perché il service non crea il repository con `new`? (3)
2. Quando si usa `@Bean` invece di `@Service`? (17)
3. Perché è pericoloso salvare il titolo richiesto in un campo del service? (17)
4. Cosa succede se dimentichi `@Valid`? (11)
5. Dove metti "il titolo non può essere vuoto", e dove "non più di 50 caratteri senza gli spazi"? (11)
6. Chi trasforma un errore del service in un `404`? (12)
7. Perché controllare i doppioni solo nel service non basta? (21)
8. Cosa fa `@Transactional` quando esce un'eccezione? (23)
9. Un metodo senza `@Transactional` ne chiama uno della stessa classe che ce l'ha. Si apre la transazione? (23)
10. Che differenza c'è tra `401` e `403`? (27)
11. Perché serve un tempo massimo quando si chiama un altro servizio? (26)
12. Vuoi provare una regola del service. Ti serve Spring? (14 e 28)

<details>
<summary>Soluzioni</summary>

1. Così riceve quello giusto da Spring, e nei test uno finto.
2. Quando la classe non è nostra e non possiamo metterci un'etichetta.
3. Il service è uno solo per tutte le richieste: i dati di due utenti si mescolerebbero.
4. Le regole sui campi vengono ignorate, senza alcun avviso.
5. La prima in `AddBookRequest`, con `@NotBlank`. La seconda nel service, perché prima bisogna ripulire il titolo.
6. `BookExceptionHandler`, con `@RestControllerAdvice`.
7. Due richieste contemporanee possono controllare insieme e salvare entrambe. Solo l'indice unico lo impedisce.
8. Annulla tutte le modifiche fatte nel metodo, se è una `RuntimeException`.
9. No: la chiamata interna non passa dal proxy.
10. `401`: non so chi sei. `403`: so chi sei, ma non puoi.
11. Altrimenti le richieste restano appese e il guasto si propaga al nostro servizio.
12. No: basta `new BookService(...)` con un repository finto.

</details>

Quando hai finito con il progetto di prova: `docker rm -f libri-mongo`.

Per ritrovare un'annotazione o un errore c'è la [guida di riferimento](spring-boot-riferimento.md).
