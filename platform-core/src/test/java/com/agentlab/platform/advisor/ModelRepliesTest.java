package com.agentlab.platform.advisor;

import static com.agentlab.platform.test.model.ScriptedChatModel.text;
import static com.agentlab.platform.test.model.ScriptedChatModel.toolCalls;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.Step;
import com.agentlab.platform.run.TokenUsage;
import com.agentlab.platform.run.ToolCallRequest;
import com.agentlab.platform.test.model.ScriptedChatModel;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.AssistantMessage.ToolCall;
import org.springframework.ai.chat.messages.part.OpaquePayload;
import org.springframework.ai.chat.messages.part.ReasoningPart;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.DefaultUsage;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;

class ModelRepliesTest {

  @Test
  void shouldGatherParallelCallsIntoOneStepWithCanonicalJson() {
    // given
    var reply =
        toolCalls(
            new ToolCall("c1", "function", "search", "{ \"q\": \"a\", \"n\": 1 }"),
            new ToolCall("c2", "function", "search", "{}"));

    // when
    var step = ModelReplies.step(reply);

    // then
    assertThat(step)
        .isEqualTo(
            Step.of(
                new ToolCallRequest("search", "{\"n\":1,\"q\":\"a\"}"),
                new ToolCallRequest("search", "{}")));
  }

  @Test
  void shouldKeepArgumentsThatAreNotJson() {
    // given
    var reply = toolCalls(new ToolCall("c1", "function", "search", "not json"));

    // when
    var step = ModelReplies.step(reply);

    // then
    assertThat(step).isEqualTo(Step.of(new ToolCallRequest("search", "not json")));
  }

  @Test
  void shouldGiveEmptyStepForMissingReply() {
    // when
    var step = ModelReplies.step(null);

    // then
    assertThat(step).isEqualTo(Step.of());
  }

  @Test
  void shouldTotalTokensFromUsage() {
    // given
    var reply =
        new ChatResponse(
            text("done").getResults(),
            ChatResponseMetadata.builder().usage(new DefaultUsage(900, 200)).build());

    // when
    var tokens = ModelReplies.tokens(reply);

    // then
    assertThat(tokens).isEqualTo(1_100);
  }

  @Test
  void shouldSplitPromptTokensIntoUncachedInputAndCacheTokens() {
    // given
    var reply =
        new ChatResponse(
            text("done").getResults(),
            ChatResponseMetadata.builder()
                .usage(new DefaultUsage(5_065, 135, 5_200, null, 2_183L, 300L))
                .build());

    // when
    var usage = ModelReplies.usage(reply);

    // then
    assertThat(usage).isEqualTo(new TokenUsage(2_582, 135, 2_183, 300));
  }

  @Test
  void shouldGiveNoUsageWhenReplyHasNoUsage() {
    // when
    var usage = ModelReplies.usage(new ChatResponse(List.of()));

    // then
    assertThat(usage).isEqualTo(TokenUsage.NONE);
  }

  @Test
  void shouldGiveNoUsageWithoutReply() {
    // when
    var usage = ModelReplies.usage(null);

    // then
    assertThat(usage).isEqualTo(TokenUsage.NONE);
  }

  @Test
  void shouldNameModelTheRequestAskedFor() {
    // given
    var prompt = new Prompt("q", ChatOptions.builder().model("claude-opus-5-5").build());
    var reply =
        new ChatResponse(
            text("done").getResults(),
            ChatResponseMetadata.builder().model("claude-opus-5-5-20261101").build());

    // when
    var model = ModelReplies.model(prompt, reply);

    // then
    assertThat(model).contains("claude-opus-5-5");
  }

  @Test
  void shouldNameReplyModelWhenRequestNamesNone() {
    // given
    var reply =
        new ChatResponse(
            text("done").getResults(), ChatResponseMetadata.builder().model("qwen3:8b").build());

    // when
    var model = ModelReplies.model(new Prompt("q"), reply);

    // then
    assertThat(model).contains("qwen3:8b");
  }

  @Test
  void shouldNameNoModelWhenNeitherDoes() {
    // when
    var model = ModelReplies.model(new Prompt("q"), null);

    // then
    assertThat(model).isEmpty();
  }

  @Test
  void shouldCountZeroTokensWithoutUsage() {
    // when
    var tokens = ModelReplies.tokens(new ChatResponse(List.of()));

    // then
    assertThat(tokens).isZero();
  }

  @Test
  void shouldCountZeroTokensForMissingReply() {
    // when
    var tokens = ModelReplies.tokens(null);

    // then
    assertThat(tokens).isZero();
  }

  @Test
  void shouldSeeRefusalFinishReasonAsRefused() {
    // when
    var refused = ModelReplies.refused(ScriptedChatModel.refusal());

    // then
    assertThat(refused).isTrue();
  }

  @Test
  void shouldNotSeeOrdinaryReplyAsRefused() {
    // when
    var refused = ModelReplies.refused(text("done"));

    // then
    assertThat(refused).isFalse();
  }

  @Test
  void shouldNotSeeMissingReplyAsRefused() {
    // when
    var refused = ModelReplies.refused(null);

    // then
    assertThat(refused).isFalse();
  }

  @Test
  void shouldGiveTextReplyAsOutput() {
    // given
    var reply = text("done");

    // when
    var output = ModelReplies.output(reply);

    // then
    assertThat(output).contains(reply.getResult().getOutput());
  }

  @Test
  void shouldGiveToolCallReplyWithoutTextAsOutput() {
    // given
    var reply = toolCalls(new ToolCall("c1", "function", "search", "{}"));

    // when
    var output = ModelReplies.output(reply);

    // then
    assertThat(output).contains(reply.getResult().getOutput());
  }

  @Test
  void shouldGiveNoOutputForReplyWithoutGenerations() {
    // when
    var output = ModelReplies.output(new ChatResponse(List.of()));

    // then
    assertThat(output).isEmpty();
  }

  @Test
  void shouldGiveNoOutputForBlankReply() {
    // when
    var output = ModelReplies.output(text(" "));

    // then
    assertThat(output).isEmpty();
  }

  @Test
  void shouldGiveNoOutputForReplyWithOnlyThinking() {
    // given
    var message =
        AssistantMessage.builder()
            .reasoning(
                new ReasoningPart(
                    "let me think",
                    null,
                    new OpaquePayload("anthropic", "signature", "sig-1"),
                    Map.of()))
            .content("")
            .build();

    // when
    var output = ModelReplies.output(new ChatResponse(List.of(new Generation(message))));

    // then
    assertThat(output).isEmpty();
  }

  @Test
  void shouldGiveNoOutputForMissingReply() {
    // when
    var output = ModelReplies.output(null);

    // then
    assertThat(output).isEmpty();
  }

  @Test
  void shouldTellAReplyCutOffAtTheOutputLimit() {
    // when
    var cutOff = ModelReplies.cutOff(ScriptedChatModel.cutOff("{\"title\":\"Ha"));

    // then
    assertThat(cutOff).isTrue();
  }

  @Test
  void shouldNotCallARefusalCutOff() {
    // when
    var cutOff = ModelReplies.cutOff(ScriptedChatModel.refusal());

    // then
    assertThat(cutOff).isFalse();
  }

  @Test
  void shouldNotCallAMissingReplyCutOff() {
    // when
    var cutOff = ModelReplies.cutOff(null);

    // then
    assertThat(cutOff).isFalse();
  }
}
