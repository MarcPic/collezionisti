# Spring Boot, passo dopo passo

Questa guida parte da un programma Java di poche righe e arriva a un vero servizio Spring. Ogni passo risolve **un problema** del passo precedente.

Costruiamo una piccola lista di libri. Tutti i programmi si possono copiare ed eseguire.

**Prima parte: capire l'idea.**

| Passo | Cosa impari |
|---|---|
| [1](#passo-1-un-programma-che-fa-tutto) | Un programma che fa tutto, e perché è un problema |
| [2](#passo-2-dividere-i-compiti) | Controller, Service e Repository |
| [3](#passo-3-chi-collega-i-pezzi) | A cosa serve davvero Spring |
| [4](#passo-4-lo-stesso-programma-con-spring) | Lo stesso programma, con Spring |
| [5](#passo-5-guardare-una-richiesta-che-passa) | Vedere una richiesta attraversare il codice |
| [6](#passo-6-un-database-vero) | Aggiungere MongoDB |
| [7](#passo-7-prova-tu) | Due modifiche da fare da solo |

**[Seconda parte: gli strumenti di Spring](#seconda-parte-gli-strumenti-di-spring)**, passi da 8 a 16: database, ricerca, validazione, errori, configurazione, test.

Il riassunto finale è in [Tutto in una pagina](#tutto-in-una-pagina).

**[Terza parte: verso un servizio vero](spring-boot-parte-3.md)**, passi da 17 a 30, in un altro file: profili, modifiche contemporanee, pagine, transazioni, eventi, chiamate tra servizi, sicurezza.

La mappa di tutti gli elementi di Spring è nella [guida di riferimento](spring-boot-riferimento.md#9-la-mappa-di-spring).

Fai un passo alla volta, eseguendo il codice. Se un passo non è chiaro, fermati lì: quelli dopo si basano su quello.

**Prima di iniziare:**

- Java 25 installato ([preparazione del Mac](preparazione-mac.md)): `java -version` deve rispondere `25`;
- il Java di base: classi e [costruttori](java.md#il-costruttore), `record`, interfacce, liste e stream, `Optional`, eccezioni. Sono le sezioni 4, 5, 7, 8, 9 e 10 della [guida Java](java.md).

## Passo 1: un programma che fa tutto

Dimentica Spring. Crea sulla Scrivania il file `Passo1.java`:

```java
List<String> books = new ArrayList<>();

void main() {
    addBook("  Dune ");
    addBook("");
    IO.println("Libri salvati: " + books);
}

void addBook(String title) {
    if (title.isBlank()) {
        IO.println("Errore: Il titolo è obbligatorio");
        return;
    }
    String cleanTitle = title.strip();
    books.add(cleanTitle);
    IO.println("Aggiunto: " + cleanTitle);
}
```

Eseguilo:

```bash
cd ~/Desktop
java Passo1.java
```

    Aggiunto: Dune
    Errore: Il titolo è obbligatorio
    Libri salvati: [Dune]

Guarda bene il metodo `addBook`. In poche righe fa **tre lavori diversi**:

| Lavoro | Riga |
|---|---|
| **Parlare con l'esterno**: dire com'è andata | `IO.println(...)` |
| **Decidere**: il titolo è valido? va ripulito? | `title.isBlank()`, `title.strip()` |
| **Conservare** i dati | `books.add(...)` |

**Il problema.** Con dieci righe va bene. In un programma vero, con centinaia di regole, sarebbe tutto mescolato: per cambiare il modo di salvare dovresti toccare lo stesso codice che controlla i titoli, rischiando di rompere entrambi.

## Passo 2: dividere i compiti

Diamo ogni lavoro a una classe diversa:

| Lavoro | Classe | Domanda a cui risponde |
|---|---|---|
| Parlare con l'esterno | **Controller** | Cosa mi hanno chiesto, e cosa rispondo? |
| Decidere | **Service** | È permesso? Quali regole applico? |
| Conservare | **Repository** | Dove metto i dati, e come li ritrovo? |

Come in un ristorante: il **cameriere** (controller) prende l'ordine e porta il piatto, il **cuoco** (service) sa le ricette, il **magazziniere** (repository) prende e ripone gli ingredienti. Il cameriere non cucina, e il cuoco non va ai tavoli.

**Non sono parole di Spring**: sono un modo di organizzare il codice. Infatti qui sotto Spring non c'è ancora.

Crea `Passo2.java` ed eseguilo con `java Passo2.java`:

```java
record Book(String title) {
}

class BookRepository {

    private final List<Book> books = new ArrayList<>();

    Book save(Book book) {
        books.add(book);
        return book;
    }

    List<Book> findAll() {
        return books;
    }
}

class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }

    Book add(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Il titolo è obbligatorio");
        }
        return repository.save(new Book(title.strip()));
    }

    List<Book> findAll() {
        return repository.findAll();
    }
}

class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    void add(String title) {
        try {
            Book book = service.add(title);
            IO.println("Aggiunto: " + book.title());
        } catch (IllegalArgumentException error) {
            IO.println("Errore: " + error.getMessage());
        }
    }

    void showAll() {
        IO.println("Libri salvati: " + service.findAll());
    }
}

void main() {
    BookRepository repository = new BookRepository();
    BookService service = new BookService(repository);
    BookController controller = new BookController(service);

    controller.add("  Dune ");
    controller.add("");
    controller.showAll();
}
```

Fa le stesse cose di prima. È più lungo, ma ora ogni cosa ha un posto.

### Le tre classi, una alla volta

**`BookRepository`: conserva.** Ha una lista e due operazioni: salva e restituisci tutto. Non si chiede se il titolo è valido. Non è compito suo.

**`BookService`: decide.** Il metodo `add` contiene le regole: il titolo è obbligatorio e gli spazi attorno vanno tolti. Se la regola non è rispettata lancia un errore, altrimenti chiede al repository di salvare. Non sa **dove** finiscono i dati, né **chi** ha fatto la richiesta.

**`BookController`: parla con l'esterno.** Riceve il titolo, lo passa al service e racconta il risultato. Non conosce le regole: scopre solo se è andata bene o male.

### Chi conosce chi

    BookController  -->  BookService  -->  BookRepository

La freccia significa "usa". Il controller usa il service, il service usa il repository, mai il contrario.

### La prova che serve a qualcosa

| Se devo... | Modifico solo |
|---|---|
| Vietare i titoli più lunghi di 50 caratteri | Service |
| Salvare in un database invece che in una lista | Repository |
| Rispondere a un browser invece che al terminale | Controller |

Prima di continuare, copri la colonna destra e prova a rispondere. Se ci riesci, hai capito la cosa più importante di questa guida.

## Passo 3: chi collega i pezzi?

Guarda queste tre righe del passo 2:

```java
BookRepository repository = new BookRepository();
BookService service = new BookService(repository);
BookController controller = new BookController(service);
```

Il service ha bisogno di un repository, e **lo riceve dal costruttore**:

```java
BookService(BookRepository repository) {
    this.repository = repository;
}
```

Si legge: "per farmi funzionare, dammi un repository". Lo stesso fa il controller con il service. Le tre righe creano gli oggetti nell'ordine giusto e li consegnano a chi li ha chiesti.

**Il problema.** Con tre classi bastano tre righe. Con cento classi ne servono cento, nell'ordine esatto, da correggere ogni volta che qualcosa cambia.

**Ecco cosa fa Spring: scrive quelle righe al posto tuo.** Quando il programma parte:

1. cerca le classi che gli hai segnalato;
2. legge nei costruttori di cosa hanno bisogno;
3. le crea nell'ordine giusto e le collega.

Due parole che troverai ovunque:

- un oggetto creato da Spring si chiama **bean**. Qui sono tre: un repository, un service, un controller;
- ricevere nel costruttore ciò che serve si chiama **iniezione delle dipendenze**. Nome complicato, ma è quello che hai già fatto a mano nel passo 2.

`Book` invece **non** è un bean: è un dato, e se ne creano tanti con `new`.

**Come si segnala una classe a Spring?** Con un'etichetta sopra il nome, che inizia con `@` e si chiama **annotazione**:

| Etichetta | Significa |
|---|---|
| `@Repository` | Creala tu: conserva i dati |
| `@Service` | Creala tu: contiene le regole |
| `@RestController` | Creala tu: risponde alle richieste HTTP |

L'etichetta non aggiunge i lavori alla classe: quelli li scrivi sempre tu. Dice a Spring che la classe esiste e che ruolo ha.

## Passo 4: lo stesso programma con Spring

Finora i libri erano scritti nel codice. Ora il programma resterà **acceso** ad aspettare richieste da fuori, come un vero servizio.

### Due parole su HTTP

I programmi si parlano in rete con richieste HTTP. Per ora ne bastano due:

| Richiesta | Significa |
|---|---|
| `GET /books` | Dammi i libri |
| `POST /books` | Aggiungi questo libro, che ti allego |

La risposta ha un numero: `201` significa creato, `200` riuscito, `400` dati sbagliati.

I dati viaggiano come testo in formato **JSON**: `{"title": "Dune"}`.

### Crea un progetto di prova

Lo mettiamo sulla Scrivania, **fuori** dal progetto dei collezionisti, così puoi romperlo senza paura:

```bash
cd ~/Desktop
curl -f https://start.spring.io/starter.zip \
  -d type=maven-project -d language=java \
  -d bootVersion=4.2.1 -d javaVersion=25 \
  -d groupId=it.esempio -d artifactId=libri -d name=libri \
  -d packageName=it.esempio.libri \
  -d dependencies=web \
  -o libri.zip
unzip libri.zip -d libri
rm libri.zip
code libri
```

[start.spring.io](https://start.spring.io) è il sito di Spring che prepara un progetto vuoto ma già funzionante. Il comando `curl` gli manda le nostre scelte e scarica il risultato:

- ogni `-d` è una scelta: versioni, nome, package. `dependencies=web` chiede solo ciò che serve per rispondere a richieste HTTP: niente database, niente Docker;
- `-o libri.zip` è il file in cui salvarlo;
- `-f` fa fallire il comando se il sito risponde con un errore, invece di salvarlo come se fosse il progetto.

`unzip` lo estrae nella cartella `libri` e `code` la apre in VS Code.

`type=maven-project` indica **Maven**, lo strumento che scarica le librerie, compila e avvia. Il progetto lo contiene già: si usa con il comando `./mvnw` ([guida Maven](maven.md)).

### Il codice

Apri `src/main/java/it/esempio/libri/LibriApplication.java` e sostituisci **tutto** il contenuto. Per comodità mettiamo le classi in un file solo; in un progetto vero ognuna ha il suo.

```java
package it.esempio.libri;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Repository;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@SpringBootApplication
public class LibriApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibriApplication.class, args);
    }
}

record Book(String title) {
}

@Repository
class BookRepository {

    private final List<Book> books = new ArrayList<>();

    Book save(Book book) {
        System.out.println("3. Repository: conservo " + book);
        books.add(book);
        return book;
    }

    List<Book> findAll() {
        return books;
    }
}

@Service
class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }

    Book add(String title) {
        System.out.println("2. Service: controllo il titolo");
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Il titolo è obbligatorio");
        }
        return repository.save(new Book(title.strip()));
    }

    List<Book> findAll() {
        return repository.findAll();
    }
}

@RestController
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping("/books")
    ResponseEntity<Object> add(@RequestBody Book request) {
        System.out.println("1. Controller: arrivata una richiesta " + request);
        try {
            Book book = service.add(request.title());
            System.out.println("4. Controller: rispondo 201");
            return ResponseEntity.status(201).body(book);
        } catch (IllegalArgumentException error) {
            System.out.println("4. Controller: rispondo 400");
            return ResponseEntity.status(400).body(error.getMessage());
        }
    }

    @GetMapping("/books")
    List<Book> findAll() {
        return service.findAll();
    }
}
```

### Cosa è cambiato rispetto al passo 2

Confrontali: **le regole nel service sono identiche**. Le differenze sono queste.

**1. Sono sparite le tre righe con `new`.** Al loro posto ci sono le etichette `@Repository`, `@Service` e `@RestController`: ora le classi le crea e le collega Spring.

**2. `main` contiene una riga sola.** `SpringApplication.run(...)` significa "Spring, parti". `@SpringBootApplication` gli dice di cercare le classi con le etichette a partire da questo package.

**3. Il controller parla HTTP invece che con il terminale:**

| Codice | Significa |
|---|---|
| `@PostMapping("/books")` | Esegui questo metodo quando arriva `POST /books` |
| `@GetMapping("/books")` | Esegui questo metodo quando arriva `GET /books` |
| `@RequestBody Book request` | Prendi il JSON ricevuto e trasformalo in un `Book` |
| `ResponseEntity.status(201).body(book)` | Rispondi con il numero 201 e questo libro |

Non chiami mai tu `add` o `findAll` del controller. Li chiama Spring, quando arriva la richiesta giusta.

**Perché servono tutte queste etichette?** Spring non può indovinare quale metodo riguarda una richiesta. Le etichette sono le risposte alle sue domande:

| Spring si chiede... | Risponde |
|---|---|
| Quale classe si occupa delle richieste HTTP? | `@RestController` |
| Quale metodo chiamo se arriva `POST /books`? | `@PostMapping("/books")` |
| Da dove prendo i dati per il parametro? | `@RequestBody`: dal JSON ricevuto |

Senza etichette il metodo esiste, ma nessuno lo chiama: la risposta è `404`. È come un ufficio senza targa sulla porta: dentro c'è chi lavora, ma nessuno sa di dover bussare lì.

Esiste anche `@Controller`, senza "Rest": serve per i siti in cui il server restituisce pagine HTML. Noi restituiamo dati, quindi usiamo sempre `@RestController`.

**4. Ci sono dei `System.out.println` numerati.** Servono solo per il prossimo passo.

## Passo 5: guardare una richiesta che passa

**Avvia il programma:**

```bash
cd ~/Desktop/libri
./mvnw spring-boot:run
```

Quando leggi `Started LibriApplication` è pronto. **Non torna al prompt, ed è giusto così**: resta acceso in attesa. Si ferma con `Ctrl + C`.

Se invece compare `Port 8080 was already in use`, un altro programma occupa la porta. Spesso è il Catalogo: fermalo con `Ctrl + C` nel suo terminale oppure, se gira in Docker, con `docker compose stop catalog` dalla cartella del progetto.

**Apri un secondo terminale** e aggiungi un libro:

```bash
curl -i http://localhost:8080/books \
  -H 'Content-Type: application/json' \
  -d '{"title": "  Dune "}'
```

`localhost` è il tuo Mac, `8080` la porta su cui ascolta il programma. `-d` allega i dati e rende la richiesta un `POST`, `-H` dice che sono JSON, `-i` mostra anche il numero della risposta. La risposta contiene `201` e:

    {"title":"Dune"}

Ora guarda il **primo** terminale:

    1. Controller: arrivata una richiesta Book[title=  Dune ]
    2. Service: controllo il titolo
    3. Repository: conservo Book[title=Dune]
    4. Controller: rispondo 201

È il viaggio della richiesta. Nota che al controller il titolo arriva con gli spazi e al repository arriva pulito: in mezzo c'è passato il service.

**Ora un titolo vuoto:**

```bash
curl -i http://localhost:8080/books \
  -H 'Content-Type: application/json' \
  -d '{"title": ""}'
```

    1. Controller: arrivata una richiesta Book[title=]
    2. Service: controllo il titolo
    4. Controller: rispondo 400

**Il numero 3 non c'è.** Il service ha fermato tutto, e il repository non ha mai saputo nulla.

**Infine leggi i libri** aprendo nel browser `http://localhost:8080/books`:

    [{"title":"Dune"}]

La `List<Book>` di Java è diventata JSON: anche questo lo fa Spring.

**Un esperimento.** Ferma il programma con `Ctrl + C`, riavvialo e ricarica la pagina: la lista è vuota. I libri stavano nella memoria del programma, e spegnendolo sono spariti. È il problema del prossimo passo.

## Passo 6: un database vero

Vogliamo che i libri restino. Quale classe va cambiata? Quella che conserva: il **repository**.

Per ora questo passo leggilo e basta: lo metterai in pratica nel passo 9.

Useremo **MongoDB**, un database: un programma a parte, che conserva i dati su disco. Li salva come **documenti**, molto simili al JSON, raccolti in **collection**: la collection `books` conterrà tutti i libri.

**Prima**, venti righe con una lista. **Dopo:**

```java
interface BookRepository extends MongoRepository<Book, String> {
}
```

Non manca niente. È un'interfaccia, cioè un elenco di operazioni senza codice. `MongoRepository` contiene già `save`, `findAll`, `findById` e altre, e **il codice per parlare con MongoDB lo crea Spring** all'avvio. `<Book, String>` significa: conserva dei `Book`, e il loro identificatore è una `String`.

Non serve nemmeno `@Repository`: Spring riconosce da solo le interfacce di questo tipo.

L'identificatore serve per distinguere un libro da un altro, quindi lo aggiungiamo a `Book`:

```java
record Book(@Id String id, String title) {
}
```

Nel service cambia solo la creazione del libro. Scriviamo `null` perché l'identificatore lo sceglie MongoDB:

```java
return repository.save(new Book(null, title.strip()));
```

La risposta diventa:

    {"id":"6b32229734010b2cb1c44f40","title":"Dune"}

**Le regole non sono cambiate e il controller nemmeno.** È il vantaggio di aver diviso i compiti nel passo 2.

## Passo 7: prova tu

Lavora sul progetto `libri` del passo 4. Dopo ogni modifica ferma il programma con `Ctrl + C` e riavvialo.

**Esercizio 1.** Rifiuta i titoli più lunghi di 50 caratteri. Prima di scrivere, decidi: in quale classe? Suggerimento: `title.strip().length()`.

**Esercizio 2.** Fai rispondere `GET /books/count` con il numero di libri. Qui servono tutte e tre le classi. Suggerimento: parti dal repository e risali, come fa `findAll`.

<details>
<summary>Soluzione 1</summary>

Nel **service**, perché è una regola. In `add`, dopo il primo `if`:

```java
if (title.strip().length() > 50) {
    throw new IllegalArgumentException("Il titolo può avere al massimo 50 caratteri");
}
```

Il controller non si tocca: sa già trasformare quell'errore in un 400.

</details>

<details>
<summary>Soluzione 2</summary>

In `BookRepository`:

```java
int count() {
    return books.size();
}
```

In `BookService`:

```java
int count() {
    return repository.count();
}
```

In `BookController`:

```java
@GetMapping("/books/count")
int count() {
    return service.count();
}
```

</details>

---

# Seconda parte: gli strumenti di Spring

Il programma funziona, ma non è ancora come lo si scriverebbe in azienda. Continuiamo **sullo stesso progetto `libri`**, sempre un problema alla volta:

| Passo | Problema | Strumento |
|---|---|---|
| [8](#passo-8-un-file-per-ogni-classe) | Tutto in un file solo | Package |
| [9](#passo-9-i-libri-non-devono-sparire) | I libri spariscono al riavvio | Spring Data MongoDB |
| [10](#passo-10-trovare-un-libro-preciso) | Si può solo leggere tutto | `@PathVariable`, `@RequestParam` |
| [11](#passo-11-controllare-ciò-che-arriva) | I controlli scritti a mano si moltiplicano | `@Valid`, oggetti di richiesta e risposta |
| [12](#passo-12-gli-errori-in-un-posto-solo) | Gli errori sono gestiti in ordine sparso | `@RestControllerAdvice` |
| [13](#passo-13-cambiare-un-valore-senza-toccare-il-codice) | Il numero 50 è scritto nel codice | `@ConfigurationProperties` |
| [14](#passo-14-farsi-controllare-dai-test) | Bisogna riprovare tutto a mano | Test |
| [15](#passo-15-rompere-apposta) | Gli errori di avvio spaventano | Leggerli |
| [16](#passo-16-prova-tu) | Ora tocca a te | |

**Come lavorare.** Ogni passo spiega le righe importanti, senza `package` e `import`. Sotto trovi **File completi**, da aprire per copiare il codice o confrontarlo con il tuo. Dopo ogni modifica: `Ctrl + C`, poi `./mvnw spring-boot:run`.

Non farli tutti di fila: meglio fermarsi dopo ogni passo, quando funziona e ti è chiaro.

## Passo 8: un file per ogni classe

**Il problema.** Quattro classi in un file si leggono ancora. Venti no.

**L'idea.** Ogni classe nel suo file, con lo stesso nome. Le classi che parlano di libri stanno insieme in una cartella `book`:

    src/main/java/it/esempio/libri/
        LibriApplication.java        solo l'avvio
        book/
            Book.java
            BookRepository.java
            BookService.java
            BookController.java

Una cartella di codice Java si chiama **package**. La prima riga di ogni file dice dove si trova:

```java
package it.esempio.libri.book;
```

`import` serve a usare classi di **altri** package. `BookService` usa `BookRepository` senza `import`, perché sono nello stesso.

**Attenzione:** Spring cerca le classi nel package di `LibriApplication` e in quelli sotto. `it.esempio.libri.book` è sotto `it.esempio.libri`, quindi va bene. Una classe in `it.esempio.altro` non verrebbe mai trovata.

Ne approfittiamo per tre pulizie:

- via i `System.out.println`, che hanno fatto il loro lavoro;
- il conteggio si chiama `count` in tutte e tre le classi, e restituisce `long`, un intero più grande: è il tipo che userà Spring Data nel prossimo passo;
- `/books` si ripeteva in ogni metodo del controller. Ora sta una volta sola, sopra la classe:

```java
@RestController
@RequestMapping("/books")
class BookController {
```

I metodi aggiungono solo il resto. Spring unisce i due pezzi:

    @RequestMapping sulla classe  +  etichetta sul metodo  =  indirizzo completo

| Sulla classe | Sul metodo | Risponde a |
|---|---|---|
| `/books` | `@PostMapping` | `POST /books` |
| `/books` | `@GetMapping` | `GET /books` |
| `/books` | `@GetMapping("/count")` | `GET /books/count` |

**Perché `@PostMapping` ora è senza percorso?** Perché non c'è niente da aggiungere: `/books` è già scritto sopra la classe.

I primi due hanno lo **stesso indirizzo**, ma non si confondono: li distingue il tipo di richiesta, `POST` o `GET`.

<details>
<summary>File completi</summary>

`LibriApplication.java`

```java
package it.esempio.libri;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class LibriApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibriApplication.class, args);
    }
}
```

`book/Book.java`

```java
package it.esempio.libri.book;

record Book(String title) {
}
```

`book/BookRepository.java`

```java
package it.esempio.libri.book;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Repository;

@Repository
class BookRepository {

    private final List<Book> books = new ArrayList<>();

    Book save(Book book) {
        books.add(book);
        return book;
    }

    List<Book> findAll() {
        return books;
    }

    long count() {
        return books.size();
    }
}
```

`book/BookService.java`

```java
package it.esempio.libri.book;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }

    Book add(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Il titolo è obbligatorio");
        }
        String cleanTitle = title.strip();
        if (cleanTitle.length() > 50) {
            throw new IllegalArgumentException("Il titolo può avere al massimo 50 caratteri");
        }
        return repository.save(new Book(cleanTitle));
    }

    List<Book> findAll() {
        return repository.findAll();
    }

    long count() {
        return repository.count();
    }
}
```

`book/BookController.java`

```java
package it.esempio.libri.book;

import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books")
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<Object> add(@RequestBody Book request) {
        try {
            Book book = service.add(request.title());
            return ResponseEntity.status(201).body(book);
        } catch (IllegalArgumentException error) {
            return ResponseEntity.status(400).body(error.getMessage());
        }
    }

    @GetMapping
    List<Book> findAll() {
        return service.findAll();
    }

    @GetMapping("/count")
    long count() {
        return service.count();
    }
}
```

</details>

**Prova:** riavvia e ripeti le richieste del passo 5. Deve funzionare tutto come prima. Riordinare il codice senza cambiare ciò che fa si chiama **refactoring**.

## Passo 9: i libri non devono sparire

**Il problema.** A ogni riavvio la lista è vuota.

**L'idea.** È il passo 6, stavolta per davvero.

**1. Un MongoDB per le prove**, separato da quello dei collezionisti e su un'altra porta (Docker Desktop deve essere acceso):

```bash
docker run -d --name libri-mongo -p 127.0.0.1:27018:27017 mongo:8.0.40
```

- `run` crea e avvia un container, `-d` lo lascia acceso senza occupare il terminale;
- `--name` gli dà un nome, per ritrovarlo;
- `-p 127.0.0.1:27018:27017` collega la porta 27018 del Mac alla 27017, quella su cui MongoDB ascolta nel container;
- `mongo:8.0.40` è il programma da eseguire, con la versione.

Non ha password, perché è solo per esercitarsi. Si ferma con `docker stop libri-mongo` e si riaccende con `docker start libri-mongo`.

**2. La libreria.** In `pom.xml`, prima di `</dependencies>`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-mongodb</artifactId>
</dependency>
```

Aggiungere una libreria `starter` basta perché Spring Boot la configuri da solo: è il suo vantaggio principale.

**3. L'indirizzo del database.** In `src/main/resources` elimina `application.properties` e crea `application.yaml`:

```yaml
spring:
  application:
    name: libri
  mongodb:
    uri: ${MONGODB_URI:mongodb://localhost:27018/libri}
```

I rientri contano, e si fanno con gli spazi. `${MONGODB_URI:mongodb://...}` significa: usa la variabile d'ambiente `MONGODB_URI`, e se non c'è usa ciò che segue i due punti.

**4. Il codice.** Cambiano `Book` e il repository:

```java
@Document("books")
record Book(@Id String id, String title) {
}
```

```java
interface BookRepository extends MongoRepository<Book, String> {
}
```

- `@Document("books")`: salva questi oggetti nella collection `books`.
- `@Id`: questo campo identifica il libro. Se è `null`, MongoDB ne inventa uno.
- `MongoRepository` offre già questi metodi:

| Metodo | Cosa fa |
|---|---|
| `save(book)` | Crea il libro; se l'id esiste già, lo sostituisce. Restituisce il libro **con l'id**: usa quello |
| `findById(id)` | Cerca per id, restituisce un `Optional` |
| `findAll()` | Restituisce tutto |
| `delete(book)`, `deleteById(id)` | Elimina |
| `count()` | Conta |

Nel service cambia solo `new Book(null, cleanTitle)`.

<details>
<summary>File completi</summary>

`book/Book.java`

```java
package it.esempio.libri.book;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("books")
record Book(@Id String id, String title) {
}
```

`book/BookRepository.java`

```java
package it.esempio.libri.book;

import org.springframework.data.mongodb.repository.MongoRepository;

interface BookRepository extends MongoRepository<Book, String> {
}
```

`book/BookService.java`

```java
package it.esempio.libri.book;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }

    Book add(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Il titolo è obbligatorio");
        }
        String cleanTitle = title.strip();
        if (cleanTitle.length() > 50) {
            throw new IllegalArgumentException("Il titolo può avere al massimo 50 caratteri");
        }
        return repository.save(new Book(null, cleanTitle));
    }

    List<Book> findAll() {
        return repository.findAll();
    }

    long count() {
        return repository.count();
    }
}
```

</details>

**Prova:** aggiungi Dune, riavvia e apri `http://localhost:8080/books`. Questa volta **c'è ancora**.

    [{"id":"6b322bf7d24b51916f42e9a2","title":"Dune"}]

Puoi guardarlo anche direttamente nel database:

```bash
docker exec libri-mongo mongosh --quiet libri --eval 'db.books.find()'
```

    [
      {
        _id: ObjectId('6b322bf7d24b51916f42e9a2'),
        title: 'Dune',
        _class: 'it.esempio.libri.book.Book'
      }
    ]

`docker exec` esegue un comando dentro il container: qui `mongosh`, il terminale di MongoDB, sul database `libri`. `--eval` gli passa l'istruzione e `--quiet` nasconde i messaggi iniziali. `_class` lo aggiunge Spring Data, per ricordare da quale classe Java viene il documento.

## Passo 10: trovare un libro preciso

**Il problema.** Sappiamo solo leggere tutti i libri. Con diecimila, è inutilizzabile.

Servono due cose diverse:

| Richiesta | Significato |
|---|---|
| `GET /books/6b32...` | **Quel** libro, di cui conosco l'identificatore |
| `GET /books?title=du` | I libri che **corrispondono** a una ricerca |

### Un libro solo

```java
@GetMapping("/{id}")
ResponseEntity<Book> findById(@PathVariable String id) {
    Optional<Book> book = service.findById(id);
    if (book.isEmpty()) {
        return ResponseEntity.status(404).build();
    }
    return ResponseEntity.ok(book.get());
}
```

`{id}` è un segnaposto. Se arriva `/books/42`, `@PathVariable` mette `42` nella variabile `id`.

Il libro potrebbe non esistere. Per questo il repository restituisce un `Optional`, una scatola che può essere vuota. Vuota: rispondiamo `404`, cioè "non esiste". Piena: rispondiamo con il contenuto.

`/books/count` funziona ancora: tra `/count` e `/{id}`, Spring sceglie il percorso più preciso.

### La ricerca

`search` **sostituisce** `findAll`, sia nel controller sia nel service. Se li lasci entrambi, due metodi rispondono a `GET /books` e il programma non parte: `Ambiguous mapping`.

```java
@GetMapping
List<Book> search(@RequestParam(defaultValue = "") String title) {
    return service.search(title);
}
```

`@RequestParam` legge ciò che nell'indirizzo sta dopo il `?`. Senza `?title=` vale il testo vuoto, contenuto in ogni titolo: quindi si ottengono tutti i libri, come prima.

E la ricerca nel database? Una riga nel repository, **senza scrivere codice**:

```java
List<Book> findByTitleContainingIgnoreCase(String text);
```

Spring Data legge il nome come una frase: *trova per titolo che contiene, ignorando maiuscole e minuscole*. Altri esempi con lo stesso schema:

| Nome del metodo | Cerca |
|---|---|
| `findByTitle(String title)` | Titolo esattamente uguale |
| `findByYearGreaterThan(int year)` | Anno maggiore di |
| `findByTitleAndYear(String title, int year)` | Entrambe le condizioni |
| `existsByTitle(String title)` | Risponde solo sì o no |

Le due con `year` funzioneranno dal passo 11, quando `Book` avrà anche l'anno.

**Come fa Spring a sapere cosa cercare?** Il criterio glielo dici tu, con il **nome del metodo**. All'avvio Spring legge ogni metodo del repository e taglia il nome in pezzi, perché conosce un elenco fisso di parole:

    findBy    Title        Containing    IgnoreCase        (String text)
      |         |              |             |                  |
    cerca   nel campo      che contiene   senza badare     il testo da cercare
            title di Book                 alle maiuscole

Poi crea lui una classe che implementa l'interfaccia, con dentro la ricerca corrispondente. Quando chiami il metodo con `"du"`, a MongoDB arriva questo:

```json
{ "title": { "$regularExpression": { "pattern": ".*du.*", "options": "i" } } }
```

`.*` vuol dire "qualsiasi testo", quindi "qualcosa, poi du, poi qualcosa"; `i` vuol dire "ignora maiuscole e minuscole". Cambiando il nome cambia la ricerca: `findByYearGreaterThan(2000)` diventa `{ "year": { "$gt": 2000 } }`, dove `$gt` significa "maggiore di".

**Il nome quindi non è libero.** Se scrivi un campo che non esiste, per esempio `findByNome...`, il programma non parte: `No property 'nome' found for type 'Book'`. È un bene: lo scopri all'avvio e non quando qualcuno cerca.

Per vedere le ricerche inviate, avvia il programma con questa variabile:

```bash
LOGGING_LEVEL_ORG_SPRINGFRAMEWORK_DATA_MONGODB_CORE=DEBUG ./mvnw spring-boot:run
```

### Da dove arriva il dato?

Ogni parametro di un controller prende il valore da un punto preciso della richiesta. L'etichetta dice quale:

    GET /books/42            ?title=dune          { "title": "Dune" }
               |                    |                      |
         @PathVariable        @RequestParam          @RequestBody
         parte del percorso   dopo il ?              nel corpo (POST)

| Etichetta | Si usa per |
|---|---|
| `@PathVariable` | Dire **quale** elemento: senza, l'indirizzo non avrebbe senso |
| `@RequestParam` | Cercare, filtrare, scegliere la pagina: spesso è facoltativo |
| `@RequestBody` | Inviare i dati da salvare |

**Errore comune: due metodi con lo stesso percorso.** `@GetMapping("/{id}")` e `@GetMapping("/{name}")` sembrano diversi, ma per Spring sono uguali: "una parola qualsiasi dopo `/books/`".

    GET /books/dune   -->   è un id o un titolo?   -->   Ambiguous handler methods

Il programma parte lo stesso, ma **ogni** richiesta di quel tipo riceve `500`, comprese quelle per id che prima funzionavano. Il nome tra le graffe serve solo a noi. Soluzione: nel percorso va ciò che identifica **un** elemento; ricerche e filtri vanno dopo il `?`, con `@RequestParam`.

**Errore comune: `@RequestParam` al posto di `@PathVariable`.** Il codice si compila, ma `GET /books/42` risponde `400 Bad Request` anche se il libro esiste. Spring vede il `42` nel percorso, ma il metodo gli chiede un `?id=...` che non c'è. Soluzione: se nel percorso c'è `{id}`, il parametro vuole `@PathVariable`.

<details>
<summary>File completi</summary>

`book/BookRepository.java`

```java
package it.esempio.libri.book;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;

interface BookRepository extends MongoRepository<Book, String> {

    List<Book> findByTitleContainingIgnoreCase(String text);
}
```

`book/BookService.java`

```java
package it.esempio.libri.book;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }

    Book add(String title) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Il titolo è obbligatorio");
        }
        String cleanTitle = title.strip();
        if (cleanTitle.length() > 50) {
            throw new IllegalArgumentException("Il titolo può avere al massimo 50 caratteri");
        }
        return repository.save(new Book(null, cleanTitle));
    }

    Optional<Book> findById(String id) {
        return repository.findById(id);
    }

    List<Book> search(String text) {
        return repository.findByTitleContainingIgnoreCase(text);
    }

    long count() {
        return repository.count();
    }
}
```

`book/BookController.java`

```java
package it.esempio.libri.book;

import java.util.List;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books")
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<Object> add(@RequestBody Book request) {
        try {
            Book book = service.add(request.title());
            return ResponseEntity.status(201).body(book);
        } catch (IllegalArgumentException error) {
            return ResponseEntity.status(400).body(error.getMessage());
        }
    }

    @GetMapping
    List<Book> search(@RequestParam(defaultValue = "") String title) {
        return service.search(title);
    }

    @GetMapping("/{id}")
    ResponseEntity<Book> findById(@PathVariable String id) {
        Optional<Book> book = service.findById(id);
        if (book.isEmpty()) {
            return ResponseEntity.status(404).build();
        }
        return ResponseEntity.ok(book.get());
    }

    @GetMapping("/count")
    long count() {
        return service.count();
    }
}
```

</details>

**Prova:**

```bash
curl 'http://localhost:8080/books?title=du'
curl -i http://localhost:8080/books/42
```

Le virgolette attorno all'indirizzo servono perché per zsh `?` ha un significato speciale. La seconda richiesta risponde `404`.

## Passo 11: controllare ciò che arriva

**Il problema.** Ora un libro ha anche l'**anno**, che può mancare ma non può essere negativo. Con dieci campi scriveremmo dieci `if` nel service.

C'è anche un secondo problema. Usiamo `Book` per tre cose: ciò che riceviamo, ciò che salviamo, ciò che rispondiamo. Se domani aggiungessimo a `Book` una nota privata, finirebbe nella risposta e la leggerebbero tutti.

**L'idea.** Tre oggetti per tre scopi:

    AddBookRequest  -->  Book  -->  BookResponse
    ciò che arriva      ciò che      ciò che
                        salvo        rispondo

Quello che arriva e quello che esce si chiamano **DTO** (Data Transfer Object): servono solo a trasportare dati. C'è un terzo vantaggio: si può cambiare ciò che si salva senza rompere chi usa l'API.

**1. La libreria** in `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
```

**2. Ciò che arriva**, con le regole scritte sopra i campi:

```java
record AddBookRequest(
        @NotBlank(message = "Il titolo è obbligatorio") String title,
        @Positive(message = "L'anno deve essere maggiore di zero") Integer year) {
}
```

`@NotBlank`: ci deve essere, e non solo spazi. `@Positive`: maggiore di zero. Se l'anno manca, `@Positive` non protesta: è così che resta facoltativo. Per questo è un `Integer`, che può essere `null`, e non un `int`.

L'`id` non c'è: chi aggiunge un libro non deve poterlo scegliere.

**3. Ciò che rispondo:**

```java
record BookResponse(String id, String title, Integer year) {

    static BookResponse from(Book book) {
        return new BookResponse(book.id(), book.title(), book.year());
    }
}
```

`from` trasforma un `Book` in una risposta. È `static`: si chiama con `BookResponse.from(book)`, senza creare prima una `BookResponse`.

**4. `Book` prende l'anno:** `record Book(@Id String id, String title, Integer year)`.

**5. Il service riceve la richiesta intera**, non più il solo titolo. Il controllo "titolo vuoto" sparisce: ora lo fa `@NotBlank`.

```java
Book add(AddBookRequest request) {
    String cleanTitle = request.title().strip();
```

**6. Nel controller compare `@Valid`:**

```java
ResponseEntity<Object> add(@Valid @RequestBody AddBookRequest request) {
```

`@Valid` è l'interruttore: **senza, le regole vengono ignorate** e nessuno te lo dice. Con `@Valid`, se i dati sono sbagliati Spring risponde `400` e il metodo **non viene nemmeno eseguito**.

Le regole più usate:

| Annotazione | Regola |
|---|---|
| `@NotNull` | Deve esserci |
| `@NotBlank` | Testo presente e non fatto solo di spazi |
| `@Size(max = 100)` | Lunghezza massima |
| `@Positive`, `@PositiveOrZero` | Maggiore di zero; zero o maggiore |
| `@Min(1)`, `@Max(10)` | Limiti numerici |
| `@Valid` su un campo | Controlla anche le regole dell'oggetto contenuto in quel campo |

Tranne `@NotNull` e `@NotBlank`, controllano il valore solo se c'è. **Scrivi sempre `message`**: senza, chi chiama riceve un testo generico come `must not be blank`.

### Quale regola va dove?

| Regola | Dove | Perché |
|---|---|---|
| Il titolo c'è, l'anno è positivo | `AddBookRequest` | Basta guardare il campo |
| Al massimo 50 caratteri **senza gli spazi attorno** | Service | Prima bisogna ripulire il titolo |
| Non esiste già un libro uguale | Service | Bisogna chiedere al database |

Il dubbio si risolve con una domanda: *posso deciderlo guardando solo quel campo, così com'è arrivato?* Se sì, annotazione. Se no, service.

<details>
<summary>File completi</summary>

`book/AddBookRequest.java`

```java
package it.esempio.libri.book;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

record AddBookRequest(
        @NotBlank(message = "Il titolo è obbligatorio") String title,
        @Positive(message = "L'anno deve essere maggiore di zero") Integer year) {
}
```

`book/BookResponse.java`

```java
package it.esempio.libri.book;

record BookResponse(String id, String title, Integer year) {

    static BookResponse from(Book book) {
        return new BookResponse(book.id(), book.title(), book.year());
    }
}
```

`book/Book.java`

```java
package it.esempio.libri.book;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("books")
record Book(@Id String id, String title, Integer year) {
}
```

`book/BookService.java`

```java
package it.esempio.libri.book;

import java.util.List;
import java.util.Optional;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }

    Book add(AddBookRequest request) {
        String cleanTitle = request.title().strip();
        if (cleanTitle.length() > 50) {
            throw new IllegalArgumentException("Il titolo può avere al massimo 50 caratteri");
        }
        return repository.save(new Book(null, cleanTitle, request.year()));
    }

    Optional<Book> findById(String id) {
        return repository.findById(id);
    }

    List<Book> search(String text) {
        return repository.findByTitleContainingIgnoreCase(text);
    }

    long count() {
        return repository.count();
    }
}
```

`book/BookController.java`

```java
package it.esempio.libri.book;

import jakarta.validation.Valid;
import java.util.List;
import java.util.Optional;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/books")
class BookController {

    private final BookService service;

    BookController(BookService service) {
        this.service = service;
    }

    @PostMapping
    ResponseEntity<Object> add(@Valid @RequestBody AddBookRequest request) {
        try {
            Book book = service.add(request);
            return ResponseEntity.status(201).body(BookResponse.from(book));
        } catch (IllegalArgumentException error) {
            return ResponseEntity.status(400).body(error.getMessage());
        }
    }

    @GetMapping
    List<BookResponse> search(@RequestParam(defaultValue = "") String title) {
        return service.search(title).stream()
                .map(BookResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    ResponseEntity<BookResponse> findById(@PathVariable String id) {
        Optional<Book> book = service.findById(id);
        if (book.isEmpty()) {
            return ResponseEntity.status(404).build();
        }
        return ResponseEntity.ok(BookResponse.from(book.get()));
    }

    @GetMapping("/count")
    long count() {
        return service.count();
    }
}
```

</details>

**Prova:**

```bash
curl -i http://localhost:8080/books \
  -H 'Content-Type: application/json' \
  -d '{"title": "", "year": -5}'
```

    {"timestamp":"...","status":400,"error":"Bad Request","path":"/books"}

Il libro è rifiutato, ma la risposta **non dice perché**. È il prossimo problema.

## Passo 12: gli errori in un posto solo

**Il problema.** Guarda il controller: un `try` e `catch` per il titolo lungo, un `if` per il libro che non esiste, e per i campi sbagliati una risposta che non spiega nulla. Tre errori, tre modi diversi. E ogni nuovo metodo dovrebbe ripetere tutto.

**L'idea.** Il service lancia un errore con un nome chiaro. **Una sola classe** trasforma gli errori in risposte.

**1. Gli errori hanno un nome:**

```java
class BookNotFoundException extends RuntimeException {

    BookNotFoundException(String id) {
        super("Nessun libro con id " + id);
    }
}
```

```java
class InvalidBookException extends RuntimeException {

    InvalidBookException(String message) {
        super(message);
    }
}
```

**2. Il service li lancia:**

```java
Book findById(String id) {
    return repository.findById(id)
            .orElseThrow(() -> new BookNotFoundException(id));
}
```

"Dammi il libro, e se la scatola è vuota lancia questo errore." Anche in `add` l'errore cambia nome: `IllegalArgumentException` diventa `InvalidBookException`.

**3. Una classe li traduce in HTTP:**

```java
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
    ProblemDetail invalidRequest(MethodArgumentNotValidException error) {
        String messages = error.getFieldErrors().stream()
                .map(fieldError -> fieldError.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(". "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, messages);
    }
}
```

- `@RestControllerAdvice`: "sorveglia tutti i controller". Se da uno esce un errore, Spring cerca qui chi lo gestisce.
- `@ExceptionHandler`: "questo metodo ne gestisce uno". Quale, lo dice il parametro: `notFound` riceve un `BookNotFoundException`.
- `MethodArgumentNotValidException` è l'errore lanciato da Spring quando `@Valid` trova dati sbagliati. Noi raccogliamo i messaggi che avevamo scritto nelle annotazioni.
- `ProblemDetail` è un formato standard per gli errori: stato, titolo e dettaglio.

**E se il JSON non si riesce nemmeno a leggere?** Una richiesta passa due controlli, in quest'ordine:

| | Cosa fa Spring | Esempio sbagliato | Errore |
|---|---|---|---|
| 1. Lettura | Trasforma il JSON nell'oggetto Java | `"year": "ieri"`, o una graffa mancante | `HttpMessageNotReadableException` |
| 2. Validazione | `@Valid` controlla i valori | titolo vuoto | `MethodArgumentNotValidException` |

Se si ferma al primo, il secondo non parte, e `invalidRequest` non viene chiamato: servirebbe un altro metodo. In `libri` non lo aggiungiamo: Spring risponde comunque `400`, ma senza spiegare il motivo. Il Catalogo ce l'ha, in `CatalogItemExceptionHandler`: risponde con un testo fisso, perché il messaggio originale contiene dettagli interni come i nomi delle classi.

**4. Il controller torna semplicissimo.** I due metodi che gestivano gli errori diventano:

```java
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
BookResponse add(@Valid @RequestBody AddBookRequest request) {
    return BookResponse.from(service.add(request));
}

@GetMapping("/{id}")
BookResponse findById(@PathVariable String id) {
    return BookResponse.from(service.findById(id));
}
```

Niente `try`, niente `if`: ogni metodo descrive solo il caso in cui va tutto bene. `@ResponseStatus(HttpStatus.CREATED)` dice "se finisce senza errori, rispondi 201".

<details>
<summary>File completi</summary>

`book/BookNotFoundException.java`

```java
package it.esempio.libri.book;

class BookNotFoundException extends RuntimeException {

    BookNotFoundException(String id) {
        super("Nessun libro con id " + id);
    }
}
```

`book/InvalidBookException.java`

```java
package it.esempio.libri.book;

class InvalidBookException extends RuntimeException {

    InvalidBookException(String message) {
        super(message);
    }
}
```

`book/BookExceptionHandler.java`

```java
package it.esempio.libri.book;

import java.util.stream.Collectors;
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
    ProblemDetail invalidRequest(MethodArgumentNotValidException error) {
        String messages = error.getFieldErrors().stream()
                .map(fieldError -> fieldError.getDefaultMessage())
                .sorted()
                .collect(Collectors.joining(". "));
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, messages);
    }
}
```

`book/BookController.java`

```java
package it.esempio.libri.book;

import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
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

    @GetMapping("/count")
    long count() {
        return service.count();
    }
}
```

`book/BookService.java`

```java
package it.esempio.libri.book;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private final BookRepository repository;

    BookService(BookRepository repository) {
        this.repository = repository;
    }

    Book add(AddBookRequest request) {
        String cleanTitle = request.title().strip();
        if (cleanTitle.length() > 50) {
            throw new InvalidBookException("Il titolo può avere al massimo 50 caratteri");
        }
        return repository.save(new Book(null, cleanTitle, request.year()));
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    List<Book> search(String text) {
        return repository.findByTitleContainingIgnoreCase(text);
    }

    long count() {
        return repository.count();
    }
}
```

</details>

**Prova** di nuovo la richiesta sbagliata, poi un libro che non esiste:

    {"detail":"Il titolo è obbligatorio. L'anno deve essere maggiore di zero","status":400,"title":"Bad Request"}

    {"detail":"Nessun libro con id 42","status":404,"title":"Not Found"}

Il viaggio di un errore:

    Service lancia BookNotFoundException
        --> attraversa il Controller, che non se ne occupa
            --> BookExceptionHandler lo trasforma in 404

### Come fa Spring a scegliere il metodo giusto?

Nessuno nel nostro codice chiama `notFound`: lo fa Spring, in due momenti.

**1. All'avvio prepara una tabella.** Trova la classe con `@RestControllerAdvice`, guarda i metodi con `@ExceptionHandler` e di ognuno legge il **tipo del parametro**:

| Se arriva un errore di tipo | Chiama |
|---|---|
| `BookNotFoundException` | `notFound` |
| `InvalidBookException` | `invalidBook` |
| `MethodArgumentNotValidException` | `invalidRequest` |

**2. A ogni richiesta** chiama il controller dentro un `try`. Se esce un errore lo prende, ne guarda il tipo, cerca la riga nella tabella e chiama quel metodo, passandogli l'errore:

    throw new BookNotFoundException("42")
                    |
        Spring lo prende con un catch
                    |
        di che tipo è? BookNotFoundException
                    |
        cerca il tipo nella tabella --> notFound
                    |
        chiama notFound(errore) --> 404

Conta solo il tipo. Il nome del metodo è libero: `notFound` potrebbe chiamarsi in qualsiasi altro modo.

Questo programma fa la stessa cosa in piccolo, senza Spring. Salvalo come `Prova.java` ed eseguilo con `java Prova.java`:

```java
import java.util.function.Function;


class SchedaNonTrovata extends RuntimeException {
    SchedaNonTrovata(String id) {
        super("Nessuna scheda con id: " + id);
    }
}

// Il "service": lancia l'errore e non sa chi lo gestirà.
String cercaScheda(String id) {
    throw new SchedaNonTrovata(id);
}

// I due "gestori".
String nonTrovata(RuntimeException errore) {
    return "404 " + errore.getMessage();
}

String datiSbagliati(RuntimeException errore) {
    return "400 " + errore.getMessage();
}

void main() {
    // 1. All'avvio: per ogni tipo di errore, il metodo che lo gestisce.
    Map<Class<?>, Function<RuntimeException, String>> tabella = Map.of(
            SchedaNonTrovata.class, this::nonTrovata,
            IllegalArgumentException.class, this::datiSbagliati);

    // 2. A ogni richiesta: prova, e se arriva un errore cerca il suo tipo nella tabella.
    try {
        IO.println("200 " + cercaScheda("42"));
    } catch (RuntimeException errore) {
        IO.println("Tipo dell'errore: " + errore.getClass().getSimpleName());
        IO.println(tabella.get(errore.getClass()).apply(errore));
    }
}
```

    Tipo dell'errore: SchedaNonTrovata
    404 Nessuna scheda con id: 42

`errore.getClass()` è la chiave di tutto: ogni oggetto Java sa di che tipo è, e basta chiederglielo.

**Casi particolari:**

- **Due metodi adatti:** vince il più preciso. Con un metodo per `RuntimeException` e uno per `BookNotFoundException`, un libro non trovato va al secondo.
- **Due metodi per lo stesso tipo:** Spring non sa scegliere e segnala `Ambiguous @ExceptionHandler method`.
- **Nessun metodo adatto:** per un errore nostro la risposta è `500`.

## Passo 13: cambiare un valore senza toccare il codice

**Il problema.** Il limite di 50 caratteri è scritto nel codice. Per cambiarlo bisogna modificare, ricompilare e pubblicare di nuovo.

**L'idea.** I valori che possono cambiare stanno nella configurazione.

**1. In `application.yaml`:**

```yaml
spring:
  application:
    name: libri
  mongodb:
    uri: ${MONGODB_URI:mongodb://localhost:27018/libri}

books:
  max-title-length: ${MAX_TITLE_LENGTH:50}
```

**2. Una classe che li legge:**

```java
@Validated
@ConfigurationProperties("books")
record BookProperties(@Positive int maxTitleLength) {
}
```

`@ConfigurationProperties("books")` significa "leggi la parte che inizia con `books`". `max-title-length` diventa `maxTitleLength`: Spring converte da solo i due stili. `@Validated` controlla il valore **all'avvio**.

**3. In `LibriApplication`** aggiungi `@ConfigurationPropertiesScan`, che fa cercare a Spring queste classi.

**4. Il service la chiede nel costruttore**, come fa con il repository:

```java
BookService(BookRepository repository, BookProperties properties) {
    this.repository = repository;
    this.properties = properties;
}
```

Non devi fare altro: Spring vede che serve e gliela consegna. È la stessa iniezione delle dipendenze del passo 3.

<details>
<summary>File completi</summary>

`book/BookProperties.java`

```java
package it.esempio.libri.book;

import jakarta.validation.constraints.Positive;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("books")
record BookProperties(@Positive int maxTitleLength) {
}
```

`LibriApplication.java`

```java
package it.esempio.libri;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class LibriApplication {

    public static void main(String[] args) {
        SpringApplication.run(LibriApplication.class, args);
    }
}
```

`book/BookService.java`

```java
package it.esempio.libri.book;

import java.util.List;
import org.springframework.stereotype.Service;

@Service
class BookService {

    private final BookRepository repository;
    private final BookProperties properties;

    BookService(BookRepository repository, BookProperties properties) {
        this.repository = repository;
        this.properties = properties;
    }

    Book add(AddBookRequest request) {
        String cleanTitle = request.title().strip();
        if (cleanTitle.length() > properties.maxTitleLength()) {
            throw new InvalidBookException(
                    "Il titolo può avere al massimo " + properties.maxTitleLength() + " caratteri");
        }
        return repository.save(new Book(null, cleanTitle, request.year()));
    }

    Book findById(String id) {
        return repository.findById(id)
                .orElseThrow(() -> new BookNotFoundException(id));
    }

    List<Book> search(String text) {
        return repository.findByTitleContainingIgnoreCase(text);
    }

    long count() {
        return repository.count();
    }
}
```

</details>

**Prova** a cambiare il limite solo per questo avvio:

```bash
MAX_TITLE_LENGTH=10 ./mvnw spring-boot:run
```

"Il nome della rosa" ora viene rifiutato, con il messaggio `Il titolo può avere al massimo 10 caratteri`. Il codice non è cambiato.

È così che lo stesso programma gira sul tuo Mac e su un server: cambia solo la configurazione.

## Passo 14: farsi controllare dai test

**Il problema.** A ogni modifica dovresti ripetere a mano tutte le prove. Dopo un po' si smette, ed è lì che entrano gli errori. Ricordi quello degli spazi, contati nella lunghezza del titolo?

**L'idea.** Un **test** è codice che prova altro codice. Si scrive una volta e si riesegue per sempre.

Ogni test ha tre momenti: **preparo, eseguo, controllo**.

### Un test veloce, per le regole

Crea `src/test/java/it/esempio/libri/book/BookServiceTest.java`. I test stanno nello stesso package del codice che provano, ma sotto `src/test`:

```java
package it.esempio.libri.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BookServiceTest {

    private final BookRepository repository = mock(BookRepository.class);
    private final BookService service = new BookService(repository, new BookProperties(10));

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
}
```

Vogliamo provare solo le **regole**, quindi non serve MongoDB. Al suo posto mettiamo un **mock**, un repository finto: `mock(...)` lo crea, `when(...).thenAnswer(...)` gli dice come comportarsi, cioè "quando ti chiedono di salvare qualcosa, restituiscilo così com'è".

È possibile perché il service **riceve** il repository dal costruttore: noi gliene diamo uno finto e lui non se ne accorge. Se lo creasse da solo con `new`, non potremmo. Ecco un altro motivo per l'iniezione delle dipendenze.

`new BookProperties(10)` imposta il limite a 10, così i titoli di prova restano corti.

```bash
./mvnw test -Dtest=BookServiceTest
```

    Tests run: 3, Failures: 0, Errors: 0, Skipped: 0

**Ora rimetti l'errore degli spazi.** Nel service cambia `cleanTitle.length()` in `request.title().length()` e rilancia:

    BookServiceTest.doesNotCountSpacesAroundTheTitle:31 » InvalidBook Il titolo può avere al massimo 10 caratteri
    Tests run: 3, Failures: 0, Errors: 1, Skipped: 0
    BUILD FAILURE

Il test `doesNotCountSpacesAroundTheTitle` lo scopre in pochi secondi. Rimetti a posto il codice.

### Un test completo, dall'HTTP al database

Il test veloce non può dirci se la richiesta arriva davvero in MongoDB. Per questo ne serve uno che usa tutto. Le librerie in `pom.xml`:

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-testcontainers</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers-junit-jupiter</artifactId>
    <scope>test</scope>
</dependency>
<dependency>
    <groupId>org.testcontainers</groupId>
    <artifactId>testcontainers-mongodb</artifactId>
    <scope>test</scope>
</dependency>
```

`<scope>test</scope>` significa che servono solo ai test e non finiscono nel programma.

Nella stessa cartella dell'altro test crea `BookApiTest.java`:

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
}
```

- `@SpringBootTest` avvia l'intera applicazione.
- `@Testcontainers` e `@Container` accendono un MongoDB **temporaneo** in Docker e poi lo eliminano. I tuoi dati non vengono toccati.
- `@ServiceConnection` dice a Spring di usare quel MongoDB al posto di quello di `application.yaml`.
- `@AutoConfigureMockMvc` prepara `MockMvcTester`, che invia le richieste come `curl`.
- `@BeforeEach` viene eseguito prima di ogni test: si parte sempre senza libri, così un test non influenza l'altro.
- `@Autowired` chiede un bean a Spring. Si usa nei test; nel resto del codice si passa dal costruttore.

Con Docker Desktop acceso, `verify` compila ed esegue **tutti** i test:

```bash
./mvnw verify
```

    Tests run: 7, Failures: 0, Errors: 0, Skipped: 0
    BUILD SUCCESS

Sono i 3 test veloci, i 3 completi e `LibriApplicationTests`, creato insieme al progetto: controlla solo che il programma si avvii.

### Quale scegliere?

| Domanda | Test |
|---|---|
| La regola è giusta, anche nei casi strani? | Veloce, sul service |
| I pezzi lavorano bene insieme? | Completo, sull'API |

Molti test veloci e pochi completi, perché i secondi sono più lenti.

## Passo 15: rompere apposta

Quando Spring non parte, stampa decine di righe. Impariamo a leggerle provocando gli errori **di proposito**. Dopo ogni prova rimetti a posto.

**1. Togli `@Service` da `BookService`** e avvia:

    APPLICATION FAILED TO START

    Parameter 0 of constructor in it.esempio.libri.book.BookController required a bean of type 'it.esempio.libri.book.BookService' that could not be found.

Tradotto: "il costruttore di `BookController` vuole un `BookService`, ma non ne ho nessuno". Senza etichetta, Spring non sa di doverlo creare.

**2. Sbaglia un nome nel repository:** `findByTitelContainingIgnoreCase`, sia lì sia nel service.

    Caused by: ...PropertyReferenceException: No property 'titel' found for type 'Book'; Did you mean 'title'

Spring Data legge il nome del metodo, cerca un campo `titel` e non lo trova. Suggerisce anche la correzione.

**3. Configurazione sbagliata:** `MAX_TITLE_LENGTH=0 ./mvnw spring-boot:run`

    APPLICATION FAILED TO START

    Property: books.maxTitleLength
    Value: "0"
    Reason: deve essere superiore a 0

Meglio un programma che non parte di uno che rifiuta tutti i titoli senza che nessuno capisca perché.

**4. Spegni il database** mentre il programma è acceso: `docker stop libri-mongo`, poi `curl -i http://localhost:8080/books`. Per 30 secondi non succede niente, poi:

    {"timestamp":"...","status":500,"error":"Internal Server Error","path":"/books"}

Nel terminale del programma c'è la causa: `MongoTimeoutException: Timed out while waiting for a server`. Il programma ha cercato MongoDB per mezzo minuto e poi si è arreso. Con `docker start libri-mongo` torna a funzionare da solo.

### Il metodo, in tre mosse

1. Cerca `APPLICATION FAILED TO START`: se c'è, la spiegazione è subito sotto.
2. Altrimenti cerca l'**ultimo** `Caused by:`. Di solito è la causa vera.
3. Cerca il **tuo** package, `it.esempio`: indica il punto del tuo codice.

Tutte le altre righe, quasi sempre, si possono ignorare.

### Se il programma parte ma fa la cosa sbagliata

Qui non c'è un errore da leggere: bisogna guardare i valori mentre il codice gira. È il lavoro del **debugger**, che ferma il programma su una riga scelta da te.

1. In `BookService` fai clic a sinistra del numero di una riga di `add`: compare un punto rosso, il **breakpoint**.
2. Ferma il programma nel terminale e riavvialo da VS Code: apri `LibriApplication` e premi `Debug`, la scritta sopra `main`.
3. Aggiungi un libro con `curl`. Il programma si ferma su quella riga e a sinistra vedi il valore di ogni variabile.
4. `F10` esegue la riga e passa alla successiva, `F5` riprende fino al prossimo breakpoint.

`curl` intanto resta in attesa: è normale, la risposta arriva quando fai riprendere il programma.

## Passo 16: prova tu

**Esercizio.** Aggiungi `DELETE /books/{id}`, che elimina un libro:

- se esiste, risponde `204`, cioè "fatto, non ho niente da restituire";
- se non esiste, risponde `404`.

Poi scrivi due test in `BookApiTest`, uno per caso.

Suggerimenti:

- esiste `@DeleteMapping`, e per la risposta `HttpStatus.NO_CONTENT`;
- il repository ha già `delete(book)`;
- per il `404` **non serve scrivere quasi nulla**: guarda cosa fa già `findById` nel service.

Per provarlo:

```bash
curl -i -X DELETE http://localhost:8080/books/ID-DEL-LIBRO
```

<details>
<summary>Soluzione: service e controller</summary>

In `BookService`:

```java
void delete(String id) {
    Book book = findById(id);
    repository.delete(book);
}
```

`findById` lancia già `BookNotFoundException`, e `BookExceptionHandler` la trasforma in `404`. Per questo basta così.

In `BookController`:

```java
@DeleteMapping("/{id}")
@ResponseStatus(HttpStatus.NO_CONTENT)
void delete(@PathVariable String id) {
    service.delete(id);
}
```

</details>

<details>
<summary>Soluzione: test</summary>

```java
@Test
void deletesABook() {
    Book book = repository.save(new Book(null, "Dune", 1965));

    assertThat(http.delete().uri("/books/" + book.id())).hasStatus(204);

    assertThat(repository.count()).isZero();
}

@Test
void answers404WhenDeletingAnUnknownBook() {
    assertThat(http.delete().uri("/books/does-not-exist")).hasStatus(404);
}
```

</details>

Tieni il progetto e il suo database: servono per la terza parte.

# Tutto in una pagina

    richiesta --> Controller --> Service --> Repository --> MongoDB
    risposta  <-- Controller <-- Service <-- Repository <--
                      ^
                      |  se qualcosa va storto
              BookExceptionHandler

| Classe | Cosa fa | Etichetta |
|---|---|---|
| `BookController` | Riceve la richiesta e dà la risposta | `@RestController` |
| `BookService` | Contiene le regole | `@Service` |
| `BookRepository` | Conserva e ritrova i dati | nessuna: `extends MongoRepository` |
| `Book` | Il libro salvato | `@Document` |
| `AddBookRequest` | Ciò che arriva, con i controlli | `@NotBlank`, `@Positive`... |
| `BookResponse` | Ciò che si risponde | nessuna |
| `BookExceptionHandler` | Trasforma gli errori in risposte | `@RestControllerAdvice` |
| `BookProperties` | Legge la configurazione | `@ConfigurationProperties` |

| Parola | Significato |
|---|---|
| **Spring** | Crea gli oggetti, li collega e chiama il controller quando arriva una richiesta |
| **Spring Boot** | Spring già configurato in base alle librerie presenti |
| **Bean** | Un oggetto creato da Spring |
| **Iniezione delle dipendenze** | Ricevere nel costruttore ciò che serve |
| **Annotazione** | Un'etichetta con `@` che Spring legge |

Nel nostro **Catalogo** ritroverai questi stessi pezzi, con le schede di monete e manga al posto dei libri.

**Il prossimo passo è la [terza parte](spring-boot-parte-3.md).** Per cercare un dettaglio c'è la [guida di riferimento](spring-boot-riferimento.md). Il diario del progetto è [lì in fondo](spring-boot-riferimento.md#10-diario-del-progetto).
