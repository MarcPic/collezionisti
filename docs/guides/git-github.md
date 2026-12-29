# Git e GitHub

Indice:

1. [A cosa servono](#1-a-cosa-servono)
2. [I concetti di Git](#2-i-concetti-di-git)
3. [Issue, branch e pull request](#3-issue-branch-e-pull-request)
4. [Il giro completo, passo per passo](#4-il-giro-completo-passo-per-passo)
5. [Riferimento dei comandi Git](#5-riferimento-dei-comandi-git)
6. [Riferimento dei comandi gh](#6-riferimento-dei-comandi-gh)
7. [Annullare e risolvere problemi](#7-annullare-e-risolvere-problemi)
8. [Diario del progetto](#8-diario-del-progetto)

Nei comandi, le parole in MAIUSCOLO vanno sostituite con il tuo valore. Vanno lanciati dalla cartella del progetto, `collezionisti`: fuori da lì Git risponde `not a git repository`.

## 1. A cosa servono

**Git** è un programma che gira sul tuo Mac e conserva la storia del progetto. Permette di sapere chi ha cambiato cosa, quando e perché, di tornare indietro e di lavorare a più modifiche senza mescolarle.

**GitHub** è un sito che ospita una copia online del progetto e aggiunge gli strumenti per collaborare: issue, pull request e controlli automatici.

**gh** è il programma ufficiale per usare GitHub dal terminale. Tutto ciò che fa si può fare anche dal sito.

| Strumento | Dove lavora | Esempi |
|---|---|---|
| `git` | Sul Mac; contatta GitHub solo con `push`, `pull`, `fetch` e `clone` | `git commit`, `git switch` |
| `gh` | Su GitHub, tramite internet | `gh issue create`, `gh pr create` |

Issue e pull request **non fanno parte di Git**: sono funzioni di GitHub.

## 2. I concetti di Git

### Repository

Una cartella di cui Git conserva la storia. La storia sta nella sottocartella nascosta `.git`: se la cancelli, i file restano ma la storia locale è persa.

### Le tre aree

Una modifica attraversa tre posti prima di essere salvata nella storia, e un quarto per arrivare online:

    cartella di lavoro --git add--> area di staging --git commit--> storia locale --git push--> GitHub

- **Cartella di lavoro**: i file che vedi e modifichi in VS Code.
- **Area di staging**: l'elenco di ciò che entrerà nel prossimo commit.
- **Storia locale**: i commit salvati sul Mac.
- **GitHub**: la copia online.

Lo staging serve a scegliere. Se hai modificato cinque file ma solo due riguardano la stessa correzione, aggiungi quei due e fai un commit pulito.

### Commit

Una fotografia dell'intero progetto in un certo momento, con autore, data, messaggio e un codice che la identifica, per esempio `f9ffe47`. Ogni commit ricorda quello che lo precede: la catena forma la storia.

Un buon commit contiene **una sola modifica logica**, con un messaggio che completa la frase "Questo commit...":

- buono: `Aggiunge MongoDB a Docker Compose`
- da evitare: `modifiche varie`, `fix`, `prova 2`

### Branch

Una linea di sviluppo separata. `main` è quella principale. Quando crei un branch, parti da una copia della situazione attuale e i tuoi nuovi commit restano lì, senza toccare `main`:

    main               A---B
                            \
    1-guide-progetto         C---D

Tecnicamente un branch è solo un'etichetta che punta a un commit e avanza a ogni nuovo commit. Per questo crearlo è immediato e non duplica i file.

Quando ti sposti su un altro branch, Git **cambia i file nella cartella** per mostrarti quella versione. Se un file "sparisce", prima di preoccuparti controlla su quale branch sei.

### HEAD

Il nome che Git dà al punto in cui ti trovi, di solito l'ultimo commit del branch attuale. `HEAD~1` è il commit precedente.

### Remote, origin e upstream

- Un **remote** è una copia del repository che sta altrove.
- **origin** è il nome che per convenzione si dà al remote principale, il nostro su GitHub.
- **origin/main** è l'ultima posizione di `main` su GitHub *che il tuo Mac conosce*. Si aggiorna con `git fetch`, `git pull` e `git push`.
- L'**upstream** è il branch remoto collegato a quello locale. Una volta impostato, basta scrivere `git push` senza altro.

### Merge

Unisce il lavoro di un branch in un altro. Nel progetto lo facciamo tramite pull request.

### .gitignore

Elenca i file che Git deve ignorare: segreti (`.env`), file generati (`target/`, `node_modules/`), impostazioni personali. Vale solo per i file non ancora **tracciati**, cioè mai aggiunti a Git. Se un file lo è già, scrivilo in `.gitignore` e lancia `git rm --cached FILE`: Git smette di seguirlo, ma il file resta sul Mac. Se conteneva una password, vedi [Ho pubblicato un segreto](#ho-pubblicato-un-segreto).

## 3. Issue, branch e pull request

### L'idea con un esempio

Immagina di lavorare in un team di cinque persone, tutte sullo stesso progetto. Se ognuno modificasse direttamente la versione ufficiale:

- un errore di uno bloccherebbe tutti;
- nessuno controllerebbe il codice degli altri;
- dopo qualche mese nessuno saprebbe perché una riga è stata scritta.

La soluzione ha tre parti:

| Strumento | Domanda a cui risponde | Paragone |
|---|---|---|
| Issue | Cosa bisogna fare e perché? | Il biglietto sulla bacheca dei lavori |
| Branch | Dove lo faccio senza disturbare? | La tua copia su cui lavorare |
| Pull request | È pronto? Possiamo unirlo? | La consegna, con la richiesta di controllo |

### Issue

Una pagina su GitHub che descrive un lavoro: una funzione da aggiungere, un errore da correggere, una domanda. Ha un numero, per esempio `#1`, uno stato (aperta o chiusa) e i commenti. Issue e pull request condividono la stessa numerazione: se la issue è la `#1`, la pull request aperta subito dopo è la `#2`.

Contiene **il cosa e il perché**, non il codice. Una buona issue ha:

- un titolo che si capisce da solo;
- il motivo;
- un elenco "Finito quando", con condizioni che si possono verificare.

L'elenco è la parte più utile: scritto prima di iniziare, ti obbliga a chiarirti le idee e ti dice quando fermarti.

### Branch di lavoro

Per ogni issue si crea un branch, dove fai tutti i commit che vuoi. Finché non lo unisci, `main` non cambia. Se l'idea non funziona, abbandoni il branch senza conseguenze.

Il nome nel progetto è `NUMERO-DESCRIZIONE-BREVE`, per esempio `1-guide-progetto`: dal nome si risale alla issue.

### Pull request

Spesso abbreviata in PR. È una pagina su GitHub che dice: "nel mio branch ci sono queste modifiche, propongo di unirle a `main`". Mostra:

- la descrizione di cosa cambia e perché;
- i commit;
- le differenze riga per riga, che si possono commentare;
- il risultato dei controlli automatici (la CI, spiegata nella guida [GitHub Actions](github-actions.md)).

Il nome significa "richiesta di *pull*": chiedi al progetto principale di "tirare dentro" il tuo lavoro. Aprirla **non cambia `main`**: succede solo con il merge.

Se dopo l'apertura fai altri commit nello stesso branch e li carichi con `git push`, la pull request si aggiorna da sola. Non serve aprirne un'altra.

**Chi la controlla se lavori da solo?** Nessuno deve approvarla, ma [i test verdi sono obbligatori](github-actions.md#6-bloccare-il-merge-se-è-rosso). Rileggere tutte le differenze in una pagina diversa dall'editor fa comunque trovare molti errori.

### Come si collegano

Se nella descrizione della pull request scrivi `Closes #1`, GitHub la collega alla issue 1 e **chiude la issue da solo** quando la pull request viene unita a `main`.

A distanza di mesi puoi quindi partire da una riga di codice e risalire al motivo: riga, commit, pull request, issue.

### I tre modi di fare il merge

Supponiamo che il branch abbia i commit C e D:

| Modo | Risultato su `main` | Opzione di `gh pr merge` |
|---|---|---|
| Merge commit | C, D e un commit in più che li unisce | `--merge` |
| Squash | Un solo commit con tutte le modifiche | `--squash` |
| Rebase | C e D riscritti in fila, senza commit di unione | `--rebase` |

**Consigliato qui: squash.** Nel branch puoi fare commit piccoli e disordinati, mentre `main` riceve un commit pulito per ogni pull request.

## 4. Il giro completo, passo per passo

### La prima volta

Serve [Homebrew](preparazione-mac.md#2-homebrew). Installa `gh`, collega il tuo account e scarica il progetto:

```bash
brew install gh
gh auth login
git config --global user.name "NOME"
git config --global user.email "$(gh api user --jq '"\(.id)+\(.login)@users.noreply.github.com"')"
cd ~/Desktop
gh repo clone MarcPic/collezionisti
cd collezionisti
git status
```

- `gh auth login` fa alcune domande: scegli GitHub.com, HTTPS e il browser.
- Nome ed email compaiono in ogni commit, e il repository è pubblico. Per non mostrare la tua email si usa l'indirizzo "noreply" di GitHub: il comando tra `$(...)` chiede i dati del tuo account e lo compone.
- `clone` crea la cartella `collezionisti` con tutta la storia. Alla fine deve comparire `On branch main`.

### Ogni modifica

    Sul Mac                              Su GitHub
    gh issue create            -->       issue aperta
    gh issue develop           <--       branch collegato alla issue
    modifiche e git commit
    git push                   -->       branch aggiornato
    gh pr create               -->       pull request, partono i test
    gh pr checks --watch       <--       test verdi
    gh pr merge                -->       main aggiornato, issue chiusa
    main aggiornato            <--

Esempio con la issue 1. Cambia numero, nomi e testi.

**1. Parti da `main` aggiornato.**

```bash
git switch main
git pull
```

**2. Crea la issue** e prendi nota del numero stampato alla fine dell'indirizzo.

```bash
gh issue create --title "TITOLO" --body "DESCRIZIONE"
```

**3. Crea il branch collegato alla issue e spostati lì.**

```bash
gh issue develop 1 --name 1-guide-progetto --checkout
```

**4. Lavora sui file**, poi guarda cosa è cambiato.

```bash
git status
git diff
```

Se il testo è lungo, `git diff` lo apre in un visualizzatore: scorri con le frecce ed esci con `q`.

**5. Salva con un commit.** Puoi ripetere i passi 4 e 5 quante volte vuoi.

```bash
git add NOME-FILE
git diff --staged
git commit -m "Aggiunge le guide del progetto"
```

**6. Carica il branch su GitHub.** Se lo hai creato con `git switch -c` e non con `gh issue develop`, la prima volta serve `git push -u origin HEAD`.

```bash
git push
```

**7. Apri la pull request.**

```bash
gh pr create --title "Aggiunge le guide del progetto" --body "Closes #1"
```

**8. Rileggila nel browser**, soprattutto la scheda "Files changed".

```bash
gh pr view --web
```

**9. Aspetta che i test siano verdi.** Finché non passano, GitHub rifiuta il merge. Se uno è rosso: [cosa fare](github-actions.md#5-leggere-il-risultato).

```bash
gh pr checks --watch
```

**10. Unisci e fai pulizia.** Il primo comando unisce la pull request, elimina il branch online e quello locale e ti riporta su `main` aggiornato. Il secondo toglie dal Mac il ricordo del branch eliminato online ([perché serve](#a-cosa-serve---prune)).

```bash
gh pr merge --squash --delete-branch
git fetch --prune
```

**11. Controlla.** La issue deve risultare chiusa e la modifica deve comparire nella storia.

```bash
git status
git log --oneline -3
gh issue view 1
```

## 5. Riferimento dei comandi Git

Sono le opzioni utili, non tutte quelle esistenti. L'elenco completo si legge con `git help COMANDO` (si esce con il tasto `q`).

### Configurare: `git config`

| Comando | Cosa fa |
|---|---|
| `git config --global user.name "NOME"` | Imposta il nome che compare nei commit |
| `git config --global user.email "EMAIL"` | Imposta l'email che compare nei commit |
| `git config --list --show-origin` | Mostra tutta la configurazione e il file da cui viene |

`--global` vale per tutti i repository del Mac. Senza, l'impostazione vale solo per il repository attuale e ha la precedenza.

### Creare o copiare un repository

| Comando | Cosa fa |
|---|---|
| `git init` | Trasforma la cartella attuale in un repository |
| `git clone URL` | Scarica un repository esistente con tutta la sua storia |

### Guardare lo stato: `git status`

Mostra il branch attuale, i file modificati, quelli in staging e quelli nuovi. Non cambia nulla: nel dubbio, lancialo.

| Opzione | Cosa fa |
|---|---|
| `-s` | Formato breve, una riga per file |
| `-b` | Con `-s`, aggiunge il branch |

Nel formato breve: `??` file nuovo non tracciato, `M` modificato, `A` aggiunto, `D` eliminato. La prima colonna riguarda lo staging, la seconda la cartella di lavoro.

### Vedere le differenze: `git diff`

| Comando | Cosa confronta |
|---|---|
| `git diff` | Modifiche non ancora in staging |
| `git diff --staged` | Ciò che entrerà nel prossimo commit |
| `git diff main...HEAD` | Tutto ciò che il branch attuale aggiunge rispetto a `main` |
| `git diff --stat` | Solo un riassunto per file |

Le righe con `+` sono aggiunte, quelle con `-` sono tolte. `git diff` non mostra i file nuovi finché non fai `git add`.

### Scegliere cosa salvare: `git add`

| Comando | Cosa fa |
|---|---|
| `git add FILE` | Aggiunge un file |
| `git add .` | Aggiunge tutto ciò che è cambiato nella cartella attuale e nelle sottocartelle |
| `git add -p` | Chiede conferma blocco per blocco: utile se in un file ci sono due modifiche diverse |

Con `git add .` controlla sempre `git status` prima del commit.

### Salvare: `git commit`

| Opzione | Cosa fa |
|---|---|
| `-m "TESTO"` | Scrive il messaggio direttamente nel comando |
| `-a` | Aggiunge da solo i file già tracciati e modificati, **non** quelli nuovi |
| `--amend` | Sostituisce l'ultimo commit, per correggere il messaggio o aggiungere un file dimenticato |

Usa `--amend` solo se il commit non è ancora su GitHub: crea un commit diverso al posto del precedente.

### Leggere la storia: `git log`, `git show`, `git blame`

| Comando | Cosa fa |
|---|---|
| `git log --oneline` | Un commit per riga |
| `git log -5` | Solo gli ultimi 5 |
| `git log --oneline --graph --all` | Disegna tutti i branch |
| `git log -- FILE` | Solo i commit che toccano quel file |
| `git log --format='%h %an <%ae> %s'` | Formato scelto da noi: codice breve, autore, email, messaggio |
| `git show CODICE` | Il contenuto di un commit |
| `git blame FILE` | Per ogni riga, l'ultimo commit che l'ha cambiata |

### Lavorare con i branch: `git switch` e `git branch`

| Comando | Cosa fa |
|---|---|
| `git switch NOME` | Si sposta su un branch esistente |
| `git switch -c NOME` | Crea un branch e ci si sposta |
| `git switch -` | Torna al branch precedente |
| `git branch` | Elenca i branch locali; l'asterisco indica quello attuale |
| `git branch -a` | Elenca anche quelli remoti |
| `git branch -vv` | Mostra il branch remoto collegato a ciascuno |
| `git branch -d NOME` | Elimina un branch, solo se è già stato unito. Dopo uno squash risponde lo stesso `not fully merged`, perché su `main` i commit sono diversi: se la pull request è unita, usa `-D` |
| `git branch -D NOME` | Lo elimina comunque: i commit non uniti possono andare persi |

Online troverai spesso `git checkout NOME` e `git checkout -b NOME`: è il modo più vecchio di fare le stesse cose.

### Comunicare con GitHub: `git fetch`, `git pull`, `git push`

| Comando | Cosa fa |
|---|---|
| `git fetch` | Scarica le novità senza toccare i tuoi file |
| `git fetch --prune` | In più dimentica i branch remoti che non esistono più |
| `git pull` | `fetch` e poi unisce le novità al branch attuale |
| `git merge origin/main` | Porta nel branch attuale le novità di `main`, dopo un `git fetch` |
| `git push` | Carica i commit del branch attuale |
| `git push -u origin HEAD` | Primo push di un branch: lo crea online con lo stesso nome e imposta l'upstream |
| `git remote -v` | Mostra gli indirizzi dei remote |

#### A cosa serve `--prune`

Il Mac tiene un promemoria di ogni branch visto su GitHub, con un nome che inizia per `origin/`. Quando il branch viene eliminato online il promemoria resta, perché `git fetch` da solo aggiunge e aggiorna, ma non toglie. *Prune* significa "potare": taglia i promemoria dei branch che online non esistono più.

    dopo il merge          GitHub: main    Mac: origin/main, origin/23-search-items
    git fetch              GitHub: main    Mac: origin/main, origin/23-search-items
    git fetch --prune      GitHub: main    Mac: origin/main

Quando trova qualcosa da togliere lo scrive; se non scrive niente, era già tutto in ordine:

    - [deleted]         (none)     -> origin/23-search-items

Per vedere i promemoria: `git branch -r` (`-r` sta per *remote*). Il comando non elimina niente su GitHub e non tocca né i tuoi file né i tuoi branch locali. Se lo salti non si rompe nulla: l'elenco si riempie solo di nomi vecchi.

`git push --force` sovrascrive la storia online e può cancellare il lavoro altrui. Non usarlo su `main`.

### Mettere da parte: `git stash`

Utile quando devi cambiare branch ma hai modifiche a metà.

| Comando | Cosa fa |
|---|---|
| `git stash` | Mette da parte le modifiche e ripulisce la cartella |
| `git stash -u` | Include anche i file nuovi |
| `git stash list` | Elenca ciò che hai messo da parte |
| `git stash pop` | Riprende le ultime modifiche e le toglie dall'elenco |

## 6. Riferimento dei comandi gh

`gh COMANDO SOTTOCOMANDO --help` mostra tutte le opzioni.

### Accesso: `gh auth`

| Comando | Cosa fa |
|---|---|
| `gh auth login` | Collega `gh` al tuo account; `--web` va direttamente al browser |
| `gh auth status` | Mostra l'account collegato e i permessi |
| `gh auth logout` | Scollega l'account dal Mac |

Dopo l'accesso `gh` conserva un **token**, un codice che dimostra a GitHub chi sei. Equivale a una password: non va incollato in chat, issue o file del repository.

### Repository: `gh repo`

| Comando | Cosa fa |
|---|---|
| `gh repo create NOME` | Crea un repository su GitHub |
| `gh repo view --web` | Apre il repository nel browser |
| `gh repo clone PROPRIETARIO/NOME` | Lo scarica sul Mac |

Opzioni di `gh repo create`:

| Opzione | Cosa fa |
|---|---|
| `--public` / `--private` | Visibile a tutti / solo a te e a chi inviti |
| `--source=.` | Parte dal repository locale nella cartella attuale |
| `--remote=origin` | Nome da dare al collegamento |
| `--push` | Carica subito i commit locali |
| `--description "TESTO"` | Descrizione mostrata su GitHub |

### Issue: `gh issue`

| Comando | Cosa fa |
|---|---|
| `gh issue create` | Crea una issue; senza opzioni fa le domande una alla volta |
| `gh issue list` | Elenca quelle aperte; `--state all` mostra anche le chiuse |
| `gh issue view 1` | Mostra la issue 1; `--web` la apre nel browser |
| `gh issue comment 1 --body "TESTO"` | Aggiunge un commento |
| `gh issue close 1` | La chiude a mano |
| `gh issue develop 1` | Crea su GitHub un branch collegato alla issue 1 |

Opzioni di `gh issue create`:

| Opzione | Cosa fa |
|---|---|
| `--title "TESTO"` | Titolo |
| `--body "TESTO"` | Descrizione, anche su più righe dentro le virgolette |
| `--label NOME` | Aggiunge un'etichetta esistente, per esempio `bug` |
| `--assignee @me` | La assegna a te |
| `--web` | Apre il modulo nel browser |

Opzioni di `gh issue develop`:

| Opzione | Cosa fa |
|---|---|
| `--name NOME` | Nome del branch |
| `--checkout` | Ti sposta subito sul nuovo branch |
| `--base NOME` | Branch da cui partire, al posto di quello predefinito |
| `--list` | Elenca i branch già collegati |

### Pull request: `gh pr`

| Comando | Cosa fa |
|---|---|
| `gh pr create` | Apre una pull request dal branch attuale |
| `gh pr list` | Elenca quelle aperte |
| `gh pr view` | Mostra quella del branch attuale; `--web` la apre nel browser |
| `gh pr diff` | Mostra le differenze nel terminale |
| `gh pr checks` | Mostra i controlli automatici; `--watch` aspetta che finiscano |
| `gh pr merge` | La unisce |
| `gh pr close NUMERO` | La chiude senza unirla |

Opzioni di `gh pr create`:

| Opzione | Cosa fa |
|---|---|
| `--title "TESTO"` | Titolo |
| `--body "TESTO"` | Descrizione, dove scrivere `Closes #NUMERO` |
| `--fill` | Prende titolo e descrizione dai commit |
| `--draft` | La apre come bozza: "ci sto ancora lavorando" |
| `--base NOME` | Branch in cui unire, di solito `main` |

Opzioni di `gh pr merge`:

| Opzione | Cosa fa |
|---|---|
| `--squash` / `--merge` / `--rebase` | Modo di unire, vedi sezione 3 |
| `--delete-branch` | Elimina il branch online e quello locale |
| `--auto` | Unisce da solo quando i requisiti obbligatori sono soddisfatti |

## 7. Annullare e risolvere problemi

Prima di tutto: `git status`. Spesso suggerisce già il comando giusto.

| Situazione | Soluzione |
|---|---|
| Ho fatto `git add` di un file per sbaglio | `git restore --staged FILE` (le modifiche restano) |
| Voglio buttare le modifiche a un file | `git restore FILE` (**le modifiche non salvate sono perse**) |
| Messaggio dell'ultimo commit sbagliato, non ancora caricato | `git commit --amend -m "NUOVO TESTO"` |
| Voglio disfare l'ultimo commit non caricato, tenendo il lavoro | `git reset --soft HEAD~1` |
| Voglio annullare un commit già su GitHub | Da un branch nuovo, `git revert --no-edit CODICE`: crea un commit che fa l'opposto. Poi push e pull request come sempre |
| Ho modificato i file mentre ero su `main`, senza commit | `git switch -c NOME-BRANCH`: le modifiche ti seguono |
| Ho fatto un commit su `main` | `git switch -c NOME-BRANCH`, poi `git branch -f main origin/main`: il commit resta nel branch nuovo e `main` torna uguale a GitHub |
| Ho perso un commit | `git reflog` elenca i punti in cui sei stato. Trova il codice del commit e lancia `git switch -c recupero CODICE` |
| `git push` risponde `rejected` e `fetch first` | Online ci sono commit che non hai: `git pull --no-rebase --no-edit`, che li unisce ai tuoi, poi di nuovo `git push` |
| `git switch` risponde `would be overwritten` | Hai modifiche a metà: fai un commit, oppure [mettile da parte](#mettere-da-parte-git-stash) |
| Il terminale mostra un testo e non risponde | Sei nel visualizzatore: premi `q` |
| Si è aperto un editor nel terminale | È `vim`: premi `Esc`, scrivi `:wq` e premi Invio per salvare; con `:q!` esci senza salvare |

`git reset --hard` cancella le modifiche non salvate senza chiedere conferma: evitalo se non sei sicuro.

### Conflitti

Un conflitto nasce quando due branch cambiano le stesse righe e Git non sa quale versione tenere. Non è un errore. Te ne accorgi dalla pull request: GitHub scrive che ci sono conflitti e blocca il merge.

**1. Porta le novità di `main` nel tuo branch:**

```bash
git switch NOME-BRANCH
git fetch
git merge origin/main
```

**2. Apri i file elencati.** Git ha segnato i punti così:

    <<<<<<< HEAD
    la versione del tuo branch
    =======
    la versione di main
    >>>>>>> origin/main

Scrivi la versione finale e togli le tre righe di segni.

**3. Concludi.** `--no-edit` accetta il messaggio già pronto. La pull request si aggiorna da sola e i test ripartono.

```bash
git add FILE
git commit --no-edit
git push
```

Per rinunciare e tornare a prima: `git merge --abort`.

### Ho pubblicato un segreto

Cancellarlo con un nuovo commit **non basta**, perché resta nella storia. La prima cosa da fare è renderlo inutile: cambia la password o revoca il token. Solo dopo si pensa a ripulire la storia.

## 8. Diario del progetto

### 28 dicembre 2026: configurazione e primo commit

Configurati `gh` e l'identità nei commit, come in [La prima volta](#la-prima-volta). Il primo commit contiene la struttura iniziale. Git non salva le cartelle vuote, per questo alcune contenevano un file `.gitkeep`.

Il repository online è nato dalla cartella sul Mac: questo comando lo crea pubblico, lo collega come `origin` e carica il commit.

```bash
gh repo create collezionisti --public --source=. --remote=origin --push
```

È l'unico commit fatto direttamente su `main`: da qui in poi si passa da issue, branch e pull request.

### 28 dicembre 2026: prima issue e prima pull request

Primo [giro completo](#ogni-modifica), usato per aggiungere queste guide (issue 1). I file modificati mentre eravamo su `main` ci hanno seguito sul branch nuovo, perché non erano ancora in un commit.
