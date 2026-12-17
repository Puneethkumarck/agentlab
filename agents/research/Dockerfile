# syntax=docker/dockerfile:1
# Build context: the repository root (the service compiles platform-core). See compose.yaml.

FROM eclipse-temurin:25-jdk-noble AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon --quiet :agents:research:bootJar \
 && java -Djarmode=tools -jar agents/research/build/libs/research-0.1.0-SNAPSHOT.jar \
    extract --layers --launcher --destination /extracted

FROM eclipse-temurin:25-jre-noble
RUN useradd --system --uid 10001 --no-create-home research
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
USER research
EXPOSE 8080
ENTRYPOINT ["java", "org.springframework.boot.loader.launch.JarLauncher"]
