package com.agentlab.coach.domain.memory;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.memories;
import static com.agentlab.coach.test.fixtures.MemoryFixtures.memory;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.domain.memory.CurrentMemories.Labelled;

import java.util.List;

import org.junit.jupiter.api.Test;

class CurrentMemoriesTest {

  @Test
  void shouldShowTheNewestThirty() {
    // when
    var shown = memories(31).shown();

    // then
    assertThat(shown)
        .hasSize(30)
        .startsWith(new Labelled("m1", memory(2, "Statement 2")))
        .endsWith(new Labelled("m30", memory(31, "Statement 31")));
  }

  @Test
  void shouldLeaveOutWhatEnded() {
    // given
    var ended = memory(1, "Studies in the evenings").toBuilder().endedAt(MONDAY).build();
    var current = memory(2, "Studies in the mornings");

    // when
    var shown = new CurrentMemories(List.of(ended, current)).shown();

    // then
    assertThat(shown).containsExactly(new Labelled("m1", current));
  }
}
