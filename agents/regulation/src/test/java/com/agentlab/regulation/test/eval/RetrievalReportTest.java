package com.agentlab.regulation.test.eval;

import static com.agentlab.regulation.test.fixtures.EvalFixtures.datasetOf;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.evalCase;
import static com.agentlab.regulation.test.fixtures.EvalFixtures.keyed;
import static com.agentlab.regulation.test.fixtures.SearchFixtures.ranked;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.search.SearchResult;
import com.agentlab.regulation.test.eval.KeyedQuestion.Kind;
import com.agentlab.regulation.test.eval.RetrievalReport.Finds;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class RetrievalReportTest {

  @Test
  void shouldSearchWithEachQuestionThatListsProvisions() {
    // given
    var dataset =
        datasetOf(
            evalCase("reserve", "ANSWERED"),
            evalCase("tax", "NOT_FOUND"),
            evalCase("bank", "ANSWERED"));
    var key =
        new AnswerKey(
            Map.of(
                "reserve", keyed(Kind.DIRECT, false, "mica:36(1)"),
                "tax", keyed(Kind.NOT_FOUND, false),
                "bank", keyed(Kind.SECOND_PROVISION, true, "mica:35(1)", "mica:17(4)")));
    Map<String, List<SearchResult>> results =
        Map.of(
            "Question reserve", List.of(ranked("mica:36(1)", 1, 1)),
            "Question bank", List.of(ranked("mica:35(1)", 1, 2)));

    // when
    var report = RetrievalReport.of(dataset, key, results::get);

    // then
    assertThat(report)
        .isEqualTo(
            new RetrievalReport(
                List.of(
                    new Finds(
                        "reserve", false, List.of(new Places("mica:36(1)", 1, 1, 1)), List.of(18)),
                    new Finds(
                        "bank",
                        true,
                        List.of(
                            new Places("mica:35(1)", 1, 1, 2),
                            new Places("mica:17(4)", null, null, null)),
                        List.of(18)))));
  }

  @Test
  void shouldCountProvisionsAndNameWhatSearchMisses() {
    // given
    var report =
        new RetrievalReport(
            List.of(
                new Finds(
                    "reserve",
                    false,
                    List.of(new Places("mica:36(1)", 5, 1, 20)),
                    List.of(1_000, 200, 30, 4, 1, 500)),
                new Finds(
                    "bank",
                    true,
                    List.of(
                        new Places("mica:35(1)", 6, null, 3),
                        new Places("mica:17(4)", 21, 20, null),
                        new Places("mica:16(1)", null, null, null)),
                    List.of(9, 1))));

    // when
    var text = report.asMarkdown();

    // then
    assertThat(text)
        .isEqualTo(
            """
            # What search finds

            Written by `./gradlew :agents:regulation:retrievalReport`, which is free and needs no key. Do not edit it by hand.

            Each question of `questions.yaml` is searched for once, word for word. The tables count the provisions its answer must cite (`must-cite.yaml`) among the first results. A provision counts when it is a result or lies inside one. Questions that end "not found" are left out.

            Words are ranked by BM25. The first 20 by meaning and the first 20 by words are merged with equal weight ([ADR-0003](../docs/adr/0003-provisions-are-searched-with-a-local-model-in-our-own-sql.md)).

            ## In total

            | Questions | Among the first | Merged list | Meaning alone | Words alone |
            |---|---|---|---|---|
            | All 2 | 5 | 1 of 4 (25%) | 1 of 4 (25%) | 1 of 4 (25%) |
            | All 2 | 20 | 2 of 4 (50%) | 2 of 4 (50%) | 2 of 4 (50%) |
            | The 1 deciding | 5 | 0 of 3 (0%) | 0 of 3 (0%) | 1 of 3 (33%) |
            | The 1 deciding | 20 | 1 of 3 (33%) | 1 of 3 (33%) | 1 of 3 (33%) |

            ## Size of the results

            The whole text of the first results of the merged list, in characters. The variant `one-search` gives this text to the model.

            | Among the first | Median question | Largest |
            |---|---|---|
            | 5 | 622 | 1235 |
            | 20 | 872 | 1735 |

            ## Each question

            | Question | Deciding | Provisions | Merged, 5 | Merged, 20 | Meaning, 5 | Meaning, 20 | Words, 5 | Words, 20 |
            |---|---|---|---|---|---|---|---|---|
            | reserve | no | 1 | 1 | 1 | 1 | 1 | 0 | 1 |
            | bank | yes | 3 | 0 | 1 | 0 | 1 | 1 | 1 |

            ## Not among the first 20

            What search alone misses, and so the baseline for the graph.

            | Question | Deciding | Provision | Place in the merged list | By meaning | By words |
            |---|---|---|---|---|---|
            | bank | yes | mica:17(4) | 21 | 20 | not found |
            | bank | yes | mica:16(1) | not found | not found | not found |

            ## Among the first 20, but not the first 5

            What a better order could move up, and so the baseline for the reranker.

            | Question | Deciding | Provision | Place in the merged list | By meaning | By words |
            |---|---|---|---|---|---|
            | bank | yes | mica:35(1) | 6 | not found | 3 |
            """);
  }

  @Test
  void shouldGiveNoSizeWithoutQuestions() {
    // when
    var text = new RetrievalReport(List.of()).asMarkdown();

    // then
    assertThat(text).contains("| 5 | none | none |", "| 20 | none | none |");
  }

  @Test
  void shouldSayWhenNothingIsMissedAndNothingDecides() {
    // given
    var report =
        new RetrievalReport(
            List.of(
                new Finds(
                    "reserve", false, List.of(new Places("mica:36(1)", 1, 1, 1)), List.of(18))));

    // when
    var text = report.asMarkdown();

    // then
    assertThat(text)
        .contains("| The 0 deciding | 5 | none | none | none |", "| 20 | 18 | 18 |")
        .endsWith(
            """
            ## Not among the first 20

            What search alone misses, and so the baseline for the graph.

            None.

            ## Among the first 20, but not the first 5

            What a better order could move up, and so the baseline for the reranker.

            None.
            """);
  }
}
