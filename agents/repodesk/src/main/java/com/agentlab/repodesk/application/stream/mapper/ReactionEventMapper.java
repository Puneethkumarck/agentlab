package com.agentlab.repodesk.application.stream.mapper;

import com.agentlab.repodesk.application.stream.ReactionEvent;
import com.agentlab.repodesk.domain.channel.Reaction;

import java.util.Optional;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface ReactionEventMapper {

  default Optional<Reaction> toDomain(ReactionEvent event) {
    return "message".equals(event.item().type())
        ? Optional.of(toReaction(event))
        : Optional.empty();
  }

  @Mapping(target = "channel", source = "item.channel")
  @Mapping(target = "message", source = "item.ts")
  @Mapping(target = "emoji", source = "reaction")
  Reaction toReaction(ReactionEvent event);
}
