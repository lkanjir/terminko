FROM eclipse-temurin:25-jdk AS build

WORKDIR /workspace

COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN ./mvnw -q -DskipTests dependency:go-offline

COPY src src
RUN ./mvnw -q -DskipTests package

FROM eclipse-temurin:25-jre

WORKDIR /app

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

RUN groupadd --system terminko \
    && useradd --system --gid terminko --home-dir /app --no-create-home terminko

COPY --from=build /workspace/target/*.jar app.jar

USER terminko

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
