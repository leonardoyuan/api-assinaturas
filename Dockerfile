# ---- build ----
FROM eclipse-temurin:21-jdk AS build
WORKDIR /app

# Dependências antes do código: só são baixadas de novo quando o pom.xml muda
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline

COPY src src
# Testes rodam no CI (Testcontainers precisa de Docker)
RUN ./mvnw -B package -DskipTests

# ---- runtime ----
FROM eclipse-temurin:21-jre
WORKDIR /app

RUN useradd --system app
USER app

COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
