package com.agentlab.repodesk.application.stream.mapper;

import com.agentlab.repodesk.application.stream.ReactionEvent;
import com.agentlab.repodesk.domain.channel.Reaction;

import java.util.Optional;

import org.mapstruct.Mapper;

@Mapper
public interface ReactionEventMapper {

  default Optional<Reaction> toDomain(ReactionEvent event) {
    var channel = event.item().channel();
    var message = event.item().ts();
    return "message".equals(event.item().type()) && channel != null && message != null
        ? Optional.of(new Reaction(channel, message, event.user(), event.reaction()))
        : Optional.empty();
  }
}
