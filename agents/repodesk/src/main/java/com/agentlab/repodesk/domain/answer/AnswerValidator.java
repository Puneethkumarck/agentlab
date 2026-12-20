package com.agentlab.repodesk.domain.answer;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.stereotype.Component;

@Component
public class AnswerValidator {

  public static final int MAX_WORDS = 300;
  static final int MAX_MISSING_PART_CHARS = 200;
  static final int MIN_COLUMNS = 2;
  static final int MAX_COLUMNS = 4;
  static final int MIN_ROWS = 3;
  static final int MAX_ROWS = 10;
  static final int MAX_TABLE_WORDS = 80;
  static final int MAX_TABLE_CHARS = 1000;

  private static final double ACCEPTED = 1.2;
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
      var table = answer.table();
      if (table != null) {
        checkTable(table, problems);
      }
      var cells = table == null ? "" : String.join("\n", table.cells());
      var diagram = answer.diagram();
      if (diagram != null) {
        problems.addAll(DiagramValidator.problems(diagram));
      }
      var words = diagram == null ? "" : String.join("\n", diagram.words());
      checkText(String.join("\n", answer.plain(), answer.details(), cells, words), read, problems);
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
        .filter(sentence -> isTooLong(Sentences.words(sentence), Sentences.MAX_WORDS))
        .map(AnswerValidator::tooLong)
        .forEach(problems::add);
  }

  private static void checkTable(AnswerTable table, List<String> problems) {
    var columns = table.columns().size();
    var rows = table.rows().size();
    if (columns < MIN_COLUMNS || columns > MAX_COLUMNS) {
      problems.add(
          "The table has %d columns; give %d to %d".formatted(columns, MIN_COLUMNS, MAX_COLUMNS));
    }
    if (rows < MIN_ROWS || rows > MAX_ROWS) {
      problems.add(
          "The table has %d rows; give %d to %d, or use a list in the details"
              .formatted(rows, MIN_ROWS, MAX_ROWS));
    }
    if (table.rows().stream().anyMatch(row -> row.size() != columns)) {
      problems.add("Each row of the table needs one cell for each column");
    }
    if (Set.copyOf(table.columns()).size() < columns || table.hasUnnamedColumn()) {
      problems.add("Each column of the table needs a name of its own");
    }
    var chars = table.cells().stream().mapToInt(String::length).sum();
    if (chars > MAX_TABLE_CHARS) {
      problems.add(
          "The table has %d characters; at most %d are allowed".formatted(chars, MAX_TABLE_CHARS));
    }
    var words = words(String.join(" ", table.cells()));
    if (words > MAX_TABLE_WORDS) {
      problems.add(
          "The table has %d words; at most %d are allowed".formatted(words, MAX_TABLE_WORDS));
    }
  }

  private static String tooLong(String sentence) {
    return "A sentence has %d words; at most %d are allowed. Split it, or make a list of it: \"%s ...\""
        .formatted(
            Sentences.words(sentence),
            Sentences.MAX_WORDS,
            Stream.of(sentence.split("\\s+")).limit(SHOWN_WORDS).collect(Collectors.joining(" ")));
  }

  private static void checkNotFound(FinalAnswer answer, String missingPart, List<String> problems) {
    if (!answer.plain().isBlank()
        || !answer.details().isBlank()
        || !answer.sources().isEmpty()
        || answer.table() != null
        || answer.diagram() != null) {
      problems.add("A not-found answer holds only the missing part");
    }
    if (isTooLong(missingPart.length(), MAX_MISSING_PART_CHARS)) {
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

  private static boolean isTooLong(long length, int limit) {
    return length > limit * ACCEPTED;
  }

  private static long words(String text) {
    return text.isBlank()
        ? 0
        : text.strip().split("\\s+").length + Sentences.wordsWithoutSpaces(text);
  }
}
