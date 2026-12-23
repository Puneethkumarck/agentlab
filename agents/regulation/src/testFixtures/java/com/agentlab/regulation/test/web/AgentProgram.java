package com.agentlab.regulation.test.web;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.concurrent.TimeUnit.SECONDS;

import com.agentlab.platform.test.postgres.TestDatabase;
import com.agentlab.regulation.test.config.ScriptedModel;

import java.io.IOException;
import java.nio.file.Path;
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

  static AgentProgram start(String jar, TestDatabase database) throws IOException {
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
