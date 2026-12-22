package com.agentlab.newsdesk.infrastructure.engine.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.StoryText;
import com.agentlab.newsdesk.domain.digest.Topic;
import com.agentlab.newsdesk.infrastructure.engine.StoryReply;

import java.util.List;

import org.junit.jupiter.api.Test;

class RouteReplyMapperTest {

  private final RouteReplyMapper mapper = new RouteReplyMapperImpl();

  @Test
  void shouldGiveTheReplyTheNumberOfItsStory() {
    // given
    var topics = List.of(Topic.STABLECOIN, Topic.ONCHAIN_PAYMENTS);

    // when
    var text = mapper.toDomain(4, new StoryReply(topics, "A bank moved."));

    // then
    assertThat(text).isEqualTo(new StoryText(4, topics, "A bank moved."));
  }
}
