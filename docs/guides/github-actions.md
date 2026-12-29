# GitHub Actions

Indice:

1. [A cosa serve](#1-a-cosa-serve)
2. [L'esempio più piccolo](#2-lesempio-più-piccolo)
3. [Quando parte](#3-quando-parte)
4. [Il nostro file spiegato](#4-il-nostro-file-spiegato)
5. [Leggere il risultato](#5-leggere-il-risultato)
6. [Bloccare il merge se è rosso](#6-bloccare-il-merge-se-è-rosso)
7. [I comandi](#7-i-comandi)
8. [Problemi comuni](#8-problemi-comuni)
9. [Diario del progetto](#9-diario-del-progetto)

Prima di iniziare devi sapere cosa sono commit, branch, pull request e merge: li spiega [Git e GitHub](git-github.md#3-issue-branch-e-pull-request).

## 1. A cosa serve

**Il problema.** I test sono utili solo se qualcuno li lancia. Se hai fretta e li salti, puoi unire a `main` codice rotto. E se dimentichi un file nel commit, sul tuo Mac tutto funziona ma per chiunque altro no.

**L'idea.** A ogni modifica un computer, non una persona, controlla che tutto funzioni ancora. Si chiama **CI**, *Continuous Integration*, cioè integrazione continua. **GitHub Actions** è il servizio di GitHub che la esegue, gratuito per i repository pubblici. Spesso si legge **CI/CD**: la CD è il passo successivo, cioè pubblicare in automatico ciò che ha superato i test. Qui per ora c'è solo la CI.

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

Un file `.yml` nella cartella `.github/workflows/` è un **workflow**: GitHub lo trova e lo esegue da solo. È scritto in YAML, dove i rientri indicano cosa sta dentro cosa ([come si legge](spring-boot-riferimento.md#applicationyaml)).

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

Salvato come `.github/workflows/esempio.yml` in un branch con una pull request, dopo il push fa comparire un controllo chiamato `saluto`; aprendolo si legge `Ciao`. È solo una prova: elimina il file prima del merge.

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

`.github/workflows/catalog.yml` esegue i test del Catalogo e controlla che la sua immagine Docker si costruisca.

Oltre a `run` usa `uses`, che richiama un'**azione** già pronta, scritta da altri: il numero dopo `@` è la versione. `with` le passa le impostazioni:

```yaml
- uses: actions/setup-java@v6
  with:
    distribution: temurin
    java-version: 25
```

| Riga | Perché |
|---|---|
| `permissions: contents: read` | Può solo leggere il codice: per i test basta |
| `runs-on: ubuntu-26.04` | Linux in una versione precisa. Con `ubuntu-latest` cambierebbe senza avvisare |
| `timeout-minutes: 15` | Se si blocca, si ferma da solo |
| `working-directory: services/catalog` | I comandi partono da lì, come dopo un `cd` |
| `actions/checkout@v7` | Scarica il codice: all'inizio il computer è vuoto |
| `actions/setup-java@v6` | Installa Java 25 Temurin, lo stesso del Mac |
| `cache: maven` | Conserva le librerie tra un'esecuzione e l'altra, per non riscaricarle |
| `./mvnw --batch-mode verify` | Lo stesso comando del Mac. `--batch-mode` toglie colori e domande |
| `docker build --tag ... .` | Costruisce l'immagine dal `Dockerfile`. Il punto finale è la cartella attuale. L'immagine non viene pubblicata: per ora interessa solo che si costruisca |

I passi vanno in ordine: se i test falliscono, l'immagine non viene nemmeno costruita.

Non servono `.env` né password. I test usano **Testcontainers**, una libreria che accende in Docker un MongoDB temporaneo e lo elimina alla fine; su quei computer Docker c'è già. Se un giorno servisse una password, **non va mai scritta nel file**, che è pubblico: si salva nel sito, in **Settings** → **Secrets and variables** → **Actions**, e nel file si richiama con `${{ secrets.NOME }}`.

**Per modificarlo** crea un branch, cambia il file e apri una pull request: GitHub usa la versione che c'è lì, quindi vedi subito l'effetto senza toccare `main`. Se cambi `name: Test`, aggiorna anche [la regola](#6-bloccare-il-merge-se-è-rosso).

## 5. Leggere il risultato

Nella pull request si vede **una riga sola**, `Catalogo / Test`, perché il lavoro (`job`) è uno. Dentro però vengono eseguiti **tutti** i test:

    Catalogo                           il file (workflow)
      +-- Test                         il lavoro: è ciò che vedi nella pull request
            +-- Scarica il codice      i passi
            +-- Installa Java
            +-- Esegui i test
                  +-- CatalogItemApiTest
                  +-- CatalogItemServiceTest
                  +-- ...
            +-- Costruisci l'immagine Docker

La riga è verde solo se passano tutti: ne basta uno sbagliato per farla diventare rossa.

**Per vedere i dettagli:** nella pull request clicca sul controllo, poi apri il passo **Esegui i test** e scorri in fondo.

Il testo è quello di Maven, lo stesso che vedi sul Mac: [come leggerlo](maven.md#6-leggere-il-risultato).

Per vedere i test uno per uno, con il segno verde o rosso, è più comodo VS Code: apri il pannello **Testing**, con l'icona della provetta.

**Quando è rosso:** leggi quale test è fallito e rilancialo sul Mac, con Docker Desktop acceso, dalla cartella `services/catalog`. Per esempio:

```bash
./mvnw test -Dtest=CatalogItemServiceTest
```

Correggi finché non compare `BUILD SUCCESS`, poi fai commit e `git push`. Il controllo riparte da solo.

## 6. Bloccare il merge se è rosso

**Il problema.** Da solo, un controllo rosso avvisa ma non impedisce niente: chi ha fretta può unire lo stesso.

**La soluzione** è un **ruleset**, un insieme di regole che GitHub applica a un branch. Il nostro si chiama `Protezione di main`:

    git push su main           -->  rifiutato: serve una pull request
    pull request con Test rosso   -->  merge bloccato
    pull request con Test verde   -->  merge permesso

Si trova nel sito del repository, in **Settings** → **Rules** → **Rulesets**. Per ricrearlo: **New ruleset** → **New branch ruleset**, poi:

| Impostazione | Valore | Perché |
|---|---|---|
| Enforcement status | `Active` | Con `Disabled` la regola esiste ma non fa niente |
| Bypass list | vuota | Chi è in elenco può ignorare la regola |
| Target branches | Include default branch | È `main` |
| Restrict deletions | sì | `main` non si può eliminare |
| Block force pushes | sì | La storia di `main` non si può riscrivere |
| Require a pull request before merging | sì, con `0` approvazioni | GitHub non permette di approvare le proprie pull request: con `1`, da solo, non uniresti più niente |
| Require status checks to pass | sì, con `Test` nell'elenco: premi **Add checks**, scrivi `Test` e selezionalo | Se l'elenco è vuoto non controlla niente |
| Require branches to be up to date | no | Serve quando più persone lavorano insieme |

Alla fine **Create**, o **Save changes** se la stai modificando: uscendo senza salvare le spunte si perdono.

Per controllare dal terminale quali regole valgono su `main`:

```bash
gh ruleset check main
```

Devono comparire quattro regole: `deletion`, `non_fast_forward` (il force push), `pull_request` e `required_status_checks` con `context:Test`.

## 7. I comandi

| Comando | Cosa fa |
|---|---|
| `gh pr checks` | Mostra i controlli della pull request del branch attuale |
| `gh pr checks --watch` | Li segue finché non finiscono |
| `gh run list --limit 5` | Elenca le ultime 5 esecuzioni, con il loro numero |
| `gh run view NUMERO` | Riassume un'esecuzione |
| `gh run view NUMERO --log-failed` | Mostra solo il testo dei passi falliti |
| `gh run view NUMERO --web` | La apre nel browser |
| `gh run rerun NUMERO` | La ripete senza un commit nuovo: utile se è fallita per un problema di rete |

## 8. Problemi comuni

| Sintomo | Causa e soluzione |
|---|---|
| `no checks reported` | Il controllo non è ancora partito: aspetta qualche secondo. Se non parte mai, controlla che esista la pull request |
| Sul Mac i test passano, su GitHub no | Spesso manca un file nel commit: guarda `git status` |
| Rosso prima di arrivare ai test | Apri il primo passo rosso: può essere un errore nel file `.yml` o un problema di rete |
| Il merge è bloccato e `Test` è verde | Hai cambiato il nome del lavoro nel file `.yml`? La regola aspetta un controllo chiamato proprio `Test`: aggiorna anche il ruleset |
| `git push` su `main` rifiutato | È la protezione: crea un branch e una pull request |
| Il file `.yml` viene ignorato | Dev'essere in `.github/workflows/`, con i rientri fatti di spazi |

## 9. Diario del progetto

### 28 dicembre 2026: i test a ogni pull request

Issue 15, branch `15-ci`.

- Il primo controllo è partito da solo 5 secondi dopo `gh pr create`: 12 test, tutti verdi, 43 secondi.
- **Prova di errore:** tolto apposta `.strip()` dal service e inviato senza lanciare i test. Il controllo è diventato rosso in 40 secondi e indicava il test giusto.
- Annullato con `git revert HEAD --no-edit`, che crea un commit opposto senza cancellare la storia. Dopo il push è tornato verde.
- Un controllo rosso avvisava ma non impediva il merge: abbiamo creato il ruleset `Protezione di main`. Al primo salvataggio mancavano le due regole più importanti, pull request e controlli: conviene sempre rileggere la regola dopo averla salvata.

### 28 dicembre 2026: controllo dell'immagine

Issue 21, branch `21-catalog-container`. Aggiunto il passo che costruisce l'immagine del Catalogo. Sta nello stesso lavoro `Test`, così la regola su `main` lo comprende già senza modifiche.
