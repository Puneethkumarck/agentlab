package com.agentlab.coach.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.coach.domain.turn.FinalReply;

import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class TurnFixtures {

  public static FinalReply replying(String text, String... concepts) {
    return new FinalReply(text, List.of(concepts), null, List.of());
  }

  public static FinalReply missing(String part) {
    return new FinalReply(null, List.of(), part, List.of());
  }
}
