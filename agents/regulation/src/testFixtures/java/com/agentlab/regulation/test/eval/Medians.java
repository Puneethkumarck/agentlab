package com.agentlab.regulation.test.eval;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.stream.LongStream;

@NoArgsConstructor(access = PRIVATE)
final class Medians {

  static long of(LongStream values) {
    var sorted = values.sorted().toArray();
    var upper = sorted.length / 2;
    return sorted.length % 2 == 1 ? sorted[upper] : (sorted[upper - 1] + sorted[upper]) / 2;
  }
}
