package com.agentlab.repodesk.application.stream.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.repodesk.application.stream.MentionEvent;
import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.channel.Mention;
import com.agentlab.repodesk.domain.channel.MessageRef;

import com.google.gson.JsonObject;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mapstruct.factory.Mappers;

class MentionEventMapperTest {

  private final MentionEventMapper mapper = Mappers.getMapper(MentionEventMapper.class);

  @Test
  void shouldMapMentionInThread() {
    // given
    var event = new MentionEvent("C1", null, "U2", "<@U1> why?", "1.2", "1.1", null, null, null);
    var expected =
        new Mention(
            new MessageRef("C1", "1.2", "1.1"),
            Question.of(MentionMark.of("U1") + " why?", "U2"),
            false,
            false,
            false);

    // when
    var mention = mapper.toDomain(event);

    // then
    assertThat(mention).isEqualTo(expected);
  }

  @Test
  void shouldMarkBotEditedAndDirectMention() {
    // given
    var event = new MentionEvent("D1", null, null, null, "1.2", null, "B1", null, new JsonObject());
    var expected =
        new Mention(new MessageRef("D1", "1.2", null), Question.of("", null), true, true, true);

    // when
    var mention = mapper.toDomain(event);

    // then
    assertThat(mention).isEqualTo(expected);
  }

  @ParameterizedTest
  @CsvSource({
    "'<@U0LAN0Z89> is a &lt; b &amp;&amp; c &gt; d?', 'is a < b && c > d?'",
    "'Where, <@U0LAN0Z89>, is it?', 'Where, , is it?'",
    "'<@U0LAN0Z89|desk>', ''",
    "'&amp;lt;b&amp;gt;', '&lt;b&gt;'"
  })
  void shouldTakeTheQuestionWithoutMentionsAndEscapes(String text, String question) {
    // when
    var mapped = mapper.toQuestion(text, "U2");

    // then
    assertThat(mapped.withoutMentions()).isEqualTo(question);
  }
}
