package com.agentlab.regulation.domain.search;

import static java.util.stream.Collectors.groupingBy;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionKind;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class SearchTexts {

  public static final int VERSION = 1;

  private final Map<ProvisionAddress, List<Provision>> children;
  private final Predicate<String> fits;

  private SearchTexts(Act act, Predicate<String> fits) {
    this.fits = fits;
    this.children =
        act.provisions().stream()
            .filter(provision -> provision.address().parent().isPresent())
            .collect(groupingBy(provision -> provision.address().parent().orElseThrow()));
  }

  public static List<SearchText> of(Act act, Predicate<String> fits) {
    var texts = new SearchTexts(act, fits);
    return act.provisions().stream()
        .filter(provision -> provision.kind() == ProvisionKind.ARTICLE)
        .flatMap(texts::ofArticle)
        .toList();
  }

  private Stream<SearchText> ofArticle(Provision article) {
    return childrenOf(article).stream().anyMatch(child -> child.kind() == ProvisionKind.PARAGRAPH)
        ? inParts(article)
        : ofProvision(article);
  }

  private Stream<SearchText> ofProvision(Provision provision) {
    var whole = searchText(provision, provision.text());
    return fits.test(whole.text()) ? Stream.of(whole) : inParts(provision);
  }

  private Stream<SearchText> inParts(Provision provision) {
    var parts = childrenOf(provision).stream().flatMap(this::ofProvision);
    return provision.ownText().isBlank()
        ? parts
        : Stream.concat(Stream.of(ownWords(provision)), parts);
  }

  private SearchText ownWords(Provision provision) {
    var own = searchText(provision, provision.ownText());
    if (!fits.test(own.text())) {
      throw ActMalformedException.tooLongToSearch(provision.address().toString());
    }
    return own;
  }

  private List<Provision> childrenOf(Provision provision) {
    return children.getOrDefault(provision.address(), List.of());
  }

  private static SearchText searchText(Provision provision, String text) {
    return new SearchText(provision.address(), provision.articleTitle() + "\n" + text);
  }
}
