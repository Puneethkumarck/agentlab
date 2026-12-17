package com.agentlab.research.api.model;

import java.time.Instant;

public record WikipediaSourceResponse(
    String provider, String title, String url, long revisionId, Instant fetchedAt)
    implements SourceResponse {}
