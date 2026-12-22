# Build context: the repository root (the service compiles platform-core). See compose.yaml.

FROM eclipse-temurin:25-jdk-noble@sha256:0538ad255ad3893e3598b0b46f0314ae258481d483428c28f0ec3743602ac210 AS build
WORKDIR /workspace
COPY . .
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon --quiet :agents:coach:bootJar \
 && java -Djarmode=tools -jar agents/coach/build/libs/coach.jar \
    extract --layers --launcher --destination /extracted

FROM eclipse-temurin:25-jre-noble@sha256:4d4dcd22a86e89648ddee73ca484ae307df38d26c33a7475fe0b0458d2da2c0e
RUN useradd --system --uid 10001 --no-create-home coach
WORKDIR /app
COPY --from=build /extracted/dependencies/ ./
COPY --from=build /extracted/spring-boot-loader/ ./
COPY --from=build /extracted/snapshot-dependencies/ ./
COPY --from=build /extracted/application/ ./
# coach.course.file defaults to a file in this folder, relative to the working directory.
COPY agents/coach/course ./course
USER coach
EXPOSE 8080
# The embedding model loads native libraries.
ENTRYPOINT ["java", "--enable-native-access=ALL-UNNAMED", "org.springframework.boot.loader.launch.JarLauncher"]
