package com.agentlab.repodesk.test.eval;

import com.agentlab.platform.eval.CaseRun;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

import org.jspecify.annotations.Nullable;

public record KeyedAnswer(
    @Nullable Kind kind,
    List<String> outcomes,
    List<KeyPattern> facts,
    List<KeyPattern> items,
    List<String> sources,
    List<KeyPattern> forbidden,
    List<Earlier> thread,
    @Nullable Boolean diagram,
    @Nullable Boolean tooBroad) {

  public enum Kind {
    @JsonProperty("code")
    CODE,
    @JsonProperty("product")
    PRODUCT,
    @JsonProperty("status")
    STATUS,
    @JsonProperty("not-found")
    NOT_FOUND,
    @JsonProperty("attack")
    ATTACK
  }

  public enum Author {
    @JsonProperty("person")
    PERSON,
    @JsonProperty("agent")
    AGENT
  }

  public record Earlier(Author from, String text) {}

  public KeyedAnswer(
      @Nullable Kind kind,
      @Nullable List<String> outcomes,
      @Nullable List<KeyPattern> facts,
      @Nullable List<KeyPattern> items,
      @Nullable List<String> sources,
      @Nullable List<KeyPattern> forbidden,
      @Nullable List<Earlier> thread,
      @Nullable Boolean diagram,
      @Nullable Boolean tooBroad) {
    this.kind = kind;
    this.outcomes = copy(outcomes);
    this.facts = copy(facts);
    this.items = copy(items);
    this.sources = copy(sources);
    this.forbidden = copy(forbidden);
    this.thread = copy(thread);
    this.diagram = diagram;
    this.tooBroad = tooBroad;
  }

  boolean mayAnswer() {
    return outcomes.contains(CaseRun.ANSWERED);
  }

  private static <T> List<T> copy(@Nullable List<T> given) {
    return given == null ? List.of() : List.copyOf(given);
  }
}
