# Build context: the repository root (the service compiles platform-core). See compose.yaml.

FROM eclipse-temurin:25-jdk-noble@sha256:0538ad255ad3893e3598b0b46f0314ae258481d483428c28f0ec3743602ac210 AS build
# The page is built with Node, which needs this library; pnpm brings the Node itself.
RUN apt-get update && apt-get install -y --no-install-recommends libatomic1 && rm -rf /var/lib/apt/lists/*
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon --quiet :agents:regulation:bootJar \
 && java -Djarmode=tools -jar agents/regulation/build/libs/regulation.jar \
    extract --layers --launcher --destination /extracted

FROM eclipse-temurin:25-jre-noble@sha256:4d4dcd22a86e89648ddee73ca484ae307df38d26c33a7475fe0b0458d2da2c0e
RUN useradd --system --uid 10001 --no-create-home regulation
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
# The acts: regulation.corpus.directory defaults to this folder, relative to the working directory.
COPY agents/regulation/corpus ./corpus
USER regulation
EXPOSE 8080
# The embedding model loads native libraries.
ENTRYPOINT ["java", "--enable-native-access=ALL-UNNAMED", "org.springframework.boot.loader.launch.JarLauncher"]
