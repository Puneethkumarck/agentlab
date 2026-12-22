package com.agentlab.regulation.infrastructure.engine;

import static com.agentlab.regulation.test.fixtures.QuestionFixtures.lantern;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.SavedLoop;
import com.agentlab.platform.run.Step;
import com.agentlab.platform.run.ToolCallRequest;
import com.agentlab.regulation.domain.answer.AnswerRun;
import com.agentlab.regulation.domain.answer.Citation;
import com.agentlab.regulation.domain.answer.CitedClaim;
import com.agentlab.regulation.domain.answer.Claim;
import com.agentlab.regulation.domain.answer.FinalAnswer;
import com.agentlab.regulation.domain.answer.GivenSoFar;
import com.agentlab.regulation.domain.answer.GivenSoFar.GivenPiece;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.ai.chat.messages.part.OpaquePayload;
import org.springframework.ai.chat.messages.part.ReasoningPart;

class RunJsonTest {

  private static final RunId ID = RunId.random();

  static Stream<AnswerRun> outcomes() {
    var citation =
        new Citation(
            ProvisionAddress.parse("lantern:3(1)(a)"), "Art. 3(1)(a)", "test each paper lantern;");
    return Stream.of(
        new AnswerRun.Answered(
            ID, List.of(new CitedClaim("Test it.", List.of(citation))), List.of(lantern())),
        new AnswerRun.NotFound(ID, "the fee", "Regulation (EU) 2023/1114"),
        new AnswerRun.NotFound(ID, "the fee", null),
        new AnswerRun.Stopped(ID, RunOutcome.STEP_LIMIT));
  }

  @ParameterizedTest
  @MethodSource("outcomes")
  void shouldReadAnOutcomeAsItWasWritten(AnswerRun outcome) {
    // when
    var read = RunJson.outcome(RunJson.write(outcome));

    // then
    assertThat(read).isEqualTo(outcome);
  }

  @Test
  void shouldReadWhatARunKnowsAsItWasWritten() {
    // given
    var thinking =
        new ReasoningPart(
            "I look.", null, new OpaquePayload("anthropic", "signature", "c2ln"), Map.of());
    var lastStep = Step.of(new ToolCallRequest("read_provision", "{\"address\":\"lantern:1\"}"));
    var progress =
        new RunProgress(
            ID,
            RunProgress.Used.of(new SavedLoop(2, 300, lastStep, true, List.of(thinking))),
            new GivenSoFar(
                List.of("lantern:1"), List.of(new GivenPiece("lantern:1", 0, 1)), "shown text"),
            new FinalAnswer(List.of(new Claim("Test it.", List.of("lantern:1"))), null, null),
            true,
            2);

    // when
    var read = RunJson.progress(RunJson.write(progress));

    // then
    assertThat(read).isEqualTo(progress);
    assertThat(read.used().toLoop())
        .isEqualTo(new SavedLoop(2, 300, lastStep, true, List.of(thinking)));
  }
}
