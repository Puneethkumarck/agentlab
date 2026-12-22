package com.agentlab.regulation.infrastructure.db.corpus;

import static com.agentlab.regulation.test.fixtures.ActFixtures.act;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actOf;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actWithARepeatedAddress;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actWithAStructure;
import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static com.agentlab.regulation.test.fixtures.ActFixtures.provisionsWithLookalikes;
import static com.agentlab.regulation.test.fixtures.ActFixtures.searchable;
import static com.agentlab.regulation.test.fixtures.ActFixtures.usActWithEveryLevel;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.held;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.awaitility.Awaitility.await;

import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;

import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;

class CorpusRepositoryIntegrationTest extends RegulationIntegrationTest {

  private static final String LOCK_WAITERS =
      "SELECT count(*) AS waiting FROM pg_locks WHERE locktype = 'advisory' AND NOT granted";

  @Autowired private CorpusRepository repository;
  @Autowired private DSLContext sql;

  @BeforeEach
  void storeAnEarlierCorpus() {
    sql.execute("DELETE FROM regulation.corpus");
    repository.replaceUnlessStored(
        "earlier", () -> List.of(searchable(act("lamps")), searchable(act("bells"))));
  }

  @Test
  void shouldHoldTheActsInTheirOrderWithTheirNumberOfProvisions() {
    // when
    var held = repository.heldActs();

    // then
    assertThat(held)
        .containsExactly(new HeldAct(details("lamps"), 2), new HeldAct(details("bells"), 2));
  }

  @Test
  void shouldKeepAUsActWithItsFormatAndEachOfItsLevels() {
    // given
    var harbour = usActWithEveryLevel("harbour");
    repository.replaceUnlessStored("us", () -> List.of(searchable(harbour)));

    // when
    var held = repository.heldActs();

    // then
    assertThat(held).containsExactly(new HeldAct(harbour.details(), 7));
  }

  @Test
  void shouldGiveAProvisionWithAllThatIsBelowItInOrder() {
    // given
    var provisions = provisionsWithLookalikes();
    repository.replaceUnlessStored("tens", () -> List.of(searchable(actOf("lamps", provisions))));

    // when
    var held = repository.withAllBelow(ProvisionAddress.parse("lamps:1"));

    // then
    assertThat(held)
        .extracting(provision -> provision.address().toString())
        .containsExactly("lamps:1", "lamps:1(1)", "lamps:1(1)(a)", "lamps:1(10)");
    assertThat(held.getFirst()).isEqualTo(held(provisions[0]));
  }

  @Test
  void shouldGiveNothingForAProvisionThatIsNotHeld() {
    // when
    var held = repository.withAllBelow(ProvisionAddress.parse("lamps:99"));

    // then
    assertThat(held).isEmpty();
  }

  @Test
  void shouldGiveTheProvisionsAboveFromTheArticleDown() {
    // given
    var provisions = provisionsWithLookalikes();
    repository.replaceUnlessStored("tens", () -> List.of(searchable(actOf("lamps", provisions))));

    // when
    var above = repository.above(ProvisionAddress.parse("lamps:1(1)(a)"));

    // then
    assertThat(above)
        .extracting(provision -> provision.address().toString())
        .containsExactly("lamps:1", "lamps:1(1)");
  }

  @Test
  void shouldStoreEachProvisionWithItsPlaceInTheAct() {
    // when
    var rows =
        sql.fetch(
            "SELECT address, act, position, parent, kind, article_title, text, opening"
                + " FROM regulation.provision WHERE act = 'lamps' ORDER BY position");

    // then
    assertThat(rows.intoArrays())
        .isDeepEqualTo(
            new Object[][] {
              new Object[] {
                "lamps:1",
                "lamps",
                0,
                null,
                "ARTICLE",
                "Scope",
                "Text of lamps:1",
                "Text of lamps:1"
              },
              new Object[] {
                "lamps:1(1)",
                "lamps",
                1,
                "lamps:1",
                "PARAGRAPH",
                "Scope",
                "Text of lamps:1(1)",
                "Text of lamps:1(1)"
              }
            });
  }

  @Test
  void shouldStoreWhereEachReferenceLeads() {
    // given
    repository.replaceUnlessStored(
        "graph",
        () -> List.of(searchable(actWithAStructure("lamps", "bells")), searchable(act("bells"))));

    // when
    var rows =
        sql.fetch(
            "SELECT provision, position, starts_at, text, outcome, to_provision, to_division,"
                + " outside_act, place FROM regulation.reference ORDER BY position");

    // then
    assertThat(rows.intoArrays())
        .isDeepEqualTo(
            new Object[][] {
              {"lamps:1(1)", 0, 3, "Article 1", "PROVISION", "bells:1", null, null, null},
              {"lamps:1(1)", 1, 20, "this Title", "DIVISION", null, "lamps:Title I", null, null},
              {
                "lamps:1(1)",
                2,
                40,
                "Article 2 of Directive 2014/65/EU",
                "OUTSIDE_ACT",
                null,
                null,
                "Directive 2014/65/EU",
                "Article 2"
              },
              {"lamps:1(1)", 3, 80, "Annex I", "ANNEX", null, null, null, "Annex I"},
              {"lamps:1(1)", 4, 90, "Article 9", "NOT_UNDERSTOOD", null, null, null, null},
            });
  }

