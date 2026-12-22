package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.HeldProvision;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionText;

import lombok.NoArgsConstructor;

import java.util.List;

@NoArgsConstructor(access = PRIVATE)
public final class ProvisionTextFixtures {

  public static final HeldProvision DUTIES =
      heldProvision(
          "lantern:3(1)",
          """
          A keeper shall:
          (a) test each paper lantern before its sale;
          (b) keep a record that shows:
          (i) the date of the test; and
          (ii) the name of the person who tested it.
          The record is kept for a year.\
          """,
          "A keeper shall:");
  public static final HeldProvision TEST =
      heldProvision("lantern:3(1)(a)", "test each paper lantern before its sale;");
  public static final HeldProvision RECORD =
      heldProvision(
          "lantern:3(1)(b)",
          """
          keep a record that shows:
          (i) the date of the test; and
          (ii) the name of the person who tested it.\
          """,
          "keep a record that shows:");
  public static final HeldProvision DATE =
      heldProvision("lantern:3(1)(b)(i)", "the date of the test; and");
  public static final HeldProvision NAME =
      heldProvision("lantern:3(1)(b)(ii)", "the name of the person who tested it.");
  public static final HeldProvision OTHER_LAW =
      heldProvision(
          "lantern:3(2)",
          "A keeper that accepts e-money tokens shall comply with Article 50 of Regulation (EU)"
              + " 2023/1114.");

  public static ProvisionText duties() {
    return ProvisionText.of(List.of(DUTIES, TEST, RECORD, DATE, NAME));
  }

  public static HeldProvision heldProvision(String address, String text) {
    return heldProvision(address, text, text);
  }

  public static HeldProvision heldProvision(String address, String text, String opening) {
    return HeldProvision.builder()
        .address(ProvisionAddress.parse(address))
        .articleTitle("Duties of keepers")
        .text(text)
        .opening(opening)
        .build();
  }

  public static List<HeldProvision> withAllBelow(HeldProvision root, List<HeldProvision> held) {
    var below = root.address() + "(";
    return held.stream()
        .filter(
            provision -> provision.equals(root) || provision.address().toString().startsWith(below))
        .toList();
  }

  public static HeldProvision held(Provision provision) {
    return HeldProvision.builder()
        .address(provision.address())
        .articleTitle(provision.articleTitle())
        .text(provision.text())
        .opening(provision.opening())
        .build();
  }
}
