package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.domain.answer.Question;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IncomingMessageTest {

  private static final MessageRef REF = new MessageRef("C1", "1.2", null);

  @ParameterizedTest
  @CsvSource({
    "false, false, false, false, true",
    "true, false, false, false, false",
    "false, true, false, false, true",
    "false, false, true, false, false",
    "false, false, false, true, false"
  })
  void shouldBeForTheAgentWhenNewInAChannelAndNotFromABot(
      boolean fromBot, boolean notice, boolean edited, boolean direct, boolean expected) {
    // given
    var incoming =
        new IncomingMessage(REF, Question.of("Why?", "U1"), fromBot, notice, edited, direct);

    // when
    var forTheAgent = incoming.isForTheAgent();

    // then
    assertThat(forTheAgent).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({
    "Why?, false, false, true",
    "Why?, true, false, false",
    "Why?, false, true, false",
    "'', false, false, false"
  })
  void shouldBeScreenedOnlyWhenAPersonWroteSomethingNew(
      String text, boolean fromBot, boolean notice, boolean expected) {
    // given
    var incoming = new IncomingMessage(REF, Question.of(text, "U1"), fromBot, notice, false, false);

    // when
    var screened = incoming.isToBeScreened();

    // then
    assertThat(screened).isEqualTo(expected);
  }
}
