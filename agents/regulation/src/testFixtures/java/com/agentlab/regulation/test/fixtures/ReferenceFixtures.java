package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActStructure;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToAnnex;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToProvision;

import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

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

  public static String written(Reference reference) {
    return switch (reference.target()) {
      case ToProvision(var address) -> address.toString().replace("shop:", "");
      case ToDivision(var act, var name) -> name;
      case ToOutsideAct(var act, var place) -> act + ": " + place;
      case ToAnnex(var annex) -> annex;
      case NotUnderstood() -> "not understood: " + reference.text();
    };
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
