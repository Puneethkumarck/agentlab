package com.agentlab.research.domain.report;

import java.util.List;

public record ReportValidation(List<String> problems) {

  public boolean isValid() {
    return problems.isEmpty();
  }
}
