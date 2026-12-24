package com.agentlab.regulation;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.LANTERN_NOTICE;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claimsAndNotFoundBy;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claimsReadBy;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.ended;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.inOneReply;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFoundBy;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchIn;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.test.postgres.SharedPostgres;
import com.agentlab.regulation.api.model.QuestionResponse;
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
import org.junit.jupiter.params.provider.CsvSource;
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
            "When the question asks about the law of one jurisdiction, answer for that one only",
            "points to that jurisdiction, with all its acts",
            "When it names none, answer for each jurisdiction whose acts answer it",
            "Leave out, without notFound, one whose acts",
            "keep their claims apart",
            "never give another jurisdiction's rule in its place")
        .doesNotContain("European Union", "United States", "Japan");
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
    assertThat(response)
        .isEqualTo(ended(response.runId(), RunOutcome.INVALID_ANSWER, "AGL-REG-0001"));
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
        .extracting(act -> act.jurisdiction(), act -> act.notice())
        .containsExactly(
            tuple("Lantern Islands", LANTERN_NOTICE),
            tuple("Bell Republic", "The bell text is made up for tests, as adopted."));
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search", "one-search"})
  void shouldGiveNoRuleOfAnotherJurisdictionForOneWhoseLawIsNotHeld(String variant) {
    // given
    var missing = "the law of Whistle Land, which is not held";
    anthropic.stubConversation(
        Stream.concat(
                Stream.of(claimsAndNotFoundBy(variant, "bell:1", missing)),
                Stream.of(notFoundBy(variant, missing)))
            .toArray(String[]::new));

    // when
    var response = agents.get(variant).ask("What does a keeper in Whistle Land do before a sale?");

    // then
    assertThat(response)
        .isEqualTo(
            QuestionResponse.builder()
                .outcome(RunOutcome.NOT_FOUND)
                .errorCode("AGL-REG-0005")
                .runId(response.runId())
                .missingPart(missing)
                .build());
    assertThat(anthropic.messageRequests().getLast().get("messages").toString())
        .contains("The answer has both claims and notFound");
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search"})
  void shouldSearchOnlyWithinTheLimit(String variant) {
    // given
    anthropic.stubConversation(
        searchFor("toolu_1", "ring a bell before its sale"), notFoundBy(variant, "the bell"));

    // when
    agents.get(variant).ask(QUESTION, null, "lantern");

    // then
    assertThat(toolResult(1).get("results").valueStream())
        .isNotEmpty()
        .allSatisfy(result -> assertThat(result.get("address").asString()).startsWith("lantern:"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search"})
  void shouldSearchOnlyTheJurisdictionTheModelNames(String variant) {
    // given
    anthropic.stubConversation(
        searchIn("toolu_1", "bell republic", "test each paper lantern before its sale"),
        notFoundBy(variant, "the lantern"));

    // when
    agents.get(variant).ask(QUESTION);

    // then
    assertThat(toolResult(1).get("results").valueStream())
        .isNotEmpty()
        .allSatisfy(result -> assertThat(result.get("address").asString()).startsWith("bell:"));
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search"})
  void shouldNameTheJurisdictionsHeldWhenTheModelNamesAnother(String variant) {
    // given
    anthropic.stubConversation(
        searchIn("toolu_1", "Whistle Land", "sale"), notFoundBy(variant, "the law"));

    // when
    agents.get(variant).ask(QUESTION);

    // then
    var error = toolResult(1).get("error");
    assertThat(error.get("code").asString()).isEqualTo("AGL-REG-0101");
    assertThat(error.toString()).contains("Lantern Islands", "Bell Republic");
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search"})
  void shouldNotSearchAJurisdictionOutsideTheLimit(String variant) {
    // given
    anthropic.stubConversation(
        searchIn("toolu_1", "Bell Republic", "ring a bell before its sale"),
        notFoundBy(variant, "the bell"));

    // when
    agents.get(variant).ask(QUESTION, null, "lantern");

    // then
    var result = toolResult(1);
    assertThat(result.get("error").get("code").asString()).isEqualTo("AGL-REG-0109");
    assertThat(result.toString())
        .contains("Lantern Islands")
        .doesNotContain("bell:", "Bell Republic", "ring a bell");
  }

  @ParameterizedTest
  @CsvSource({"graph, true", "langgraph, true", "search, true", "one-search, false"})
  void shouldAskForASearchInEachJurisdictionWhereTheModelCanSearch(
      String variant, boolean searches) {
    // given
    anthropic.stubConversation(notFoundBy(variant, "all of it"));

    // when
    agents.get(variant).ask(QUESTION);

    // then
    var prompt = anthropic.messageRequests().getFirst().get("system").toString();
    assertThat(
            Stream.of(
                    "The home of a firm or a currency that is only mentioned points to none",
                    "begin with one search in each jurisdiction in the list, all in one step",
                    "search it again in other words when the results miss the point",
                    "points to one or several in the list, search only in those",
                    "whose law is not in the list, search without a jurisdiction")
                .map(prompt::contains))
        .containsOnly(searches);
  }

  @ParameterizedTest
  @ValueSource(strings = {"graph", "langgraph", "search"})
  void shouldSearchSeveralJurisdictionsInOneStep(String variant) {
    // given
    anthropic.stubConversation(
        inOneReply(
            searchIn("toolu_1", "Lantern Islands", "before its sale"),
            searchIn("toolu_2", "Bell Republic", "before its sale")),
        claims("toolu_3", "lantern:3(1)(a)", "bell:1"));

    // when
    var response = agents.get(variant).ask(QUESTION);

    // then
    assertThat(response.answer().claims())
        .flatExtracting(claim -> claim.jurisdictions())
        .containsExactlyInAnyOrder("Lantern Islands", "Bell Republic");
  }
}
