package com.agentlab.repodesk.infrastructure.client.github;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

import org.jspecify.annotations.Nullable;

record SearchCodeResult(
    @JsonProperty("total_count") @Nullable Integer totalCount, @Nullable List<Item> items) {

  record Item(
      String path,
      String repository,
      @JsonProperty("text_matches") @Nullable List<TextMatch> textMatches) {}

  record TextMatch(@Nullable String fragment) {}
}
