package com.agentlab.regulation.infrastructure.engine;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.answer.Followed;

import org.junit.jupiter.api.Test;

class GraphToolsTest {

  @Test
  void shouldSayHowManyWereLeftOutAndHowToNarrowTheList() {
    // given
    var followed = Followed.NOTHING.toBuilder().leftOut(12).build();

    // when
    var note = GraphTools.note(followed, "lantern:3", "into");

    // then
    assertThat(note)
        .isEqualTo(
            "12 more were left out. Follow from a smaller provision, such as one paragraph or"
                + " point, to narrow the list.");
  }
}
