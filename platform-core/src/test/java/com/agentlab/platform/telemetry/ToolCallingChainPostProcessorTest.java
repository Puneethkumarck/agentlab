package com.agentlab.platform.telemetry;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.guard.FencingToolCallingManager;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.messages.ToolResponseMessage.ToolResponse;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallDecisions;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.ai.model.tool.ToolExecutionResult;
import org.springframework.ai.tool.definition.ToolDefinition;

class ToolCallingChainPostProcessorTest {

  private static final String REJECTED =
      "{\"code\":\"AGL-RES-0108\",\"message\":\"cite a fetched source\"}";

  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();

  @Test
  void shouldMeterOutermostFenceNextAndApplyAgentDecoratorsInnermostInOrder() {
    // given
    var applied = new ArrayList<String>();
    var processor =
        new ToolCallingChainPostProcessor(
            "research",
            () -> meters,
            () ->
                List.of(decorator("first", applied, null), decorator("second", applied, REJECTED)));

    // when
    var wrapped =
        (ToolCallingManager)
            processor.postProcessAfterInitialization(
                returning(new ToolResponse("c1", "final_answer", "{\"answer\":\"x\"}")),
                "toolCallingManager");
    var result = wrapped.executeToolCalls(new Prompt("q"), new ChatResponse(List.of()));

    // then
    assertThat(wrapped).isInstanceOf(MeteredToolCallingManager.class);
    assertThat(applied).containsExactly("first", "second");
    assertThat(lastResponse(result))
        .startsWith("<" + FencingToolCallingManager.TAG)
        .contains("AGL-RES-0108");
    assertThat(count("final_answer", "error")).isEqualTo(1);
    assertThat(count("final_answer", "success")).isZero();
  }

  @Test
  void shouldLeaveAnAlreadyMeteredManagerAndOtherBeansAlone() {
    // given
    var processor = new ToolCallingChainPostProcessor("research", () -> meters, List::of);
    var metered = new MeteredToolCallingManager(returning(), "research", meters);
    var other = new Object();

    // when
    var keptManager = processor.postProcessAfterInitialization(metered, "metered");
    var keptOther = processor.postProcessAfterInitialization(other, "other");

    // then
    assertThat(keptManager).isSameAs(metered);
    assertThat(keptOther).isSameAs(other);
  }

  private double count(String tool, String result) {
    return meters
        .counter("agentlab.tool.calls", "agent", "research", "tool", tool, "result", result)
        .count();
  }

  private static String lastResponse(ToolExecutionResult result) {
    var last = (ToolResponseMessage) result.conversationHistory().getLast();
    return last.getResponses().getFirst().responseData();
  }

  /** Records that it ran on the way out, and replaces every tool result when given one. */
  private static ToolCallingManagerDecorator decorator(
      String name, List<String> applied, String replacement) {
    return delegate ->
        new Forwarding(delegate) {
          @Override
          ToolExecutionResult after(ToolExecutionResult result) {
            applied.add(name);
            if (replacement == null) {
              return result;
            }
            var last = (ToolResponseMessage) result.conversationHistory().getLast();
            List<Message> history = new ArrayList<>(result.conversationHistory());
            history.set(
                history.size() - 1,
                ToolResponseMessage.builder()
                    .responses(
                        last.getResponses().stream()
                            .map(r -> new ToolResponse(r.id(), r.name(), replacement))
                            .toList())
                    .build());
            return ToolExecutionResult.builder().conversationHistory(history).build();
          }
        };
  }

  private abstract static class Forwarding implements ToolCallingManager {

    private final ToolCallingManager delegate;

    Forwarding(ToolCallingManager delegate) {
      this.delegate = delegate;
    }

    abstract ToolExecutionResult after(ToolExecutionResult result);

    @Override
    public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions options) {
      return delegate.resolveToolDefinitions(options);
    }

    @Override
    public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse response) {
      return after(delegate.executeToolCalls(prompt, response));
    }

    @Override
    public ToolExecutionResult executeToolCalls(
        Prompt prompt, ChatResponse response, ToolCallDecisions decisions) {
      return after(delegate.executeToolCalls(prompt, response, decisions));
    }
  }

  private static ToolCallingManager returning(ToolResponse... responses) {
    List<Message> history =
        responses.length == 0
            ? List.of(new AssistantMessage("done"))
            : List.of(
                new AssistantMessage("calling"),
                ToolResponseMessage.builder().responses(List.of(responses)).build());
    var result = ToolExecutionResult.builder().conversationHistory(history).build();
    return new Forwarding(null) {
      @Override
      ToolExecutionResult after(ToolExecutionResult ignored) {
        return result;
      }

      @Override
      public List<ToolDefinition> resolveToolDefinitions(ToolCallingChatOptions options) {
        return List.of();
      }

      @Override
      public ToolExecutionResult executeToolCalls(Prompt prompt, ChatResponse response) {
        return result;
      }

      @Override
      public ToolExecutionResult executeToolCalls(
          Prompt prompt, ChatResponse response, ToolCallDecisions decisions) {
        return result;
      }
    };
  }
}
