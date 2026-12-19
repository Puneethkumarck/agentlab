package com.agentlab.newsdesk.domain.label;

import com.agentlab.newsdesk.domain.newsday.FeedItem;
import com.agentlab.newsdesk.domain.newsday.ItemLink;
import com.agentlab.newsdesk.domain.newsday.NewsDay;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Predicate;

public record LabelComparison(
    Share sameMark, Share sameMarkWhereEitherInScope, Share sameCategory, List<Pair> differing) {

  public LabelComparison {
    differing = List.copyOf(differing);
  }

  public static LabelComparison of(
      NewsDay day, Map<ItemLink, Label> first, Map<ItemLink, Label> second) {
    var pairs =
        day.items().stream()
            .map(item ->
                new Pair(
                    item,
                    Objects.requireNonNull(first.get(item.link())),
                    Objects.requireNonNull(second.get(item.link()))))
            .toList();
    return new LabelComparison(
        Share.of(pairs, Pair::sameMark),
        Share.of(pairs.stream().filter(Pair::eitherInScope).toList(), Pair::sameMark),
        Share.of(
            pairs.stream().filter(pair -> pair.eitherInScope() && pair.sameMark()).toList(),
            Pair::isSame),
        pairs.stream().filter(pair -> !pair.isSame()).toList());
  }

  public record Pair(FeedItem item, Label first, Label second) {

    boolean sameMark() {
      return first.inScope() == second.inScope();
    }

    boolean eitherInScope() {
      return first.inScope() || second.inScope();
    }

    boolean isSame() {
      return first.equals(second);
    }
  }

  public record Share(long same, long of) {

    static Share of(List<Pair> pairs, Predicate<Pair> same) {
      return new Share(pairs.stream().filter(same).count(), pairs.size());
    }
  }
}
