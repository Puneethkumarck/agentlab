package com.agentlab.regulation.test.web;

import static lombok.AccessLevel.PRIVATE;
import static org.awaitility.Awaitility.await;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import lombok.NoArgsConstructor;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class PageAgent {

  public static void main(String[] args) throws Exception {
    refuseKeys(List.of(args).subList(1, args.length), System.getenv());
    ProcessHandle.current()
        .parent()
        .ifPresent(starter -> Thread.ofVirtual().start(() -> endWith(starter)));
    var postgres = SharedPostgres.forThisProgram();
    var agent = AgentProgram.start(args[0], postgres.database());
    var earlyAgents = EarlyAgents.serve(args[0]);
    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(() -> {
              earlyAgents.close();
              agent.close();
              postgres.close();
            }));
    Thread.ofVirtual().start(() -> announceWhenReady(agent, earlyAgents));
    end("the agent ended with " + agent.process().waitFor());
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

  private static void announceWhenReady(AgentProgram agent, EarlyAgents earlyAgents) {
    try (var client = HttpClient.newHttpClient()) {
      var address = agent.address().join();
      var readiness =
          HttpRequest.newBuilder(URI.create(address + "/actuator/health/readiness")).build();
      await()
          .atMost(Duration.ofMinutes(2))
          .until(
              () -> client.send(readiness, BodyHandlers.discarding()).statusCode(),
              status -> status == 200);
      System.out.println(
          "PAGE AGENT %s MODEL %s EARLY %s READY"
              .formatted(address, SharedWireMock.baseUrl(), earlyAgents.address()));
    } catch (RuntimeException failure) {
      end("the agent did not get ready: " + failure.getMessage());
    }
  }
}
