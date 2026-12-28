# GitHub Actions

Indice:

1. [A cosa serve](#1-a-cosa-serve)
2. [L'esempio più piccolo](#2-lesempio-più-piccolo)
3. [Quando parte](#3-quando-parte)
4. [Il nostro file spiegato](#4-il-nostro-file-spiegato)
5. [Leggere il risultato](#5-leggere-il-risultato)
6. [I comandi](#6-i-comandi)
7. [Problemi comuni](#7-problemi-comuni)
8. [Diario del progetto](#8-diario-del-progetto)

## 1. A cosa serve

**Il problema.** I test sono utili solo se qualcuno li lancia. Se hai fretta e li salti, puoi unire a `main` codice rotto. E se dimentichi un file nel commit, sul tuo Mac tutto funziona ma per chiunque altro no.

**L'idea.** A ogni modifica un computer, non una persona, controlla che tutto funzioni ancora. Si chiama **CI**, *Continuous Integration*, cioè integrazione continua. **GitHub Actions** è il servizio di GitHub che la esegue, gratuito per i repository pubblici.

    commit inviato su una pull request
            |
    GitHub accende un computer nuovo e vuoto
            |
       1. scarica il codice
       2. installa Java
       3. lancia i test
            |
            +-- tutti passano  -->  segno verde
            +-- uno fallisce   -->  segno rosso
            |
    il computer viene eliminato

Il computer è **vuoto** ogni volta: se la prova riesce lì, nel repository c'è davvero tutto ciò che serve.

## 2. L'esempio più piccolo

Un file `.yml` nella cartella `.github/workflows/` è un **workflow**: GitHub lo trova e lo esegue da solo.

```yaml
name: Esempio
on: pull_request

jobs:
  saluto:
    runs-on: ubuntu-26.04
    steps:
      - run: echo "Ciao"
```

| Parola | Significato |
|---|---|
| `name` | Il nome mostrato nella pagina |
| `on` | **Quando** partire |
| `jobs` | I **lavori** da fare; ognuno ha il suo computer |
| `runs-on` | Su quale tipo di computer |
| `steps` | I **passi** di un lavoro, uno dopo l'altro: se uno fallisce, i successivi non partono |
| `run` | Un comando da terminale |
| `uses` | Un'azione già pronta, scritta da altri, con la sua versione dopo `@` |

## 3. Quando parte

Il nostro file dice:

```yaml
on:
  pull_request:
  push:
    branches: [main]
```

Sono **due regole separate, e ne basta una**. `branches: [main]` limita solo la seconda:

| Cosa fai | Regola `pull_request` | Regola `push` su `main` | Parte? |
|---|---|---|---|
| `git push` su un branch senza pull request | no | no | **No** |
| `gh pr create` | sì | no | **Sì** |
| `git push` su un branch con la pull request aperta | sì | no | **Sì** |
| Merge su `main` | no | sì | **Sì** |

Senza `branches: [main]`, un push su un branch con la pull request rispetterebbe entrambe le regole, e gli stessi test girerebbero due volte.

**Parte da solo.** Nessun comando sul Mac lo avvia: `gh pr checks` mostra soltanto a che punto è, come il codice per seguire un pacco.

    Sul Mac                             Su GitHub
    gh pr create             -->        crea la pull request
                                             |  qualche secondo
    gh pr checks                             |
    "no checks reported"                     |
                                        avvia il controllo da solo
    gh pr checks --watch     -->        "a che punto sei?"
                             <--        "finito, verde"

## 4. Il nostro file spiegato

`.github/workflows/catalog.yml` esegue i test del Catalogo.

| Riga | Perché |
|---|---|
| `permissions: contents: read` | Può solo leggere il codice: per i test basta |
| `runs-on: ubuntu-26.04` | Linux in una versione precisa. Con `ubuntu-latest` cambierebbe senza avvisare |
| `timeout-minutes: 15` | Se si blocca, si ferma da solo |
| `working-directory: services/catalog` | I comandi partono da lì, come dopo un `cd` |
| `actions/checkout@v7` | Scarica il codice: all'inizio il computer è vuoto |
| `actions/setup-java@v6` | Installa Java 25 Temurin, lo stesso del Mac |
| `cache: maven` | Conserva le librerie tra un'esecuzione e l'altra, per non riscaricarle |
| `./mvnw --batch-mode verify` | Lo stesso comando del Mac. `--batch-mode` toglie barre di avanzamento e domande |

Non servono `.env` né password: i test accendono un MongoDB temporaneo con Testcontainers, e Docker su quei computer c'è già.

## 5. Leggere il risultato

Nella pull request si vede **una riga sola**, `Catalogo / Test`, perché il lavoro (`job`) è uno. Dentro però vengono eseguiti **tutti** i test:

    Catalogo                           il file (workflow)
      +-- Test                         il lavoro: è ciò che vedi nella pull request
            +-- Scarica il codice      i passi
            +-- Installa Java
            +-- Esegui i test
                  +-- CatalogApplicationTests    1 test
                  +-- CatalogItemApiTest        10 test
                  +-- CatalogItemServiceTest     1 test

La riga è verde solo se passano tutti: ne basta uno sbagliato per farla diventare rossa.

**Per vedere i dettagli:** nella pull request clicca sul controllo, poi apri il passo **Esegui i test** e scorri in fondo.

Se va tutto bene, Maven scrive quanti test ha eseguito per ogni classe:

    Tests run: 10, Failures: 0, Errors: 0, Skipped: 0 -- in ...CatalogItemApiTest
    Tests run: 12, Failures: 0, Errors: 0, Skipped: 0
    BUILD SUCCESS

Se qualcosa fallisce, scrive **quale** test, a quale riga e perché:

    CatalogItemServiceTest.removesSpacesAroundTheName:24
    expected: "2 euro"
     but was: "  2 euro "
    Tests run: 12, Failures: 1, Errors: 0, Skipped: 0
    BUILD FAILURE

Per vedere i test uno per uno, con il segno verde o rosso, è più comodo VS Code: apri il pannello **Testing**, con l'icona della provetta.

**Quando è rosso:** leggi quale test è fallito, rilancialo sul Mac con `./mvnw test -Dtest=NOME_CLASSE`, correggi, fai commit e `git push`. Il controllo riparte da solo.

## 6. I comandi

| Comando | Cosa fa |
|---|---|
| `gh pr checks` | Mostra i controlli della pull request del branch attuale |
| `gh pr checks --watch` | Li segue finché non finiscono |
| `gh run list --limit 5` | Elenca le ultime 5 esecuzioni, con il loro numero |
| `gh run view NUMERO` | Riassume un'esecuzione |
| `gh run view NUMERO --log-failed` | Mostra solo il testo dei passi falliti |
| `gh run view NUMERO --web` | La apre nel browser |
| `gh run rerun NUMERO` | La ripete senza un commit nuovo: utile se è fallita per un problema di rete |

## 7. Problemi comuni

| Sintomo | Causa e soluzione |
|---|---|
| `no checks reported` | Il controllo non è ancora partito: aspetta qualche secondo. Se non parte mai, controlla che esista la pull request |
| Sul Mac i test passano, su GitHub no | Spesso manca un file nel commit: guarda `git status` |
| Rosso prima di arrivare ai test | Apri il primo passo rosso: può essere un errore nel file `.yml` o un problema di rete |
| Il file `.yml` viene ignorato | Dev'essere in `.github/workflows/`, con i rientri fatti di spazi |

## 8. Diario del progetto

### 28 dicembre 2026: i test a ogni pull request

Issue 15, branch `15-ci`.

- Il primo controllo è partito da solo 5 secondi dopo `gh pr create`: 12 test, tutti verdi, 43 secondi.
- **Prova di errore:** tolto apposta `.strip()` dal service e inviato senza lanciare i test. Il controllo è diventato rosso in 40 secondi e indicava il test giusto.
- Annullato con `git revert HEAD --no-edit`, che crea un commit opposto senza cancellare la storia. Dopo il push è tornato verde.
- Un controllo rosso **avvisa ma non impedisce** il merge: per bloccarlo serve una regola su `main`.
