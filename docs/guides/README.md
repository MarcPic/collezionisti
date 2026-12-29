# Guide del progetto

Una guida per ogni tecnologia usata: cosa fa, perché la usiamo, quali comandi abbiamo lanciato e cosa fanno.
Servono a riprendere il lavoro dopo una pausa senza dover chiedere a nessuno.

Il progetto è una piattaforma per collezionisti. Per ora esiste il **Catalogo**, il servizio che conserva le schede dei pezzi. Il perché delle scelte importanti è in [docs/decisions](../decisions/).

## Se parti da zero

Leggi in quest'ordine. Il resto si consulta quando serve.

1. [Preparazione del Mac](preparazione-mac.md): il terminale e i programmi.
2. [Git e GitHub](git-github.md), sezioni da 1 a 4: scaricare il progetto e proporre una modifica.
3. [Docker](docker.md), sezioni 1, 2 e 5: accendere il database.
4. [Java](java.md), poi [Maven](maven.md), sezioni 1, 2 e 5.
5. [Spring Boot, passo dopo passo](spring-boot.md): come è fatto un servizio.
6. [Avviare il Catalogo](spring-boot-riferimento.md#avviare-il-catalogo-sul-mac) e provarlo con [Postman](postman.md).
7. [GitHub Actions](github-actions.md), prima della tua prima pull request.

## Tutte le guide

| Guida | Contenuto |
|---|---|
| [Preparazione del Mac](preparazione-mac.md) | Terminale, Homebrew, Java, Node, Angular CLI, VS Code, prime prove con Docker |
| [Git e GitHub](git-github.md) | Commit, branch, issue, pull request, comandi e soluzioni ai problemi comuni |
| [GitHub Actions](github-actions.md) | Test automatici a ogni pull request: quando partono e come leggere il risultato |
| [Docker e Docker Compose](docker.md) | Immagini, container, volumi, avvio di MongoDB in locale, il Catalogo in un container |
| [Postman](postman.md) | Inviare richieste alle API e leggere le risposte |
| [OpenAPI](openapi.md) | Il manuale delle API, creato dal codice: a cosa serve e come leggerlo |
| [Java](java.md) | Il Java moderno che usiamo nel progetto, con esempi ed esercizio |
| [Maven](maven.md) | Struttura di un progetto Java, `pom.xml`, compilazione e test |
| [Spring Boot, passo dopo passo](spring-boot.md) | Da un programma Java di poche righe a un servizio completo di database, errori e test |
| [Spring Boot, terza parte](spring-boot-parte-3.md) | Continua la precedente: transazioni, eventi, chiamate tra servizi, sicurezza |
| [Spring Boot, riferimento](spring-boot-riferimento.md) | Da consultare: com'è fatto e come si avvia il Catalogo, errori frequenti, mappa delle annotazioni |
| [Subagent di Claude](subagent.md) | Il revisore delle guide: a cosa serve e come usarlo |

## Se torni dopo una pausa

1. Apri il terminale ed entra nella cartella del progetto, per esempio `cd ~/Desktop/collezionisti`.
2. `git status` dice su quale branch sei e se hai lasciato modifiche a metà. Se non ne hai, `git switch main` e `git pull` scaricano le novità.
3. `git log --oneline -10` mostra gli ultimi commit.
4. `gh issue list` e `gh pr list` mostrano il lavoro ancora aperto.
5. `docker compose up -d --wait` avvia MongoDB, con Docker Desktop acceso (`open -a Docker`). Il Catalogo si avvia a parte: [come si fa](spring-boot-riferimento.md#avviare-il-catalogo-sul-mac).
6. La sezione "Stato attuale" di [CLAUDE.md](../../CLAUDE.md) dice a che punto è il progetto.

## Com'è fatta ogni guida

Fanno eccezione le due guide Spring Boot passo dopo passo, che sono un percorso da seguire in ordine.

1. A cosa serve la tecnologia e perché la usiamo.
2. I concetti da conoscere, con esempi e, quando aiutano, diagrammi.
3. I comandi con le opzioni utili.
4. I problemi comuni e come risolverli.
5. Il diario: cosa abbiamo fatto davvero nel progetto, con la data.
