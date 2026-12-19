package com.agentlab.repodesk.infrastructure.client.slack;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.repodesk.domain.answer.MentionMark;
import com.agentlab.repodesk.domain.answer.Source;
import com.agentlab.repodesk.domain.channel.Reply;

import lombok.NoArgsConstructor;

import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
final class SlackText {

  private static final Pattern EMOJI_NAME = Pattern.compile(":[a-z0-9_+'-]+:");
  private static final Pattern NOT_A_WORD = Pattern.compile("[^\\p{L}\\p{N}]+");
  private static final Pattern MARKUP = Pattern.compile("<([^<>|]+)(?:\\|([^<>]*))?>");

  static String of(Reply reply) {
    return Stream.of(
            escaped(reply.plain()), escaped(reply.details()), sources(reply), escaped(reply.note()))
        .filter(part -> !part.isBlank())
        .collect(Collectors.joining("\n\n"));
  }

  static String plain(String text, String agentId) {
    return MARKUP
        .matcher(text)
        .replaceAll(
            match -> Matcher.quoteReplacement(plain(match.group(1), match.group(2), agentId)))
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&amp;", "&")
        .strip();
  }

  static String comparable(String text) {
    return NOT_A_WORD.matcher(EMOJI_NAME.matcher(text).replaceAll(" ")).replaceAll(" ").strip();
  }

  private static String plain(String target, @Nullable String label, String agentId) {
    var rest = target.substring(1);
    return switch (target.charAt(0)) {
      case '@' -> rest.equals(agentId) ? "@you" : MentionMark.of(rest);
      case '#' -> "#" + Objects.requireNonNullElse(label, "channel");
      case '!' -> Objects.requireNonNullElse(label, "@" + rest);
      default -> label == null ? target : label + " (" + target + ")";
    };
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
