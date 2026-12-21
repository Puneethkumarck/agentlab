package com.agentlab.repodesk.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.domain.answer.Diagram.Arrow;
import com.agentlab.repodesk.domain.answer.FinalAnswer;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.stream.IntStream;

@NoArgsConstructor(access = PRIVATE)
public final class AnswerFixtures {

  public static final AnswerTable TABLE = table(3, "open");

  public static final Diagram DIAGRAM =
      diagram(
          List.of("Question", "Opus", "Answer"),
          Arrow.of("Question", "Opus", ""),
          Arrow.of("Opus", "Answer", "works"));

  public static Diagram diagram(List<String> boxes, Arrow... arrows) {
    return Diagram.of(boxes, List.of(arrows));
  }

  public static FinalAnswer answerWith(Diagram diagram) {
    return new FinalAnswer(
        AnswerKind.EXPLANATION, "Plain", "Details", null, diagram, List.of(1), null);
  }

  public static AnswerTable table(int rows, String cell) {
    return AnswerTable.of(
        List.of("Issue", "State"),
        IntStream.rangeClosed(1, rows).mapToObj(row -> List.of("#" + row, cell)).toList());
  }

  public static FinalAnswer answerWith(AnswerTable table) {
    return new FinalAnswer(AnswerKind.STATUS, "Plain", "Details", table, null, List.of(1), null);
  }

  public static FinalAnswer answer(Integer... sources) {
    return new FinalAnswer(AnswerKind.CODE, "Plain", "Details", null, null, List.of(sources), null);
  }
}
