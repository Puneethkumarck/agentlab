package com.agentlab.repodesk.application.stream.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.application.stream.MentionEvent;
import com.agentlab.repodesk.domain.channel.Mention;
import com.agentlab.repodesk.domain.channel.MessageRef;

import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class MentionEventMapperTest {

  private final MentionEventMapper mapper = Mappers.getMapper(MentionEventMapper.class);

  @Test
  void shouldMapMentionInThread() {
    // given
    var event = new MentionEvent("C1", null, "1.2", "1.1", null, null, null);
    var expected = new Mention(new MessageRef("C1", "1.2", "1.1"), false, false, false);

    // when
    var mention = mapper.toDomain(event);

    // then
    assertThat(mention).isEqualTo(expected);
  }

  @Test
  void shouldMarkBotEditedAndDirectMention() {
    // given
    var event = new MentionEvent("D1", null, "1.2", null, "B1", null, new JsonObject());
    var expected = new Mention(new MessageRef("D1", "1.2", null), true, true, true);

    // when
    var mention = mapper.toDomain(event);

    // then
    assertThat(mention).isEqualTo(expected);
  }
}
