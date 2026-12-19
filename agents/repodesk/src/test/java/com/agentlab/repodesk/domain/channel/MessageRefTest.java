package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MessageRefTest {

  @ParameterizedTest
  @CsvSource({"1.1, 1.1", ", 1.2"})
  void shouldUseTheParentAsThreadWhenThereIsOne(String parent, String expected) {
    // given
    var message = new MessageRef("C1", "1.2", parent);

    // when
    var thread = message.thread();

    // then
    assertThat(thread).isEqualTo(expected);
  }
}
