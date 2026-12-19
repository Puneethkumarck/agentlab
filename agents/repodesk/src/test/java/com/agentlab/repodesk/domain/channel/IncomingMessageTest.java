package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.Question;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IncomingMessageTest {

  @ParameterizedTest
  @CsvSource({
    "false, false, false, false, true",
    "true, false, false, false, false",
    "false, true, false, false, false",
    "false, false, true, false, false",
    "false, false, false, true, false"
  })
  void shouldBeTakenUpOnlyWhenNewFromAPersonInAChannel(
      boolean fromBot, boolean notice, boolean edited, boolean direct, boolean expected) {
    // given
    var incoming =
        new IncomingMessage(
            new MessageRef("C1", "1.2", null),
            Question.of("Why?", "U1"),
            fromBot,
            notice,
            edited,
            direct);

    // when
    var takenUp = incoming.isNewFromAPersonInAChannel();

    // then
    assertThat(takenUp).isEqualTo(expected);
  }
}
