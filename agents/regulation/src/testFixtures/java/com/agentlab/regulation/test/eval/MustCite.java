package com.agentlab.regulation.test.eval;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record MustCite(String provision, @Nullable String quote, List<String> pointsTogether) {

  public MustCite(String provision, @Nullable String quote, @Nullable List<String> pointsTogether) {
    this.provision = provision;
    this.quote = quote;
    this.pointsTogether = pointsTogether == null ? List.of() : List.copyOf(pointsTogether);
  }

  public MustCite(String provision, @Nullable String quote) {
    this(provision, quote, List.of());
  }
}
