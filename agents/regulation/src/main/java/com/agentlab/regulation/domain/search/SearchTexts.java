package com.agentlab.regulation.domain.search;

import static java.util.stream.Collectors.groupingBy;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.Provision;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.exceptions.ActMalformedException;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Stream;

public final class SearchTexts {

  public static final int VERSION = 2;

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
        .filter(provision -> provision.kind().isWhole())
        .flatMap(texts::ofArticle)
        .toList();
  }

  private Stream<SearchText> ofArticle(Provision article) {
    return childrenOf(article).stream().anyMatch(child -> child.kind().isMainPart())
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
    return fits.test(own.text())
        ? own
        : new SearchText(own.address(), own.text(), piecesOf(provision));
  }

  private List<String> piecesOf(Provision provision) {
    return TextPieces.of(provision.articleTitle(), provision.ownText(), fits)
        .orElseThrow(() -> ActMalformedException.tooLongToSearch(provision.address().toString()));
  }

  private List<Provision> childrenOf(Provision provision) {
    return children.getOrDefault(provision.address(), List.of());
  }

  private static SearchText searchText(Provision provision, String text) {
    return SearchText.whole(provision.address(), provision.articleTitle() + "\n" + text);
  }
}
