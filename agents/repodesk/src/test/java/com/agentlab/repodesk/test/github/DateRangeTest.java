package com.agentlab.repodesk.test.github;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DateRangeTest {

  @ParameterizedTest
  @CsvSource({
    "2026-12-19, true",
    "2026-12-18, false",
    ">=2026-12-19, true",
    ">2026-12-19, false",
    "<=2026-12-19, true",
    "<2026-12-19, false",
    ">2026-12-18, true",
    "2026-12-17..2026-12-19, true",
    "2026-12-17..2026-12-18, false",
    "*..2026-12-19, true",
    "2026-12-20..*, false",
    "2026-12, true",
    ">=2026-12-19T18:00:00Z, false"
  })
  void shouldHoldATimeByTheDayOrMomentOfTheRange(String range, boolean expected) {
    // when
    var held = DateRange.holds(range, "2026-12-19T13:35:48Z");

    // then
    assertThat(held).isEqualTo(expected);
  }
}
