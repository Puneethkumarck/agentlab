package com.agentlab.regulation;

import static com.agentlab.platform.test.wiremock.AnthropicStubs.endTurn;
import static com.agentlab.regulation.test.eval.EvalVariant.GRAPH;
import static com.agentlab.regulation.test.eval.EvalVariant.ONE_SEARCH;
import static com.agentlab.regulation.test.eval.EvalVariant.SEARCH;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.claims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.failQuestion;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.follow;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lookUp;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.notFound;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.read;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.searchFor;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.writtenClaims;
import static com.agentlab.regulation.test.fixtures.QuestionFixtures.writtenNotFound;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import com.agentlab.platform.eval.CaseResult;
import com.agentlab.platform.eval.CostCapExceededException;
import com.agentlab.platform.test.wiremock.AnthropicStubs;
import com.agentlab.platform.test.wiremock.SharedWireMock;
import com.agentlab.regulation.test.eval.AnswerEval;
import com.agentlab.regulation.test.eval.EvalArguments;
import com.agentlab.regulation.test.eval.EvalVariant;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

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
        endTurn("{\"verdict\":\"fail\",\"reason\":\"Not said.\"}"),
        endTurn("{\"verdict\":\"pass\",\"reason\":\"The point says so.\"}"));
  }

  @Test
  void shouldAskGradeAndReportEachQuestion() throws IOException {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    var saved = eval.ask(new EvalArguments(run, List.of(), SEARCH, true), SCRIPTED_MODEL);

    // when
    var report = eval.grade(saved);

    // then
    assertThat(report.results())
        .extracting(CaseResult::failures)
        .containsExactly(List.of(), List.of("must cite: lantern:2(2)"), List.of());
    assertThat(Files.readString(evals.resolve("results.md")))
        .contains(
            "| claude-opus-5-5 | search | 2/3 (67%) | 0/1 (0%) | 0 | 1/2 | 0 | 0.0021 | 0.0072 | 3 | 360 | 360 |",
            "| claude-opus-5-5 | search | before-sale | direct | no | yes | no | 0.0016 | 2 | 240 |",
            "| claude-opus-5-5 | search | interest | not-found | no | yes | no | 0.0024 | 3 | 360 |");
    assertThat(anthropic.messageRequestsFor(SONNET).getFirst().get("messages").toString())
        .contains(
            "A keeper tests each paper lantern before its sale. [0]",
            "lantern:3(1)(a)",
            "test each paper lantern before its sale;");
  }

  @Test
  void shouldGradeASavedRunAgainWithoutAModel() throws IOException {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    eval.run(new EvalArguments(run, List.of(), SEARCH, true), SCRIPTED_MODEL);
    var key = evals.resolve("must-cite.yaml");
    Files.writeString(
        key,
        Files.readString(key)
            .replace("lantern:3(1)(b)", "lantern:3(1)(b)(i)")
            .replace("keep a record", "the date")
            .replace("lantern:2(2)", "lantern:3(1)(b)(ii)")
            .replace("a person who sells", "the name"));
    SharedWireMock.server().resetAll();
    var relabelled = new AnswerEval(evals, CORPUS);

    // when
    relabelled.run(EvalArguments.parse(List.of(run.toString()), run, false));

    // then
    assertThat(Files.readString(evals.resolve("results.md")))
        .contains("| claude-opus-5-5 | search | 3/3 (100%) |")
        .doesNotContain("2/3 (67%)");
    assertThat(anthropic.messageRequests()).isEmpty();
  }

  @Test
  void shouldGoOnWithTheQuestionsTheRunLacks() {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    eval.ask(
        new EvalArguments(run, List.of("before-sale", "record"), SEARCH, true), SCRIPTED_MODEL);
    SharedWireMock.server().resetRequests();

    // when
    var report = eval.run(new EvalArguments(run, List.of(), SEARCH, true), SCRIPTED_MODEL);

    // then
    assertThat(anthropic.messageRequestsFor(OPUS)).hasSize(3);
    assertThat(report.orElseThrow().results()).hasSize(3);
  }

  @Test
  void shouldNotGoOnWithoutAKey() {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    eval.ask(
        new EvalArguments(run, List.of("before-sale", "record"), SEARCH, true), SCRIPTED_MODEL);

    // when
    var thrown =
        catchThrowable(
            () -> eval.run(new EvalArguments(run, List.of(), SEARCH, false), SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("ANTHROPIC_API_KEY")
        .hasMessageContaining("[interest]");
  }

  @Test
  void shouldLeaveTheTableAloneWhenOnlyAFewWereAsked() {
    // given
    var eval = new AnswerEval(evals, CORPUS);

    // when
    var report =
        eval.run(new EvalArguments(run, List.of("before-sale"), SEARCH, true), SCRIPTED_MODEL);

    // then
    assertThat(report).isEmpty();
    assertThat(run.resolve("before-sale.case.json")).exists();
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldNotGoOnWithAnotherTokenBudget() {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    eval.ask(new EvalArguments(run, List.of("before-sale"), SEARCH, true), SCRIPTED_MODEL);
    var settings =
        Stream.concat(Stream.of(SCRIPTED_MODEL), Stream.of("--regulation.run.token-budget=90000"))
            .toArray(String[]::new);

    // when
    var thrown =
        catchThrowable(() -> eval.ask(new EvalArguments(run, List.of(), SEARCH, true), settings));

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
    var thrown =
        catchThrowable(() ->
            eval.ask(new EvalArguments(run, List.of("befor-sale"), SEARCH, true), SCRIPTED_MODEL));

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
    eval.ask(new EvalArguments(run, List.of("before-sale"), SEARCH, true), SCRIPTED_MODEL);

    // when
    var thrown =
        catchThrowable(
            () -> eval.run(new EvalArguments(run, List.of(), SEARCH, true), SCRIPTED_MODEL));

    // then
    assertThat(thrown).isInstanceOf(CostCapExceededException.class);
    assertThat(run.resolve("record.case.json")).exists();
    assertThat(run.resolve("interest.case.json")).doesNotExist();
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldGoOnAfterAQuestionThatFailsAndWriteNoTable() {
    // given
    SharedWireMock.server().resetAll();
    anthropic.stubConversationFor(
        OPUS, Stream.of(BEFORE_SALE, INTEREST).flatMap(Stream::of).toArray(String[]::new));
    failQuestion("What does the record of a keeper show?");
    var eval = new AnswerEval(evals, CORPUS);

    // when
    var thrown =
        catchThrowable(
            () -> eval.run(new EvalArguments(run, List.of(), SEARCH, true), SCRIPTED_MODEL));

    // then
    assertThat(thrown).isInstanceOf(IllegalStateException.class).hasMessageContaining("[record]");
    assertThat(run.resolve("interest.case.json")).exists();
    assertThat(evals.resolve("results.md")).doesNotExist();
  }

  @Test
  void shouldAskAFailedQuestionAgain() {
    // given
    SharedWireMock.server().resetAll();
    anthropic.stubConversationFor(
        OPUS, Stream.of(BEFORE_SALE, INTEREST).flatMap(Stream::of).toArray(String[]::new));
    var failure = failQuestion("What does the record of a keeper show?");
    var eval = new AnswerEval(evals, CORPUS);
    eval.ask(new EvalArguments(run, List.of(), SEARCH, true), SCRIPTED_MODEL);
    SharedWireMock.server().removeStub(failure);
    SharedWireMock.server().resetScenarios();
    anthropic.stubConversationFor(OPUS, RECORD);

    // when
    var report = eval.run(new EvalArguments(run, List.of(), SEARCH, true), SCRIPTED_MODEL);

    // then
    assertThat(report.orElseThrow().results())
        .extracting(result -> result.run().outcome())
        .containsExactly("ANSWERED", "ANSWERED", "NOT_FOUND");
  }

  @ParameterizedTest
  @EnumSource(names = {"GRAPH", "LANGGRAPH"})
  void shouldGradeTheGraphByItsOwnPathAndCountItsUse(EvalVariant variant) throws IOException {
    // given
    SharedWireMock.server().resetAll();
    anthropic.stubConversationFor(
        OPUS,
        lookUp("toolu_1", "paper lantern"),
        follow("toolu_2", "lantern:4", "out"),
        claims("toolu_3", "lantern:3(1)(a)"),
        searchFor("toolu_4", "record of the keeper"),
        read("toolu_5", "lantern:3(1)(b)"),
        claims("toolu_6", "lantern:3(1)(b)"),
        follow("toolu_7", "lantern:3(2)", "out"),
        notFound("toolu_8", "interest", "Regulation (EU) 2023/1114"));
    anthropic.stubConversationFor(
        SONNET, endTurn("{\"verdict\":\"pass\",\"reason\":\"The point says so.\"}"));
    var eval = new AnswerEval(evals, CORPUS);

    // when
    var report = eval.run(new EvalArguments(run, List.of(), variant, true), SCRIPTED_MODEL);

    // then
    assertThat(report.orElseThrow().results())
        .extracting(CaseResult::failures)
        .containsExactly(
            List.of(),
            List.of("must cite: lantern:2(2)"),
            List.of(
                "path: the first lookup is follow_references, not one of [look_up_term,"
                    + " search_provisions]"));
    assertThat(Files.readString(evals.resolve("results.md")))
        .contains("| claude-opus-5-5 | " + variant + " | 1/3 (33%) | 0/1 (0%) | 2 |");
  }

  @Test
  void shouldGradeOneSearchWithoutAnyLookup() throws IOException {
    // given
    SharedWireMock.server().resetAll();
    anthropic.stubConversationFor(
        OPUS,
        writtenClaims("lantern:3(1)(a)"),
        writtenClaims("lantern:3(1)(b)", "lantern:2(2)"),
        writtenNotFound("interest", "Regulation (EU) 2023/1114"));
    anthropic.stubConversationFor(
        SONNET, endTurn("{\"verdict\":\"pass\",\"reason\":\"The point says so.\"}"));
    var eval = new AnswerEval(evals, CORPUS);

    // when
    var report = eval.run(new EvalArguments(run, List.of(), ONE_SEARCH, true), SCRIPTED_MODEL);

    // then
    assertThat(report.orElseThrow().results())
        .extracting(CaseResult::failures)
        .containsOnly(List.of());
    assertThat(Files.readString(evals.resolve("results.md")))
        .contains("| claude-opus-5-5 | one-search | 3/3 (100%) | 1/1 (100%) | 0 |");
  }

  @Test
  void shouldNotGoOnWithAnotherVariant() {
    // given
    var eval = new AnswerEval(evals, CORPUS);
    eval.ask(new EvalArguments(run, List.of("before-sale"), SEARCH, true), SCRIPTED_MODEL);
    SharedWireMock.server().resetRequests();

    // when
    var thrown =
        catchThrowable(
            () -> eval.ask(new EvalArguments(run, List.of(), GRAPH, true), SCRIPTED_MODEL));

    // then
    assertThat(thrown)
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("search")
        .hasMessageContaining("graph");
    assertThat(anthropic.messageRequests()).isEmpty();
  }
}
