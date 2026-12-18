package com.agentlab.research.application.controller;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ApiErrorCodes;
import com.agentlab.platform.run.RunOutcome;
import com.agentlab.research.domain.research.ErrorPrefix;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  public static final ApiErrorCodes CODES = new ApiErrorCodes(ErrorPrefix.RESEARCH);
  public static final String INVALID_ANSWER = CODES.invalidAnswer();
  public static final String MODEL_UNAVAILABLE = CODES.modelUnavailable();
  public static final String INVALID_REQUEST = CODES.invalidRequest();
  public static final String INTERNAL_ERROR = CODES.internalError();
  public static final String NOT_FOUND = outcome(RunOutcome.NOT_FOUND);
  public static final String STEP_LIMIT = outcome(RunOutcome.STEP_LIMIT);
  public static final String BUDGET_EXHAUSTED = outcome(RunOutcome.BUDGET_EXHAUSTED);
  public static final String TIMEOUT = outcome(RunOutcome.TIMEOUT);
  public static final String STAGNATED = outcome(RunOutcome.STAGNATED);
  public static final String GUARD_TRIPPED = outcome(RunOutcome.GUARD_TRIPPED);
  public static final String MODEL_REFUSED = outcome(RunOutcome.MODEL_REFUSED);

  private static String outcome(RunOutcome outcome) {
    return CODES.of(outcome).orElseThrow();
  }
}
