package com.agentlab.newsdesk.infrastructure.engine.mapper;

import com.agentlab.newsdesk.domain.digest.StoryText;
import com.agentlab.newsdesk.infrastructure.engine.StoryReply;

import org.mapstruct.Mapper;

@Mapper
public interface RouteReplyMapper {

  StoryText toDomain(int story, StoryReply reply);
}
