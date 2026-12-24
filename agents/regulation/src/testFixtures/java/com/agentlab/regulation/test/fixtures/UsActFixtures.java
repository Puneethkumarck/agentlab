package com.agentlab.regulation.test.fixtures;

import static java.nio.charset.StandardCharsets.UTF_8;
import static java.util.stream.Collectors.joining;
import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;

import lombok.NoArgsConstructor;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class UsActFixtures {

  private static final List<String> HARBOUR =
      List.of(
          "section 1",
          "section 2",
          "paragraph 2/1",
          "paragraph 2/2",
          "section 4",
          "subsection 4/a",
          "paragraph 4/a/1",
          "subparagraph 4/a/1/A",
          "clause 4/a/1/A/i",
          "subclause 4/a/1/A/i/I",
          "clause 4/a/1/A/ii",
          "clause 4/a/1/A/iii",
          "clause 4/a/1/A/iv",
          "subparagraph 4/a/1/B",
          "paragraph 4/a/2",
          "subparagraph 4/a/2/A",
          "subparagraph 4/a/2/B",
          "subsection 4/b",
          "section 5",
          "subsection 5/a");

  public static ActDetails details() {
    return ActFixtures.details("harbour").toBuilder()
        .shortName("Harbour Act")
        .format(ActFormat.US_PUBLIC_LAW)
        .build();
  }

  public static byte[] law(String... sections) {
    return """
    <?xml version="1.0" encoding="UTF-8"?>
    <pLaw xmlns="http://schemas.gpo.gov/xml/uslm"><meta><title>Harbour Act</title></meta>
    <main><longTitle>An Act on harbours</longTitle>%s</main></pLaw>
    """
        .formatted(String.join("", sections))
        .getBytes(UTF_8);
  }

  public static String section(String number, String body) {
    return """
    <section identifier="/us/pl/1/2/s%1$s"><num value="%1$s">SEC. %1$s. </num>\
    <sidenote><p>Margin note.</p></sidenote><heading>MOORING.</heading>%2$s</section>\
    """
        .formatted(number, body);
  }

  public static String level(String name, String path, String body) {
    return "<%1$s identifier=\"/us/pl/1/2/s%2$s\"><num value=\"%3$s\">(%3$s) </num>%4$s</%1$s>"
        .formatted(name, path, path.substring(path.lastIndexOf('/') + 1), body);
  }

  public static String content(String text) {
    return "<content>" + text + "</content>";
  }

  public static String chapeau(String text) {
    return "<chapeau>" + text + "</chapeau>";
  }

  public static String heading(String text) {
    return "<heading>" + text + "<inline>.—</inline></heading>";
  }

  public static byte[] harbourSaying(Map<String, String> texts) {
    return law(
        HARBOUR.stream()
            .filter(level -> level.startsWith("section"))
            .map(level -> harbourLevel(level, texts))
            .toArray(String[]::new));
  }

  public static Provision provision(
      String address, ProvisionKind kind, String text, String opening) {
    return Provision.builder()
        .address(ProvisionAddress.parse(address))
        .kind(kind)
        .articleTitle("MOORING")
        .text(text)
        .ownText(opening)
        .opening(opening)
        .build();
  }

  public static List<String> writtenReferences(Act act) {
    return act.structure().references().stream()
        .map(reference -> ReferenceFixtures.written(reference).replace("harbour:", ""))
        .toList();
  }

  private static String harbourLevel(String level, Map<String, String> texts) {
    var parts = level.split(" ");
    var path = parts[1];
    var below =
        HARBOUR.stream()
            .filter(other -> isRightBelow(path, other.split(" ")[1]))
            .map(other -> harbourLevel(other, texts))
            .collect(joining());
    var text = texts.getOrDefault(path, "Boats moor here.");
    var body = below.isEmpty() ? content(text) : chapeau(text) + below;
    return "section".equals(parts[0]) ? section(path, body) : level(parts[0], path, body);
  }

  private static boolean isRightBelow(String path, String other) {
    return other.startsWith(path + "/")
        && Arrays.stream(other.substring(path.length() + 1).split("/")).count() == 1;
  }
}
