package com.agentlab.repodesk.domain.answer;

import com.agentlab.repodesk.domain.repository.CappedText;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;

import org.jspecify.annotations.Nullable;

public record ThreadExcerpt(List<Line> lines, int leftOut, String asker, String question) {

  public static final int CHARS_AROUND_A_LINE = 100;

  private static final int SMALLEST_SHARE = 4;
  private static final String SOMEONE = "someone";

  public record Line(String writer, String text, @Nullable String cut) {}

  public static ThreadExcerpt of(
      Question question, SlackThread thread, int maxChars, ToIntFunction<Object> size) {
    var people = people(question, thread);
    var asked = asked(question, thread, people);
    var maxText = maxChars / SMALLEST_SHARE - CHARS_AROUND_A_LINE;
    var all =
        thread.messages().stream().map(message -> line(message, people, maxText, size)).toList();
    var asker = people.getOrDefault(question.askedBy(), SOMEONE);
    if (all.isEmpty()) {
      return new ThreadExcerpt(all, 0, asker, asked);
    }
    var left = maxChars - sizeOf(all.getFirst(), size);
    var start = all.size();
    while (start > 1 && left >= sizeOf(all.get(start - 1), size)) {
      start--;
      left -= sizeOf(all.get(start), size);
    }
    var lines = new ArrayList<Line>();
    lines.add(all.getFirst());
    lines.addAll(all.subList(start, all.size()));
    return new ThreadExcerpt(List.copyOf(lines), start - 1, asker, asked);
  }

  private static Map<String, String> people(Question question, SlackThread thread) {
    var people = new LinkedHashMap<String, String>();
    for (var message : thread.messages()) {
      number(message.writer().id(), people);
    }
    number(question.askedBy(), people);
    return people;
  }

  private static String asked(Question question, SlackThread thread, Map<String, String> people) {
    return MentionMark.replaced(
            question.text(), id -> id.equals(thread.agentId()) ? "" : mentioned(id, people))
        .strip();
  }

  private static String mentioned(String id, Map<String, String> people) {
    return "@" + people.getOrDefault(id, SOMEONE);
  }

  private static void number(@Nullable String id, Map<String, String> people) {
    if (id != null) {
      people.putIfAbsent(id, "person " + (people.size() + 1));
    }
  }

  private static Line line(
      ThreadMessage message, Map<String, String> people, int maxText, ToIntFunction<Object> size) {
    var text = MentionMark.replaced(message.text(), id -> mentioned(id, people));
    var capped = CappedText.fitted(text, maxText, size, CappedText::of);
    var cut =
        capped.cut()
            ? "the first %d of %d characters".formatted(capped.text().length(), text.length())
            : null;
    return new Line(name(message.writer(), people), capped.text(), cut);
  }

  private static String name(Writer writer, Map<String, String> people) {
    return switch (writer.kind()) {
      case AGENT -> "you";
      case APP -> "another app";
      case PERSON -> people.getOrDefault(writer.id(), SOMEONE);
    };
  }

  private static int sizeOf(Line line, ToIntFunction<Object> size) {
    return size.applyAsInt(line.text()) + CHARS_AROUND_A_LINE;
  }
}
