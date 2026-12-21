package com.agentlab.repodesk.domain.answer;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record Answer(
    AnswerKind kind,
    String plain,
    String details,
    @Nullable AnswerTable table,
    @Nullable Diagram diagram,
    List<Source> sources) {}
