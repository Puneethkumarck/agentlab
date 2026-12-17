package com.agentlab.research.api.model;

import java.util.List;

public record ReportResponse(
    String answer, List<CitationResponse> citations, List<SourceResponse> sources) {}
