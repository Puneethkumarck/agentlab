package com.agentlab.coach.application.controller;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ApiErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  public static final ApiErrorCodes CODES = new ApiErrorCodes("COA");
  public static final String MODEL_UNAVAILABLE = CODES.modelUnavailable();
  public static final String INVALID_REQUEST = CODES.invalidRequest();
  public static final String INTERNAL_ERROR = CODES.internalError();
  public static final String CONCEPT_NOT_FOUND = CODES.code(200);
  public static final String SESSION_NOT_FOUND = CODES.code(201);
  public static final String SESSION_ALREADY_OPEN = CODES.code(202);
  public static final String SESSION_CLOSED = CODES.code(203);
  public static final String TURN_IN_PROGRESS = CODES.code(204);
  public static final String TURN_NOT_FOUND = CODES.code(205);
  public static final String MEMORY_NOT_FOUND = CODES.code(206);
  public static final String QUESTION_NOT_FOUND = CODES.code(207);
  public static final String QUESTION_ALREADY_ANSWERED = CODES.code(208);
  public static final String QUESTION_NOT_ASKED = CODES.code(209);
}
