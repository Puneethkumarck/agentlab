package com.agentlab.regulation.infrastructure.corpus;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

import org.jsoup.nodes.Element;

@NoArgsConstructor(access = PRIVATE)
final class ActText {

  private static final String LIST_ITEM = "grid-container";
  private static final String VERSION_MARKER = "modref";

  static String of(Element element) {
    return element
        .text()
        .replace('\u00a0', ' ')
        .replaceAll("\\s*\\(\\s*\\)", "")
        .replaceAll("\\s+", " ")
        .replaceAll(" ([,;.)])", "$1")
        .strip();
  }

  static boolean isListItem(Element block) {
    return block.hasClass(LIST_ITEM);
  }

  static boolean isVersionMarker(Element block) {
    return block.hasClass(VERSION_MARKER);
  }

  static boolean holdsBlocks(Element element) {
    return element.children().stream().anyMatch(child -> child.nameIs("p") || child.nameIs("div"));
  }

  static String labelOf(Element listItem) {
    return of(listItem.child(0));
  }

  static List<String> linesOf(Element block) {
    if (isVersionMarker(block)) {
      return List.of();
    }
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
