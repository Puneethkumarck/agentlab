package com.agentlab.regulation.infrastructure.corpus;

record Token(TokenType type, int start, int end, String text) {

  boolean is(TokenType other) {
    return type == other;
  }
}
