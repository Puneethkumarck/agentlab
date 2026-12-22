package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.ActDetails;
import com.agentlab.regulation.domain.corpus.ActStructure;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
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
