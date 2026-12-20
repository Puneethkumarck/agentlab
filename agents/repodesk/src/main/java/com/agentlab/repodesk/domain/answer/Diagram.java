package com.agentlab.repodesk.domain.answer;

import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public record Diagram(List<String> boxes, List<Arrow> arrows) {

  private static final Pattern SPACES = Pattern.compile("\\s+", Pattern.UNICODE_CHARACTER_CLASS);
  private static final Pattern NOT_DRAWN = Pattern.compile("[`\\p{Cc}\\p{Cf}\\p{Co}\\p{Cn}]");

  public record Arrow(String from, String to, String label) {

    public static Arrow of(@Nullable String from, @Nullable String to, @Nullable String label) {
      return new Arrow(tidy(from), tidy(to), tidy(label));
    }

    private String asText() {
      return from + " to " + to + (label.isEmpty() ? "" : ": " + label);
    }
  }

  public Diagram {
    boxes = List.copyOf(boxes);
    arrows = List.copyOf(arrows);
  }

  public static Diagram of(List<? extends @Nullable String> boxes, List<Arrow> arrows) {
    return new Diagram(boxes.stream().map(Diagram::tidy).toList(), arrows);
  }

  public List<String> words() {
    return Stream.concat(
            boxes.stream(),
            arrows.stream().flatMap(arrow -> Stream.of(arrow.from, arrow.to, arrow.label)))
        .toList();
  }

  public String asText() {
    return arrows.stream().map(Arrow::asText).collect(Collectors.joining("; "));
  }

  private static String tidy(@Nullable String text) {
    var spaced = SPACES.matcher(Objects.requireNonNullElse(text, "")).replaceAll(" ");
    return NOT_DRAWN.matcher(spaced).replaceAll("").strip();
  }
}
