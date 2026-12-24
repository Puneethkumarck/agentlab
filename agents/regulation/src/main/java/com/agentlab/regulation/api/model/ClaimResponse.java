package com.agentlab.regulation.api.model;

import java.util.List;

public record ClaimResponse(
    String text, List<CitationResponse> citations, List<String> jurisdictions) {}
