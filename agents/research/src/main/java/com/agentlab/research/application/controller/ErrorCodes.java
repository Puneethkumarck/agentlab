package com.agentlab.research.application.controller;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class ErrorCodes {

  public static final String INVALID_ANSWER = code(1);
  public static final String MODEL_UNAVAILABLE = code(2);
  public static final String INVALID_REQUEST = code(3);
  public static final String INTERNAL_ERROR = code(4);
  public static final String NOT_FOUND = code(5);

  static String code(int number) {
    if (number < 1 || number > 9999) {
      throw new IllegalArgumentException("Error code number out of range: " + number);
    }
    return "AGL-RES-%04d".formatted(number);
  }
}
