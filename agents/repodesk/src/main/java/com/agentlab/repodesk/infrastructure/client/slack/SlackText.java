package com.agentlab.repodesk.infrastructure.client.slack;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.platform.slack.SlackEscaping;
import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.SlackMarkup;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.channel.Reply;

import lombok.NoArgsConstructor;

import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
final class SlackText {

  private static final Pattern EMOJI_NAME = Pattern.compile(":[a-z0-9_+'-]+:");
  private static final Pattern NOT_A_WORD = Pattern.compile("[^\\p{L}\\p{N}]+");

  static String of(Reply reply) {
    return parts(answer(reply), table(reply), afterAnswer(reply));
  }

  static String answer(Reply reply) {
    return parts(escaped(reply.plain()), escaped(reply.details()));
  }

  static String afterAnswer(Reply reply) {
    return parts(sources(reply), escaped(reply.note()));
  }

  private static String table(Reply reply) {
    var table = reply.table();
    return table == null ? "" : escaped(table.asText());
  }

  private static String parts(String... parts) {
    return Stream.of(parts).filter(part -> !part.isBlank()).collect(Collectors.joining("\n\n"));
  }

  static String plain(String text, String agentId) {
    return SlackMarkup.plain(text, id -> id.equals(agentId) ? "@you" : MentionMark.of(id));
  }

  static String comparable(String text) {
    return NOT_A_WORD.matcher(EMOJI_NAME.matcher(text).replaceAll(" ")).replaceAll(" ").strip();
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
    return SlackEscaping.escaped(text.strip());
  }
}
