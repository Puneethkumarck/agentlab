package com.agentlab.research.domain.report;

import java.time.Instant;

public record WikipediaSource(
    String provider, String title, String url, long revisionId, Instant fetchedAt)
    implements Source {}
