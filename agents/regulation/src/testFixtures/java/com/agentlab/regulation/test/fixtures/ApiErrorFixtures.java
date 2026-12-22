package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.api.model.ApiError;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class ApiErrorFixtures {

  private static final String DOCS =
      "https://github.com/Puneethkumarck/agentlab/blob/main/agents/regulation/ERRORS.md#";

  public static ApiError apiError(String code, String status) {
    return apiError(code, status, status, null);
  }

  public static ApiError apiError(
      String code, String status, String message, @Nullable Map<String, List<String>> errors) {
    return ApiError.builder()
        .code(code)
        .status(status)
        .message(message)
        .details(
            ApiError.Detail.builder()
                .documentLink(DOCS + code.toLowerCase(Locale.ROOT))
                .errors(errors)
                .build())
        .build();
  }
}
