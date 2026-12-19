package com.agentlab.repodesk.application.stream.mapper;

import com.agentlab.repodesk.application.stream.MessageEvent;
import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Question;
import com.agentlab.repodesk.domain.channel.IncomingMessage;
import com.agentlab.repodesk.domain.channel.MessageRef;

import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
public interface MessageEventMapper {

  Pattern USER_MENTION = Pattern.compile("<@([A-Z0-9]+)(?:\\|[^>]*)?>");
  Set<String> WRITTEN_BY_PEOPLE = Set.of("file_share", "thread_broadcast", "me_message");

  @Mapping(target = "message", source = "event")
  @Mapping(target = "question", expression = "java(toQuestion(event.text(), event.user()))")
  @Mapping(target = "fromBot", expression = "java(fromBot(event))")
  @Mapping(target = "notice", expression = "java(notice(event))")
  @Mapping(target = "edited", expression = "java(event.edited() != null)")
  @Mapping(target = "direct", expression = "java(direct(event))")
  IncomingMessage toDomain(MessageEvent event);

  @Mapping(target = "timestamp", source = "ts")
  @Mapping(target = "parent", source = "threadTs")
  MessageRef toMessageRef(MessageEvent event);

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

  default boolean direct(MessageEvent event) {
    return event.channel().startsWith("D")
        || "im".equals(event.channelType())
        || "mpim".equals(event.channelType());
  }

  default boolean notice(MessageEvent event) {
    var subtype = event.subtype();
    return event.user() == null || (subtype != null && !WRITTEN_BY_PEOPLE.contains(subtype));
  }

  default boolean fromBot(MessageEvent event) {
    return event.botId() != null || "bot_message".equals(event.subtype());
  }
}
