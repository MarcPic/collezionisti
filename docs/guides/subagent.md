# Subagent di Claude

Indice:

1. [A cosa servono](#1-a-cosa-servono)
2. [Come è fatto il file](#2-come-è-fatto-il-file)
3. [Usare il revisore delle guide](#3-usare-il-revisore-delle-guide)
4. [Problemi comuni](#4-problemi-comuni)
5. [Diario del progetto](#5-diario-del-progetto)

## 1. A cosa servono

**Il problema.** Chi ha appena scritto un testo non ne vede i buchi: sa già cosa voleva dire. Vale anche per Claude. Se rilegge una guida nella stessa conversazione in cui l'ha scritta, ricorda tutto il ragionamento e la trova chiara.

**L'idea.** Farla leggere a qualcuno che non sa niente. Un **subagent** è un secondo Claude che parte da zero: non vede la conversazione, riceve solo un compito, lo svolge e consegna un rapporto.

    Tu: "fai rileggere docker.md"
          |
          v
    Claude (conosce la conversazione)
          |  "leggi docs/guides/docker.md"
          v
    revisore-guide (non sa niente)  --->  legge la guida e i file del progetto
          |
          |  rapporto: dove mi sono bloccato
          v
    Claude controlla che i problemi siano veri, poi corregge

Il subagent trova i problemi, non li corregge: chi giudica e chi scrive restano separati.

## 2. Come è fatto il file

Ogni subagent è un file di testo in `.claude/agents/`. Questo è l'inizio di [revisore-guide.md](../../.claude/agents/revisore-guide.md):

```markdown
---
name: revisore-guide
description: Rilegge una guida di docs/guides/ come una persona che ...
tools: Read, Grep, Glob
---

Sei una persona che ha studiato le basi della programmazione, ma ...
```

| Parte | A cosa serve |
|---|---|
| `name` | Il nome con cui chiamarlo |
| `description` | Quando usarlo: la legge Claude per scegliere il subagent adatto |
| `tools` | Cosa può fare. `Read` legge un file, `Grep` cerca un testo, `Glob` cerca file per nome. Senza `Edit`, `Write` e `Bash` non può modificare né eseguire niente |
| Il testo sotto | Le istruzioni: chi è, come lavora, cosa consegna |

C'è anche `model`, facoltativo: se manca, il subagent usa lo stesso modello della conversazione.

Per cambiare come lavora basta modificare il testo. Il file è nel repository, quindi passa da una pull request come il codice.

## 3. Usare il revisore delle guide

Si usa quando una guida è nuova, quando cambia molto e alla fine di ogni fase. Si chiede nella chat di **Claude Code**, l'assistente che lavora sui file del progetto dentro VS Code ([installazione](preparazione-mac.md#7-vs-code)), indicando la guida:

```text
Usa il subagent revisore-guide per rileggere docs/guides/docker.md
```

Dopo qualche minuto arriva il rapporto: un giudizio, ciò che il lettore ha capito, al massimo dieci problemi, gli argomenti che mancano, le ripetizioni e i comandi da provare.

**Il rapporto non è una verità.** Il revisore legge e basta, quindi può sbagliarsi su cosa fa un comando. Prima di correggere si controlla ogni problema, eseguendo il comando o l'esempio.

Ogni subagent consuma l'uso di Claude come una conversazione a parte: meglio una guida che è cambiata davvero che tutte ogni volta.

## 4. Problemi comuni

| Problema | Soluzione |
|---|---|
| Claude non trova il subagent | Il file dev'essere in `.claude/agents/`, finire in `.md` e avere `name` e `description` tra le due righe `---` |
| Il rapporto è vago | Indica una guida sola e cosa ti preme, per esempio "controlla soprattutto il primo avvio" |
| Segnala una cosa che nel progetto è giusta | Le istruzioni sono poco chiare su quel punto: correggile nel file del subagent |

## 5. Diario del progetto

### 29 dicembre 2026: il revisore delle guide

Primo subagent, `revisore-guide`, usato su tutte le guide. I problemi trovati più spesso:

- comandi senza il risultato da aspettarsi o senza la cartella in cui lanciarli;
- parole usate prima di essere spiegate, come "costruttore" o "replica set";
- la stessa spiegazione in due posti: la guida di riferimento di Spring ripeteva Java e un secondo esempio sui libri. Ora descrive il Catalogo.

Alcune segnalazioni erano sbagliate, e l'abbiamo scoperto eseguendo i comandi. Per esempio, dopo un `push` rifiutato consigliava solo `git pull`, che però si ferma chiedendo come unire le modifiche.
