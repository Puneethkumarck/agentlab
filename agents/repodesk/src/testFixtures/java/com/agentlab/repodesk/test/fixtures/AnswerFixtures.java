package com.agentlab.repodesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.FinalAnswer;

import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class AnswerFixtures {

  public static FinalAnswer answer(Integer... sources) {
    return new FinalAnswer(AnswerKind.CODE, "Plain", "Details", List.of(sources), null);
  }
}
