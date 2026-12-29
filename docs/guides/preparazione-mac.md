# Preparazione del Mac

Cosa installare per lavorare al progetto, perché e come controllare che funzioni.

## 1. Il terminale in breve

Il terminale è una finestra in cui si danno comandi scrivendo. Aprilo con `Cmd + Spazio`, scrivi `Terminale` e premi Invio. Lavora sempre **dentro una cartella**, e i comandi agiscono lì:

    ~                        la tua cartella personale
     +-- Desktop
          +-- collezionisti        cd ~/Desktop/collezionisti
               +-- services
                    +-- catalog    da collezionisti: cd services/catalog

| Comando | Cosa fa |
|---|---|
| `pwd` | Mostra in quale cartella sei |
| `ls` | Elenca i file; `ls -a` anche quelli nascosti, che iniziano con un punto |
| `cd NOME` | Entra in una cartella |
| `cd ..` | Torna alla cartella che la contiene |
| Tasto `Tab` | Completa il nome che stai scrivendo |
| Freccia su | Richiama il comando precedente |

A leggere ed eseguire i comandi è un programma chiamato **zsh**. All'apertura di ogni terminale legge il file `~/.zshrc`: lì stanno le impostazioni che devono valere sempre. Nelle guide trovi anche questi simboli:

| Simbolo o comando | Significato |
|---|---|
| `A \| B` | Passa il risultato di A al comando B |
| `A >> FILE` | Aggiunge il risultato in fondo al file |
| `A > FILE` | **Sostituisce** il contenuto del file |
| `$(A)` | Esegue A e ne usa il risultato |
| `\` a fine riga | Il comando continua nella riga successiva |
| `grep TESTO FILE` | Mostra le righe che contengono il testo; `-i` ignora le maiuscole, `-E` permette più alternative con `\|` |
| `source ~/.zshrc` | Rilegge le impostazioni senza riaprire il terminale |
| `Ctrl + C` | Interrompe il comando in corso |

**`command not found: NOME`** vuol dire che il programma non è installato, oppure che il terminale era già aperto quando l'hai installato: aprine uno nuovo.

## 2. Homebrew

Installa e aggiorna programmi dal terminale. Su un Mac nuovo non c'è: copia il comando da [brew.sh](https://brew.sh), incollalo nel terminale e premi Invio. Chiede la password del Mac; mentre la scrivi non compare niente, è normale. Alla fine mostra "Next steps", alcune righe da copiare ed eseguire: servono perché il terminale trovi `brew`.

`brew --version` deve stampare un numero di versione. Poi installa Git e `gh` seguendo [La prima volta](git-github.md#la-prima-volta), che scarica anche il progetto.

| Comando | Cosa fa |
|---|---|
| `brew install NOME` | Installa un programma da terminale |
| `brew install --cask NOME` | Installa un'applicazione con finestre, in `/Applications` |
| `brew list` | Elenca ciò che è installato |
| `brew upgrade NOME` | Aggiorna un programma |
| `brew uninstall NOME` | Lo rimuove |

## 3. Java

Serve per il **backend**, la parte del programma che lavora dietro le quinte. Usiamo **Temurin 25**, una distribuzione gratuita del **JDK**, cioè l'insieme di strumenti per compilare ed eseguire Java.

```bash
brew install --cask temurin@25
echo 'export JAVA_HOME=$(/usr/libexec/java_home -v 25)' >> ~/.zshrc
source ~/.zshrc
java -version
```

L'ultimo comando deve mostrare `25` e `Temurin`.

`JAVA_HOME` dice agli altri programmi quale JDK usare; `export` la rende visibile a loro e `-v 25` sceglie il 25 anche se ce ne sono altri. `/usr/libexec/java_home -V` elenca tutti i JDK installati.

## 4. Node, fnm e npm

Questa sezione e la prossima servono per il **frontend**, le pagine viste dall'utente, che arriva nella fase 2. Se lavori solo sul backend puoi saltarle.

- **Node** esegue JavaScript fuori dal browser: serve agli strumenti di Angular.
- **fnm** gestisce più versioni di Node sullo stesso Mac.
- **npm** arriva con Node e scarica le librerie, cioè il codice già pronto che un progetto usa.

```bash
brew install fnm
echo 'eval "$(fnm env --use-on-cd)"' >> ~/.zshrc
source ~/.zshrc
fnm install 24
node -v
```

`node -v` deve mostrare un numero che inizia con `v24`. La riga aggiunta a `~/.zshrc` attiva fnm in ogni terminale. Con `--use-on-cd`, entrando in una cartella che contiene un file `.node-version` o `.nvmrc`, fnm passa da solo alla versione indicata.

| Comando | Cosa fa |
|---|---|
| `fnm list` | Versioni installate |
| `fnm use 24` | Usa la 24 in questo terminale |
| `fnm default 24` | La rende predefinita |

## 5. Angular CLI

Il comando `ng` crea il progetto Angular, genera i componenti, avvia l'app e lancia i test.

```bash
npm install -g @angular/cli@22
ng version
```

`ng version` deve mostrare Angular CLI 22. `-g` installa il pacchetto per tutte le cartelle, `@22` fissa la versione principale. I pacchetti globali appartengono alla singola versione di Node: se la cambi e `ng` sparisce, reinstallalo.

## 6. Compass e Postman

- **MongoDB Compass** mostra e modifica i dati del database. Come collegarlo è in [Docker](docker.md#5-uso-quotidiano).
- **Postman** serve a provare il backend senza le pagine: vedi la [guida Postman](postman.md).

```bash
brew install --cask mongodb-compass postman
```

## 7. VS Code

È l'editor in cui scriviamo il codice:

```bash
brew install --cask visual-studio-code
```

Le estensioni aggiungono il supporto ai linguaggi:

| Estensione | A cosa serve |
|---|---|
| `vscjava.vscode-java-pack` | Java: completamento, debug, test, Maven |
| `vmware.vscode-boot-dev-pack` | Spring Boot |
| `Angular.ng-template` | Template HTML di Angular |
| `dbaeumer.vscode-eslint` | Errori e cattive abitudini in TypeScript |
| `esbenp.prettier-vscode` | Formattazione del codice frontend |
| `EditorConfig.EditorConfig` | Applica le regole di `.editorconfig` |
| `anthropic.claude-code` | Claude Code, l'assistente che lavora sui file del progetto. Richiede un account Claude |

Si installano una alla volta con il nome della prima colonna, per esempio:

```bash
code --install-extension vscjava.vscode-java-pack
code --list-extensions
```

Se compare `command not found: code`, in VS Code premi `Cmd + Shift + P` e scegli `Shell Command: Install 'code' command in PATH`.

**Claude Code** può chiedere conferma prima di modificare i file: premi `Cmd + Shift + P`, scegli `Preferences: Open User Settings (JSON)` e aggiungi tra le parentesi graffe `"claudeCode.initialPermissionMode": "default"`, separata dalle altre righe con una virgola.

**Problema comune: una modifica fatta da altri sparisce.** Se un programma, per esempio Claude Code, cambia un file che hai aperto e in cui stai già scrivendo, VS Code può mostrare ancora la versione vecchia. Salvando, sovrascrivi quella nuova:

    Claude aggiunge due test      -->  sul disco: con i test
    VS Code ha la versione vecchia
    premi Cmd + S                 -->  sul disco: senza i test

- **Prima di scrivere** in un file appena modificato da altri, controlla che la modifica si veda. Se non si vede, chiudi la scheda e riaprila.
- **Se VS Code avvisa** che il contenuto del file è più recente, non sovrascrivere: confronta le due versioni.
- **Per sapere cosa è cambiato** rispetto all'ultimo commit: `git diff NOME_FILE`.

## 8. Docker: prima verifica

Docker esegue programmi isolati dal resto del Mac: per esempio il nostro database. Come funziona è nella guida [Docker e Docker Compose](docker.md).

```bash
brew install --cask docker-desktop
open -a Docker
docker run --rm hello-world
```

`open -a Docker` avvia Docker Desktop, che deve restare acceso. Al primo avvio chiede di accettare le condizioni. L'ultimo comando deve stampare `Hello from Docker!`; se dà un errore, vedi i [problemi comuni di Docker](docker.md#7-problemi-comuni).

## 9. Diario

### 28 dicembre 2026: preparazione completata

| Strumento | Versione |
|---|---|
| Java (Temurin) | 25.0.5.1 |
| Node / npm | 24.24.0 / 11.21.3 |
| fnm | 1.39.0 |
| Angular CLI | 22.3.2 |
| gh | 2.108.0 |
| Docker / Compose | 29.4.0 / 5.8.1 |

Docker ha a disposizione 10 CPU e circa 8 GB di memoria, su 16 GB del Mac.
