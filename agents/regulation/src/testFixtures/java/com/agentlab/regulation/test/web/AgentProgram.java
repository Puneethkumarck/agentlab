package com.agentlab.regulation.test.web;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.SECONDS;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.test.config.ScriptedModel;
import com.agentlab.regulation.test.config.TestProperties;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Pattern;
import java.util.stream.Stream;

record AgentProgram(Process process, CompletableFuture<String> address) implements AutoCloseable {

  private static final String STOP_WITH_THE_LAUNCHER =
      """
      exec 3<&0
      "$@" &
      agent=$!
      (cat <&3; kill $agent) >/dev/null 2>&1 &
      wait $agent
      """;
  private static final Pattern PORT = Pattern.compile("Tomcat started on port (\\d+)");

  static final String MADE_UP_ACTS = "src/testFixtures/corpus";
  static final String REAL_ACTS = "corpus";

  static AgentProgram start(String jar, TestDatabase database, String corpus) throws IOException {
    var command =
        Stream.of(
                Stream.of(
                    "/bin/sh",
                    "-c",
                    STOP_WITH_THE_LAUNCHER,
                    "sh",
                    Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                    "--enable-native-access=ALL-UNNAMED",
                    "-jar",
                    jar,
                    "--server.port=0",
                    "--server.address=127.0.0.1",
                    "--" + TestProperties.COMMITTED_ACTS_ONLY,
                    "--regulation.corpus.directory=" + corpus,
                    "--management.otlp.metrics.export.enabled=false"),
                Stream.of(ScriptedModel.settings()),
                database.arguments())
            .flatMap(part -> part)
            .toList();
    var builder = new ProcessBuilder(command).redirectErrorStream(true);
    builder.environment().clear();
    var agent = new AgentProgram(builder.start(), new CompletableFuture<>());
    Thread.ofVirtual().start(agent::readLog);
    return agent;
  }

  private void readLog() {
    try (var log = process.inputReader(UTF_8)) {
      for (var line = log.readLine(); line != null; line = log.readLine()) {
        System.err.println(line);
        var port = PORT.matcher(line);
        if (port.find()) {
          address.complete("http://127.0.0.1:" + port.group(1));
        }
      }
      address.completeExceptionally(new IllegalStateException("the agent ended without a port"));
    } catch (IOException closed) {
      address.completeExceptionally(closed);
    }
  }

  void awaitReadiness() {
    var readiness =
        HttpRequest.newBuilder(URI.create(address.join() + "/actuator/health/readiness")).build();
    try (var client = HttpClient.newHttpClient()) {
      await()
          .atMost(Duration.ofMinutes(2))
          .until(
              () -> client.send(readiness, BodyHandlers.discarding()).statusCode(),
              status -> status == 200);
    }
  }

  @Override
  public void close() {
    try {
      process.getOutputStream().close();
      if (!process.waitFor(15, SECONDS)) {
        process.descendants().forEach(ProcessHandle::destroyForcibly);
      }
    } catch (IOException closed) {
      process.descendants().forEach(ProcessHandle::destroyForcibly);
    } catch (InterruptedException stopped) {
      Thread.currentThread().interrupt();
    }
  }
}
