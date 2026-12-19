package com.agentlab.platform.stage;

import com.fasterxml.jackson.annotation.JsonPropertyOrder;

import java.util.List;

import org.jspecify.annotations.Nullable;

@JsonPropertyOrder({"ships", "free", "note"})
public record Berths(List<Ship> ships, int free, @Nullable String note) {

  public enum Cargo {
    GRAIN,
    TIMBER
  }

  @JsonPropertyOrder({"name", "cargo"})
  public record Ship(String name, Cargo cargo) {}
}
