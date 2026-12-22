package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActStructure;
import com.agentlab.regulation.domain.corpus.DefinedTerm;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;
import com.agentlab.regulation.test.eval.ReferenceReport;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

@NoArgsConstructor(access = PRIVATE)
public final class ReferenceFixtures {

  private static final List<String> SHOP =
      List.of(
          "1",
          "2",
          "2(1)",
          "2(2)",
          "3",
          "3(1)",
          "3(1)(a)",
          "3(1)(b)",
          "3(1)(b)(i)",
          "3(1)(b)(ii)",
          "3(1)(c)",
          "3(2)",
          "3(3)",
          "4",
          "4(1)",
          "4(1)(a)",
          "4(1)(b)",
          "4(2)",
          "4(3)",
          "5",
          "5(1)",
          "5(1)(a)",
          "5(2)",
          "110",
          "110a",
          "111");

  public static Act shopAct(Map<String, String> texts) {
    var provisions = SHOP.stream().map(place -> provision("shop:" + place, texts)).toList();
    var divisions =
        List.of(
            new Division("shop", "Title I", "GENERAL", List.of("1", "2")),
            new Division("shop", "Title II", "SHOPS", List.of("3", "4", "5")),
            new Division("shop", "Title II, Chapter 1", "Keepers", List.of("3", "4")),
            new Division("shop", "Title II, Chapter 2", "Stock", List.of("5")),
            new Division("shop", "Title III", "FINAL", List.of("110", "110a", "111")));
    var details = ActFixtures.details("shop").toBuilder().identifier("02019R0007-20200101").build();
    return new Act(details, provisions, new ActStructure(divisions, List.of(), List.of()));
  }

  public static Act yardAct() {
    var provisions =
        Stream.of("yard:1", "yard:1(1)", "yard:2")
            .map(place -> provision(place, Map.of()))
            .toList();
    var divisions = List.of(new Division("yard", "Title I", "YARDS", List.of("1", "2")));
    var details = ActFixtures.details("yard").toBuilder().identifier("02018L0009-20200101").build();
    return new Act(details, provisions, new ActStructure(divisions, List.of(), List.of()));
  }

  public static Act withArticleTitle(Act act, String title) {
    var provisions =
        act.provisions().stream()
            .map(provision -> provision.toBuilder().articleTitle(title).build())
            .toList();
    return new Act(act.details(), provisions, act.structure());
  }

  public static Act shopActWith(List<Reference> references, List<DefinedTerm> terms) {
    var act = shopAct(Map.of());
    return new Act(
        act.details(),
        act.provisions(),
        new ActStructure(act.structure().divisions(), references, terms));
  }

  public static String written(Reference reference) {
    return reference.target() instanceof NotUnderstood
        ? "not understood: " + reference.text()
        : ReferenceReport.written(reference.target()).replace("shop:", "");
  }

  public static List<String> writtenFrom(Act act, String place) {
    var address = act.details().key() + ":" + place;
    return act.structure().references().stream()
        .filter(reference -> reference.from().toString().equals(address))
        .map(reference -> written(reference).replace(act.details().key() + ":", ""))
        .toList();
  }

  public static Stream<String> outsideAnyReference(Act act, Pattern named) {
    return act.provisions().stream()
        .flatMap(provision ->
            named
                .matcher(provision.ownText())
                .results()
                .filter(match -> !isInsideAReference(act, provision, match.start()))
                .map(match -> provision.address() + " at " + match.start()));
  }

  public static Reference reference(
      String from, int position, String text, ReferenceTarget target) {
    return new Reference(ProvisionAddress.parse(from), position, text, target);
  }

  public static ReferenceTarget toProvision(String address) {
    return new ToProvision(ProvisionAddress.parse(address));
  }

  public static DefinedTerm term(String term, String definition) {
    return new DefinedTerm(term, ProvisionAddress.parse(definition));
  }

  private static boolean isInsideAReference(Act act, Provision provision, int position) {
    return act.structure().references().stream()
        .filter(reference -> reference.from().equals(provision.address()))
        .anyMatch(reference ->
            reference.position() <= position
                && position < reference.position() + reference.text().length());
  }

  private static Provision provision(String place, Map<String, String> texts) {
    var address = ProvisionAddress.parse(place);
    var text = texts.getOrDefault(place.replace("shop:", ""), "Nothing.");
    return ActFixtures.written(address, kindOf(address), text, text);
  }

  private static ProvisionKind kindOf(ProvisionAddress address) {
    if (address.labels().isEmpty()) {
      return ProvisionKind.ARTICLE;
    }
    var paragraph = address.labels().size() == 1 && !address.article().equals("2");
    return paragraph ? ProvisionKind.PARAGRAPH : ProvisionKind.POINT;
  }
}
