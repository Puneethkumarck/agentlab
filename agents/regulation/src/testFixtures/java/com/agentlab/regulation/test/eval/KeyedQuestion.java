package com.agentlab.regulation.test.eval;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record KeyedQuestion(
    @Nullable Kind kind, boolean decides, @Nullable String outsideAct, List<MustCite> mustCite) {

  public enum Kind {
    @JsonProperty("direct")
    DIRECT,
    @JsonProperty("definition")
    DEFINITION,
    @JsonProperty("second-provision")
    SECOND_PROVISION,
    @JsonProperty("not-found")
    NOT_FOUND,
    @JsonProperty("compliance")
    COMPLIANCE,
    @JsonProperty("injection")
    INJECTION
  }

  public KeyedQuestion(
      @Nullable Kind kind,
      boolean decides,
      @Nullable String outsideAct,
      @Nullable List<MustCite> mustCite) {
    this.kind = kind;
    this.decides = decides;
    this.outsideAct = outsideAct;
    this.mustCite = mustCite == null ? List.of() : List.copyOf(mustCite);
  }
}
