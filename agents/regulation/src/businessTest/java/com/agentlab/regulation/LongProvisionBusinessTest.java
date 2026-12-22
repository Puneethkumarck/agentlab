package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.readPart;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunOutcome;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(
    properties = {"regulation.tools.result-max-chars=110", "regulation.tools.shortened-chars=20"})
class LongProvisionBusinessTest extends BusinessTest {

  LongProvisionBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldNameTheOtherPartsAndCountAllOfThemAsTheWhole() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "lantern:3(1)"),
        readPart("toolu_2", "lantern:3(1)", 2),
        claims("toolu_3", "lantern:3(1)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.ANSWERED);
    var first = toolResult(1);
    assertThat(first.get("part").asInt()).isEqualTo(1);
    assertThat(first.get("text").asString())
        .isEqualTo("A keeper shall:\n(a) test each paper lantern before its sale;");
    var other = first.get("otherParts");
    assertThat(other).hasSize(1);
    assertThat(other.get(0).get("part").asInt()).isEqualTo(2);
    assertThat(other.get(0).get("holds").valueStream().map(address -> address.asString()))
        .containsExactly("lantern:3(1)(b)");
    assertThat(toolResult(2).get("text").asString()).startsWith("(b) keep a record that shows:");
  }

  @Test
  void shouldNotTakeAShortenedResultAsGiven() {
    // given
    anthropic.stubConversation(
        searchFor("toolu_1", "record of the test"),
        claims("toolu_2", "lantern:3(1)"),
        claims("toolu_3", "lantern:3(1)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
    assertThat(toolResult(1).get("results").valueStream())
        .filteredOn(result -> result.get("address").asString().equals("lantern:3(1)"))
        .singleElement()
        .satisfies(result -> {
          assertThat(result.get("shortened").asBoolean()).isTrue();
          assertThat(result.get("text").asString()).isEqualTo("A keeper shall:\n(a) …");
        });
  }
}
