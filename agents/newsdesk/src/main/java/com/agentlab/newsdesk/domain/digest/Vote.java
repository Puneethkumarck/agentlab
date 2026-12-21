package com.agentlab.newsdesk.domain.digest;

public record Vote(int item, Answer answer) {

  public enum Answer {
    IN_SCOPE,
    OUT_OF_SCOPE,
    FAILED
  }
}
