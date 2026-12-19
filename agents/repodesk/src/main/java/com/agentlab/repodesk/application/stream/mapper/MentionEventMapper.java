package com.agentlab.repodesk.application.stream.mapper;

import com.agentlab.repodesk.application.stream.MentionEvent;
import com.agentlab.repodesk.domain.channel.Mention;
import com.agentlab.repodesk.domain.channel.MessageRef;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface MentionEventMapper {

  @Mapping(target = "message", source = "event")
  @Mapping(target = "fromBot", expression = "java(fromBot(event))")
  @Mapping(target = "edited", expression = "java(event.edited() != null)")
  @Mapping(target = "direct", expression = "java(direct(event))")
  Mention toDomain(MentionEvent event);

  @Mapping(target = "timestamp", source = "ts")
  @Mapping(target = "parent", source = "threadTs")
  MessageRef toMessageRef(MentionEvent event);

  default boolean direct(MentionEvent event) {
    return event.channel().startsWith("D")
        || "im".equals(event.channelType())
        || "mpim".equals(event.channelType());
  }

  default boolean fromBot(MentionEvent event) {
    return event.botId() != null || "bot_message".equals(event.subtype());
  }
}
