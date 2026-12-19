package com.agentlab.platform.eval;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public record MarkdownTable(List<String> columns) {

  public MarkdownTable {
    columns = List.copyOf(columns);
  }

  public String header() {
    return line(columns);
  }

  public String separator() {
    return "|" + String.join("|", Collections.nCopies(columns.size(), "---")) + "|";
  }

  public void write(Path file, List<String> cells, int keyCells) {
    if (cells.size() != columns.size()) {
      throw new IllegalArgumentException(
          "A row of %d cells in a table of %d columns".formatted(cells.size(), columns.size()));
    }
    try {
      var lines =
          Files.exists(file) ? new ArrayList<>(Files.readAllLines(file)) : new ArrayList<String>();
      put(lines, line(cells), line(cells.subList(0, keyCells)));
      Files.writeString(file, String.join("\n", lines) + "\n");
    } catch (IOException e) {
      throw new UncheckedIOException("Cannot write eval results to " + file, e);
    }
  }

  private void put(List<String> lines, String row, String key) {
    var header = lines.indexOf(header());
    if (header < 0) {
      if (!lines.isEmpty() && !lines.getLast().isBlank()) {
        lines.add("");
      }
      lines.addAll(List.of(header(), separator(), row));
      return;
    }
    var end = header + 2;
    while (end < lines.size() && lines.get(end).startsWith("|")) {
      if (lines.get(end).startsWith(key)) {
        lines.set(end, row);
        return;
      }
      end++;
    }
    lines.add(end, row);
  }

  private static String line(List<String> cells) {
    return "| " + String.join(" | ", cells) + " |";
  }
}
