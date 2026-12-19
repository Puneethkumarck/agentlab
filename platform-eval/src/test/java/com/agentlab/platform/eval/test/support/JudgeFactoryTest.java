package com.agentlab.platform.eval.test.support;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.agentlab.platform.eval.EvalDataset.JudgeSettings;
import com.agentlab.platform.eval.JudgeVerdicts;
import com.agentlab.platform.model.AgentModelProperties;
import com.agentlab.platform.run.ModelPrice;
import com.agentlab.platform.test.model.ScriptedChatModel;

import com.anthropic.models.messages.OutputConfig;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.anthropic.AnthropicChatOptions;

class JudgeFactoryTest {

  private static final String PROMPT_ID = "groundedness-judge";
  private static final JudgeSettings SONNET_V1 = new JudgeSettings("claude-sonnet-5-5", "v1");
  private static final Map<String, String> PINNED_IDS =
      Map.of("anthropic", "claude-opus-5-5", "openai", "qwen/qwen4-35b-a3b");
  private static final AgentModelProperties ANTHROPIC =
      new AgentModelProperties(
          "anthropic",
          PINNED_IDS,
          PINNED_IDS,
          8192,
          "medium",
          null,
          null,
          Map.of("claude-opus-5-5", ModelPrice.FREE, "claude-sonnet-5-5", ModelPrice.FREE),
          null);

  @Test
  void shouldPinJudgeModelMaxTokensAndEffortAndNothingElse() {
    // given
    var expected =
        AnthropicChatOptions.builder()
            .model("claude-sonnet-5-5")
            .maxTokens(8192)
            .effort(OutputConfig.Effort.MEDIUM)
            .outputSchema(JudgeVerdicts.SCHEMA)
            .build();

    // when
    var options = JudgeFactory.options(SONNET_V1, ANTHROPIC);

    // then
    assertThat(options).usingRecursiveComparison().isEqualTo(expected);
    assertThat(options.getToolCallbacks()).isNullOrEmpty();
    assertThat(options.getToolChoice()).isNull();
  }

  @Test
  void shouldBuildJudgeWithTheDatasetsPromptVersionForAnthropic() {
    // when
    var judge =
        JudgeFactory.groundedness(
            PROMPT_ID, SONNET_V1, ANTHROPIC, ScriptedChatModel.replying(List.of()));

    // then
    assertThat(judge)
        .hasValueSatisfying(built -> assertThat(built.promptVersion()).isEqualTo("v1"));
  }

  @Test
  void shouldBuildNoJudgeForAnotherProvider() {
    // given
    var openai =
        new AgentModelProperties(
            "openai", PINNED_IDS, PINNED_IDS, 8192, "medium", null, null, Map.of(), null);

    // when
    var judge =
        JudgeFactory.groundedness(
            PROMPT_ID, SONNET_V1, openai, ScriptedChatModel.replying(List.of()));

    // then
    assertThat(judge).isEmpty();
  }

  @Test
  void shouldBuildNoJudgeWhenTheDatasetNamesNone() {
    // when
    var judge =
        JudgeFactory.groundedness(
            PROMPT_ID, null, ANTHROPIC, ScriptedChatModel.replying(List.of()));

    // then
    assertThat(judge).isEmpty();
  }

  @Test
  void shouldRefuseTheAgentsOwnModelAsJudge() {
    // given
    var opus = new JudgeSettings("claude-opus-5-5", "v1");

    // when/then
    assertThatThrownBy(() ->
            JudgeFactory.groundedness(
                PROMPT_ID, opus, ANTHROPIC, ScriptedChatModel.replying(List.of())))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage(
            "The groundedness judge must run on another model than the agent's claude-opus-5-5"
                + " (AG-E6)");
  }

  @Test
  void shouldRefuseAnUnpricedJudgeModel() {
    // given
    var unpriced = new JudgeSettings("claude-haiku-5-5", "v1");

    // when/then
    assertThatThrownBy(() ->
            JudgeFactory.groundedness(
                PROMPT_ID, unpriced, ANTHROPIC, ScriptedChatModel.replying(List.of())))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessage("No price for model claude-haiku-5-5");
  }
}
