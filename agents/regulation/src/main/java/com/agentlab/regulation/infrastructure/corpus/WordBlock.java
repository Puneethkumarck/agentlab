package com.agentlab.regulation.infrastructure.corpus;

import static java.util.stream.Collectors.joining;

import java.util.List;
import java.util.stream.IntStream;

sealed interface WordBlock {

  record Paragraph(String style, String text) implements WordBlock {}

  record Table(List<List<String>> rows) implements WordBlock {

    public Table {
      rows = rows.stream().map(List::copyOf).toList();
    }

    List<String> lines() {
      var width = rows.stream().mapToInt(Table::filledCells).max().orElse(0);
      return rows.stream()
          .filter(row -> filledCells(row) > 0)
          .map(row ->
              row.stream()
                  .limit(width)
                  .map(cell -> cell.isEmpty() ? " |" : " " + cell + " |")
                  .collect(joining("", "|", "")))
          .toList();
    }

    private static int filledCells(List<String> row) {
      return IntStream.rangeClosed(1, row.size())
          .filter(cell -> !row.get(cell - 1).isEmpty())
          .max()
          .orElse(0);
    }
  }
}
