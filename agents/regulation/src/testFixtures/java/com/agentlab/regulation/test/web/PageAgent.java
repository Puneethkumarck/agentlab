package com.agentlab.regulation.test.web;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.SECONDS;
import static lombok.AccessLevel.PRIVATE;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.config.ScriptedModel;

import lombok.NoArgsConstructor;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class PageAgent {

  private static final String STOP_WITH_THE_LAUNCHER =
      """
      exec 3<&0
      "$@" &
      agent=$!
      (cat <&3; kill $agent) >/dev/null 2>&1 &
      wait $agent
      """;
  private static final Pattern PORT = Pattern.compile("Tomcat started on port (\\d+)");

  public static void main(String[] args) throws Exception {
    refuseKeys(List.of(args).subList(1, args.length), System.getenv());
    ProcessHandle.current()
        .parent()
        .ifPresent(starter -> Thread.ofVirtual().start(() -> endWith(starter)));
    var postgres = SharedPostgres.forThisProgram();
    var agent = start(args[0], postgres.arguments());
    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(() -> {
              stop(agent);
              postgres.close();
            }));
    Thread.ofVirtual().start(() -> announceWhenReady(agent));
    end("the agent ended with " + agent.waitFor());
  }

  public static void refuseKeys(List<String> keys, Map<String, String> environment) {
    var found = keys.stream().filter(environment::containsKey).toList();
    if (!found.isEmpty()) {
      throw new IllegalStateException(
          "The page is tested with a scripted model only; unset " + String.join(", ", found));
    }
  }

  private static void endWith(ProcessHandle starter) {
    starter.onExit().join();
    end("its starter is gone");
  }

  private static void end(String reason) {
    System.err.println("PageAgent ends: " + reason);
    System.exit(1);
  }

  private static Process start(String jar, String... database) throws IOException {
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
                    "--regulation.corpus.directory=src/testFixtures/corpus",
                    "--management.otlp.metrics.export.enabled=false"),
                Stream.of(ScriptedModel.settings()),
                Stream.of(database))
            .flatMap(part -> part)
            .toList();
    var builder = new ProcessBuilder(command).redirectErrorStream(true);
    builder.environment().clear();
    return builder.start();
  }

  private static void announceWhenReady(Process agent) {
    try (var log = agent.inputReader(UTF_8)) {
      for (var line = log.readLine(); line != null; line = log.readLine()) {
        System.err.println(line);
        var port = PORT.matcher(line);
        if (port.find()) {
          var address = "http://127.0.0.1:" + port.group(1);
          Thread.ofVirtual().start(() -> awaitReadiness(address));
        }
      }
    } catch (IOException closed) {
      end("the agent's log cannot be read: " + closed.getMessage());
    }
  }

  private static void awaitReadiness(String address) {
    var readiness =
        HttpRequest.newBuilder(URI.create(address + "/actuator/health/readiness")).build();
    try (var client = HttpClient.newHttpClient()) {
      await()
          .atMost(Duration.ofMinutes(2))
          .until(
              () -> client.send(readiness, BodyHandlers.discarding()).statusCode(),
              status -> status == 200);
      System.out.println("PAGE AGENT " + address + " MODEL " + SharedWireMock.baseUrl() + " READY");
    } catch (RuntimeException failure) {
      end("the agent did not get ready: " + failure.getMessage());
    }
  }

  private static void stop(Process agent) {
    try {
      agent.getOutputStream().close();
      if (!agent.waitFor(15, SECONDS)) {
        agent.descendants().forEach(ProcessHandle::destroyForcibly);
      }
    } catch (IOException closed) {
      agent.descendants().forEach(ProcessHandle::destroyForcibly);
    } catch (InterruptedException stopped) {
      Thread.currentThread().interrupt();
    }
  }
}
