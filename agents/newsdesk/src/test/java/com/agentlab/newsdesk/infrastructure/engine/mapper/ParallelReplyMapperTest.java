package com.agentlab.newsdesk.infrastructure.engine.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.newsdesk.domain.digest.Vote;
import com.agentlab.newsdesk.domain.digest.Vote.Answer;
import com.agentlab.newsdesk.infrastructure.engine.VoteReply;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ParallelReplyMapperTest {

  private final ParallelReplyMapper mapper = new ParallelReplyMapperImpl();

  @ParameterizedTest
  @CsvSource({"true, IN_SCOPE", "false, OUT_OF_SCOPE"})
  void shouldGiveTheReplyTheNumberOfItsItem(boolean inScope, Answer answer) {
    // when
    var vote = mapper.toDomain(4, new VoteReply(inScope));

    // then
    assertThat(vote).isEqualTo(new Vote(4, answer));
  }
}
