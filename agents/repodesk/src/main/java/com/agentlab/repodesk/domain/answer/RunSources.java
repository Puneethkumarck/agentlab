package com.agentlab.repodesk.domain.answer;

import java.util.ArrayList;
import java.util.List;

public class RunSources {

  private final List<Source> sources = new ArrayList<>();

  public synchronized int add(Source source) {
    if (!sources.contains(source)) {
      sources.add(source);
    }
    return sources.indexOf(source) + 1;
  }

  public synchronized List<Source> all() {
    return List.copyOf(sources);
  }
}
