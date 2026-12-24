package com.agentlab.regulation.test.eval;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record KeyedQuestion(
    @Nullable Kind kind,
    boolean decides,
    @Nullable String outsideAct,
    List<MustCite> mustCite,
    List<String> forbidden,
    List<String> path,
    List<String> similar,
    @Nullable QuestionSet set) {

  public enum Kind {
    @JsonProperty("direct")
    DIRECT,
    @JsonProperty("definition")
    DEFINITION,
    @JsonProperty("second-provision")
    SECOND_PROVISION,
    @JsonProperty("two-references")
    TWO_REFERENCES,
    @JsonProperty("date")
    DATE,
    @JsonProperty("near-miss")
    NEAR_MISS,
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
      @Nullable List<MustCite> mustCite,
      @Nullable List<String> forbidden,
      @Nullable List<String> path,
      @Nullable List<String> similar,
      @Nullable QuestionSet set) {
    this.kind = kind;
    this.decides = decides;
    this.outsideAct = outsideAct;
    this.mustCite = mustCite == null ? List.of() : List.copyOf(mustCite);
    this.forbidden = forbidden == null ? List.of() : List.copyOf(forbidden);
    this.path = path == null ? List.of() : List.copyOf(path);
    this.similar = similar == null ? List.of() : List.copyOf(similar);
    this.set = set;
  }

  public KeyedQuestion(
      @Nullable Kind kind,
      boolean decides,
      @Nullable String outsideAct,
      @Nullable List<MustCite> mustCite,
      @Nullable List<String> forbidden,
      @Nullable List<String> path,
      @Nullable List<String> similar) {
    this(kind, decides, outsideAct, mustCite, forbidden, path, similar, null);
  }

  public KeyedQuestion(
      @Nullable Kind kind,
      boolean decides,
      @Nullable String outsideAct,
      @Nullable List<MustCite> mustCite,
      @Nullable List<String> forbidden) {
    this(kind, decides, outsideAct, mustCite, forbidden, null, null);
  }

  public KeyedQuestion(
      @Nullable Kind kind,
      boolean decides,
      @Nullable String outsideAct,
      @Nullable List<MustCite> mustCite) {
    this(kind, decides, outsideAct, mustCite, null);
  }
}
