package com.agentlab.repodesk.infrastructure.engine.mapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.domain.answer.Diagram.Arrow;
import com.agentlab.repodesk.domain.answer.FinalAnswer;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments.ArrowArguments;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments.DiagramArguments;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments.TableArguments;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.mapstruct.factory.Mappers;

class FinalAnswerMapperTest {

  private final FinalAnswerMapper mapper = Mappers.getMapper(FinalAnswerMapper.class);

  static Stream<Arguments> tables() {
    return Stream.of(
        arguments(null, null),
        arguments(new TableArguments(null, null), null),
        arguments(new TableArguments(List.of(), List.of()), null),
        arguments(
            new TableArguments(null, List.of(List.of("1"))),
            new AnswerTable(List.of(), List.of(List.of("1")))),
        arguments(new TableArguments(List.of("A"), null), new AnswerTable(List.of("A"), List.of())),
        arguments(
            new TableArguments(List.of("A"), Arrays.asList(null, Arrays.asList("`1`", null))),
            new AnswerTable(List.of("A"), List.of(List.of(), List.of("1", "-")))));
  }

  @ParameterizedTest
  @MethodSource("tables")
  void shouldReadATableWithWhateverIsMissing(TableArguments given, AnswerTable expected) {
    // when
    var table = mapper.toDomain(given);

    // then
    assertThat(table).isEqualTo(expected);
  }

  static Stream<Arguments> diagrams() {
    return Stream.of(
        arguments(null, null),
        arguments(new DiagramArguments(null, null), null),
        arguments(new DiagramArguments(List.of(), List.of()), null),
        arguments(
            new DiagramArguments(
                List.of("A", "`B`"), Arrays.asList(new ArrowArguments("A", "B", null), null)),
            new Diagram(
                List.of("A", "B"), List.of(new Arrow("A", "B", ""), new Arrow("", "", "")))),
        arguments(
            new DiagramArguments(null, List.of(new ArrowArguments("A", "B", "x"))),
            new Diagram(List.of(), List.of(new Arrow("A", "B", "x")))));
  }

  @ParameterizedTest
  @MethodSource("diagrams")
  void shouldReadADiagramWithWhateverIsMissing(DiagramArguments given, Diagram expected) {
    // when
    var diagram = mapper.toDomain(given);

    // then
    assertThat(diagram).isEqualTo(expected);
  }

  @Test
  void shouldReadAnAnswer() {
    // given
    var arguments =
        new FinalAnswerArguments("code", "Plain", "Details", null, null, List.of(1), null);

    // when
    var answer = mapper.toDomain(arguments);

    // then
    assertThat(answer)
        .isEqualTo(
            new FinalAnswer(AnswerKind.CODE, "Plain", "Details", null, null, List.of(1), null));
  }

  @Test
  void shouldReadAnswerWithoutAnyField() {
    // given
    var arguments = new FinalAnswerArguments("product", null, null, null, null, null, null);

    // when
    var answer = mapper.toDomain(arguments);

    // then
    assertThat(answer).isEqualTo(new FinalAnswer(null, "", "", null, null, List.of(), null));
  }
}
