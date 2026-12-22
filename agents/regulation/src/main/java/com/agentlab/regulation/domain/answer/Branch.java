package com.agentlab.regulation.domain.answer;

import org.jspecify.annotations.Nullable;

public record Branch(BranchPoint from, @Nullable Change change) {

  public record Change(@Nullable Integer lookup, String result) {}
}
