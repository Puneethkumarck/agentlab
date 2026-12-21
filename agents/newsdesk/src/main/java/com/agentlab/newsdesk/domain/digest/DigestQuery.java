package com.agentlab.newsdesk.domain.digest;

import java.time.LocalDate;

import org.jspecify.annotations.Nullable;

public record DigestQuery(LocalDate date, @Nullable Variant variant, boolean fresh) {

  public DigestQuery {
    variant = variant == null ? Variant.DEFAULT : variant;
  }
}
