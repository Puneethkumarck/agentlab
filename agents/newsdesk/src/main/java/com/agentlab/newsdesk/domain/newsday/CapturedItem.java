package com.agentlab.newsdesk.domain.newsday;

import java.time.Instant;

import org.jspecify.annotations.Nullable;

public record CapturedItem(
    ItemLink link, String title, String teaser, @Nullable Instant publishedAt) {}
