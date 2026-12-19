package com.agentlab.newsdesk.api.model;

import java.util.List;

public record StoryResponse(
    String category, List<String> topics, String summary, List<CitationResponse> citations) {}
