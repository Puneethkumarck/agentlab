package com.agentlab.platform.answer;

import com.agentlab.platform.tool.ToolError;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

public record FinalAnswerErrors(String code, String invalidFix, String missingFix) {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String MISSING =
      "The reply ended without calling " + FinalAnswerCallback.NAME;

  public String invalid(List<String> problems) {
    return error(String.join("; ", problems), invalidFix);
  }

  public String missing() {
    return error(MISSING, missingFix);
  }

  private String error(String message, String fix) {
    return JSON.writeValueAsString(ToolError.of(code, message, fix));
  }
}
