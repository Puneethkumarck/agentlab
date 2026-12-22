package com.agentlab.regulation.test.eval;

import com.agentlab.platform.eval.EvalDataset;
import com.agentlab.platform.eval.MarkdownTable;
import com.agentlab.regulation.domain.search.SearchResult;

import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.jspecify.annotations.Nullable;

public record RetrievalReport(List<Finds> questions) {

  private static final int FEW = 5;
  private static final int MANY = 20;

  private static final List<Function<Places, @Nullable Integer>> WAYS =
      List.of(Places::merged, Places::byMeaning, Places::byWords);

  private static final MarkdownTable TOTALS =
      new MarkdownTable(
          List.of("Questions", "Among the first", "Merged list", "Meaning alone", "Words alone"));
  private static final MarkdownTable SIZES =
      new MarkdownTable(List.of("Among the first", "Median question", "Largest"));
  private static final MarkdownTable EACH =
      new MarkdownTable(
          List.of(
              "Question",
              "Deciding",
              "Provisions",
              "Merged, 5",
              "Merged, 20",
              "Meaning, 5",
              "Meaning, 20",
              "Words, 5",
              "Words, 20"));
  private static final MarkdownTable MISSED =
      new MarkdownTable(
          List.of(
              "Question",
              "Deciding",
              "Provision",
              "Place in the merged list",
              "By meaning",
              "By words"));

  public record Finds(String id, boolean decides, List<Places> provisions, List<Integer> lengths) {}

  public static RetrievalReport of(
      EvalDataset dataset, AnswerKey key, Function<String, List<SearchResult>> search) {
    return new RetrievalReport(
        dataset.cases().stream()
            .filter(evalCase -> !key.of(evalCase).mustCite().isEmpty())
            .map(evalCase -> {
              var answer = key.of(evalCase);
              var results = search.apply(evalCase.question());
              return new Finds(
                  evalCase.id(),
                  answer.decides(),
                  answer.mustCite().stream()
                      .map(cited -> Places.of(cited.provision(), results))
                      .toList(),
                  results.stream().map(result -> result.text().length()).toList());
            })
            .toList());
  }

  public String asMarkdown() {
    var deciding = questions.stream().filter(Finds::decides).toList();
    return """
    # What search finds

    Written by `./gradlew :agents:regulation:retrievalReport`, which is free and needs no key. Do not edit it by hand.

    Each question of `questions.yaml` is searched for once, word for word. The tables count the provisions its answer must cite (`must-cite.yaml`) among the first results. A provision counts when it is a result or lies inside one. Questions that end "not found" are left out.

    Words are ranked by BM25. The first 20 by meaning and the first 20 by words are merged with equal weight ([ADR-0003](../docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md)).

    ## In total

    %s

    ## Size of the results

    The whole text of the first results of the merged list, in characters. The variant `one-search` gives this text to the model.

    %s

    ## Each question

    %s

    ## Not among the first 20

    What search alone misses, and so the baseline for the graph.

    %s

    ## Among the first 20, but not the first 5

    What a better order could move up.

    %s

    ## With a reranker

    Measured once, on 22 December 2026, and not measured again when this report is written. A small model reordered the first 20 of the merged list. The corpus held MiCA, the E-Money Directive and the GENIUS Act, and there were 34 questions. Each question was scored with its 20 provisions in one batch; scored one by one, these 8-bit models give counts that differ by up to 2.

    | Order | All, among the first 5 | Deciding, among the first 5 | Added to a search, median | Longest |
    |---|---|---|---|---|
    | Merged list, as it is | 24 of 62 (39%%) | 7 of 25 (28%%) | none | none |
    | `ms-marco-TinyBERT-L2-v2` | 23 of 62 (37%%) | 9 of 25 (36%%) | 41 ms | 45 ms |
    | `ms-marco-MiniLM-L6-v2` | 25 of 62 (40%%) | 7 of 25 (28%%) | 382 ms | 401 ms |
    | `jina-reranker-v1-tiny-en` | 23 of 62 (37%%) | 6 of 25 (24%%) | 367 ms | 561 ms |

    To stay, a model had to find 28 of 62. None did, so the search has no reranker ([ADR-0003](../docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md)).
    """
        .formatted(
            table(
                TOTALS,
                Stream.concat(
                    totals("All " + questions.size(), questions),
                    totals("The %d deciding".formatted(deciding.size()), deciding))),
            table(SIZES, Stream.of(FEW, MANY).map(this::sizes)),
            table(EACH, questions.stream().map(RetrievalReport::each)),
            table(MISSED, missed(place -> !Places.isAmong(place, MANY))),
            table(
                MISSED,
                missed(place -> Places.isAmong(place, MANY) && !Places.isAmong(place, FEW))));
  }

  private static Stream<List<String>> totals(String name, List<Finds> questions) {
    var provisions = questions.stream().flatMap(finds -> finds.provisions().stream()).toList();
    return Stream.of(FEW, MANY)
        .map(first ->
            Stream.concat(
                    Stream.of(name, String.valueOf(first)),
                    WAYS.stream()
                        .map(way -> share(count(provisions, way, first), provisions.size())))
                .toList());
  }

  private List<String> sizes(int first) {
    var sizes =
        questions.stream()
            .mapToLong(
                finds -> finds.lengths().stream().limit(first).mapToInt(Integer::intValue).sum())
            .toArray();
    return sizes.length == 0
        ? List.of(String.valueOf(first), "none", "none")
        : Stream.of(
                first, Medians.of(Arrays.stream(sizes)), Arrays.stream(sizes).max().orElseThrow())
            .map(String::valueOf)
            .toList();
  }

  private static List<String> each(Finds finds) {
    return Stream.concat(
            Stream.of(finds.id(), yesOrNo(finds), String.valueOf(finds.provisions().size())),
            WAYS.stream()
                .flatMap(way ->
                    Stream.of(FEW, MANY)
                        .map(first -> String.valueOf(count(finds.provisions(), way, first)))))
        .toList();
  }

  private Stream<List<String>> missed(Predicate<@Nullable Integer> isMissedAt) {
    return questions.stream()
        .flatMap(finds ->
            finds.provisions().stream()
                .filter(places -> isMissedAt.test(places.merged()))
                .map(places ->
                    Stream.concat(
                            Stream.of(finds.id(), yesOrNo(finds), places.provision()),
                            WAYS.stream().map(way -> placeOf(way.apply(places))))
                        .toList()));
  }

  private static long count(
      List<Places> provisions, Function<Places, @Nullable Integer> way, int first) {
    return provisions.stream().filter(places -> Places.isAmong(way.apply(places), first)).count();
  }

  private static String share(long found, int all) {
    return all == 0
        ? "none"
        : "%d of %d (%d%%)".formatted(found, all, Math.round(100.0 * found / all));
  }

  private static String placeOf(@Nullable Integer place) {
    return place == null ? "not found" : String.valueOf(place);
  }

  private static String yesOrNo(Finds finds) {
    return finds.decides() ? "yes" : "no";
  }

  private static String table(MarkdownTable table, Stream<List<String>> rows) {
    var lines = rows.map(cells -> "| " + String.join(" | ", cells) + " |").toList();
    return lines.isEmpty()
        ? "None."
        : Stream.concat(Stream.of(table.header(), table.separator()), lines.stream())
            .collect(Collectors.joining("\n"));
  }
}
