package com.agentlab.regulation.domain.answer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class LookupSizesTest {

  @ParameterizedTest
  @CsvSource({"0,8,1", "4000,0,200", "4000,8,0", "100,8,101"})
  void shouldRefuseSizesThatMakeNoSense(int resultMaxChars, int results, int shortenedChars) {
    // when
    var thrown = catchThrowable(() -> new LookupSizes(resultMaxChars, results, shortenedChars));

    // then
    assertThat(thrown).isInstanceOf(IllegalArgumentException.class);
  }
}
