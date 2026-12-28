# Preparazione del Mac

Cosa abbiamo installato, perché e come rifarlo su un altro computer.

## 1. Il terminale in breve

macOS usa la shell **zsh**, il programma che legge ed esegue i comandi. All'apertura di ogni terminale legge il file `~/.zshrc`, dove `~` è la tua cartella personale: lì stanno le impostazioni che devono valere sempre.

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

## 2. Homebrew

Installa e aggiorna programmi dal terminale.

| Comando | Cosa fa |
|---|---|
| `brew install NOME` | Installa un programma da terminale |
| `brew install --cask NOME` | Installa un'applicazione con finestre, in `/Applications` |
| `brew list` | Elenca ciò che è installato |
| `brew upgrade NOME` | Aggiorna un programma |
| `brew uninstall NOME` | Lo rimuove |

## 3. Java

Serve per il backend. Usiamo **Temurin 25**, una distribuzione gratuita del JDK, cioè l'insieme di strumenti per compilare ed eseguire Java. La variabile `JAVA_HOME`, impostata in `~/.zshrc`, dice agli altri programmi quale JDK usare: è importante perché sul Mac c'è anche il 26.

```bash
java -version
echo $JAVA_HOME
/usr/libexec/java_home -V
```

L'ultimo comando elenca tutti i JDK installati.

## 4. Node, fnm e npm

- **Node** esegue JavaScript fuori dal browser: serve agli strumenti di Angular.
- **fnm** gestisce più versioni di Node sullo stesso Mac.
- **npm** arriva con Node e gestisce i pacchetti, come Maven per Java.

```bash
brew install fnm
echo 'eval "$(fnm env --use-on-cd)"' >> ~/.zshrc
source ~/.zshrc
fnm install 24
node -v
```

La riga aggiunta a `~/.zshrc` attiva fnm in ogni terminale. Con `--use-on-cd`, entrando in una cartella che contiene un file `.node-version` o `.nvmrc`, fnm passa da solo alla versione indicata.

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

`-g` installa il pacchetto per tutte le cartelle, `@22` fissa la versione principale. I pacchetti globali appartengono alla singola versione di Node: se la cambi e `ng` sparisce, reinstallalo.

## 6. Compass e Postman

- **MongoDB Compass** mostra e modifica i dati del database.
- **Postman** invia richieste HTTP alle API, per provare il backend senza il frontend. Con un account sincronizza le raccolte sul proprio cloud: non salvarci password o token reali.

```bash
brew install --cask mongodb-compass postman
```

## 7. VS Code

| Estensione | A cosa serve |
|---|---|
| `vscjava.vscode-java-pack` | Java: completamento, debug, test, Maven |
| `vmware.vscode-boot-dev-pack` | Spring Boot |
| `Angular.ng-template` | Template HTML di Angular |
| `dbaeumer.vscode-eslint` | Errori e cattive abitudini in TypeScript |
| `esbenp.prettier-vscode` | Formattazione del codice frontend |
| `EditorConfig.EditorConfig` | Applica le regole di `.editorconfig` |

```bash
code --install-extension NOME
code --list-extensions
```

Nelle impostazioni utente, `"claudeCode.initialPermissionMode": "default"` fa sì che ogni nuova sessione di Claude Code chieda conferma prima di modificare i file.

**Problema comune: una modifica fatta da altri sparisce.** Se un programma, per esempio Claude Code, cambia un file che hai aperto e in cui stai già scrivendo, VS Code può mostrare ancora la versione vecchia. Salvando, sovrascrivi quella nuova:

    Claude aggiunge due test      -->  sul disco: con i test
    VS Code ha la versione vecchia
    premi Cmd + S                 -->  sul disco: senza i test

- **Prima di scrivere** in un file appena modificato da altri, controlla che la modifica si veda. Se non si vede, chiudi la scheda e riaprila.
- **Se VS Code avvisa** che il contenuto del file è più recente, non sovrascrivere: confronta le due versioni.
- **Per sapere cosa è cambiato** rispetto all'ultimo commit: `git diff NOME_FILE`.

## 8. Docker: prima verifica

Docker esegue programmi in ambienti isolati. Un'**immagine** è il modello, un **container** è un'immagine in esecuzione. Il resto è nella guida [Docker e Docker Compose](docker.md).

```bash
open -a Docker
docker run --rm hello-world
docker compose version
docker info --format 'CPU: {{.NCPU}}  Memoria: {{.MemTotal}}'
```

- `open -a Docker` avvia Docker Desktop, che deve essere acceso perché i comandi funzionino.
- `docker run` scarica l'immagine se manca e avvia un container; `--rm` lo elimina quando finisce.
- `docker info` mostra le risorse disponibili; `--format` sceglie cosa stampare.

Se compare `failed to connect to the docker API`, Docker Desktop è spento.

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

L'installazione di `gh` e la configurazione di Git sono nella guida [Git e GitHub](git-github.md#8-diario-del-progetto).
