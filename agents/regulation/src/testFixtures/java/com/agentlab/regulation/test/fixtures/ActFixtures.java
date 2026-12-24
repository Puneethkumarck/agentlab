package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActFormat;
import com.agentlab.regulation.domain.corpus.ActStructure;
import com.agentlab.regulation.domain.corpus.DefinedTerm;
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
import com.agentlab.regulation.domain.search.SearchableAct;

import lombok.NoArgsConstructor;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@NoArgsConstructor(access = PRIVATE)
public final class ActFixtures {

  public static ActDetails details(String key) {
    return ActDetails.builder()
        .key(key)
        .shortName("The " + key + " act")
        .title("Act on " + key)
        .identifier("TEST-" + key)
        .version(LocalDate.parse("2026-01-31"))
        .origin(URI.create("https://example.org/" + key))
        .licence("Made up for tests")
        .jurisdiction("Land of " + key)
        .notice("The " + key + " act is made up.")
        .missingAmendments(List.of("Second act on " + key))
        .format(ActFormat.CONSOLIDATED_EU_ACT)
        .build();
  }

  public static Act act(String key) {
    var article = ProvisionAddress.ofArticle(key, "1");
    return new Act(
        details(key),
        List.of(
            provision(article, ProvisionKind.ARTICLE),
            provision(article.child("1"), ProvisionKind.PARAGRAPH)),
        ActStructure.none());
  }

  public static Act actWithAStructure(String key, String otherAct) {
    var article = ProvisionAddress.ofArticle(key, "1");
    var paragraph = article.child("1");
    var references =
        List.of(
            new Reference(
                paragraph,
                3,
                "Article 1",
                new ToProvision(ProvisionAddress.ofArticle(otherAct, "1"))),
            new Reference(paragraph, 20, "this Title", new ToDivision(key, "Title I")),
            new Reference(
                paragraph,
                40,
                "Article 2 of Directive 2014/65/EU",
                new ToOutsideAct("Directive 2014/65/EU", "Article 2")),
            new Reference(paragraph, 80, "Annex I", new ToAnnex("Annex I")),
            new Reference(paragraph, 90, "Article 9", new NotUnderstood()));
    var divisions =
        List.of(
            new Division(key, "Title I", "GENERAL", List.of("1")),
            new Division(key, "Title I, Chapter 1", "Scope", List.of("1")));
    return new Act(
        details(key),
        act(key).provisions(),
        new ActStructure(divisions, references, List.of(new DefinedTerm("paper lamp", paragraph))));
  }

  public static SearchableAct searchable(Act act) {
    return new SearchableAct(act, Map.of());
  }

  public static Act actOf(String key, Provision... provisions) {
    return new Act(details(key), List.of(provisions), ActStructure.none());
  }

  public static Provision written(
      ProvisionAddress address, ProvisionKind kind, String text, String ownText) {
    return Provision.builder()
        .address(address)
        .kind(kind)
        .articleTitle("Scope")
        .text(text)
        .ownText(ownText)
        .opening(ownText)
        .build();
  }

  public static Provision[] provisionsWithLookalikes() {
    var article = ProvisionAddress.ofArticle("lamps", "1");
    return new Provision[] {
      provision(article, ProvisionKind.ARTICLE),
      provision(article.child("1"), ProvisionKind.PARAGRAPH),
      provision(article.child("1").child("a"), ProvisionKind.POINT),
      provision(article.child("10"), ProvisionKind.PARAGRAPH),
      provision(ProvisionAddress.ofArticle("lamps", "10"), ProvisionKind.ARTICLE)
    };
  }

  public static Act usActWithEveryLevel(String key) {
    var section = ProvisionAddress.ofArticle(key, "1");
    var subsection = section.child("a");
    var paragraph = subsection.child("1");
    var subparagraph = paragraph.child("A");
    var clause = subparagraph.child("i");
    var subclause = clause.child("I");
    var provisions =
        List.of(
            provision(section, ProvisionKind.SECTION),
            provision(subsection, ProvisionKind.SUBSECTION),
            provision(paragraph, ProvisionKind.PARAGRAPH),
            provision(subparagraph, ProvisionKind.SUBPARAGRAPH),
            provision(clause, ProvisionKind.CLAUSE),
            provision(subclause, ProvisionKind.SUBCLAUSE),
            provision(subclause.child("aa"), ProvisionKind.ITEM));
    return new Act(
        details(key).toBuilder().format(ActFormat.US_PUBLIC_LAW).build(),
        provisions,
        ActStructure.none());
  }

  public static Act actWithARepeatedAddress(String key) {
    var article = provision(ProvisionAddress.ofArticle(key, "1"), ProvisionKind.ARTICLE);
    return new Act(details(key), List.of(article, article), ActStructure.none());
  }

  private static Provision provision(ProvisionAddress address, ProvisionKind kind) {
    return Provision.builder()
        .address(address)
        .kind(kind)
        .articleTitle("Scope")
        .text("Text of " + address)
        .ownText(kind == ProvisionKind.ARTICLE ? "" : "Text of " + address)
        .opening("Text of " + address)
        .build();
  }
}
