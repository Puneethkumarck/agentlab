package com.agentlab.platform.stage;

import static java.util.stream.Collectors.joining;

import java.util.List;

public record StageInput(String kind, List<Integer> numbers) {

  public StageInput {
    numbers = List.copyOf(numbers);
  }

  public static StageInput items(List<Integer> numbers) {
    return new StageInput("items", numbers);
  }

  public static StageInput stories(List<Integer> numbers) {
    return new StageInput("stories", numbers);
  }

  public static StageInput drafts(List<Integer> numbers) {
    return new StageInput("drafts", numbers);
  }

  @Override
  public String toString() {
    return kind + "=" + numbers.stream().map(String::valueOf).collect(joining(","));
  }
}
