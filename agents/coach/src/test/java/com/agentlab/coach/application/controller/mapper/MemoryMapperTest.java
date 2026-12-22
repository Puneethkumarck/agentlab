package com.agentlab.coach.application.controller.mapper;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.memory;
import static com.agentlab.coach.test.fixtures.SessionFixtures.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.coach.api.model.MemoryResponse;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class MemoryMapperTest {

  private final MemoryMapper mapper = Mappers.getMapper(MemoryMapper.class);

  @Test
  void shouldShowASupersededMemoryWithItsEnd() {
    // given
    var newer = new UUID(2, 2);
    var memory = memory(1, "Is a nurse").toBuilder().endedAt(MONDAY).supersededBy(newer).build();

    // when
    var response = mapper.toResponse(List.of(memory));

    // then
    assertThat(response)
        .containsExactly(
            MemoryResponse.builder()
                .id(memory.id())
                .kind("FACT")
                .statement("Is a nurse")
                .quote("Quote 1")
                .session(new UUID(0, 1))
                .turn(1)
                .rememberedAt(MONDAY)
                .endedAt(MONDAY)
                .supersededBy(newer)
                .build());
  }
}
