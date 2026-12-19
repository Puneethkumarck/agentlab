package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ReactionTest {

  @ParameterizedTest
  @CsvSource({"eyes, true", "thumbsup, false", "eye, false"})
  void shouldTellTheEmojiOfAnOffer(String emoji, boolean expected) {
    // given
    var reaction = new Reaction("C1", "1.2", "U1", emoji);

    // when
    var offer = reaction.isOffer();

    // then
    assertThat(offer).isEqualTo(expected);
  }
}
