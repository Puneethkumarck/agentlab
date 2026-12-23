package com.agentlab.repodesk;

import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.answers;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.readsFile;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.searches;
import static com.agentlab.repodesk.test.fixtures.ModelReplyFixtures.uses;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.MESSAGE;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.PARENT;
import static com.agentlab.repodesk.test.fixtures.SlackEventFixtures.threadMessage;
import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.platform.slack.test.StandInSlack;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.repodesk.test.github.StandInGitHub;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.slf4j.LoggerFactory;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

@ExtendWith(OutputCaptureExtension.class)
class LogTextBusinessTest extends SlackBusinessTest {

  private static final String ADDRESS = "jane.doe+news@example.co.uk";
  private static final String READS_PLANS = readsFile("docs/plans.md");

  static Stream<Arguments> endings() {
    return Stream.of(
        arguments(
            (Consumer<AnthropicStubs>)
                model ->
                    model.stubConversation(READS_PLANS, answers("Answerword", "Detailword", 1)),
            "ANSWERED"),
        arguments(
            (Consumer<AnthropicStubs>)
                model ->
                    model.stubConversation(
                        readsFile("Queryword.md"),
                        searches("Queryword repo:evil/shop"),
                        uses("Queryword", Map.of()),
                        uses("github_get_file_contents", Map.of("path", List.of("Queryword"))),
                        READS_PLANS,
                        answers("See https://evil.test/Answerword", "Detailword", 9),
                        answers("Answerword", "Detailword", 9)),
            "INVALID_ANSWER"),
        arguments(
            (Consumer<AnthropicStubs>)
                model -> {
                  gitHub.refuseOnce(StandInGitHub.SEARCH, "422 in Sourceword");
                  gitHub.answerOnce(StandInGitHub.READ, "Sourceword is not JSON");
                  model.stubConversation(searches("Queryword"), READS_PLANS, READS_PLANS);
                },
            "AGL-RPD-0203"),
        arguments((Consumer<AnthropicStubs>) model -> model.stubFailure(400), "AGL-RPD-0004"),
        arguments(
            (Consumer<AnthropicStubs>)
                model -> {
                  slack.failTimes(StandInSlack.POST_MESSAGE, 500, 2);
                  model.stubConversation(READS_PLANS, answers("Answerword", "Detailword", 1));
                },
            "ANSWERED"));
  }

  @ParameterizedTest
  @MethodSource("endings")
  void shouldLogHowAQuestionEndedAndNoTextOfIt(
      Consumer<AnthropicStubs> script, String logged, CapturedOutput output) {
    // given
    gitHub.addFile("docs/plans.md", "Sourceword");
    slack.putThread(PARENT, List.of(threadMessage(PARENT, "U0ANNA001", "Threadword")));
    script.accept(anthropic);

    // when
    var reply = replyInThread(MESSAGE, "U0BEN0002", "Questionword?");

    // then
    assertThat(reply).isNotEmpty();
    assertThat(output.getAll())
        .contains(logged)
        .doesNotContain(
            "Questionword",
            "Threadword",
            "Queryword",
            "Sourceword",
            "Answerword",
            "Detailword",
            StandInSlack.APP_TOKEN,
            StandInSlack.BOT_TOKEN,
            StandInGitHub.TOKEN);
  }

  @Test
  void shouldMaskSecretsAndPersonalDataInEveryLogLine(CapturedOutput output) {
    // given
    var log = LoggerFactory.getLogger("any.library");

    // when
    log.warn("{} {}", StandInGitHub.TOKEN, StandInSlack.APP_TOKEN, new IOException(ADDRESS));

    // then
    assertThat(output.getAll())
        .contains("[SECRET] [SECRET]", "[EMAIL]")
        .doesNotContain(StandInGitHub.TOKEN, StandInSlack.APP_TOKEN, ADDRESS);
  }
}
