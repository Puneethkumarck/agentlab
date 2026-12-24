package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claimsReadBy;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFoundBy;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.test.config.OtherVariant;
import com.agentlab.regulation.test.config.TestProperties;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.web.server.LocalServerPort;

class JurisdictionsBusinessTest extends BusinessTest {

  private static Map<String, OtherVariant> agents = Map.of();

  JurisdictionsBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @BeforeAll
  static void startEveryVariant() {
    agents =
        Stream.of("graph", "langgraph", "search", "one-search")
            .collect(
                Collectors.toUnmodifiableMap(
                    Function.identity(),
                    variant ->
                        OtherVariant.startOn(
                            SharedPostgres.newDatabase(),
                            variant,
                            "--" + TestProperties.TWO_MADE_UP_ACTS)));
  }

  @AfterAll
  static void stopEveryVariant() {
    agents.values().forEach(OtherVariant::close);
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search", "one-search"})
  void shouldTellTheModelWhoseLawEachActIsAndHowToChoose(String variant) {
    // given
    anthropic.stubConversation(notFoundBy(variant, "all of it"));

    // when
    agents.get(variant).ask(QUESTION);

    // then
    var request = anthropic.messageRequests().getFirst();
    assertThat(request.get("system").toString())
        .contains(
            "When the question names a jurisdiction",
            "When it names none, answer for each jurisdiction whose acts say something about it",
            "never give another jurisdiction's rule in its place");
    assertThat(request.get("messages").toString())
        .contains(
            "- lantern: Lantern Regulation, law of Lantern Islands,",
            "- bell: Bell Regulation, law of Bell Republic,");
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search", "one-search"})
  void shouldNeitherShowNorCiteAnActOutsideTheLimit(String variant) {
    // given
    var tried = claimsReadBy(variant, "bell:1");
    var again = tried[tried.length - 1];
    anthropic.stubConversation(
        Stream.concat(Stream.of(tried), Stream.of(again)).toArray(String[]::new));

    // when
    var response = agents.get(variant).ask(QUESTION, null, "lantern");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
    assertThat(response.answer()).isNull();
    assertThat(anthropic.messageRequests())
        .hasSize(tried.length + 1)
        .allSatisfy(request ->
            assertThat(request.get("messages").toString())
                .contains("- lantern: ")
                .doesNotContain("- bell: ", "Bell Republic", "ring a bell"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search", "one-search"})
  void shouldCompareTwoJurisdictionsInOneAnswer(String variant) {
    // given
    anthropic.stubConversation(claimsReadBy(variant, "lantern:3(1)(a)", "bell:1"));

    // when
    var response =
        agents.get(variant).ask("What comes before a sale, in the Islands and the Republic?");

    // then
    assertThat(response.answer().claims())
        .extracting(claim -> claim.text(), claim -> claim.jurisdictions())
        .containsExactly(
            tuple("The law of lantern:3(1)(a).", List.of("Lantern Islands")),
            tuple("The law of bell:1.", List.of("Bell Republic")));
    assertThat(response.answer().acts())
        .extracting(act -> act.jurisdiction())
        .containsExactly("Lantern Islands", "Bell Republic");
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search", "one-search"})
  void shouldGiveNoRuleForACountryWhoseLawIsNotHeld(String variant) {
    // given
    anthropic.stubConversation(notFoundBy(variant, "the law of Whistle Land, which is not held"));

    // when
    var response = agents.get(variant).ask("What does a keeper in Whistle Land do before a sale?");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.NOT_FOUND);
    assertThat(response.missingPart()).isEqualTo("the law of Whistle Land, which is not held");
    assertThat(response.answer()).isNull();
  }
}
