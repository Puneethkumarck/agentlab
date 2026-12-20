package com.agentlab.repodesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.answer.FinalAnswer;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class AnswerFixtures {

  public static final AnswerTable TABLE = table(3, "open");

  public static AnswerTable table(int rows, String cell) {
    return AnswerTable.of(
        List.of("Issue", "State"),
        IntStream.rangeClosed(1, rows).mapToObj(row -> List.of("#" + row, cell)).toList());
  }

  public static FinalAnswer answerWith(AnswerTable table) {
    return new FinalAnswer(AnswerKind.STATUS, "Plain", "Details", table, List.of(1), null);
  }

  public static FinalAnswer answer(Integer... sources) {
    return new FinalAnswer(AnswerKind.CODE, "Plain", "Details", null, List.of(sources), null);
  }
}
