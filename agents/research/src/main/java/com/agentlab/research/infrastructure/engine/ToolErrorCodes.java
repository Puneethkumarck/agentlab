package com.agentlab.research.infrastructure.engine;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ToolErrorCodes {

  public static final String INVALID_ARGUMENT = code(101);
  public static final String NOT_FOUND = code(102);
  public static final String SOURCE_UNAVAILABLE = code(103);
  public static final String SOURCE_REJECTED = code(104);
  public static final String UNUSABLE_RESPONSE = code(105);
  public static final String UNKNOWN = code(106);
  public static final String FAILED = code(107);
  public static final String INVALID_FINAL_ANSWER = code(108);

  static String code(int number) {
    if (number < 101 || number > 199) {
      throw new IllegalArgumentException("Tool error code number out of range: " + number);
    }
    return "AGL-RES-%04d".formatted(number);
  }
}
