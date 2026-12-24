package com.agentlab.regulation.test.web;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.platform.test.wiremock.SharedWireMock;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class PageAgent {

  public static void main(String[] args) {
    try {
      run(args);
    } catch (Exception | LinkageError failure) {
      failure.printStackTrace();
      end("it could not start");
    }
  }

  private static void run(String[] args) throws Exception {
    refuseKeys(List.of(args).subList(1, args.length), System.getenv());
    ProcessHandle.current()
        .parent()
        .ifPresent(starter -> Thread.ofVirtual().start(() -> endWith(starter)));
    if (Boolean.getBoolean("sample-answer")) {
      SampleAnswer.toEveryQuestion(SharedWireMock.server());
    }
    var postgres = SharedPostgres.forThisProgram();
    var agent = AgentProgram.start(args[0], postgres.database(), AgentProgram.MADE_UP_ACTS);
    var more = AgentsOnDemand.serve(args[0]);
    Runtime.getRuntime()
        .addShutdownHook(
            new Thread(() -> {
              more.close();
              agent.close();
              postgres.close();
            }));
    Thread.ofVirtual().start(() -> announceWhenReady(agent, more));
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

  private static void announceWhenReady(AgentProgram agent, AgentsOnDemand more) {
    try {
      agent.awaitReadiness();
      System.out.println(
          "PAGE AGENT %s MODEL %s AGENTS %s READY"
              .formatted(agent.address().join(), SharedWireMock.baseUrl(), more.address()));
    } catch (RuntimeException failure) {
      end("the agent did not get ready: " + failure.getMessage());
    }
  }
}
