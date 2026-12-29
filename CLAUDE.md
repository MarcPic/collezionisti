# Piattaforma per collezionisti

Progetto per esercitarmi in vista di un nuovo lavoro: imparo sviluppando come se fosse un software aziendale destinato alla produzione.
Il nome definitivo del progetto è ancora da scegliere.

## Cosa fa

Ogni utente cataloga i propri pezzi (monete, manga e altro), cerca quelli degli altri e propone scambi.

## Come devi aiutarmi

- Rispondi in italiano.
- Procedi una cosa alla volta: un passo, poi aspetta il mio risultato.
- Spiega il perché prima di proporre codice.
- La prima versione del codice la scrivo io. Dammi indizi e review; scrivi la soluzione completa solo se la chiedo.
- Puoi scrivere tu le parti ripetitive: Dockerfile, configurazioni, dati di prova.
- Lascia a me sicurezza, logica degli scambi e modello dei dati: spiega le alternative e fai review, la decisione è mia.
- Quando scrivi codice tu, spiegami come funziona: devo poterlo modificare da solo.
- Se introduci un concetto nuovo, spiegalo a fondo e con un esempio prima di farmi lanciare comandi: non dare per scontato che lo conosca.

## Principi

In caso di dubbio vince la soluzione più semplice che rispetta i vincoli.

- **Semplice**: codice lineare, comprensibile e modificabile da chi non usa l'intelligenza artificiale.
- **Modulare**: ogni servizio, package e classe ha una sola responsabilità chiara.
- **Configurabile**: ciò che cambia tra ambienti sta fuori dal codice.
- **Niente in anticipo**: nessuna astrazione, libreria o servizio finché non serve davvero.

## Vincoli

- Solo strumenti gratuiti (unica eccezione: Claude).
- Tutto deve girare in locale, con un'architettura a microservizi pronta per essere messa in rete.
- Configurazione in variabili d'ambiente, segreti mai nel repository, immagini Docker versionate.
- Ogni modifica deve avere i test.

## Stack

| Parte | Scelta |
|---|---|
| Backend | Java 25, Spring Boot 4.2, Spring Cloud 2026.0, Maven con wrapper (`mvnw`) |
| Frontend | Angular 22, Node 24 |
| Identità | Keycloak 26.7 con OpenID Connect |
| Database | MongoDB (replica set a un nodo in locale) |
| Messaggi | RabbitMQ |
| Test | JUnit e Testcontainers |
| CI/CD | GitHub Actions, immagini su GHCR |
| Osservabilità (dopo) | OpenTelemetry, Prometheus, Grafana |
| Editor | VS Code |

MongoDB, Keycloak e RabbitMQ girano solo in Docker, mai installati sul Mac.
Non aggiungere dipendenze senza spiegarmi a cosa servono e perché non basta ciò che c'è già.

## Architettura prevista

    Browser (Angular)
        | cookie di sessione HttpOnly
    API Gateway <--OIDC--> Keycloak
        | JWT
        +--> Catalogo   --> Mongo
        +--> Collezioni --> Mongo
        +--> Scambi     --> Mongo --> RabbitMQ --> Notifiche

- Il gateway gestisce il login e tiene i token lato server (pattern BFF): il browser non li vede mai.
- Il single sign-on lo fornisce Keycloak: un'altra applicazione collegata allo stesso realm riusa la sessione già aperta. Nessun servizio gestisce password.
- Ogni servizio ricontrolla il JWT da solo, senza fidarsi della rete interna.
- Ogni servizio ha il proprio database e nessuno legge quello altrui.
- Catalogo contiene le schede, uguali per tutti; Collezioni le copie degli utenti, che rimandano a una scheda (`docs/decisions/001-schede-e-copie-separate.md`).
- Gli eventi possono arrivare due volte: i consumatori devono essere idempotenti.

