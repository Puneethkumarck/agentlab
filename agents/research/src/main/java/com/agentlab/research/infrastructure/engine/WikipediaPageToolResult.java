package com.agentlab.research.infrastructure.engine;

public record WikipediaPageToolResult(
    int source, String title, String url, long revisionId, String extract, boolean truncated) {}
