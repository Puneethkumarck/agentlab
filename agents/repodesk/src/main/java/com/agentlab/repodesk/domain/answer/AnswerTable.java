package com.agentlab.repodesk.domain.answer;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public record AnswerTable(List<String> columns, List<List<String>> rows) {

  private static final String EMPTY_CELL = "-";

  public AnswerTable {
    columns = List.copyOf(columns);
    rows = rows.stream().map(List::copyOf).toList();
  }

  public static AnswerTable of(
      List<? extends @Nullable String> columns,
      List<? extends List<? extends @Nullable String>> rows) {
    return new AnswerTable(tidy(columns), rows.stream().map(AnswerTable::tidy).toList());
  }

  public List<String> cells() {
    return Stream.concat(columns.stream(), rows.stream().flatMap(List::stream)).toList();
  }

  public boolean hasUnnamedColumn() {
    return columns.contains(EMPTY_CELL);
  }

  public String asText() {
    return rows.stream().map(this::line).collect(Collectors.joining("\n"));
  }

  private String line(List<String> row) {
    return IntStream.range(0, Math.min(row.size(), columns.size()))
        .mapToObj(index -> columns.get(index) + ": " + row.get(index))
        .collect(Collectors.joining("; ", "- ", ""));
  }

  private static List<String> tidy(List<? extends @Nullable String> cells) {
    return cells.stream().map(AnswerTable::tidy).toList();
  }

  private static String tidy(@Nullable String cell) {
    var text = cell == null ? "" : cell.replace("`", "").replaceAll("\\s+", " ").strip();
    return text.isEmpty() ? EMPTY_CELL : text;
  }
}
