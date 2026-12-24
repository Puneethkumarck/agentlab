package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RequiredArgsConstructor
class ProvisionDraft {

  private static final Pattern QUOTE_OPENS = Pattern.compile("‘\\(?[0-9A-Za-z]+[.)]");
  private static final Pattern QUOTE_CLOSES = Pattern.compile("’[.;,]?$");
  private static final Pattern QUOTED_TERM_AT_END =
      Pattern.compile("‘(?:[^‘’]|’(?=\\p{L}))*’[.;,]?$");

  private final ProvisionAddress address;
  private final ProvisionKind kind;
  private final String articleTitle;
  private final List<Part> parts = new ArrayList<>();
  private boolean quoting;

  ProvisionDraft child(String label, String numberInText, ProvisionKind childKind) {
    var child = new ProvisionDraft(address.child(label), childKind, articleTitle);
    parts.add(new Child(numberInText, child));
    return child;
  }

  void lines(List<String> lines) {
    lines.stream()
        .filter(line -> !line.isBlank())
        .forEach(line -> {
          quoting = (quoting || QUOTE_OPENS.matcher(line).lookingAt()) && !closesQuote(line);
          parts.add(new Line(line));
        });
  }

  boolean isQuoting(String label) {
    return quoting || label.startsWith("‘");
  }

  private static boolean closesQuote(String line) {
    return QUOTE_CLOSES.matcher(line).find()
        && !QUOTED_TERM_AT_END.matcher(line.substring(1)).find();
  }

  static List<Provision> allProvisions(List<ProvisionDraft> drafts) {
    var provisions = drafts.stream().flatMap(ProvisionDraft::provisions).toList();
    var seen = new HashSet<ProvisionAddress>();
    provisions.stream()
        .map(Provision::address)
        .filter(address -> !seen.add(address))
        .findFirst()
        .ifPresent(address -> {
          throw ActMalformedException.repeatedAddress(address.toString());
        });
    return provisions;
  }

  private Stream<Provision> provisions() {
    if (text().isBlank()) {
      throw ActMalformedException.notReadWhole(address.toString(), "it has no text");
    }
    var own =
        Provision.builder()
            .address(address)
            .kind(kind)
            .articleTitle(articleTitle)
            .text(text())
            .ownText(ownText())
            .opening(opening())
            .build();
    var below =
        parts.stream()
            .filter(Child.class::isInstance)
            .map(Child.class::cast)
            .flatMap(child -> child.draft().provisions());
    return Stream.concat(Stream.of(own), below);
  }

  String text() {
    return parts.stream().map(Part::text).collect(Collectors.joining("\n"));
  }

  private String ownText() {
    return parts.stream()
        .filter(Line.class::isInstance)
        .map(Part::text)
        .collect(Collectors.joining("\n"));
  }

  private String opening() {
    return parts.stream()
        .takeWhile(Line.class::isInstance)
        .map(Part::text)
        .collect(Collectors.joining("\n"));
  }

  private sealed interface Part {
    String text();
  }

  private record Line(String text) implements Part {}

  private record Child(String number, ProvisionDraft draft) implements Part {

    @Override
    public String text() {
      return number.isEmpty() ? draft.text() : number + " " + draft.text();
    }
  }
}
