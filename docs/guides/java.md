# Java

Per chi conosce le basi della programmazione ma non ha mai usato davvero Java. Contiene solo ciò che serve nel progetto.

Indice:

1. [Provare Java in fretta](#1-provare-java-in-fretta)
2. [Cosa c'è di diverso dal Java dell'università](#2-cosa-cè-di-diverso-dal-java-delluniversità)
3. [Tipi, null e uguaglianza](#3-tipi-null-e-uguaglianza)
4. [Classi e oggetti](#4-classi-e-oggetti)
5. [Record](#5-record)
6. [Enum](#6-enum)
7. [Interfacce](#7-interfacce)
8. [Liste, mappe e stream](#8-liste-mappe-e-stream)
9. [Optional](#9-optional)
10. [Eccezioni](#10-eccezioni)
11. [Denaro: BigDecimal](#11-denaro-bigdecimal)
12. [Convenzioni sui nomi](#12-convenzioni-sui-nomi)
13. [Esercizio](#13-esercizio)
14. [Diario del progetto](#14-diario-del-progetto)

## 1. Provare Java in fretta

Crea un file `Prova.java` **fuori dal progetto**, per esempio sulla Scrivania:

```text
void main() {
    IO.println("Ciao");
}
```

Eseguilo dal terminale, nella cartella in cui si trova:

```bash
java Prova.java
```

Gli esempi di questa guida si possono incollare tra le parentesi graffe di `main`, anche le classi e i record. Alcuni usano elementi definiti negli esempi precedenti: in quel caso incolla anche quelli. Per vedere un valore aggiungi `IO.println(nome);`.

Questa forma breve va bene per le prove. Nel progetto ogni file contiene una classe, un record, un enum o un'interfaccia, e il file ha lo stesso nome.

Per provare al volo una singola riga c'è anche `jshell`, che la esegue appena premi Invio (`/exit` per uscire). È meno adatto agli esempi su più righe, perché può considerare finita l'istruzione troppo presto.

## 2. Cosa c'è di diverso dal Java dell'università

| Java di una volta | Oggi, nel nostro progetto |
|---|---|
| Classi con decine di `getX` e `setX` | `record` |
| Oggetti che si modificano di continuo | Oggetti che non cambiano: se serve una modifica se ne crea uno nuovo |
| Lunghe gerarchie con `extends` | Classi piccole che ne usano altre |
| Cicli `for` per ogni operazione | Stream, quando rendono il codice più chiaro |
| `null` per dire "non trovato" | `Optional` |
| `new` per collegare le classi tra loro | Lo fa Spring, tramite il costruttore |

## 3. Tipi, null e uguaglianza

Java controlla i tipi **prima** di eseguire: se assegni un testo a un numero, il programma non si compila.

```java
int year = 2015;
String name = "2 euro commemorativo";
boolean rare = false;
var country = "Italia";
```

`var` lascia dedurre il tipo al compilatore. Il tipo resta fisso: `country` sarà sempre una `String`.

### Primitivi e oggetti

`int`, `long`, `boolean` e `double` sono **primitivi**: hanno sempre un valore. `Integer`, `Long` e `Boolean` sono le versioni a oggetti e possono essere `null`, cioè assenti.

```java
Integer unknownYear = null;
```

Per un anno che può essere sconosciuto serve `Integer`.

### null

`null` significa "nessun oggetto". Usarlo come se fosse un oggetto causa l'errore più famoso di Java, `NullPointerException`:

```text
String title = null;
title.length();
```

### Uguaglianza

`==` tra oggetti chiede "sono **lo stesso** oggetto in memoria?". `equals` chiede "hanno **lo stesso contenuto**?".

```java
String a = new String("moneta");
String b = new String("moneta");
boolean sameObject = (a == b);
boolean sameContent = a.equals(b);
```

`sameObject` è `false`, `sameContent` è `true`. **Per testi e oggetti usa `equals`.** `==` va bene per i primitivi, gli enum e il confronto con `null`.

## 4. Classi e oggetti

```java
class Counter {

    private int value;

    void increment() {
        value++;
    }

    int value() {
        return value;
    }
}

Counter counter = new Counter();
counter.increment();
counter.increment();
```

`Counter` è il modello, `counter` un oggetto costruito da quel modello. `value` è `private`: da fuori si può cambiare solo con `increment()`, quindi la classe controlla i propri dati.

| Parola | Significato |
|---|---|
| `private` | Visibile solo nella classe |
| (nessuna parola) | Visibile nello stesso package: la nostra scelta normale |
| `public` | Visibile ovunque |
| `final` | Non si può riassegnare |
| `static` | Appartiene alla classe, non al singolo oggetto |

## 5. Record

Per gli oggetti che contengono solo dati:

```java
record Book(String title, Integer year) {
}

Book book = new Book("Il nome della rosa", 1980);
String title = book.title();
boolean equalBooks = book.equals(new Book("Il nome della rosa", 1980));
```

Con una riga ottieni costruttore, metodi di lettura, `equals`, `hashCode` e `toString`. `equalBooks` è `true`, perché i record si confrontano per contenuto.

Un record non si modifica. Per "cambiarlo" se ne crea uno nuovo:

```java
Book corrected = new Book(book.title(), 1981);
```

Può contenere metodi, e un controllo eseguito a ogni creazione:

```java
record Page(int number) {

    Page {
        if (number < 1) {
            throw new IllegalArgumentException("Page number must be positive");
        }
    }

    Page next() {
        return new Page(number + 1);
    }
}

Page second = new Page(1).next();
```

## 6. Enum

Un tipo con un elenco chiuso di valori:

```java
enum Status { DRAFT, PUBLISHED, ARCHIVED }

Status status = Status.PUBLISHED;
```

Con una `String` potresti scrivere `"PUBLISHD"` e nessuno se ne accorgerebbe. Con un enum il programma non si compila.

Si combina bene con `switch`, che restituisce un valore:

```java
String label = switch (status) {
    case DRAFT -> "Bozza";
    case PUBLISHED -> "Pubblicato";
    case ARCHIVED -> "Archiviato";
};
```

Se aggiungi un valore all'enum e dimentichi un caso qui, il compilatore ti avvisa.

## 7. Interfacce

Dichiarano cosa si può fare, non come:

```java
interface Greeter {
    String greet(String name);
}

class ItalianGreeter implements Greeter {

    @Override
    public String greet(String name) {
        return "Ciao, " + name;
    }
}

Greeter greeter = new ItalianGreeter();
String message = greeter.greet("Anna");
```

`@Override` chiede al compilatore di verificare che il metodo esista davvero nell'interfaccia.

Nel progetto le useremo soprattutto per i repository, dove l'implementazione la scrive Spring. Per una classe normale con una sola implementazione l'interfaccia è un file in più senza vantaggi.

### "È un" oppure "ha un"

Una moneta ha un paese, un manga ha un volume. Ci sono due modi per dirlo.

**Ereditarietà, "è un":** la moneta *è un* pezzo, quindi ci sono tanti tipi quante le categorie. Un record non può usare `extends`: può essere "figlio" solo di un'interfaccia.

**Composizione, "ha un":** c'è un tipo solo, che *ha* un gruppo di dati dentro.

```text
ereditarietà                 composizione

      Piece                  Item
     /     \                  ├─ name
  Coin    Manga               ├─ coin  → CoinDetails   (country)
                              └─ manga → MangaDetails  (volume)
```

```java
interface Piece { String name(); }
record Coin(String name, String country) implements Piece { }

record CoinDetails(String country) { }
record Item(String name, CoinDetails coin) { }

Piece piece = new Coin("2 euro", "Italia");
Item item = new Item("2 euro", new CoinDetails("Italia"));

IO.println(piece.name());
IO.println(item.coin().country());
```

Stampa `2 euro` e `Italia`. Se aggiungi `piece.country()` non si compila: `Piece` promette solo `name()`, e per arrivare al paese devi prima controllare che il pezzo sia una `Coin`.

L'ereditarietà conviene quando i figli **si comportano** in modo diverso; la composizione quando cambiano solo i **dati**.

## 8. Liste, mappe e stream

```java
List<String> titles = List.of("Dune", "Emma", "Ulisse");
Map<String, Integer> years = Map.of("Dune", 1965, "Emma", 1815);

int size = titles.size();
String first = titles.get(0);
Integer duneYear = years.get("Dune");
```

`List.of` e `Map.of` creano raccolte **non modificabili**. Per aggiungere elementi serve `ArrayList`:

```java
List<String> wishlist = new ArrayList<>();
wishlist.add("Dune");
```

Uno **stream** descrive una serie di trasformazioni:

```java
List<Book> library = List.of(
        new Book("Dune", 1965),
        new Book("Emma", 1815),
        new Book("Ulisse", 1922));

List<String> modernTitles = library.stream()
        .filter(item -> item.year() > 1900)
        .map(item -> item.title())
        .toList();
```

Si legge: prendi i libri, tieni quelli dopo il 1900, di ognuno prendi il titolo, raccogli in una lista. Il risultato è `[Dune, Ulisse]`.

`item -> item.title()` è una **lambda**, una funzione senza nome: a sinistra il parametro, a destra il risultato. Si può abbreviare in `Book::title`, che significa la stessa cosa.

Se uno stream diventa difficile da leggere, un ciclo `for` va benissimo:

```java
for (Book item : library) {
    System.out.println(item.title());
}
```

## 9. Optional

Una scatola che contiene un valore oppure è vuota. Chi la riceve è costretto a pensare al caso "non c'è":

```java
Optional<Book> found = library.stream()
        .filter(item -> item.title().equals("Dune"))
        .findFirst();

Optional<Book> missing = library.stream()
        .filter(item -> item.title().equals("Moby Dick"))
        .findFirst();

String foundTitle = found.map(Book::title).orElse("Sconosciuto");
String missingTitle = missing.map(Book::title).orElse("Sconosciuto");
```

`foundTitle` vale `Dune`, `missingTitle` vale `Sconosciuto`.

| Metodo | Cosa fa |
|---|---|
| `isPresent()` | Dice se c'è un valore |
| `orElse(x)` | Il valore, oppure `x` |
| `orElseThrow(() -> ...)` | Il valore, oppure lancia l'errore |
| `map(...)` | Trasforma il valore, se c'è |

Si usa come **risultato** di un metodo, non per i campi o i parametri.

**L'errore più comune: dimenticarsi di aprire la scatola.** Nel Catalogo `repository.findById(id)` restituisce una scatola, ma il metodo promette una scheda:

```java
CatalogItem findById(String id) {
    return repository.findById(id);
}
```

Il codice non si compila: VS Code segnala `Type mismatch: cannot convert from Optional<CatalogItem> to CatalogItem`, Maven `incompatible types`. Vogliono dire la stessa cosa: "mi hai promesso una scheda e mi dai una scatola". Bisogna aprirla e decidere cosa fare se è vuota:

```java
CatalogItem findById(String id) {
    return repository.findById(id)
            .orElseThrow(() -> new CatalogItemNotFoundException(id));
}
```

    repository.findById(id)   -->   Optional<CatalogItem>
                                          |
                                     orElseThrow
                                      /        \
                                  piena        vuota
                                    |            |
                               CatalogItem    lancia CatalogItemNotFoundException

`() -> new ...` è un'istruzione tenuta pronta: viene eseguita solo se la scatola è vuota.

## 10. Eccezioni

```java
class BookNotFoundException extends RuntimeException {

    BookNotFoundException(String title) {
        super("Book not found: " + title);
    }
}

String description;
try {
    description = missing.orElseThrow(() -> new BookNotFoundException("Moby Dick")).title();
} catch (BookNotFoundException exception) {
    description = exception.getMessage();
}
```

`missing` è la scatola vuota della sezione 9, quindi `description` vale `Book not found: Moby Dick`. `orElseThrow` lancia l'errore, `try` e `catch` lo intercettano; per lanciarlo direttamente si scrive `throw new ...`. `super(...)` passa il messaggio alla classe da cui si eredita.

Java distingue due famiglie:

- quelle che estendono `RuntimeException`: il compilatore non obbliga a gestirle. Sono quelle che scriveremo noi;
- le altre, come `IOException`: chi chiama deve gestirle o dichiararle con `throws`.

Regole pratiche:

- nel progetto gli errori si gestiscono in un punto solo, `@RestControllerAdvice`: raramente serve `try`;
- mai un `catch` vuoto, perché nasconde il problema.

## 11. Denaro: BigDecimal

`double` rappresenta molti decimali in modo approssimato:

```java
double wrong = 0.1 + 0.2;
BigDecimal right = new BigDecimal("0.1").add(new BigDecimal("0.2"));
```

`wrong` vale `0.30000000000000004`, `right` vale `0.3`. Per i soldi si usa `BigDecimal`, sempre costruito **da un testo**.

Due trappole:

```java
BigDecimal two = new BigDecimal("2");
BigDecimal twoWithDecimals = new BigDecimal("2.00");

boolean equalScale = two.equals(twoWithDecimals);
boolean equalAmount = two.compareTo(twoWithDecimals) == 0;
```

- `equalScale` è `false`, perché `equals` considera anche il numero di decimali. Per confrontare importi si usa `compareTo`, che restituisce 0 se sono uguali.
- `BigDecimal` non si modifica: `add` restituisce un **nuovo** valore. Scrivere `two.add(right);` senza usare il risultato non ha effetto.

Un importo da solo è ambiguo: `2` di cosa? Serve anche la valuta.

## 12. Convenzioni sui nomi

| Cosa | Stile | Esempio |
|---|---|---|
| Classi, record, enum, interfacce | Iniziale maiuscola | `BookService` |
| Metodi e variabili | Iniziale minuscola | `findById` |
| Costanti e valori degli enum | Tutto maiuscolo | `MAX_SIZE` |
| Package | Tutto minuscolo | `it.collezionisti.catalog` |

In VS Code: `Cmd + clic` apre la definizione, `F2` rinomina ovunque, `Cmd + .` propone correzioni.

## 13. Esercizio

Crea `Esercizio.java` **fuori dal progetto**, per esempio sulla Scrivania, ed eseguilo con `java Esercizio.java`. Parti da qui:

```text
enum Genre { NOVEL, ESSAY }

record Book(String title, Genre genre, Integer year) {
}

void main() {
    List<Book> books = List.of(
            new Book("Dune", Genre.NOVEL, 1965),
            new Book("Emma", Genre.NOVEL, 1815),
            new Book("Le mie prigioni", Genre.ESSAY, null));

    // 1. Stampa i titoli dei romanzi.
    // 2. Stampa il titolo del libro più vecchio tra quelli con un anno conosciuto.
    // 3. Impedisci di creare un Book con titolo null o vuoto.
}
```

Suggerimenti: per il punto 2 un ciclo `for` va benissimo e l'anno può essere `null`; per il punto 3 guarda la sezione 5 e il metodo `isBlank()`.

<details>
<summary>Una soluzione possibile</summary>

```text
enum Genre { NOVEL, ESSAY }

record Book(String title, Genre genre, Integer year) {

    Book {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("Title is required");
        }
    }
}

void main() {
    List<Book> books = List.of(
            new Book("Dune", Genre.NOVEL, 1965),
            new Book("Emma", Genre.NOVEL, 1815),
            new Book("Le mie prigioni", Genre.ESSAY, null));

    books.stream()
            .filter(book -> book.genre() == Genre.NOVEL)
            .map(Book::title)
            .forEach(IO::println);

    Book oldest = null;
    for (Book book : books) {
        if (book.year() == null) {
            continue;
        }
        if (oldest == null || book.year() < oldest.year()) {
            oldest = book;
        }
    }
    IO.println("Il più vecchio: " + oldest.title());
}
```

</details>

## 14. Diario del progetto

### 28 dicembre 2026: prima modifica

Nel servizio Catalogo abbiamo cambiato una sola riga di Java, la versione di MongoDB usata nei test. I dettagli sono nella [guida Spring Boot](spring-boot-riferimento.md#13-diario-del-progetto).
