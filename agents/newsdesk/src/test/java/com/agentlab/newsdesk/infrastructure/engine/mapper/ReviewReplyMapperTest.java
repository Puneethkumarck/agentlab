package com.agentlab.newsdesk.infrastructure.engine.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.Review;
import com.agentlab.newsdesk.infrastructure.engine.ReviewReply;

import java.util.List;

import org.junit.jupiter.api.Test;

class ReviewReplyMapperTest {

  private final ReviewReplyMapper mapper = new ReviewReplyMapperImpl();

  @Test
  void shouldKeepTheScoreAndTheChangesInOrder() {
    // when
    var review = mapper.toDomain(new ReviewReply(List.of("Drop story 2.", "Shorten story 1."), 4));

    // then
    assertThat(review).isEqualTo(new Review(4, List.of("Drop story 2.", "Shorten story 1.")));
  }
}
