package com.agentlab.platform.stage;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

import org.springframework.ai.anthropic.AnthropicChatOptions;
import org.springframework.ai.model.tool.StructuredOutputChatOptions;
import org.springframework.util.ClassUtils;

@NoArgsConstructor(access = PRIVATE)
public final class StageHeaders {

  public static final String STAGE = "X-Stage";
  public static final String INPUT = "X-Stage-Input";

  private static final boolean ANTHROPIC =
      ClassUtils.isPresent(
          "org.springframework.ai.anthropic.AnthropicChatOptions",
          StageHeaders.class.getClassLoader());

  static StructuredOutputChatOptions name(
      StructuredOutputChatOptions options, String stage, StageInput input) {
    return ANTHROPIC ? Anthropic.name(options, stage, input) : options;
  }

  @NoArgsConstructor(access = PRIVATE)
  private static final class Anthropic {

    static StructuredOutputChatOptions name(
        StructuredOutputChatOptions options, String stage, StageInput input) {
      if (!(options instanceof AnthropicChatOptions anthropic)) {
        return options;
      }
      var headers = new HashMap<String, String>();
      var existing = anthropic.getHttpHeaders();
      if (existing != null) {
        headers.putAll(existing);
      }
      headers.putAll(Map.of(STAGE, stage, INPUT, input.toString()));
      return anthropic.mutate().httpHeaders(headers).build();
    }
  }
}
