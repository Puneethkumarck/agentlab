package com.agentlab.regulation.infrastructure.corpus;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.infrastructure.corpus.UsProvision.Link;

import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jsoup.nodes.Element;
import org.jsoup.nodes.Node;
import org.jsoup.nodes.TextNode;

@NoArgsConstructor(access = PRIVATE)
final class UslmText {

  static final Map<String, ProvisionKind> LEVELS =
      Map.of(
          "section", ProvisionKind.SECTION,
          "subsection", ProvisionKind.SUBSECTION,
          "paragraph", ProvisionKind.PARAGRAPH,
          "subparagraph", ProvisionKind.SUBPARAGRAPH,
          "clause", ProvisionKind.CLAUSE,
          "subclause", ProvisionKind.SUBCLAUSE,
          "item", ProvisionKind.ITEM);

  private static final Set<String> NOT_ENACTED = Set.of("sidenote", "page");
  private static final String SOFT_HYPHEN = "\u00ad";
  private static final char LINK_OPENS = '\ue000';
  private static final char LINK_CLOSES = '\ue001';

  static List<String> markedLines(List<Element> parts) {
    var text = new StringBuilder();
    parts.forEach(part -> append(part, text));
    return text.toString().lines().map(line -> line.replaceAll(" +", " ").strip()).toList();
  }

  static String of(Element element) {
    return String.join("\n", markedLines(List.of(element)).stream().map(UslmText::plain).toList());
  }

  static String plain(String marked) {
    return marked.replace(String.valueOf(LINK_OPENS), "").replace(String.valueOf(LINK_CLOSES), "");
  }

  static List<Link> linksIn(String marked) {
    var links = new ArrayList<Link>();
    var marks = 0;
    var start = 0;
    for (var index = 0; index < marked.length(); index++) {
      if (marked.charAt(index) == LINK_OPENS) {
        start = index - marks;
        marks++;
      } else if (marked.charAt(index) == LINK_CLOSES) {
        links.add(new Link(start, index - marks));
        marks++;
      }
    }
    return List.copyOf(links);
  }

  private static void append(Node node, StringBuilder text) {
    if (node instanceof TextNode words) {
      text.append(words.getWholeText().replace(SOFT_HYPHEN, "").replaceAll("\\s+", " "));
    } else if (node instanceof Element element && !NOT_ENACTED.contains(element.tagName())) {
      if (LEVELS.containsKey(element.tagName())) {
        text.append('\n');
      }
      var isLink = "ref".equals(element.tagName());
      if (isLink) {
        text.append(LINK_OPENS);
      }
      element.childNodes().forEach(child -> append(child, text));
      if (isLink) {
        text.append(LINK_CLOSES);
      }
    }
  }
}
