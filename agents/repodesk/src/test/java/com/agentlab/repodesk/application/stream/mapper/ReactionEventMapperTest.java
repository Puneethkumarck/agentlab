package com.agentlab.repodesk.application.stream.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.application.stream.ReactionEvent;
import com.agentlab.repodesk.domain.channel.Reaction;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ReactionEventMapperTest {

  private final ReactionEventMapper mapper = Mappers.getMapper(ReactionEventMapper.class);

  @Test
  void shouldMapAReactionToAMessage() {
    // given
    var event = new ReactionEvent("U1", "eyes", new ReactionEvent.Item("message", "C1", "1.2"));

    // when
    var reaction = mapper.toDomain(event);

    // then
    assertThat(reaction).contains(new Reaction("C1", "1.2", "U1", "eyes"));
  }

  @Test
  void shouldDropAReactionToAFile() {
    // given
    var event = new ReactionEvent("U1", "eyes", new ReactionEvent.Item("file", null, null));

    // when
    var reaction = mapper.toDomain(event);

    // then
    assertThat(reaction).isEmpty();
  }
}
