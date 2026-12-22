package com.agentlab.regulation.test.fixtures;

import static lombok.AccessLevel.PRIVATE;

import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;

import lombok.NoArgsConstructor;

import java.util.regex.Pattern;

@NoArgsConstructor(access = PRIVATE)
public final class EuActFixtures {

  public static String article(String number, String body) {
    return """
    <div class="eli-subdivision" id="art_%1$s">
      <p class="title-article-norm">Article %1$s</p>
      <div class="eli-title" id="art_%1$s.tit_1"><p class="stitle-article-norm">Stock</p></div>
      %2$s
    </div>
    """
        .formatted(number, body);
  }

  public static String division(String id, String number, String heading, String body) {
    return """
    <div id="%s">
      <p class="title-division-1">%s</p>
      <p class="title-division-2"><span>%s</span></p>
      %s
    </div>
    """
        .formatted(id, number, heading, body);
  }

  public static String point(String label, String body) {
    return """
    <div class="grid-container grid-list">
      <div class="list grid-list-column-1"><span>%s</span></div>
      <div class="grid-list-column-2">%s</div>
    </div>
    """
        .formatted(label, body);
  }

  public static Provision provision(
      String address, ProvisionKind kind, String text, String opening) {
    var labels =
        Pattern.compile("\\((\\w+)\\)")
            .matcher(address)
            .results()
            .map(match -> match.group(1))
            .toList();
    return Provision.builder()
        .address(new ProvisionAddress("shop", address.replaceAll("^shop:|\\(.*", ""), labels))
        .kind(kind)
        .articleTitle("Stock")
        .text(text)
        .ownText(opening)
        .opening(opening)
        .build();
  }
}
