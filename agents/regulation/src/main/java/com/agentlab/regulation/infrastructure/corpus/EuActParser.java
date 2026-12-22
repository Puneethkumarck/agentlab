package com.agentlab.regulation.infrastructure.corpus;

import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.HashSet;
import java.util.List;
import java.util.regex.Pattern;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.springframework.stereotype.Component;

@Component
class EuActParser {

  static final int VERSION = 1;

  private static final Pattern ARTICLE_NUMBER = Pattern.compile("Article (\\d+[a-z]*)");
  private static final Pattern POINT = Pattern.compile("\\(?(?<label>[0-9a-z]+)[.)]");
  private static final String NUMBER_LINE = "title-article-norm";
  private static final String TITLE_LINE = "stitle-article-norm";
  private static final String PARAGRAPH_NUMBER = "> span.no-parag";

  List<Provision> parse(String act, String xhtml) {
    var document = Jsoup.parse(xhtml);
    document.select("a[href^=#E]").remove();
    var articles = document.select("div.eli-subdivision[id^=art_]");
    if (articles.isEmpty()) {
      throw ActMalformedException.noArticle(act);
    }
    var provisions = articles.stream().flatMap(article -> read(act, article).provisions()).toList();
    refuseRepeatedAddresses(provisions);
    return provisions;
  }

  private static ProvisionDraft read(String act, Element article) {
    var number = ARTICLE_NUMBER.matcher(textOf(article, "." + NUMBER_LINE));
    var title = textOf(article, "." + TITLE_LINE);
    if (!number.matches() || title.isBlank()) {
      throw ActMalformedException.articleWithoutNumberOrTitle(act, article.id());
    }
    article.select("." + NUMBER_LINE + ", ." + TITLE_LINE).remove();
    var draft =
        new ProvisionDraft(
            ProvisionAddress.ofArticle(act, number.group(1)), ProvisionKind.ARTICLE, title);
    var current = draft;
    for (var block : article.children()) {
      var paragraph = block.selectFirst(PARAGRAPH_NUMBER);
      if (paragraph != null) {
        var label = ActText.of(paragraph);
        current = draft.child(label.replace(".", ""), label, ProvisionKind.PARAGRAPH);
        paragraph.remove();
      }
      add(block, current);
    }
    return draft;
  }

  private static void add(Element block, ProvisionDraft draft) {
    if (ActText.isListItem(block)) {
      addListItem(block, draft);
    } else if (ActText.holdsBlocks(block)) {
      block.children().forEach(child -> add(child, draft));
    } else {
      draft.lines(ActText.linesOf(block));
    }
  }

  private static void addListItem(Element item, ProvisionDraft draft) {
    var label = ActText.labelOf(item);
    var point = POINT.matcher(label);
    if (draft.isQuotedFrom(label)) {
      draft.quote(ActText.linesOf(item));
    } else if (point.matches()) {
      add(item.child(1), draft.child(point.group("label"), label, ProvisionKind.POINT));
    } else {
      draft.lines(ActText.linesOf(item));
    }
  }

  private static String textOf(Element article, String selector) {
    var element = article.selectFirst(selector);
    return element == null ? "" : ActText.of(element);
  }

  private static void refuseRepeatedAddresses(List<Provision> provisions) {
    var seen = new HashSet<ProvisionAddress>();
    provisions.stream()
        .map(Provision::address)
        .filter(address -> !seen.add(address))
        .findFirst()
        .ifPresent(address -> {
          throw ActMalformedException.repeatedAddress(address.toString());
        });
  }
}
