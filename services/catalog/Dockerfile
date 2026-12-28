# Fase 1: compila il programma. Servono Maven, il JDK e il codice sorgente.
FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
WORKDIR /app

# Prima solo le librerie: finché pom.xml non cambia, Docker riusa questo strato.
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw --batch-mode dependency:go-offline

# I test non girano qui: li esegue la CI, perché hanno bisogno di Docker.
COPY src src
RUN ./mvnw --batch-mode package -DskipTests

# Fase 2: l'immagine finale. Contiene solo Java e il programma.
FROM eclipse-temurin:25.0.5.1_2-jre-noble
WORKDIR /app

RUN useradd --system --no-create-home catalog
USER catalog

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
