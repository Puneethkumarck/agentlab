package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;

@RequiredArgsConstructor
class UsActParser {

  private static final String QUOTED = "“[^”]+”";
  private static final Pattern DEFINITION =
      Pattern.compile(
          "[Tt]he terms? (?<terms>%1$s(?:(?:,? (?:and|or) |, )%1$s)*)(?:—| (?:means?|includes?|ha(?:s|ve) the meaning)\\b)"
              .formatted(QUOTED));
  private static final Set<String> TEXT = Set.of("heading", "chapeau", "content");
  private static final String IDENTIFIER = "identifier";
  private static final String ROLE = "role";
  private static final String INSTRUCTION = "instruction";
  private static final String DEFINITIONS = "definitions";

  private final String act;
  private final Map<ProvisionAddress, Element> levels = new HashMap<>();

  List<UsProvision> parse(String xml) {
    var document = Jsoup.parse(xml, "", Parser.xmlParser());
    var sections = document.select("main > section");
    if (sections.isEmpty()) {
      throw ActMalformedException.noArticle(act);
    }
    if (document.select("main section").stream().anyMatch(UsActParser::isInADivision)) {
      throw ActMalformedException.notReadWhole(act, "a section stands inside a title or chapter");
    }
    return ProvisionDraft.allProvisions(sections.stream().map(this::section).toList()).stream()
        .map(this::withoutMarks)
        .toList();
  }

  private ProvisionDraft section(Element section) {
    var identifier = section.attr(IDENTIFIER);
    var number = section.selectFirst("> num");
    var heading = section.selectFirst("> heading");
    if (number == null || number.attr("value").isBlank() || heading == null) {
      throw ActMalformedException.articleWithoutNumberOrTitle(act, identifier);
    }
    var address = ProvisionAddress.ofArticle(act, number.attr("value"));
    refuseOtherIdentifier(address, "s" + number.attr("value"), identifier);
    number.remove();
    heading.remove();
    var whole = ActText.withoutSpaces(UslmText.of(section));
    var title = UslmText.of(heading).replaceAll("\\.$", "");
    var draft = new ProvisionDraft(address, ProvisionKind.SECTION, title);
    levels.put(address, section);
    read(section, address, draft);
    if (!ActText.withoutSpaces(UslmText.plain(draft.text())).equals(whole)) {
      throw ActMalformedException.notReadWhole(address.toString(), "text would be lost");
    }
    return draft;
  }

  private void read(Element level, ProvisionAddress address, ProvisionDraft draft) {
    var words = new ArrayList<Element>();
    for (var part : level.children()) {
      if (UslmText.LEVELS.containsKey(part.tagName())) {
        draft.lines(UslmText.markedLines(words));
        words.clear();
        addLevel(part, address, draft);
      } else if (TEXT.contains(part.tagName())) {
        words.add(part);
      }
    }
    draft.lines(UslmText.markedLines(words));
  }

  private void addLevel(Element level, ProvisionAddress parent, ProvisionDraft draft) {
    var number = level.selectFirst("> num");
    if (number == null || number.attr("value").isBlank()) {
      throw ActMalformedException.notReadWhole(parent.toString(), "a level has no number");
    }
    var label = number.attr("value");
    var address = parent.child(label);
    refuseOtherIdentifier(address, label, level.attr(IDENTIFIER));
    levels.putIfAbsent(address, level);
    var kind = UslmText.LEVELS.get(level.tagName());
    read(level, address, draft.child(label, UslmText.of(number), kind));
  }

  private void refuseOtherIdentifier(ProvisionAddress address, String last, String identifier) {
    var agrees =
        address
            .parent()
            .map(levels::get)
            .map(parent -> identifier.equals(parent.attr(IDENTIFIER) + "/" + last))
            .orElseGet(() -> identifier.endsWith("/" + last));
    if (!agrees) {
      throw ActMalformedException.notReadWhole(
          address.toString(), "its number differs from the file's identifier " + identifier);
    }
  }

  private UsProvision withoutMarks(Provision marked) {
    var level = levels.get(marked.address());
    return new UsProvision(
        marked.toBuilder()
            .text(UslmText.plain(marked.text()))
            .ownText(UslmText.plain(marked.ownText()))
            .opening(UslmText.plain(marked.opening()))
            .build(),
        UslmText.linksIn(marked.ownText()),
        termsDefinedIn(level, UslmText.plain(marked.ownText())),
        INSTRUCTION.equals(roleOf(level)));
  }

  private static boolean isInADivision(Element section) {
    return section.closest("quotedContent") == null && !section.parent().nameIs("main");
  }

  private static List<String> termsDefinedIn(Element level, String ownText) {
    var definition = DEFINITION.matcher(ownText);
    if (!definition.find()) {
      return List.of();
    }
    var defined = definition.group("terms");
    return level.select("term").stream()
        .filter(term -> level.equals(levelAround(term)) && DEFINITIONS.equals(roleOf(term)))
        .map(UslmText::of)
        .filter(term -> defined.contains("“%s”".formatted(term)))
        .toList();
  }

  private static Element levelAround(Element element) {
    return element.parents().stream()
        .filter(above -> UslmText.LEVELS.containsKey(above.tagName()))
        .findFirst()
        .orElseThrow();
  }

  private static String roleOf(Element element) {
    var around = element.closest("[" + ROLE + "]");
    return around == null ? "" : around.attr(ROLE);
  }
}
