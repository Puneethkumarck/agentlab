package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.platform.test.wiremock.AnthropicStubs.withThinking;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.follow;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.inOneReply;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.argumentSet;

import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.recording.RecordedScenario.Setting;
import com.agentlab.regulation.test.recording.ScenarioFiles;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class SameRequestsBusinessTest extends BusinessTest {

  private static final String PRIMARY = "claude-opus-5-5";
  private static final String FALLBACK = "claude-sonnet-5-5";
  private static final String[] SEVERAL_LOOKUPS = {
    withThinking(searchFor("toolu_1", "test before the sale"), "I search first.", "c2lnLTE="),
    withThinking(
        inOneReply(read("toolu_2", "lantern:3(1)(a)"), follow("toolu_3", "lantern:4", "out")),
        "I read and follow.",
        "c2lnLTI="),
    withThinking(claims("toolu_4", "lantern:3(1)(a)"), "I can answer.", "c2lnLTM=")
  };

  private static OtherVariant langGraph;

  SameRequestsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeAll
  static void startTheOtherVariant() {
    langGraph = OtherVariant.start("langgraph");
  }

  @AfterAll
  static void stopTheOtherVariant() {
    langGraph.close();
  }

  static Stream<Arguments> conversations() {
    var recorded =
        ScenarioFiles.COMMITTED.recorded().stream()
            .filter(scenario -> scenario.setting() == Setting.GRAPH)
            .map(scenario ->
                argumentSet(
                    "recorded " + scenario.id(),
                    scenario.question(),
                    ScenarioFiles.COMMITTED.load(scenario).bodies()));
    return Stream.concat(
        recorded,
        Stream.of(
            argumentSet("several lookups", QUESTION, List.of(SEVERAL_LOOKUPS)),
            argumentSet(
                "a repaired answer",
                QUESTION,
                List.of(
                    read("toolu_1", "lantern:4(1)"),
                    withThinking(claims("toolu_2", "lantern:3(1)(a)"), "I am sure.", "c2lnLTE="),
                    withThinking(read("toolu_3", "lantern:3(1)(a)"), "I read it.", "c2lnLTI="),
                    claims("toolu_4", "lantern:3(1)(a)"))),
            argumentSet(
                "a reminder",
                QUESTION,
                List.of(
                    searchFor("toolu_1", "test before the sale"),
                    withThinking(endTurn("A keeper tests it."), "Done.", "c2lnLTE="),
                    withThinking(read("toolu_2", "lantern:3(1)(a)"), "I read it.", "c2lnLTI="),
                    claims("toolu_3", "lantern:3(1)(a)")))));
  }

  @ParameterizedTest
  @MethodSource("conversations")
  void shouldSendTheModelWhatGraphSends(String question, List<String> replies) {
    // given
    anthropic.stubConversation(replies.toArray(String[]::new));
    var expected = ask(question);
    var sentByGraph = anthropic.messageRequests();
    SharedWireMock.server().resetAll();
    anthropic.stubConversation(replies.toArray(String[]::new));

    // when
    var response = langGraph.ask(question);

    // then
    assertThat(anthropic.messageRequests())
        .extracting(Object::toString)
        .hasSameSizeAs(replies)
        .containsExactlyElementsOf(sentByGraph.stream().map(Object::toString).toList());
    assertThat(response).usingRecursiveComparison().ignoringFields("runId").isEqualTo(expected);
  }

  @Test
  void shouldSendTheReasoningBackWithItsSignature() {
    // given
    anthropic.stubConversation(SEVERAL_LOOKUPS);

    // when
    langGraph.ask(QUESTION);

    // then
    assertThat(anthropic.messageRequests().getLast().get("messages").toString())
        .contains(
            "{\"signature\":\"c2lnLTE=\",\"thinking\":\"I search first.\",\"type\":\"thinking\"}",
            "{\"signature\":\"c2lnLTI=\",\"thinking\":\"I read and follow.\",\"type\":\"thinking\"}");
  }

  @Test
  void shouldSendTheSecondModelWhatGraphSends() {
    // given
    anthropic.stubFailureFor(PRIMARY, 500);
    anthropic.stubConversationFor(FALLBACK, SEVERAL_LOOKUPS);
    ask(QUESTION);
    var sentByGraph = anthropic.messageRequestsFor(FALLBACK);
    SharedWireMock.server().resetAll();
    anthropic.stubFailureFor(PRIMARY, 500);
    anthropic.stubConversationFor(FALLBACK, SEVERAL_LOOKUPS);

    // when
    langGraph.ask(QUESTION);

    // then
    assertThat(anthropic.messageRequestsFor(FALLBACK))
        .extracting(Object::toString)
        .hasSameSizeAs(SEVERAL_LOOKUPS)
        .containsExactlyElementsOf(sentByGraph.stream().map(Object::toString).toList());
    assertThat(anthropic.messageRequestsFor(FALLBACK).getLast().toString())
        .contains("c2lnLTE=", "c2lnLTI=");
  }
}
