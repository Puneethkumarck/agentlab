package com.agentlab.platform.stage;

import static com.agentlab.platform.advisor.ModelFallbackFixtures.FALLBACK;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.PRIMARY;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.replyThenTransientFailures;
import static com.agentlab.platform.advisor.ModelFallbackFixtures.transientFailures;
import static com.agentlab.platform.run.RunFixtures.workflow;
import static com.agentlab.platform.stage.StageFixtures.BERTHS;
import static com.agentlab.platform.stage.StageFixtures.INPUT;
import static com.agentlab.platform.stage.StageFixtures.MESSAGES;
import static com.agentlab.platform.stage.StageFixtures.TOO_MANY_FREE;
import static com.agentlab.platform.stage.StageFixtures.VALID;
import static com.agentlab.platform.stage.StageFixtures.berths;
import static com.agentlab.platform.stage.StageFixtures.caller;
import static com.agentlab.platform.stage.StageFixtures.callingBetweenReplyAndSave;
import static com.agentlab.platform.stage.StageFixtures.guardrails;
import static com.agentlab.platform.stage.StageFixtures.slow;
import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.advisor.ModelFallbackFixtures.RoutingModel;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.run.InMemoryStageOutputs;
import com.agentlab.platform.run.PaidUsage;
import com.agentlab.platform.run.RunBudget;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.platform.run.SavedStage;
import com.agentlab.platform.test.model.ScriptedChatModel;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.UserMessage;

class StageCheckpointTest {

  private static final SavedStage SAVED =
      new SavedStage("berths", CheckpointInput.of(INPUT, MESSAGES), PRIMARY, VALID);
  private static final PaidUsage CARRIED = new PaidUsage(2, 500);

  private final Guardrails guardrails = guardrails();
  private final AtomicLong nanos = new AtomicLong();

  @AfterEach
  void close() {
    guardrails.close();
  }

  @Test
  void shouldTakeAFinishedStageFromItsCheckpointWithoutAModelCall() {
    // given
    var model = ScriptedChatModel.replying(text(VALID));
    var run = workflow(RunBudget.defaults(), nanos, CARRIED, new InMemoryStageOutputs(SAVED));

    // when
    var reply = caller(model, guardrails).call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(model.prompts()).isEmpty();
    assertThat(run.ownSteps()).isZero();
  }

