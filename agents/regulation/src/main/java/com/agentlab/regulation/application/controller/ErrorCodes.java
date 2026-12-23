package com.agentlab.regulation.application.controller;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ApiErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  public static final ApiErrorCodes CODES = new ApiErrorCodes("REG");
  public static final String MODEL_UNAVAILABLE = CODES.modelUnavailable();
  public static final String INVALID_REQUEST = CODES.invalidRequest();
  public static final String INTERNAL_ERROR = CODES.internalError();
  public static final String UNKNOWN_ACT = CODES.code(200);
  public static final String SAVED_RUN_TAKEN = CODES.code(201);
  public static final String RUN_STILL_GOING = CODES.code(202);
  public static final String LAWS_NOT_LOADED = CODES.code(203);
}
