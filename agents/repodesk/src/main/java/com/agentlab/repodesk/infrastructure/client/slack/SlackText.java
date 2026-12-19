package com.agentlab.repodesk.infrastructure.client.slack;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.channel.Reply;

import lombok.NoArgsConstructor;

import java.util.stream.Collectors;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
final class SlackText {

  static String of(Reply reply) {
    return Stream.of(
            escaped(reply.plain()), escaped(reply.details()), sources(reply), escaped(reply.note()))
        .filter(part -> !part.isBlank())
        .collect(Collectors.joining("\n\n"));
  }

  private static String sources(Reply reply) {
    return reply.sources().isEmpty()
        ? ""
        : reply.sources().stream()
            .map(SlackText::link)
            .collect(Collectors.joining("\n• ", "*Sources*\n• ", ""));
  }

  private static String link(Source source) {
    var name = source.path().isEmpty() ? "/" : source.path();
    return "<" + escaped(source.url()) + "|" + escaped(name) + ">";
  }

  private static String escaped(String text) {
    return text.strip().replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
  }
}
