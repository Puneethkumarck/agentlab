package com.agentlab.newsdesk.infrastructure.engine.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.Category;
import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.Selection;
import com.agentlab.newsdesk.domain.digest.StoryGroup;
import com.agentlab.newsdesk.domain.digest.StoryText;
import com.agentlab.newsdesk.domain.digest.Topic;
import com.agentlab.newsdesk.domain.digest.Writing;
import com.agentlab.newsdesk.infrastructure.engine.GroupingReply;
import com.agentlab.newsdesk.infrastructure.engine.SelectionReply;
import com.agentlab.newsdesk.infrastructure.engine.WritingReply;

import java.util.List;

import org.junit.jupiter.api.Test;

class ChainReplyMapperTest {

  private final ChainReplyMapper mapper = new ChainReplyMapperImpl();

  @Test
  void shouldMapASelection() {
    // when
    var selection = mapper.toDomain(new SelectionReply(List.of(3, 1)));

    // then
    assertThat(selection).isEqualTo(new Selection(List.of(3, 1)));
  }

  @Test
  void shouldMapAGroupingInItsOrder() {
    // given
    var reply =
        new GroupingReply(
            List.of(
                new GroupingReply.GroupReply(List.of(4, 5), Category.BUSINESS),
                new GroupingReply.GroupReply(List.of(1), Category.REGULATION)));

    // when
    var grouping = mapper.toDomain(reply);

    // then
    assertThat(grouping)
        .isEqualTo(
            new Grouping(
                List.of(
                    new StoryGroup(List.of(4, 5), Category.BUSINESS),
                    new StoryGroup(List.of(1), Category.REGULATION))));
  }

  @Test
  void shouldMapAWriting() {
    // given
    var topics = List.of(Topic.STABLECOIN, Topic.ONCHAIN_PAYMENTS);
    var reply = new WritingReply(List.of(new WritingReply.TextReply(2, topics, "A bank moved.")));

    // when
    var writing = mapper.toDomain(reply);

    // then
    assertThat(writing).isEqualTo(new Writing(List.of(new StoryText(2, topics, "A bank moved."))));
  }
}
