package com.agentlab.research.application.controller;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ApiErrorCodes;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.application.config.ErrorPrefix;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  public static final ApiErrorCodes CODES = new ApiErrorCodes(ErrorPrefix.RESEARCH);
  public static final String INVALID_ANSWER = CODES.invalidAnswer();
  public static final String MODEL_UNAVAILABLE = CODES.modelUnavailable();
  public static final String INVALID_REQUEST = CODES.invalidRequest();
  public static final String INTERNAL_ERROR = CODES.internalError();
  public static final String NOT_FOUND = CODES.of(RunOutcome.NOT_FOUND).orElseThrow();
}
