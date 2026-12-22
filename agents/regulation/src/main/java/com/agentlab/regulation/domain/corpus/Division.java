package com.agentlab.regulation.domain.corpus;

import java.util.List;

public record Division(String act, String name, String heading, List<String> articles) {

  public Division {
    articles = List.copyOf(articles);
  }
}
