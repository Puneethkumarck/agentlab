package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MentionTest {

  @ParameterizedTest
  @CsvSource({
    "false, false, false, true",
    "true, false, false, false",
    "false, true, false, false",
    "false, false, true, false"
  })
  void shouldBeForTheAgentOnlyWhenNewFromAPersonInAChannel(
      boolean fromBot, boolean edited, boolean direct, boolean expected) {
    // given
    var mention = new Mention(new MessageRef("C1", "1.2", null), fromBot, edited, direct);

    // when
    var forTheAgent = mention.isForTheAgent();

    // then
    assertThat(forTheAgent).isEqualTo(expected);
  }
}
