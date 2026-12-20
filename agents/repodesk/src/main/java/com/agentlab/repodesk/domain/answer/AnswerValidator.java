package com.agentlab.repodesk.domain.answer;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
public class AnswerValidator {

  static final int MAX_WORDS = 180;
  static final int MAX_MISSING_PART_CHARS = 200;

  private static final int SHOWN_WORDS = 8;

  private static final Pattern LINK =
      Pattern.compile(
          "(?:\\b[a-z][a-z0-9+.-]*://|\\bwww\\.|\\bmailto:)[^\\s<>|\"'`)\\]}]+",
          Pattern.CASE_INSENSITIVE);
  private static final Pattern TRAILING_PUNCTUATION = Pattern.compile("[.,;:!?]+$");
  private static final Pattern NOTIFIES =
      Pattern.compile(
          "(?<![\\w.])@(?:channel|here|everyone)\\b(?!\\.\\w)"
              + "|<!(?:channel|here|everyone|subteam)\\b|<@[UW][A-Z0-9]*[|>]");

  public List<String> problems(FinalAnswer answer, List<Source> read) {
    var problems = new ArrayList<String>();
    var missingPart = answer.missingPart();
    if (missingPart == null) {
      checkAnswer(answer, read, problems);
      checkText(answer.plain() + "\n" + answer.details(), read, problems);
    } else {
      checkNotFound(answer, missingPart, problems);
      checkText(missingPart, read, problems);
    }
    return List.copyOf(problems);
  }

  private static void checkAnswer(FinalAnswer answer, List<Source> read, List<String> problems) {
    if (answer.kind() == null) {
      problems.add("The kind is missing or unknown; give status, problem, code or explanation");
    }
    if (answer.plain().isBlank()) {
      problems.add("The plain part is empty");
    }
    if (answer.details().isBlank()) {
      problems.add("The details are empty");
    }
    if (answer.sources().isEmpty()) {
      problems.add("The answer names no source");
    }
    if (answer.sources().stream().anyMatch(Objects::isNull)) {
      problems.add("A source number is empty");
    }
    answer.sources().stream()
        .filter(Objects::nonNull)
        .filter(number -> number < 1 || number > read.size())
        .distinct()
        .forEach(number -> problems.add("Source " + number + " was not read in this run"));
    var words = words(answer.plain()) + words(answer.details());
    if (words > MAX_WORDS) {
      problems.add(
          "The answer has %d words; at most %d are allowed, and about 120 is right"
              .formatted(words, MAX_WORDS));
    }
    Stream.of(answer.plain(), answer.details())
        .flatMap(part -> Sentences.of(part).stream())
        .filter(sentence -> Sentences.words(sentence) > Sentences.MAX_WORDS)
        .map(AnswerValidator::tooLong)
        .forEach(problems::add);
  }

  private static String tooLong(String sentence) {
    return "A sentence has %d words; at most %d are allowed. Split it, or make a list of it: \"%s ...\""
        .formatted(
            Sentences.words(sentence),
            Sentences.MAX_WORDS,
            Stream.of(sentence.split("\\s+")).limit(SHOWN_WORDS).collect(Collectors.joining(" ")));
  }

  private static void checkNotFound(FinalAnswer answer, String missingPart, List<String> problems) {
    if (!answer.plain().isBlank() || !answer.details().isBlank() || !answer.sources().isEmpty()) {
      problems.add("A not-found answer holds only the missing part");
    }
    if (missingPart.length() > MAX_MISSING_PART_CHARS) {
      problems.add(
          "The missing part is longer than %d characters; name it in a few words"
              .formatted(MAX_MISSING_PART_CHARS));
    }
  }

  private static void checkText(String text, List<Source> read, List<String> problems) {
    LINK.matcher(text)
        .results()
        .map(match -> TRAILING_PUNCTUATION.matcher(match.group()).replaceAll(""))
        .filter(link -> read.stream().noneMatch(source -> source.url().equals(link)))
        .distinct()
        .forEach(
            link -> problems.add("The text holds a link to something that was not read: " + link));
    if (NOTIFIES.matcher(text).find()) {
      problems.add("The text notifies people; leave out @channel, @here and mentions");
    }
  }

  private static long words(String text) {
    return text.isBlank() ? 0 : text.strip().split("\\s+").length;
  }
}
