package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.AnswerTable;
import com.agentlab.repodesk.domain.answer.Source;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record Reply(
    String plain, String details, @Nullable AnswerTable table, List<Source> sources, String note) {

  public static Reply of(String text) {
    return new Reply(text, "", null, List.of(), "");
  }
}
