package com.agentlab.newsdesk.domain.newsday;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

public record FeedItem(
    int number,
    String feed,
    ItemLink link,
    String title,
    String teaser,
    @Nullable Instant publishedAt,
    Instant firstCapturedAt) {}
