package com.agentlab.regulation.infrastructure.corpus;

import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

record InsertedNumber(List<Integer> parts) {

  static final InsertedNumber NONE = new InsertedNumber(List.of(0));

  InsertedNumber {
    parts = List.copyOf(parts);
  }

  static InsertedNumber of(String number) {
    return new InsertedNumber(Arrays.stream(number.split("-")).map(Integer::valueOf).toList());
  }

  boolean follows(InsertedNumber before) {
    return Stream.concat(
            Stream.of(before.inserted()),
            IntStream.range(0, before.parts.size()).mapToObj(before::next))
        .anyMatch(this::equals);
  }

  private InsertedNumber inserted() {
    return new InsertedNumber(Stream.concat(parts.stream(), Stream.of(2)).toList());
  }

  private InsertedNumber next(int place) {
    return new InsertedNumber(
        Stream.concat(parts.stream().limit(place), Stream.of(parts.get(place) + 1)).toList());
  }
}
