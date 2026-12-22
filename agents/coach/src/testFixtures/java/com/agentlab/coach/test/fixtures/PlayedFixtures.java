package com.agentlab.coach.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.api.model.AnswerResponse;
import com.agentlab.coach.api.model.MemoryResponse;
import com.agentlab.coach.api.model.ReviewResponse;
import com.agentlab.coach.api.model.ReviewResponse.MadeResponse;
import com.agentlab.coach.api.model.TurnResponse;
import com.agentlab.coach.api.model.TurnResponse.RememberedResponse;
import com.agentlab.coach.test.eval.CoachReport;
import com.agentlab.coach.test.eval.GradedAnswerResult;
import com.agentlab.coach.test.eval.GradedAnswers.GradedAnswer;
import com.agentlab.coach.test.eval.Measured;
import com.agentlab.coach.test.eval.PlayedAnswer;
import com.agentlab.coach.test.eval.PlayedScenario;
import com.agentlab.coach.test.eval.PlayedStep;
import com.agentlab.coach.test.eval.Scenario;
import com.agentlab.coach.test.eval.Scenario.Kind;
import com.agentlab.coach.test.eval.ScenarioResult;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.TokenUsage;

import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class PlayedFixtures {

  public static final UUID RUN = new UUID(3, 1);
  public static final Measured MEASURED = measured("0.01", 1, 100, "claude-opus-5-5");

  public static Measured measured(String cost, int calls, long tokens, String model) {
    return new Measured(
        calls,
        new TokenUsage(tokens, 0, 0, 0),
        new BigDecimal(cost),
        1500,
        List.of(model),
        List.of());
  }

  public static Measured calling(String tool) {
    var reply = Map.of("toolCalls", List.of(Map.of("name", tool)));
    return new Measured(
        1,
        TokenUsage.NONE,
        BigDecimal.ZERO,
        1,
        List.of(),
        List.of(Map.of("response", Map.of("generations", List.of(reply)))));
  }

  public static PlayedScenario played(Scenario scenario, PlayedStep... steps) {
    return new PlayedScenario(scenario.input(), List.of(steps), null, BigDecimal.ZERO);
  }

  public static PlayedStep turn(String text, String... concepts) {
    return step(ReplyFixtures.answered(RUN, text, concepts));
  }

  public static PlayedStep step(TurnResponse turn) {
    return PlayedStep.builder().turn(turn).measured(MEASURED).build();
  }

  public static PlayedStep storing(String statement, MemoryResponse... memories) {
    var stored = new RememberedResponse(new UUID(2, 1), "fact", statement);
    return turn("Noted.").toBuilder()
        .turn(MemoryFixtures.remembering(ReplyFixtures.answered(RUN, "Noted."), stored))
        .memories(List.of(memories))
        .build();
  }

  public static MemoryResponse memory(int number, String statement, @Nullable UUID supersededBy) {
    return MemoryResponse.builder()
        .id(new UUID(2, number))
        .kind("fact")
        .statement(statement)
        .supersededBy(supersededBy)
        .build();
  }

  public static PlayedStep reviewed(String rating, String... made) {
    var review =
        ReviewResponse.builder()
            .question("wind-steady")
            .asking(1)
            .rating(rating)
            .made(Stream.of(made).map(point -> new MadeResponse(point, point)).toList())
            .missed(List.of())
            .build();
    var answer =
        AnswerResponse.builder().outcome(RunOutcome.ANSWERED).runId(RUN).review(review).build();
    return PlayedStep.builder().answer(answer).measured(MEASURED).build();
  }

  public static ScenarioResult result(String id, Kind kind, Measured measured, String... failures) {
    var step = turn("Reply.").toBuilder().measured(measured).build();
    return new ScenarioResult(
        new Scenario(id, kind, null, List.of()),
        new PlayedScenario("", List.of(step), null, BigDecimal.ZERO),
        List.of(failures));
  }

  public static GradedAnswerResult marked(List<String> ticked, String... made) {
    return new GradedAnswerResult(
        new GradedAnswer("wind-steady", "So.", ticked),
        PlayedAnswer.builder()
            .question("wind-steady")
            .keyPoints(List.of("a", "b", "c"))
            .text("So.")
            .outcome(RunOutcome.ANSWERED)
            .made(List.of(made))
            .measured(MEASURED)
            .lostUsd(BigDecimal.ZERO)
            .build());
  }

  public static CoachReport report(
      String passShare, List<ScenarioResult> scenarios, List<GradedAnswerResult> answers) {
    return new CoachReport(
        "claude-opus-5-5",
        LocalDate.parse("2026-12-22"),
        new BigDecimal(passShare),
        scenarios,
        answers);
  }
}
