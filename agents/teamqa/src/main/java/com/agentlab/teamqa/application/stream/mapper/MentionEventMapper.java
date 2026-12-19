package com.agentlab.teamqa.application.stream.mapper;

import com.agentlab.teamqa.application.stream.MentionEvent;
import com.agentlab.teamqa.domain.channel.Mention;
import com.agentlab.teamqa.domain.channel.MessageRef;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface MentionEventMapper {

  @Mapping(target = "message", source = "event")
  @Mapping(target = "fromBot", expression = "java(fromBot(event))")
  @Mapping(target = "edited", expression = "java(event.edited() != null)")
  @Mapping(target = "direct", expression = "java(event.channel().startsWith(\"D\"))")
  Mention toDomain(MentionEvent event);

  @Mapping(target = "timestamp", source = "ts")
  @Mapping(target = "parent", source = "threadTs")
  MessageRef toMessageRef(MentionEvent event);

  default boolean fromBot(MentionEvent event) {
    return event.botId() != null || "bot_message".equals(event.subtype());
  }
}
