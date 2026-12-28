# Maven

Indice:

1. [A cosa serve](#1-a-cosa-serve)
2. [Le cartelle di un progetto](#2-le-cartelle-di-un-progetto)
3. [Il file pom.xml](#3-il-file-pomxml)
4. [Il ciclo di costruzione](#4-il-ciclo-di-costruzione)
5. [Comandi](#5-comandi)
6. [Leggere il risultato](#6-leggere-il-risultato)
7. [Problemi comuni](#7-problemi-comuni)
8. [Diario del progetto](#8-diario-del-progetto)

I comandi vanno lanciati dalla cartella del servizio, per esempio `services/catalog`.

## 1. A cosa serve

Un progetto Java usa decine di librerie, va compilato, provato e impacchettato. Maven fa tutto questo leggendo un solo file, `pom.xml`. Fa per Java quello che `npm` fa per Node.

**`mvnw`** è il Maven *wrapper*, uno script dentro il progetto. Al primo uso scarica la versione di Maven indicata in `.mvn/wrapper/maven-wrapper.properties`. Così tutti usano la stessa e non serve installarlo. `mvnw.cmd` è la versione per Windows.

`./` davanti al nome significa "il file che sta in questa cartella".

## 2. Le cartelle di un progetto

    services/catalog/
        pom.xml                 descrizione del progetto
        mvnw, .mvn/             il wrapper
        src/main/java/          il codice dell'applicazione
        src/main/resources/     la configurazione, per esempio application.yaml
        src/test/java/          i test, che non finiscono nell'applicazione
        target/                 tutto ciò che Maven genera

`target/` è esclusa da Git: si può cancellare e ricreare in ogni momento.

## 3. Il file pom.xml

È scritto in XML: ogni informazione sta tra un'etichetta di apertura e una di chiusura, `<version>4.2.1</version>`.

**Chi siamo.** Tre valori identificano ogni progetto o libreria Java:

| Etichetta | Significato | Nel Catalogo |
|---|---|---|
| `groupId` | Chi lo produce, di solito un dominio al contrario | `it.collezionisti` |
| `artifactId` | Nome del progetto | `catalog` |
| `version` | Versione; `SNAPSHOT` significa in lavorazione | `0.0.1-SNAPSHOT` |

**Da chi ereditiamo.** `<parent>` indica `spring-boot-starter-parent`, versione `4.2.1`. Contiene un elenco di versioni di librerie provate insieme. Per questo le nostre dipendenze non hanno `<version>`: la decide Spring Boot. Per aggiornare tutto si cambia un numero solo.

**Cosa usiamo.** Ogni `<dependency>` è una libreria. Quelle con `starter` nel nome sono pacchetti di librerie che lavorano insieme:

| Dipendenza | Cosa aggiunge |
|---|---|
| `spring-boot-starter-webmvc` | API HTTP, conversione da e verso JSON, server web Tomcat |
| `spring-boot-starter-data-mongodb` | Lettura e scrittura su MongoDB |
| `spring-boot-starter-validation` | Controllo dei dati in ingresso |
| `spring-boot-starter-actuator` | Indirizzi per sapere se il servizio sta bene |
| `spring-boot-starter-...-test` | Strumenti di test per ciascuno dei precedenti |
| `spring-boot-testcontainers`, `testcontainers-...` | MongoDB temporaneo durante i test |

`<scope>test</scope>` significa che la libreria serve solo ai test e non finisce nell'applicazione.

**Come si costruisce.** `spring-boot-maven-plugin` crea un unico file `.jar` che contiene anche tutte le librerie: per avviarlo basta Java.

## 4. Il ciclo di costruzione

Maven lavora per fasi in ordine. Chiederne una esegue **anche tutte le precedenti**:

| Fase | Cosa fa |
|---|---|
| `validate` | Controlla che il progetto sia corretto |
| `compile` | Trasforma i file `.java` in `.class` |
| `test` | Compila e lancia i test |
| `package` | Crea il file `.jar` in `target/` |
| `verify` | Esegue i controlli finali |
| `install` | Copia il `.jar` nell'archivio locale di Maven, `~/.m2` |

Usiamo `verify`: fa tutto il necessario e non lascia nulla fuori dal progetto.

## 5. Comandi

| Comando | Cosa fa |
|---|---|
| `./mvnw verify` | Compila, lancia tutti i test e crea il `.jar` |
| `./mvnw test` | Si ferma dopo i test |
| `./mvnw test -Dtest=NomeDelTest` | Lancia una sola classe di test |
| `./mvnw test -Dtest=NomeDelTest#metodo` | Lancia un solo test |
| `./mvnw spring-boot:run` | Avvia l'applicazione; `Ctrl + C` la ferma |
| `./mvnw spring-boot:test-run` | La avvia con il MongoDB temporaneo dei test |
| `./mvnw clean verify` | Cancella `target/` e rifà tutto da capo |
| `./mvnw dependency:tree` | Mostra tutte le librerie, comprese quelle portate da altre |

| Opzione | Cosa fa |
|---|---|
| `-q` | Mostra solo gli errori |
| `-B` | Senza domande né colori, adatto alla CI |
| `-ntp` | Nasconde l'avanzamento dei download |
| `-o` | Lavora senza internet, con ciò che è già scaricato |
| `-DskipTests` | Salta i test: da non usare prima di un commit |

## 6. Leggere il risultato

L'output è lungo, ma bastano poche righe:

    [INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
    [INFO] BUILD SUCCESS

- **Failures**: il test è stato eseguito, ma il risultato non era quello atteso.
- **Errors**: il test si è interrotto per un errore imprevisto.
- **Skipped**: test non eseguiti.

Con `BUILD FAILURE`, cerca la **prima** riga `[ERROR]`: spesso le altre sono conseguenze. I dettagli dei test stanno in `target/surefire-reports/`.

I `WARNING` su "Java agent" e Mockito sono normali: avvisano di un cambiamento previsto in versioni future di Java.

## 7. Problemi comuni

| Sintomo | Causa e soluzione |
|---|---|
| `Could not find a valid Docker environment` | Docker Desktop è spento: `open -a Docker` |
| `release version 25 not supported` | Maven usa un Java più vecchio: controlla `echo $JAVA_HOME` |
| `permission denied: ./mvnw` | Manca il permesso di esecuzione: `chmod +x mvnw` |
| `no such file or directory: ./mvnw` | Sei nella cartella sbagliata: `cd services/catalog` |
| Errori strani dopo molte modifiche | `./mvnw clean verify` |

## 8. Diario del progetto

### 28 dicembre 2026: progetto del servizio Catalogo

Issue 5, branch `5-catalog-project`.

Il progetto è stato creato con [start.spring.io](https://start.spring.io), il generatore ufficiale di Spring. `curl` scarica l'archivio: ogni `-d` è una scelta, `-o` è il nome del file da salvare e `-f` fa fallire il comando se il sito risponde con un errore.

```bash
curl -f https://start.spring.io/starter.zip \
  -d type=maven-project -d language=java \
  -d bootVersion=4.2.1 -d javaVersion=25 \
  -d groupId=it.collezionisti -d artifactId=catalog -d name=catalog \
  -d packageName=it.collezionisti.catalog \
  -d configurationFileFormat=yaml \
  -d dependencies=web,data-mongodb,validation,actuator,testcontainers \
  -o catalog.zip
unzip catalog.zip -d services/catalog
rm catalog.zip
```

Poi abbiamo compilato e lanciato il test di avvio, con esito `BUILD SUCCESS`:

```bash
cd services/catalog
./mvnw verify
```
