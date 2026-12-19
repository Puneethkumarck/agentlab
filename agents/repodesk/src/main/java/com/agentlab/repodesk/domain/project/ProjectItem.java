package com.agentlab.repodesk.domain.project;

import com.agentlab.repodesk.domain.answer.Source;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record ProjectItem(Source source, Map<String, Object> facts) {

  public ProjectItem {
    facts = Collections.unmodifiableMap(new LinkedHashMap<>(facts));
  }

  ProjectItem with(String name, Object value) {
    var changed = new LinkedHashMap<>(facts);
    changed.put(name, value);
    return new ProjectItem(source, changed);
  }
}
