package com.agentlab.research.domain.research;

import com.agentlab.research.domain.report.Source;

import java.util.ArrayList;
import java.util.List;

public class RunSources {

  private final List<Source> sources = new ArrayList<>();

  public synchronized int add(Source source) {
    sources.add(source);
    return sources.size() - 1;
  }

  public synchronized List<Source> all() {
    return List.copyOf(sources);
  }
}
