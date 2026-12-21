package com.agentlab.newsdesk.infrastructure.engine.mapper;

import com.agentlab.newsdesk.domain.digest.Vote;
import com.agentlab.newsdesk.domain.digest.Vote.Answer;
import com.agentlab.newsdesk.infrastructure.engine.VoteReply;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ParallelReplyMapper {

  @Mapping(target = "answer", source = "reply.inScope")
  Vote toDomain(int item, VoteReply reply);

  default Answer toAnswer(boolean inScope) {
    return inScope ? Answer.IN_SCOPE : Answer.OUT_OF_SCOPE;
  }
}
