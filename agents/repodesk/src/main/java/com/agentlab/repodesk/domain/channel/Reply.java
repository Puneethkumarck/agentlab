package com.agentlab.repodesk.domain.channel;

import com.agentlab.repodesk.domain.answer.Source;

import java.util.List;

public record Reply(String plain, String details, List<Source> sources, String note) {

  public static Reply of(String text) {
    return new Reply(text, "", List.of(), "");
  }
}
