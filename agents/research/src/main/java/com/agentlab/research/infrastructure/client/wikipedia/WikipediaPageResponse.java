package com.agentlab.research.infrastructure.client.wikipedia;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record WikipediaPageResponse(@Nullable Query query) {

  public record Query(@Nullable List<Page> pages) {}

  public record Page(
      @Nullable String title,
      @Nullable Boolean missing,
      @Nullable Boolean invalid,
      @Nullable Boolean special,
      @Nullable String fullurl,
      @Nullable String extract,
      @Nullable List<Revision> revisions) {}

  public record Revision(long revid) {}
}
