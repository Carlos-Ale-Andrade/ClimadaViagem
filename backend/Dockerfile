# ---------- Etapa 1: compilar o projeto com Maven ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
# Copiamos só o pom.xml primeiro: o Docker guarda em cache o download das
# dependências e só baixa de novo se o pom.xml mudar.
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# ---------- Etapa 2: imagem final, só com o Java e o .jar (bem menor) ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/clima-api-1.0.0.jar app.jar

# O arquivo do SQLite fica em /data, que é um volume (os dados sobrevivem ao reiniciar)
ENV CLIMA_DB=/data/clima.db
VOLUME /data
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
