package com.agentlab.coach.api.model;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
final class PlainText {

  static final String NO_NUL = "[^\\x00]*";
  static final String NUL_MESSAGE = "must not contain a NUL character";
}
