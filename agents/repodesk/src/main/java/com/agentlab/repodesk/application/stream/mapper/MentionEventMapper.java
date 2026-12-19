package com.agentlab.repodesk.application.stream.mapper;

import com.agentlab.repodesk.application.stream.MentionEvent;
import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.channel.Mention;
import com.agentlab.repodesk.domain.channel.MessageRef;

import java.util.Objects;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface MentionEventMapper {

  Pattern USER_MENTION = Pattern.compile("<@([A-Z0-9]+)(?:\\|[^>]*)?>");

  @Mapping(target = "message", source = "event")
  @Mapping(target = "question", expression = "java(toQuestion(event.text(), event.user()))")
  @Mapping(target = "fromBot", expression = "java(fromBot(event))")
  @Mapping(target = "edited", expression = "java(event.edited() != null)")
  @Mapping(target = "direct", expression = "java(direct(event))")
  Mention toDomain(MentionEvent event);

  @Mapping(target = "timestamp", source = "ts")
  @Mapping(target = "parent", source = "threadTs")
  MessageRef toMessageRef(MentionEvent event);

  default Question toQuestion(@Nullable String text, @Nullable String user) {
    return Question.of(
        USER_MENTION
            .matcher(Objects.requireNonNullElse(text, ""))
            .replaceAll(match -> MentionMark.of(match.group(1)))
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
            .strip(),
        user);
  }

  default boolean direct(MentionEvent event) {
    return event.channel().startsWith("D")
        || "im".equals(event.channelType())
        || "mpim".equals(event.channelType());
  }

  default boolean fromBot(MentionEvent event) {
    return event.botId() != null || "bot_message".equals(event.subtype());
  }
}
