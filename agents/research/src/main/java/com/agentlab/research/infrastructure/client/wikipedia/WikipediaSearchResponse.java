package com.agentlab.research.infrastructure.client.wikipedia;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record WikipediaSearchResponse(@Nullable Query query) {

  public record Query(@Nullable List<Hit> search) {}

  public record Hit(String title, @Nullable String snippet) {}
}
