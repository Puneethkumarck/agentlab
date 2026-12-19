package com.agentlab.teamqa.domain.exceptions;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.run.ApiErrorCodes;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  private static final ApiErrorCodes CODES = new ApiErrorCodes("TMQ");
  public static final String INTERNAL_ERROR = CODES.internalError();
  public static final String NOT_CONNECTED = CODES.code(200);
  public static final String REACTION_FAILED = CODES.code(201);
  public static final String REPLY_FAILED = CODES.code(202);
}
