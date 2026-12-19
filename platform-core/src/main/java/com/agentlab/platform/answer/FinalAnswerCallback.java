package com.agentlab.platform.answer;

import static lombok.AccessLevel.PRIVATE;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.util.function.BiConsumer;

import org.jspecify.annotations.Nullable;
import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.tool.metadata.ToolMetadata;

@Slf4j
@RequiredArgsConstructor(access = PRIVATE)
public final class FinalAnswerCallback implements ToolCallback {

  public static final String NAME = "final_answer";
  static final String UNREADABLE = "The " + NAME + " arguments could not be read";
  private static final String RECORDED = "Final answer recorded.";

  private final ToolCallback delegate;

  public static <I> ToolCallback of(
      String description, Class<I> argumentsType, BiConsumer<I, ToolContext> recorder) {
    return new FinalAnswerCallback(
        FunctionToolCallback.<I, String>builder(
                NAME,
                (arguments, context) -> {
                  recorder.accept(arguments, context);
                  return RECORDED;
                })
            .description(description)
            .inputType(argumentsType)
            .toolMetadata(ToolMetadata.builder().returnDirect(true).build())
            .build());
  }

  @Override
  public ToolDefinition getToolDefinition() {
    return delegate.getToolDefinition();
  }

  @Override
  public ToolMetadata getToolMetadata() {
    return delegate.getToolMetadata();
  }

  @Override
  public String call(String toolInput) {
    return call(toolInput, null);
  }

  @Override
  public String call(String toolInput, @Nullable ToolContext context) {
    try {
      return delegate.call(toolInput, context);
    } catch (IllegalStateException unreadable) {
      log.warn(UNREADABLE, unreadable);
      return UNREADABLE;
    }
  }
}
