package com.agentlab.coach.application.controller;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ApiErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  public static final ApiErrorCodes CODES = new ApiErrorCodes("COA");
  public static final String INVALID_REQUEST = CODES.invalidRequest();
  public static final String INTERNAL_ERROR = CODES.internalError();
  public static final String CONCEPT_NOT_FOUND = CODES.code(200);
}
