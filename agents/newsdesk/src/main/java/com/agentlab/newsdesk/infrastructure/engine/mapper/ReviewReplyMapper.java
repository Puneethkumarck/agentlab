package com.agentlab.newsdesk.infrastructure.engine.mapper;

import com.agentlab.newsdesk.domain.digest.Review;
import com.agentlab.newsdesk.infrastructure.engine.ReviewReply;

import org.mapstruct.Mapper;

@Mapper
public interface ReviewReplyMapper {

  Review toDomain(ReviewReply reply);
}
