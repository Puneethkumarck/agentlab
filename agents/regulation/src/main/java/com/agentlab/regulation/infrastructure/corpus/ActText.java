package com.agentlab.regulation.infrastructure.corpus;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import org.jsoup.nodes.Element;

@NoArgsConstructor(access = PRIVATE)
final class ActText {

  static final String LIST_ITEMS = ".grid-container";
  private static final String CORRECTION_MARK = "►[A-Z]\\d*|◄";

  static String of(Element element) {
    return element
        .text()
        .replace('\u00a0', ' ')
        .replaceAll(CORRECTION_MARK, "")
        .replaceAll("\\s*\\(\\s*\\)", "")
        .replaceAll("\\s+", " ")
        .replaceAll(" ([,;.)])", "$1")
        .strip();
  }

  static boolean isListItem(Element block) {
    return block.is(LIST_ITEMS);
  }

  static boolean holdsBlocks(Element element) {
    return element.children().stream().anyMatch(child -> child.nameIs("p") || child.nameIs("div"));
  }

  static String withoutSpaces(String text) {
    return text.replaceAll("\\s", "");
  }

  static String labelOf(Element listItem) {
    return of(listItem.child(0));
  }

  static List<String> linesOf(Element block) {
    if (isListItem(block)) {
      var lines = new ArrayList<>(linesOf(block.child(1)));
      lines.set(0, labelOf(block) + " " + lines.getFirst());
      return List.copyOf(lines);
    }
    return holdsBlocks(block)
        ? block.children().stream().flatMap(child -> linesOf(child).stream()).toList()
        : List.of(of(block));
  }
}
