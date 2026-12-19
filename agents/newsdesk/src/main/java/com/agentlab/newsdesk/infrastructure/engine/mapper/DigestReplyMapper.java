package com.agentlab.newsdesk.infrastructure.engine.mapper;

import com.agentlab.newsdesk.domain.digest.DraftDigest;
import com.agentlab.newsdesk.infrastructure.engine.DigestReply;

import org.mapstruct.Mapper;

@Mapper
public interface DigestReplyMapper {

  DraftDigest toDomain(DigestReply reply);
}