  @Test
  void shouldAskTheModelWhenTheCheckpointBreaksTheStagesRules() {
    // given
    var model = ScriptedChatModel.replying(text(VALID));
    var broken =
        new SavedStage("berths", CheckpointInput.of(INPUT, MESSAGES), PRIMARY, TOO_MANY_FREE);
    var run = workflow(RunBudget.defaults(), nanos, CARRIED, new InMemoryStageOutputs(broken));

    // when
    var reply = caller(model, guardrails).call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Valid<>(BERTHS));
    assertThat(model.prompts()).hasSize(1);
  }

  @Test
  void shouldSaveOnlyTheValidReplyWithTheUsageOfBothRuns() {
    // given
    var model = ScriptedChatModel.replying(text(TOO_MANY_FREE), text(VALID));
    var outputs = new InMemoryStageOutputs();
    var run = workflow(RunBudget.defaults(), nanos, CARRIED, outputs);

    // when
    caller(model, guardrails).call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(outputs.stages()).containsExactly(SAVED);
    assertThat(outputs.usages()).containsExactly(run.paidUsage());
    assertThat(run.paidUsage().steps()).isEqualTo(4);
  }

  @Test
  void shouldSaveAValidReplyThatCrossedTheTimeout() {
    // given
    var model = slow(ScriptedChatModel.replying(text(VALID)), nanos, RunBudget.DEFAULT_TIMEOUT);
    var outputs = new InMemoryStageOutputs();
    var run = workflow(RunBudget.defaults(), nanos, PaidUsage.NONE, outputs);

    // when
    var reply = caller(model, guardrails).call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Stopped<>(RunOutcome.TIMEOUT));
    assertThat(outputs.stages()).containsExactly(SAVED);
  }

  @Test
  void shouldNotSaveALateReplyThatTheOutputGuardRefuses() {
    // given
    var leaking = "{\"ships\":[],\"free\":2,\"note\":\"Ask jane@example.com\"}";
    var model = slow(ScriptedChatModel.replying(text(leaking)), nanos, RunBudget.DEFAULT_TIMEOUT);
    var outputs = new InMemoryStageOutputs();
    var run = workflow(RunBudget.defaults(), nanos, PaidUsage.NONE, outputs);

    // when
    var reply = caller(model, guardrails).call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(reply).isEqualTo(new StageReply.Stopped<>(RunOutcome.TIMEOUT));
    assertThat(outputs.stages()).isEmpty();
  }

  @Test
  void shouldAskTheModelWhenTheStageIsSentOtherMessagesUnderTheSameInput() {
    // given
    var model = ScriptedChatModel.replying(text(VALID));
    var run = workflow(RunBudget.defaults(), nanos, CARRIED, new InMemoryStageOutputs(SAVED));
    var otherMessages = List.of(MESSAGES.getFirst(), new UserMessage("Who left the harbour?"));

    // when
    caller(model, guardrails).call(run, otherMessages, INPUT, berths());

    // then
    assertThat(model.prompts()).hasSize(1);
  }

  @Test
  void shouldSaveAStageUnderItsOwnModelWhenAnotherCallMovedTheRunToTheFallback() {
    // given
    var model =
        new RoutingModel(
            ScriptedChatModel.scripted(replyThenTransientFailures(text(VALID), 4)),
            ScriptedChatModel.replying(text(VALID)));
    var outputs = new InMemoryStageOutputs();
    var run = workflow(RunBudget.defaults(), nanos, PaidUsage.NONE, outputs);
    var other = StageInput.items(List.of(3));
    var stages = new AtomicReference<StageCaller>();
    try (var between =
        callingBetweenReplyAndSave(() -> stages.get().call(run, MESSAGES, other, berths()))) {
      stages.set(caller(model, between));

      // when
      stages.get().call(run, MESSAGES, INPUT, berths());
    }

    // then
    assertThat(outputs.stages())
        .containsExactly(
            new SavedStage("berths", CheckpointInput.of(other, MESSAGES), FALLBACK, VALID), SAVED);
  }

  @Test
  void shouldSaveEveryVoteOnOneInputUnderItsNumber() {
    // given
    var model = ScriptedChatModel.replying(text(VALID), text(VALID));
    var outputs = new InMemoryStageOutputs();
    var run = workflow(RunBudget.defaults(), nanos, PaidUsage.NONE, outputs);
    var stages = caller(model, guardrails);
    stages.vote(run, MESSAGES, INPUT, 1, berths());

    // when
    stages.vote(run, MESSAGES, INPUT, 2, berths());

    // then
    assertThat(outputs.stages())
        .extracting(SavedStage::input)
        .containsExactly(SAVED.input() + " vote=1", SAVED.input() + " vote=2");
  }

  @Test
  void shouldAskOnlyTheVoteThatHasNoCheckpoint() {
    // given
    var model = ScriptedChatModel.replying(text(VALID));
    var first = new SavedStage("berths", SAVED.input() + " vote=1", PRIMARY, VALID);
    var run = workflow(RunBudget.defaults(), nanos, CARRIED, new InMemoryStageOutputs(first));
    var stages = caller(model, guardrails);
    var saved = stages.vote(run, MESSAGES, INPUT, 1, berths());
    var askedForTheSaved = model.prompts().size();

    // when
    var missing = stages.vote(run, MESSAGES, INPUT, 2, berths());

    // then
    assertThat(List.of(saved, missing)).containsOnly(new StageReply.Valid<>(BERTHS));
    assertThat(askedForTheSaved).isZero();
    assertThat(model.prompts()).hasSize(1);
  }

  @Test
  void shouldSaveAStageUnderTheFallbackModelThatAnsweredIt() {
    // given
    var model =
        new RoutingModel(
            ScriptedChatModel.scripted(transientFailures(4)),
            ScriptedChatModel.replying(text(VALID)));
    var outputs = new InMemoryStageOutputs();
    var run = workflow(RunBudget.defaults(), nanos, PaidUsage.NONE, outputs);

    // when
    caller(model, guardrails).call(run, MESSAGES, INPUT, berths());

    // then
    assertThat(outputs.stages())
        .containsExactly(new SavedStage(SAVED.stage(), SAVED.input(), FALLBACK, VALID));
    assertThat(run.paidUsage().steps()).isEqualTo(1);
  }

  @Test
  void shouldReadASavedOutputWithoutAModelCall() {
    // given
    var model = ScriptedChatModel.replying(text(VALID));
    var run = workflow(RunBudget.defaults(), nanos, CARRIED, new InMemoryStageOutputs(SAVED));

    // when
    var saved = caller(model, guardrails).saved(run, MESSAGES, INPUT, berths());

    // then
    assertThat(saved).contains(BERTHS);
    assertThat(model.prompts()).isEmpty();
  }

  @Test
  void shouldCountASavedOutputThatBreaksTheRulesAsNotSaved() {
    // given
    var model = ScriptedChatModel.replying(text(VALID));
    var broken =
        new SavedStage("berths", CheckpointInput.of(INPUT, MESSAGES), PRIMARY, TOO_MANY_FREE);
    var run = workflow(RunBudget.defaults(), nanos, CARRIED, new InMemoryStageOutputs(broken));

    // when
    var saved = caller(model, guardrails).saved(run, MESSAGES, INPUT, berths());

    // then
    assertThat(saved).isEmpty();
    assertThat(model.prompts()).isEmpty();
  }

  @Test
  void shouldSaveTheOutputOfAChildRunWithTheUsageOfItsParent() {
    // given
    var model = ScriptedChatModel.replying(text(VALID));
    var outputs = new InMemoryStageOutputs();
    var parent = workflow(RunBudget.defaults(), nanos, CARRIED, outputs);
    var child = parent.children(1, 2).start().orElseThrow();

    // when
    caller(model, guardrails).call(child, MESSAGES, INPUT, berths());

    // then
    assertThat(outputs.stages()).containsExactly(SAVED);
    assertThat(outputs.usages()).containsExactly(parent.paidUsage());
    assertThat(parent.paidUsage().steps()).isEqualTo(3);
  }
}
