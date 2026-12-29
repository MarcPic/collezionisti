# OpenAPI

Prima di questa guida servono: cos'è un'API ([Postman](postman.md#1-a-cosa-serve)) e cosa sono le [annotazioni](java.md#annotazioni), le parole che iniziano con `@`.

Indice:

1. [A cosa serve](#1-a-cosa-serve)
2. [Come funziona](#2-come-funziona)
3. [Vedere il manuale del Catalogo](#3-vedere-il-manuale-del-catalogo)
4. [Aiutare springdoc quando non basta](#4-aiutare-springdoc-quando-non-basta)
5. [Problemi comuni](#5-problemi-comuni)
6. [Diario del progetto](#6-diario-del-progetto)

## 1. A cosa serve

**Il problema.** Un collega deve usare il Catalogo e non ha mai visto il codice. Ti chiede: a quale indirizzo mando la richiesta? Il campo si chiama `country` o `paese`? L'anno è obbligatorio? Quali categorie posso usare?

Potresti scrivergli un documento a mano, ma a ogni modifica del codice dovresti ricordarti di cambiare anche quello.

**L'idea.** Le risposte sono già nel codice:

| Domanda | Dove sta la risposta |
|---|---|
| A quale indirizzo? | `@PostMapping`, `@RequestMapping` |
| Come si chiama il campo? | `String country` |
| È obbligatorio? | `@NotBlank`, `@NotNull` |
| Quali categorie? | `enum Category { COIN, MANGA }` |

Un programma le legge da lì e crea il manuale. **OpenAPI è il modo standard di scrivere il manuale di un'API.** È come il menu di un ristorante: dice cosa puoi ordinare e come, senza farti entrare in cucina.

Un esempio pubblico, da guardare senza installare niente: <https://petstore.swagger.io>.

Il Catalogo funziona anche senza. Il manuale serve a chi lo usa: per noi sarà Angular.

## 2. Come funziona

    @GetMapping, @NotBlank, record...
          |  springdoc legge il codice all'avvio del servizio
          v
    /v3/api-docs            il file OpenAPI, in JSON, per i programmi
          |  Swagger UI lo disegna
          v
    /swagger-ui.html        una pagina web, per le persone

- **springdoc** è la libreria che ricava il file dal codice. Spring Boot non lo fa da solo, quindi è una dipendenza in più nel `pom.xml`. Ha un numero di versione scritto da noi, perché non fa parte di Spring Boot.
- **Swagger UI** è la pagina che mostra il file. È compresa in springdoc.

Per esempio, da questo codice:

```java
record CoinDetails(
    @NotBlank(message = "Il paese è obbligatorio")
    String country) {
}
```

springdoc ricava questo:

```json
"CoinDetails": {
  "type": "object",
  "properties": { "country": { "type": "string", "minLength": 1 } },
  "required": ["country"]
}
```

`required` e `minLength` vengono da `@NotBlank`.

## 3. Vedere il manuale del Catalogo

Se il Catalogo è già acceso sul Mac, passa agli indirizzi qui sotto. Altrimenti avvialo in un container: serve il file `.env`, che si crea [la prima volta](docker.md#la-prima-volta). Dalla cartella `collezionisti`, con Docker Desktop acceso:

```bash
docker compose up -d --build --wait catalog
```

Le opzioni sono spiegate nella [guida Docker](docker.md#5-uso-quotidiano). Se la pagina non si apre subito, aspetta qualche secondo: Spring sta ancora partendo. Gli indirizzi da aprire nel browser:

| Indirizzo | Cosa mostra |
|---|---|
| `http://localhost:8080/swagger-ui.html` | La pagina con le sei operazioni: creare, leggere, elencare, cercare, modificare, eliminare |
| `http://localhost:8080/v3/api-docs` | Il file OpenAPI da cui nasce la pagina |

Clicca su un'operazione per vedere i dati richiesti e le risposte possibili. **Try it out** e poi **Execute** inviano una richiesta vera: una `DELETE` da qui elimina davvero la scheda.

## 4. Aiutare springdoc quando non basta

springdoc guarda come sono **dichiarati** i metodi: nome, parametri, annotazioni, tipo restituito. Non esegue ciò che c'è dentro.

### Gli errori

All'inizio il manuale di `GET /api/v1/items/{id}` elencava solo `200`. Il `404` era scritto dentro il metodo, dove springdoc non guarda. In `CatalogItemExceptionHandler` lo abbiamo aggiunto sopra:

```java
@ExceptionHandler
@ResponseStatus(HttpStatus.NOT_FOUND)
ProblemDetail notFound(CatalogItemNotFoundException error) {
    return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, error.getMessage());
}
```

I due stati devono essere uguali. Un errore nuovo vuole entrambi.

**Un difetto accettato:** gli errori compaiono su tutte le operazioni, quindi anche `POST` mostra un `404` che non arriva mai. L'alternativa è `@ApiResponse` su ogni metodo del controller, ma aggiungendola il `200` sparisce dal manuale e va riscritto a mano anche quello.

### Pagina, grandezza e ordine

`Pageable`, l'oggetto che dice quale pagina dell'elenco vuoi ([passo 22](spring-boot-parte-3.md#passo-22-diecimila-libri)), è uno solo, ma chi chiama scrive tre parametri: `?page=0&size=5&sort=name`. Senza aiuto il manuale mostrava un unico parametro obbligatorio, `pageable`. `@ParameterObject` dice a springdoc di elencare i campi uno per uno:

```java
@ParameterObject @PageableDefault(size = 20, sort = {"name", "id"}) Pageable pageable
```

Cambia solo il manuale, non il comportamento dell'elenco.

## 5. Problemi comuni

| Problema | Causa e soluzione |
|---|---|
| `/swagger-ui.html` risponde `404` | Il container ha ancora l'immagine vecchia: ripeti il comando con `--build` |
| Un errore non compare nel manuale | Manca `@ResponseStatus` sul metodo che lo gestisce: [gli errori](#gli-errori) |
| All'avvio compare `SpringDoc /v3/api-docs endpoint is enabled by default` | È un promemoria, non un errore: ricorda che il manuale è visibile a chiunque raggiunga il servizio |

## 6. Diario del progetto

### 29 dicembre 2026: il manuale del Catalogo

Issue 27, branch `27-openapi`.

- Aggiunta la dipendenza `springdoc-openapi-starter-webmvc-ui` 3.3.1. Senza altro codice il manuale elencava già tutte le operazioni, ma non gli errori, e descriveva male le pagine: corretti entrambi.
- `ApiDocumentationTest` controlla che la pagina si apra e che le due correzioni restino.
- **Da decidere nella fase 2, con la sicurezza:** chi può vedere il manuale. Si può spegnere con le proprietà `springdoc.api-docs.enabled` e `springdoc.swagger-ui.enabled`.
