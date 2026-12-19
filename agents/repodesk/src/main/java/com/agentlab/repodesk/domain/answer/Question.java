package com.agentlab.repodesk.domain.answer;

public record Question(String text) {

  public boolean isEmpty() {
    return text.isBlank();
  }
}
