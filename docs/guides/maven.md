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

**Il problema.** Un progetto Java usa decine di **librerie**, cioè codice già pronto scritto da altri. Bisogna scaricarle, compilare il nostro codice, provarlo e chiudere tutto in un file da avviare, il `.jar`.

**Maven** fa tutto questo leggendo un solo file, `pom.xml`:

    pom.xml --> Maven --> la libreria è già in ~/.m2 ?
                             |  sì: la usa
                             |  no: la scarica da Maven Central e la conserva lì
                             v
                          compila, prova, crea target/*.jar

`~/.m2` è una cartella del tuo Mac, condivisa da tutti i progetti. **Maven Central** è l'archivio pubblico delle librerie Java.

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

**Da chi ereditiamo.** `<parent>` indica `spring-boot-starter-parent`, versione `4.2.1`. Contiene un elenco di versioni di librerie provate insieme. Per questo quasi tutte le nostre dipendenze non hanno `<version>`: la decide Spring Boot, e per aggiornarle si cambia un numero solo. Fa eccezione `springdoc`, che non fa parte di Spring Boot: la sua versione si aggiorna a parte.

**Cosa usiamo.** Ogni `<dependency>` è una libreria. Quelle con `starter` nel nome sono pacchetti di librerie che lavorano insieme:

| Dipendenza | Cosa aggiunge |
|---|---|
| `spring-boot-starter-webmvc` | API HTTP, conversione da e verso JSON, server web Tomcat |
| `spring-boot-starter-data-mongodb` | Lettura e scrittura su MongoDB |
| `spring-boot-starter-validation` | Controllo dei dati in ingresso |
| `spring-boot-starter-actuator` | Indirizzi per sapere se il servizio sta bene |
| `springdoc-openapi-starter-webmvc-ui` | Il [manuale delle API](openapi.md), creato dal codice |
| `spring-boot-starter-...-test` | Strumenti di test per ciascuno dei precedenti |
| `spring-boot-testcontainers`, `testcontainers-...` | MongoDB temporaneo durante i test |

`<scope>test</scope>` significa che la libreria serve solo ai test e non finisce nell'applicazione.

**Come si costruisce.** `spring-boot-maven-plugin` crea un unico file `.jar` che contiene anche tutte le librerie: per avviarlo basta Java, con `java -jar`. È ciò che fa il [container](docker.md#servicescatalogdockerfile). `<java.version>` è la versione di Java del progetto. Le etichette vuote, come `<licenses>` e `<scm>`, le ha create il generatore e si possono ignorare.

### Aggiungere una libreria

1. Copia il blocco dalla documentazione della libreria, o cercala su [Maven Central](https://central.sonatype.com).
2. Incollalo in `pom.xml`, prima di `</dependencies>`. Per esempio:

   ```xml
   <dependency>
       <groupId>org.springframework.boot</groupId>
       <artifactId>spring-boot-starter-validation</artifactId>
   </dependency>
   ```

3. Se fa parte di Spring Boot non scrivere `<version>`, altrimenti sì.
4. Lancia `./mvnw verify`.

## 4. Il ciclo di costruzione

Maven lavora per fasi in ordine. Chiederne una esegue **anche tutte le precedenti**. Se una fallisce, le successive non partono:

    validate -> compile -> test -> package -> verify -> install
                             |                   |
               ./mvnw test --+     ./mvnw verify-+

| Fase | Cosa fa |
|---|---|
| `validate` | Controlla che il progetto sia corretto |
| `compile` | Trasforma i file `.java` in `.class` |
| `test` | Compila e lancia i test |
| `package` | Crea il file `.jar` in `target/` |
| `verify` | Esegue eventuali controlli sul `.jar`. Per ora non ne abbiamo, quindi equivale a `package` |
| `install` | Copia il `.jar` nell'archivio locale di Maven, `~/.m2` |

Usiamo `verify` perché, se un giorno aggiungeremo dei controlli, li eseguirà già. `install` non serve: nessun altro progetto usa il nostro `.jar`.

## 5. Comandi

**La prima volta** servono [Java 25](preparazione-mac.md#3-java) e Docker Desktop acceso, perché i test avviano un MongoDB temporaneo. Dalla cartella principale del progetto:

```bash
cd services/catalog
./mvnw verify
```

È più lento, perché scarica Maven e le librerie. È andato bene se in fondo leggi `BUILD SUCCESS`.

| Comando | Cosa fa |
|---|---|
| `./mvnw verify` | Compila, lancia tutti i test e crea il `.jar` |
| `./mvnw test` | Si ferma dopo i test |
| `./mvnw test -Dtest=CatalogItemServiceTest` | Lancia una sola classe di test |
| `./mvnw test -Dtest=CatalogItemServiceTest#removesSpacesAroundTheName` | Lancia un solo test |
| `./mvnw spring-boot:run` | Avvia l'applicazione; `Ctrl + C` la ferma. Per il Catalogo servono prima MongoDB e le variabili di `.env`: [come avviarlo](spring-boot-riferimento.md#avviare-il-catalogo-sul-mac) |
| `./mvnw spring-boot:test-run` | La avvia con il MongoDB temporaneo dei test |
| `./mvnw clean verify` | Cancella `target/` e rifà tutto da capo |
| `./mvnw dependency:tree` | Mostra tutte le librerie, comprese quelle portate da altre |

Una parola sola, come `verify`, è una **fase**. Con i due punti, come `spring-boot:run`, è un lavoro preciso di un **plugin**, cioè un'aggiunta a Maven.

| Opzione | Cosa fa |
|---|---|
| `-DNOME=VALORE` | Passa un'impostazione, come `-Dtest` qui sopra |
| `-q` | Toglie i messaggi di Maven, tranne gli errori. Quelli di Spring durante i test restano |
| `-B`, o `--batch-mode` | Senza domande né colori, adatto alla [CI](github-actions.md) |
| `-ntp` | Nasconde l'avanzamento dei download |
| `-o` | Lavora senza internet, con ciò che è già scaricato |
| `-DskipTests` | Salta i test: da non usare prima di un commit |

## 6. Leggere il risultato

L'output è lungo, ma basta guardare in fondo. L'ultima riga `Tests run` è il totale:

    [INFO] Tests run: 31, Failures: 0, Errors: 0, Skipped: 0
    [INFO] BUILD SUCCESS

- **Failures**: il test è stato eseguito, ma il risultato non era quello atteso.
- **Errors**: il test si è interrotto per un errore imprevisto.
- **Skipped**: test non eseguiti.

Se un test fallisce, sotto `Results` c'è scritto quale. Questo è il risultato vero dopo aver tolto apposta `.strip()` dal service:

    [ERROR]   CatalogItemServiceTest.removesSpacesAroundTheName:28
    expected: "2 euro"
     but was: "  2 euro "
    [ERROR] Tests run: 3, Failures: 1, Errors: 0, Skipped: 0
    [ERROR] BUILD FAILURE

Si legge: classe, nome del test, riga; sotto, il valore atteso e quello ottenuto. Se l'errore è un altro, parti dalla **prima** riga `[ERROR]`: spesso le altre sono conseguenze. I dettagli stanno in `target/surefire-reports/`.

I `WARNING` su "Java agent" e Mockito sono normali: avvisano di un cambiamento previsto in versioni future di Java.

## 7. Problemi comuni

| Sintomo | Causa e soluzione |
|---|---|
| `Could not find a valid Docker environment` | Docker Desktop è spento: `open -a Docker` |
| `release version 25 not supported` | Maven usa un Java più vecchio. `./mvnw -version` mostra quale: deve essere 25. Si corregge impostando [`JAVA_HOME`](preparazione-mac.md#3-java) |
| `Could not resolve dependencies` | Il nome o la versione di una libreria in `pom.xml` è sbagliato, oppure manca internet |
| `'dependencies.dependency.version' ... is missing` | La libreria non fa parte di Spring Boot: aggiungi `<version>` |
| `The connection string is invalid` | Hai avviato il Catalogo senza caricare `.env`: [come avviarlo](spring-boot-riferimento.md#avviare-il-catalogo-sul-mac) |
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
