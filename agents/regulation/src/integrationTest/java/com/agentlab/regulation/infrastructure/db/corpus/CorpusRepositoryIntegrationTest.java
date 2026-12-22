package com.agentlab.regulation.infrastructure.db.corpus;

import static com.agentlab.regulation.test.fixtures.ActFixtures.act;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actWithARepeatedAddress;
import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static com.agentlab.regulation.test.fixtures.ActFixtures.searchable;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.awaitility.Awaitility.await;

import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;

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
