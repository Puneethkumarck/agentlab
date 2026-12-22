package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CostCapExceededException;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.eval.AnswerEval;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AnswerEvalBusinessTest {

  private static final Path MADE_UP = Path.of("src/businessTest/resources/evals-of-the-lantern");
  private static final Path CORPUS = Path.of("src/testFixtures/corpus");
  private static final String OPUS = "claude-opus-5-5";
  private static final String SONNET = "claude-sonnet-5-5";
  private static final String[] SCRIPTED_MODEL = {
    "--spring.ai.anthropic.base-url=" + SharedWireMock.baseUrl(),
    "--spring.ai.anthropic.api-key=test-key-not-real",
    "--management.tracing.export.enabled=false"
  };
  private static final String[] BEFORE_SALE = {
    searchFor("toolu_1", "test before the sale"), claims("toolu_2", "lantern:3(1)(a)")
  };
  private static final String[] RECORD = {
    searchFor("toolu_3", "record of the keeper"),
    read("toolu_4", "lantern:3(1)(b)"),
    claims("toolu_5", "lantern:3(1)(b)")
  };
  private static final String[] INTEREST = {
    searchFor("toolu_6", "e-money tokens"),
    read("toolu_7", "lantern:3(2)"),
    notFound("toolu_8", "interest", "Regulation (EU) 2023/1114")
  };

  private final AnthropicStubs anthropic = new AnthropicStubs(SharedWireMock.server());

  @TempDir private Path evals;
  @TempDir private Path run;

  @BeforeEach
  void scriptTheModels() throws IOException {
    for (var file : List.of("questions.yaml", "must-cite.yaml")) {
      Files.copy(MADE_UP.resolve(file), evals.resolve(file));
    }
    SharedWireMock.server().resetAll();
    anthropic.stubConversationFor(
        OPUS, Stream.of(BEFORE_SALE, RECORD, INTEREST).flatMap(Stream::of).toArray(String[]::new));
    anthropic.stubConversationFor(
        SONNET,
        endTurn("{\"verdict\":\"pass\",\"reason\":\"The point says so.\"}"),
        endTurn("{\"verdict\":\"fail\",\"reason\":\"Not said.\"}"));
  }

  @Test
  void shouldAskGradeAndReportEachQuestion() throws IOException {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    var saved = eval.ask(run, List.of(), SCRIPTED_MODEL);

    // when
    var report = eval.grade(saved);

    // then
    assertThat(report.results())
        .extracting(CaseResult::failures)
        .containsExactly(List.of(), List.of("must cite: lantern:2(2)"), List.of());
    assertThat(Files.readString(evals.resolve("results.md")))
        .contains(
            "| claude-opus-5-5 | search | 2/3 (67%) | 0/1 (0%) | 1/2 | 0.0021 | 3 | 360 | 360 |",
            "| claude-opus-5-5 | search | before-sale | direct | no | yes | 0.0016 | 2 | 240 |",
            "| claude-opus-5-5 | search | interest | not-found | no | yes | 0.0024 | 3 | 360 |");
    assertThat(anthropic.messageRequestsFor(SONNET).getFirst().get("messages").toString())
        .contains(
            "A keeper tests each paper lantern before its sale. [0]",
            "lantern:3(1)(a)",
            "test each paper lantern before its sale;");
  }

  @Test
  void shouldGradeASavedRunAgainWithoutAModel() throws IOException {
    // given
    var saved = new AnswerEval(evals, CORPUS).ask(run, List.of(), SCRIPTED_MODEL);
    var key = evals.resolve("must-cite.yaml");
    Files.writeString(
        key,
        Files.readString(key)
            .replace("lantern:3(1)(b)", "lantern:3(1)(b)(i)")
            .replace("keep a record", "the date")
            .replace("lantern:2(2)", "lantern:3(1)(b)(ii)")
            .replace("a person who sells", "the name"));
    SharedWireMock.server().resetAll();
    var eval = new AnswerEval(evals, CORPUS);

    // when
    var report = eval.grade(eval.ask(saved.folder(), List.of(), SCRIPTED_MODEL));

    // then
    assertThat(report.passRate()).isEqualTo(1);
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldGoOnWithTheQuestionsTheRunLacks() {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    eval.ask(run, List.of("before-sale", "record"), SCRIPTED_MODEL);
    var before = anthropic.messageRequestsFor(OPUS).size();

    // when
    var saved = eval.ask(run, List.of(), SCRIPTED_MODEL);

    // then
    assertThat(before).isEqualTo(5);
    assertThat(anthropic.messageRequestsFor(OPUS)).hasSize(8);
    assertThat(eval.grade(saved).results()).hasSize(3);
  }

  @Test
  void shouldLeaveTheTableAloneWhenOnlyAFewWereAsked() {
    // given
    var eval = new AnswerEval(evals, CORPUS);

    // when
    var saved = eval.ask(run, List.of("before-sale"), SCRIPTED_MODEL);

    // then
    assertThat(saved.folder().resolve("before-sale.case.json")).exists();
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldNotGoOnWithAnotherTokenBudget() {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    eval.ask(run, List.of("before-sale"), SCRIPTED_MODEL);
    var settings =
        Stream.concat(Stream.of(SCRIPTED_MODEL), Stream.of("--regulation.run.token-budget=90000"))
            .toArray(String[]::new);

    // when
    var thrown = catchThrowable(() -> eval.ask(run, List.of(), settings));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("tokenBudget=60000")
        .hasMessageContaining("tokenBudget=90000");
    assertThat(anthropic.messageRequestsFor(OPUS)).hasSize(2);
  }

  @Test
  void shouldRefuseAQuestionThatIsNoneOfTheDataset() {
    // given
    var eval = new AnswerEval(evals, CORPUS);

    // when
    var thrown = catchThrowable(() -> eval.ask(run, List.of("befor-sale"), SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("befor-sale");
  }

  @Test
  void shouldKeepTheQuestionsOfARunTheCostCapStops() throws IOException {
    // given
    var questions = evals.resolve("questions.yaml");
    Files.writeString(questions, Files.readString(questions).replace("1.00", "0.003"));
    var eval = new AnswerEval(evals, CORPUS);
    eval.ask(run, List.of("before-sale"), SCRIPTED_MODEL);

    // when
    var thrown = catchThrowable(() -> eval.ask(run, List.of(), SCRIPTED_MODEL));

    // then
    assertThat(thrown).isInstanceOf(CostCapExceededException.class);
    assertThat(run.resolve("record.case.json")).exists();
    assertThat(run.resolve("interest.case.json")).doesNotExist();
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldCountAQuestionThatCouldNotBeAskedAsFailed() {
    // given
    SharedWireMock.server().resetAll();
    anthropic.stubFailure(400);
    var eval = new AnswerEval(evals, CORPUS);

    // when
    var report = eval.grade(eval.ask(run, List.of(), SCRIPTED_MODEL));

    // then
    assertThat(report.results())
        .extracting(result -> result.failures().getFirst())
        .containsExactly(
            "outcome: expected ANSWERED, got ERROR",
            "outcome: expected ANSWERED, got ERROR",
            "outcome: expected NOT_FOUND, got ERROR");
  }
}
