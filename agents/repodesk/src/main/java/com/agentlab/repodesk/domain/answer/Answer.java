package com.agentlab.repodesk.domain.answer;

import java.util.List;

public record Answer(AnswerKind kind, String plain, String details, List<Source> sources) {}