## Struttura del repository

    services/<servizio>/    un microservizio, compilabile e testabile da solo
    frontend/               applicazione Angular (fase 2)
    compose.yaml            ambiente locale
    .env.example            variabili richieste, senza valori segreti
    infra/<strumento>/      script e configurazioni dei container
    .github/workflows/      CI
    docs/guides/            una guida per ogni tecnologia usata
    docs/decisions/         decisioni di architettura
    .claude/agents/         subagent

- Cartelle e file si creano quando servono, non prima.
- Niente libreria condivisa tra i servizi: legherebbe i loro rilasci. Meglio una piccola duplicazione.

## Convenzioni del codice

Generali:
- Codice in inglese; documentazione, issue e pull request in italiano.
- Nomi espliciti, metodi brevi, niente numeri o stringhe "magiche".
- I commenti spiegano il perché, non il cosa.
- Niente codice morto o commentato.

Backend:
- Package per funzionalità, non per livello tecnico.
- Flusso lineare: controller (HTTP) → service (regole) → repository (dati).
- Dipendenze passate dal costruttore, mai con `@Autowired` sui campi.
- `record` per i DTO. I documenti MongoDB non escono mai dalle API.
- Un'interfaccia solo se ha più implementazioni o segna un confine reale (i repository Spring Data vanno bene).
- Niente Lombok: `record` e Java moderno bastano.

Frontend:
- Componenti standalone, una cartella per funzionalità.
- I componenti mostrano i dati, i service chiamano le API.
- TypeScript in modalità `strict`, niente `any`.

API:
- REST con JSON, percorsi al plurale e versionati, per esempio `/api/v1/items`.
- Input validato all'ingresso, errori in formato Problem Details (RFC 9457).
- Elenchi sempre paginati.
- Ogni servizio documenta le proprie API con OpenAPI.

## Configurazione

- Spring: `application.yml` contiene la struttura e legge i valori dalle variabili d'ambiente.
- Le proprietà nostre stanno in classi `@ConfigurationProperties` validate, non in `@Value` sparsi.
- Se manca un valore obbligatorio il servizio non parte e l'errore dice quale.
- I segreti locali stanno in `.env`, escluso da Git. Ogni nuova variabile va aggiunta anche a `.env.example`.
- La stessa immagine Docker gira in ogni ambiente: cambia solo la configurazione.

## Pronto per la rete

- Servizi senza stato: dati e sessioni non stanno solo nella memoria o sul disco del servizio.
- Indirizzi degli altri componenti sempre da configurazione, mai `localhost` nel codice.
- Health check, spegnimento ordinato e log su standard output in ogni servizio.
- Immagini Docker multi-stage, con utente non root e versione precisa, mai `latest`.

## Verifica di ogni modifica

Una modifica è finita solo quando:

1. Fa ciò che chiede la issue, e niente di più.
2. I test coprono il caso normale, gli errori e i casi limite. Un bug corretto ha un test che prima falliva.
3. Tutti i test del modulo passano: `./mvnw verify` nella cartella del servizio, lint, test e build per il frontend.
4. Il comportamento è stato provato davvero, non solo compilato.
5. Hai riletto il diff cercando errori, effetti sugli altri servizi e parti semplificabili.
6. Configurazione, `.env.example` e documentazione sono aggiornate, e le guide superano i controlli della sezione "Guide".

Alla fine dimmi cosa hai verificato e come. Se qualcosa fallisce o non è stato provato, dillo.
Non disattivare né indebolire un test per farlo passare.

Test: unitari per le regole, Testcontainers per ciò che tocca MongoDB o RabbitMQ (niente database simulati).

## Guide

In `docs/guides/` c'è una guida per ogni tecnologia usata, con l'indice in `docs/guides/README.md`. Devo poter riprendere il progetto dopo un mese leggendo solo quelle, senza chiedere a nessuno.
Una guida incompleta o difficile da capire vale come un test che fallisce: la modifica non è finita.

