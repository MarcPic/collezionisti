# Guide del progetto

Una guida per ogni tecnologia usata: cosa fa, perché la usiamo, quali comandi abbiamo lanciato e cosa fanno.
Servono a riprendere il lavoro dopo una pausa senza dover chiedere a nessuno.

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
| [Spring Boot, passo dopo passo](spring-boot.md) | Parti da qui: da un programma Java di poche righe a un servizio completo di database, errori e test |
| [Spring Boot, terza parte](spring-boot-parte-3.md) | Continua la precedente: transazioni, eventi, sicurezza e mappa di tutti gli elementi |
| [Spring Boot, riferimento](spring-boot-riferimento.md) | Da consultare: validazione, configurazione, errori, test, annotazioni |

## Se torni dopo una pausa

1. Apri il terminale nella cartella del progetto.
2. `git status` dice su quale branch sei e se hai lasciato modifiche a metà.
3. `git log --oneline -10` mostra gli ultimi commit.
4. `gh issue list` e `gh pr list` mostrano il lavoro ancora aperto.
5. `docker compose up -d --wait` avvia i container, con Docker Desktop acceso.
6. La sezione "Stato attuale" di [CLAUDE.md](../../CLAUDE.md) dice a che punto è il progetto.

## Com'è fatta ogni guida

1. A cosa serve la tecnologia e perché la usiamo.
2. I concetti da conoscere, con esempi e, quando aiutano, diagrammi.
3. I comandi con le opzioni utili.
4. I problemi comuni e come risolverli.
5. Il diario: cosa abbiamo fatto davvero nel progetto, con la data.
