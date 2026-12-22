package com.agentlab.regulation.test.eval;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.SearchResult;

import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public record Places(
    String provision,
    @Nullable Integer merged,
    @Nullable Integer byMeaning,
    @Nullable Integer byWords) {

  public static Places of(String provision, List<SearchResult> results) {
    var wanted = ProvisionAddress.parse(provision);
    var holding =
        IntStream.range(0, results.size())
            .filter(index -> holds(results.get(index).address(), wanted))
            .boxed()
            .toList();
    return new Places(
        provision,
        best(holding.stream().map(index -> index + 1)),
        best(holding.stream().map(results::get).map(SearchResult::meaningRank)),
        best(holding.stream().map(results::get).map(SearchResult::wordRank)));
  }

  public static boolean isAmong(@Nullable Integer place, int first) {
    return place != null && place <= first;
  }

  private static @Nullable Integer best(Stream<@Nullable Integer> places) {
    return places.filter(Objects::nonNull).min(Integer::compare).orElse(null);
  }

  private static boolean holds(ProvisionAddress result, ProvisionAddress wanted) {
    return result.act().equals(wanted.act())
        && result.article().equals(wanted.article())
        && result.labels().size() <= wanted.labels().size()
        && wanted.labels().subList(0, result.labels().size()).equals(result.labels());
  }
}
