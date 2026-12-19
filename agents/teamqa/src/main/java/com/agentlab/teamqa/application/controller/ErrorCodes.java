package com.agentlab.teamqa.application.controller;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ApiErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  private static final ApiErrorCodes CODES = new ApiErrorCodes("TMQ");
  public static final String INTERNAL_ERROR = CODES.internalError();
  public static final String NOT_CONNECTED = CODES.code(200);
  public static final String SLACK_REFUSED = CODES.code(201);
  public static final String SLACK_UNAVAILABLE = CODES.code(202);
}
