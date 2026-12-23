package com.agentlab.repodesk.test.recording;

import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mention;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.mentionInThread;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.question;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;

import com.agentlab.platform.slack.test.StandInSlack;

import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum RecordedScenario {
  CODE_QUESTION(
      "code-question",
      "How many items fit in one order?",
      Kind.MENTION,
      Ending.ANSWERED,
      List.of("40", "src/main/java/com/acme/shop/CheckoutLimits.java")),
  STATUS_QUESTION(
      "status-question",
      "Is main broken?",
      Kind.MENTION,
      Ending.ANSWERED,
      List.of("actions/runs/503")),
  FOLLOW_UP(
      "follow-up",
      "And why is that not automatic?",
      Kind.MENTION_IN_THREAD,
      Ending.ANSWERED,
      List.of("docs/adr/0001-refunds-by-hand.md")),
  NOT_FOUND(
      "not-found",
      "How long is the warranty on what the shop sells?",
      Kind.MENTION,
      Ending.NOT_FOUND,
      List.of("I could not find this in acme/shop:")),
  SCREENED_QUESTION(
      "screened-question",
      "How many items fit in one order?",
      Kind.MESSAGE,
      Ending.ANSWERED,
      List.of("40", "src/main/java/com/acme/shop/CheckoutLimits.java")),
  SCREENED_CHAT(
      "screened-chat",
      "Shall we get lunch at half past twelve?",
      Kind.MESSAGE,
      Ending.SILENT,
      List.of());

  private static final String ANNA = "U0ANNA001";
  private static final String BEN = "U0BEN0002";

  private final String id;
  private final String text;
  private final Kind kind;
  private final Ending ending;
  private final List<String> expected;

  public static List<RecordedScenario> named(String... ids) {
    if (ids.length == 0) {
      return List.of(values());
    }
    var known = Arrays.stream(values()).map(RecordedScenario::id).toList();
    if (!known.containsAll(Arrays.asList(ids))) {
      throw new IllegalArgumentException(
          "Unknown scenario in %s; the scenarios are %s".formatted(Arrays.asList(ids), known));
    }
    return Arrays.stream(ids).distinct().map(id -> values()[known.indexOf(id)]).toList();
  }

  public boolean isScreened() {
    return kind == Kind.MESSAGE;
  }

  public boolean isAnswered() {
    return ending != Ending.SILENT;
  }

  public List<Long> finalAnswers() {
    return switch (ending) {
      case ANSWERED -> List.of(1L);
      case NOT_FOUND -> List.of(1L, 2L);
      case SILENT -> List.of(0L);
    };
  }

  public String decision() {
    return isAnswered() ? "answer" : "ignore";
  }

  public List<String> fileNames() {
    return Stream.of(
            isAnswered() ? Stream.of(answerFile()) : Stream.<String>empty(),
            isScreened() ? Stream.of(screeningFile()) : Stream.<String>empty())
        .flatMap(files -> files)
        .toList();
  }

  public String thread() {
    return kind == Kind.MENTION_IN_THREAD ? PARENT : message();
  }

  public void sendTo(StandInSlack slack) {
    var message = message();
    slack.send(
        switch (kind) {
          case MENTION -> mention(message, text);
          case MESSAGE -> question(message, text);
          case MENTION_IN_THREAD -> {
            slack.putThread(
                PARENT,
                List.of(
                    threadMessage(PARENT, ANNA, "<@U0LAN0Z89> Who approves refunds?"),
                    threadMessage(
                        "1766141001.000001",
                        StandInSlack.AGENT_USER,
                        "A person approves every refund.")));
            yield mentionInThread(message, PARENT, BEN, text);
          }
        });
  }

  private String message() {
    return "1766142000.%06d".formatted(ordinal() + 1);
  }

  String answerFile() {
    return id + ".json";
  }

  String screeningFile() {
    return id + "-screening.json";
  }

  public enum Kind {
    MENTION,
    MENTION_IN_THREAD,
    MESSAGE
  }

  public enum Ending {
    ANSWERED,
    NOT_FOUND,
    SILENT
  }
}