Quando si aggiornano (le scrivi e le aggiorni tu, senza che te lo chieda):
- Nella stessa pull request in cui compare una tecnologia, un comando, un'annotazione, una variabile o un file di configurazione nuovo.
- Quando faccio una domanda su un concetto o un comando: controlla se la risposta è nelle guide. Se manca o non è chiara, aggiungila subito e dimmi in quale punto.
- Quando non capisco una spiegazione: quella che alla fine ha funzionato sostituisce nella guida quella poco chiara.
- Quando incontriamo un errore: sintomo, causa e soluzione vanno nei problemi comuni.
- Quando una modifica rende falso un passaggio già scritto: correggilo, non aggiungere una seconda versione.

Cosa deve avere ogni argomento:
1. **Il problema concreto** che risolve, prima del nome tecnico.
2. **La spiegazione** in parole semplici. Ogni termine si spiega la prima volta che compare; niente elenchi di definizioni all'inizio.
3. **Un esempio minimo** che posso eseguire, con il risultato atteso. Se possibile viene dal progetto.
4. **Un diagramma testuale** quando ci sono più componenti, un ordine di passaggi o una struttura da vedere. Se una frase basta, niente diagramma.
5. **I comandi** con il significato di ogni opzione usata.
6. **Gli errori comuni**: come si riconoscono e come si risolvono.

Per un argomento nuovo si procede un passo alla volta, dal codice più piccolo che funziona.
Ogni guida termina con un diario datato: cosa è stato fatto davvero, con quali comandi e perché.

Prima di ogni pull request rileggi le guide toccate come chi non ha mai visto il progetto, e controlla che:
- partendo da zero i passaggi funzionino, nell'ordine in cui sono scritti;
- comandi ed esempi siano stati eseguiti e diano il risultato indicato;
- nessun termine o passaggio sia dato per scontato;
- link e indice siano aggiornati;
- non ci siano segreti o dati personali: il repository è pubblico.

Completa non vuol dire lunga: togli le ripetizioni e ciò che non aiuta a capire o a fare.

## Fasi

1. Base: monorepo, Docker Compose, servizio Catalogo con Mongo, test e CI.
2. Sicurezza: Keycloak, gateway, login da Angular, ruoli.
3. Secondo servizio: Collezioni, con timeout e gestione dei guasti.
4. Eventi: Scambi e Notifiche con RabbitMQ, outbox e saga.
5. Produzione: log, metriche, tracing, backup, poi Kubernetes in locale con k3d.

Non creare servizi in anticipo rispetto alla fase in corso.
In ogni fase si completa prima il backend, provato con Postman, e solo dopo si passa ad Angular: non spiegarmi le due parti insieme.
Una funzione alla volta, dall'API al database, con i suoi test, una issue e una pull request.

## Metodo di lavoro

Issue, branch, pull request, CI verde, merge. Repository GitHub pubblico.
`main` è protetto: si passa sempre da una pull request e il controllo `Test` dev'essere verde. Se cambia il nome di un controllo, va aggiornata anche la regola su GitHub.

- Una pull request fa una cosa sola e resta piccola.
- Le decisioni importanti di architettura si annotano in `docs/decisions/`: contesto, scelta, conseguenze, in mezza pagina.
- Se una decisione cambia, aggiorna questo file nella stessa pull request.

Subagent da aggiungere in `.claude/agents/` man mano:
- Fase 1: revisore del codice e revisore delle guide (sola lettura). Il secondo le legge come chi non conosce il progetto e segnala ciò che manca o non si capisce; si usa a fine fase o quando una guida cambia molto.
- Fase 2: revisore di sicurezza (sola lettura).
- Fasi 3 e 4: architetto (sola lettura) e tester (modifica solo i test).

## Ambiente locale

Il Mac ha 16 GB di RAM, di cui circa 8 assegnati a Docker: avviare solo i container che servono.
Per provare le API si usa Postman, per guardare i dati MongoDB Compass.

## Stato attuale: fase 1

Aggiorna questa sezione quando un passo è completato.

- [x] Preparazione del Mac
- [x] Primo commit e repository pubblico su GitHub
- [x] MongoDB in Docker Compose
- [x] Servizio Catalogo con i test e il manuale delle API
- [x] CI con GitHub Actions
- [x] Catalogo in un container Docker
- [ ] Subagent revisore del codice e revisore delle guide
