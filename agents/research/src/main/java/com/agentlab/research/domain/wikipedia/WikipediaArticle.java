package com.agentlab.research.domain.wikipedia;

import java.time.Instant;

public record WikipediaArticle(
    String title, String url, long revisionId, String extract, Instant fetchedAt) {}
