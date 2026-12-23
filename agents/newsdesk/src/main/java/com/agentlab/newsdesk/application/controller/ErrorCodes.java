package com.agentlab.newsdesk.application.controller;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ApiErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  public static final ApiErrorCodes CODES = new ApiErrorCodes("NWS");
  public static final String MODEL_UNAVAILABLE = CODES.modelUnavailable();
  public static final String INVALID_REQUEST = CODES.invalidRequest();
  public static final String INTERNAL_ERROR = CODES.internalError();
  public static final String NOT_CAPTURED = CODES.code(200);
  public static final String NOT_READY = CODES.code(201);
  public static final String TOO_MANY_GAPS = CODES.code(202);
  public static final String UNKNOWN_VARIANT = CODES.code(203);
  public static final String STILL_RUNNING = CODES.code(204);
  public static final String SLACK_NOT_CONNECTED = CODES.code(205);
  public static final String SLACK_REFUSED = CODES.code(206);
  public static final String SLACK_OUTCOME_UNKNOWN = CODES.code(207);
}
