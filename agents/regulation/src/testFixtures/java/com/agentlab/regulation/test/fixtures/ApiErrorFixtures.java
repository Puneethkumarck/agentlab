package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.api.model.ApiError;

import lombok.NoArgsConstructor;

import java.util.Locale;

@NoArgsConstructor(access = PRIVATE)
public final class ApiErrorFixtures {

  private static final String DOCS =
      "https://github.com/Puneethkumarck/agentlab/blob/main/agents/regulation/ERRORS.md#";

  public static ApiError apiError(String code, String status) {
    return ApiError.builder()
        .code(code)
        .status(status)
        .message(status)
        .details(
            ApiError.Detail.builder().documentLink(DOCS + code.toLowerCase(Locale.ROOT)).build())
        .build();
  }
}