  @Test
  void shouldStoreEachDivisionWithItsArticles() {
    // given
    repository.replaceUnlessStored(
        "graph",
        () -> List.of(searchable(actWithAStructure("lamps", "bells")), searchable(act("bells"))));

    // when
    var rows =
        sql.fetch(
            "SELECT address, act, name, heading, article FROM regulation.division"
                + " JOIN regulation.division_article ON division = address ORDER BY position");

    // then
    assertThat(rows.intoArrays())
        .isDeepEqualTo(
            new Object[][] {
              {"lamps:Title I", "lamps", "Title I", "GENERAL", "lamps:1"},
              {"lamps:Title I, Chapter 1", "lamps", "Title I, Chapter 1", "Scope", "lamps:1"},
            });
  }

  @Test
  void shouldStoreEachDefinedTermWithItsDefinition() {
    // given
    repository.replaceUnlessStored(
        "graph",
        () -> List.of(searchable(actWithAStructure("lamps", "bells")), searchable(act("bells"))));

    // when
    var rows = sql.fetch("SELECT act, term, provision FROM regulation.defined_term");

    // then
    assertThat(rows.intoArrays())
        .isDeepEqualTo(new Object[][] {{"lamps", "paper lamp", "lamps:1(1)"}});
  }

  @Test
  void shouldLeaveNothingOfAnEarlierStructure() {
    // given
    repository.replaceUnlessStored(
        "graph",
        () -> List.of(searchable(actWithAStructure("lamps", "bells")), searchable(act("bells"))));

    // when
    repository.replaceUnlessStored("later", () -> List.of(searchable(act("bells"))));

    // then
    assertThat(
            sql.fetchSingle(
                    "SELECT (SELECT count(*) FROM regulation.reference)"
                        + " + (SELECT count(*) FROM regulation.division)"
                        + " + (SELECT count(*) FROM regulation.defined_term) AS left_over")
                .get("left_over", Integer.class))
        .isZero();
  }

  @Test
  void shouldLeaveTheTablesAloneWhenTheHashIsStored() {
    // given
    var reads = new AtomicInteger();

    // when
    var stored =
        repository.replaceUnlessStored(
            "earlier",
            () -> {
              reads.incrementAndGet();
              return List.of();
            });

    // then
    assertThat(stored).isFalse();
    assertThat(reads).hasValue(0);
    assertThat(repository.heldActs()).hasSize(2);
  }

  @Test
  void shouldReplaceTheWholeCorpusWhenTheHashDiffers() {
    // when
    var stored = repository.replaceUnlessStored("later", () -> List.of(searchable(act("bells"))));

    // then
    assertThat(stored).isTrue();
    assertThat(repository.heldActs()).containsExactly(new HeldAct(details("bells"), 2));
    assertThat(sql.fetch("SELECT hash FROM regulation.corpus").getValues("hash"))
        .isEqualTo(List.of("later"));
  }

  @Test
  void shouldKeepTheEarlierCorpusWhenStoringFailsHalfway() {
    // when
    var thrown =
        catchThrowable(() ->
            repository.replaceUnlessStored(
                "broken",
                () ->
                    List.of(
                        searchable(act("bells")), searchable(actWithARepeatedAddress("lamps")))));

    // then
    assertThat(thrown).isInstanceOf(DuplicateKeyException.class);
    assertThat(repository.heldActs())
        .containsExactly(new HeldAct(details("lamps"), 2), new HeldAct(details("bells"), 2));
    assertThat(sql.fetch("SELECT hash FROM regulation.corpus").getValues("hash"))
        .isEqualTo(List.of("earlier"));
  }

  @Test
  void shouldStoreOnceWhenTwoStartTogether() throws Exception {
    // given
    var reads = new AtomicInteger();
    Callable<Boolean> start =
        () ->
            repository.replaceUnlessStored(
                "later",
                () -> {
                  reads.incrementAndGet();
                  await()
                      .until(
                          () -> sql.fetchSingle(LOCK_WAITERS).get("waiting", Integer.class) == 1);
                  return List.of(searchable(act("bells")));
                });

    try (var starts = Executors.newFixedThreadPool(2)) {
      // when
      var results = starts.invokeAll(List.of(start, start));

      // then
      assertThat(List.of(results.get(0).get(), results.get(1).get()))
          .containsExactlyInAnyOrder(true, false);
      assertThat(reads).hasValue(1);
    }
  }
}
