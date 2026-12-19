package com.agentlab.newsdesk.infrastructure.engine.mapper;

import com.agentlab.newsdesk.domain.digest.Grouping;
import com.agentlab.newsdesk.domain.digest.Selection;
import com.agentlab.newsdesk.domain.digest.Writing;
import com.agentlab.newsdesk.infrastructure.engine.GroupingReply;
import com.agentlab.newsdesk.infrastructure.engine.SelectionReply;
import com.agentlab.newsdesk.infrastructure.engine.WritingReply;

import org.mapstruct.Mapper;

@Mapper
public interface ChainReplyMapper {

  Selection toDomain(SelectionReply reply);

  Grouping toDomain(GroupingReply reply);

  Writing toDomain(WritingReply reply);
}
