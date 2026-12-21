package com.agentlab.repodesk.infrastructure.engine.mapper;

import com.agentlab.repodesk.domain.answer.AnswerKind;
import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.answer.Diagram;
import com.agentlab.repodesk.domain.answer.Diagram.Arrow;
import com.agentlab.repodesk.domain.answer.FinalAnswer;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments.ArrowArguments;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments.DiagramArguments;
import com.agentlab.repodesk.infrastructure.engine.FinalAnswerArguments.TableArguments;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.Named;

@Mapper
public interface FinalAnswerMapper {

  @Mapping(target = "kind", source = "kind", qualifiedByName = "answerKind")
  @Mapping(target = "plain", source = "plain", defaultValue = "")
  @Mapping(target = "details", source = "details", defaultValue = "")
  @Mapping(target = "sources", source = "sources", defaultExpression = "java(java.util.List.of())")
  @Mapping(target = "missingPart", source = "notFound")
  FinalAnswer toDomain(FinalAnswerArguments arguments);

  default @Nullable AnswerTable toDomain(@Nullable TableArguments table) {
    if (table == null) {
      return null;
    }
    var columns = Objects.requireNonNullElse(table.columns(), List.<@Nullable String>of());
    var rows =
        Objects.requireNonNullElse(table.rows(), List.<@Nullable List<@Nullable String>>of())
            .stream()
            .map(row -> Objects.requireNonNullElse(row, List.<@Nullable String>of()))
            .toList();
    return columns.isEmpty() && rows.isEmpty() ? null : AnswerTable.of(columns, rows);
  }

  default @Nullable Diagram toDomain(@Nullable DiagramArguments diagram) {
    if (diagram == null) {
      return null;
    }
    var boxes = Objects.requireNonNullElse(diagram.boxes(), List.<@Nullable String>of());
    var arrows =
        Objects.requireNonNullElse(diagram.arrows(), List.<@Nullable ArrowArguments>of()).stream()
            .map(arrow ->
                arrow == null
                    ? Arrow.of(null, null, null)
                    : Arrow.of(arrow.from(), arrow.to(), arrow.label()))
            .toList();
    return boxes.isEmpty() && arrows.isEmpty() ? null : Diagram.of(boxes, arrows);
  }

  @Named("answerKind")
  default @Nullable AnswerKind answerKind(@Nullable String word) {
    return AnswerKind.named(word).orElse(null);
  }
}
