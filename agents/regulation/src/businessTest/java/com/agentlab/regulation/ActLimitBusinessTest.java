package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.toolUse;
import static com.agentlab.regulation.test.fixtures.ApiErrorFixtures.apiError;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.QUESTION;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.follow;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lookUp;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.tuple;

import com.agentlab.platform.run.RunOutcome;
import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResultResponse;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.test.config.TestProperties;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = TestProperties.TWO_MADE_UP_ACTS)
class ActLimitBusinessTest extends BusinessTest {

  ActLimitBusinessTest(@LocalServerPort int port) {
    super(port);
  }

  @Test
  void shouldNotReadAnActOutsideTheLimit() {
    // given
    anthropic.stubConversation(read("toolu_1", "bell:1"), notFound("toolu_2", "the bell"));

    // when
    ask(QUESTION, "lantern");

    // then
    var result = toolResult(1);
    assertThat(result.get("error").get("code").asString()).isEqualTo("AGL-REG-0109");
    assertThat(result.toString()).doesNotContain("ring a bell");
  }

  @Test
  void shouldNotFollowFromAnActOutsideTheLimit() {
    // given
    anthropic.stubConversation(follow("toolu_1", "bell:1", "out"), notFound("toolu_2", "the bell"));

    // when
    ask(QUESTION, "lantern");

    // then
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo("AGL-REG-0109");
  }

  @ParameterizedTest
  @CsvSource({"bell, AGL-REG-0109", "psd2, AGL-REG-0101"})
  void shouldNotLookUpATermInAnotherAct(String act, String code) {
    // given
    anthropic.stubConversation(lookUp("toolu_1", "keeper", act), notFound("toolu_2", "the bell"));
    var limit = act.equals("bell") ? new String[] {"lantern"} : new String[0];

    // when
    ask(QUESTION, limit);

    // then
    assertThat(toolResult(1).get("error").get("code").asString()).isEqualTo(code);
  }

  @Test
  void shouldSearchOnlyWithinTheLimitWhateverTheModelAdds() {
    // given
    anthropic.stubConversation(
        toolUse(
            "toolu_1",
            "search_provisions",
            "{\"words\":\"ring a bell before its sale\",\"acts\":[\"bell\"]}"),
        notFound("toolu_2", "the bell"));

    // when
    ask(QUESTION, "lantern");

    // then
    assertThat(toolResult(1).get("results").valueStream())
        .isNotEmpty()
        .allSatisfy(result -> assertThat(result.get("address").asString()).startsWith("lantern:"));
  }

  @Test
  void shouldFindTheSameWordsInTheOtherActWithoutALimit() {
    // given
    anthropic.stubConversation(
        searchFor("toolu_1", "ring a bell before its sale"), notFound("toolu_2", "the bell"));

    // when
    ask(QUESTION);

    // then
    assertThat(toolResult(1).get("results").get(0).get("address").asString()).isEqualTo("bell:1");
  }

  @Test
  void shouldNotTakeACitationToAnActOutsideTheLimit() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "bell:1"), claims("toolu_2", "bell:1"), claims("toolu_3", "bell:1"));

    // when
    var response = ask(QUESTION, "lantern");

    // then
    assertThat(response.outcome()).isEqualTo(RunOutcome.INVALID_ANSWER);
  }

  @Test
  void shouldAnswerFromEveryActWithoutALimit() {
    // given
    anthropic.stubConversation(
        read("toolu_1", "bell:1"),
        read("toolu_2", "lantern:3(1)(a)"),
        claims("toolu_3", "bell:1", "lantern:3(1)(a)"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.answer().acts())
        .extracting(act -> act.shortName())
        .containsExactly("Lantern Regulation", "Bell Regulation");
    assertThat(response.answer().claims())
        .singleElement()
        .satisfies(claim ->
            assertThat(claim.jurisdictions()).containsExactly("Lantern Islands", "Bell Republic"));
  }

  @Test
  void shouldGiveTheNoticeOfTheActCitedAndOfNoOther() {
    // given
    anthropic.stubConversation(read("toolu_1", "bell:1"), claims("toolu_2", "bell:1"));

    // when
    var response = ask(QUESTION);

    // then
    assertThat(response.answer().acts())
        .extracting(act -> act.jurisdiction(), act -> act.notice())
        .containsExactly(tuple("Bell Republic", "The bell text is made up for tests, as adopted."));
  }

  @Test
  void shouldNameTheJurisdictionOfEachProvisionFound() {
    // when
    var response = search(new SearchRequest("before its sale", null));

    // then
    assertThat(response.results())
        .extracting(
            result -> ProvisionAddress.parse(result.address()).act(),
            SearchResultResponse::jurisdiction)
        .contains(tuple("lantern", "Lantern Islands"), tuple("bell", "Bell Republic"))
        .doesNotContain(tuple("lantern", "Bell Republic"), tuple("bell", "Lantern Islands"));
  }

  @Test
  void shouldRefuseAnUnknownActBeforeAnyModelCall() {
    // when
    var response = refusedQuestion(QUESTION, "psd2");

    // then
    assertThat(response.getStatusCode().value()).isEqualTo(400);
    assertThat(response.getBody())
        .isEqualTo(
            apiError(
                "AGL-REG-0200",
                "Bad Request",
                "Not held: psd2. The acts held are: lantern, bell",
                null));
    assertThat(anthropic.messageRequests()).isEmpty();
  }
}
