package com.agentlab.regulation.infrastructure.db.corpus;

import static com.agentlab.regulation.test.fixtures.ActFixtures.act;
import static com.agentlab.regulation.test.fixtures.ActFixtures.actWithAStructure;
import static com.agentlab.regulation.test.fixtures.ActFixtures.searchable;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.reference;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.shopActWith;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.term;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.toProvision;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.RegulationIntegrationTest;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.LawStructure;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;

import java.util.List;

import org.jooq.DSLContext;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class LawStructureIntegrationTest extends RegulationIntegrationTest {

  private static final Reference EXACT =
      reference("shop:1", 5, "Article 3(1)", toProvision("shop:3(1)"));
  private static final Reference INSIDE =
      reference("shop:2(2)", 0, "Article 3(1), point (b)", toProvision("shop:3(1)(b)"));
  private static final Reference ABOVE =
      reference("shop:4(1)(a)", 0, "Article 3", toProvision("shop:3"));
  private static final Reference SECOND =
      reference("shop:4(1)(a)", 20, "Article 110", toProvision("shop:110"));
  private static final Reference CHAPTER =
      reference("shop:5(2)", 0, "Chapter 1", new ToDivision("shop", "Title II, Chapter 1"));
  private static final Reference BESIDE =
      reference("shop:4(3)", 0, "Article 3(2)", toProvision("shop:3(2)"));

  @Autowired private CorpusRepository repository;
  @Autowired private LawStructure structure;
  @Autowired private DSLContext sql;

  @BeforeEach
  void storeAShopAct() {
    sql.execute("DELETE FROM regulation.corpus");
    repository.replaceUnlessStored(
        "shops",
        () ->
            List.of(
                searchable(
                    shopActWith(
                        List.of(EXACT, INSIDE, ABOVE, SECOND, CHAPTER, BESIDE),
                        List.of(term("shop", "shop:2(1)"), term("keeper", "shop:2(2)")))),
                searchable(act("bells"))));
  }

  @Test
  void shouldGiveTheReferencesOutOfAProvisionAndAllInsideItInOrder() {
    // when
    var references = structure.outOf(ProvisionAddress.parse("shop:4"));

    // then
    assertThat(references).containsExactly(ABOVE, SECOND, BESIDE);
  }

  @Test
  void shouldNotTakeAnArticleWithALongerNumberForTheProvision() {
    // when
    var references = structure.outOf(ProvisionAddress.parse("shop:11"));

    // then
    assertThat(references).isEmpty();
  }

  @Test
  void shouldGiveWhatRefersToAProvisionOrInsideItOrToWhatItStandsIn() {
    // when
    var references = structure.into(ProvisionAddress.parse("shop:3(1)"));

    // then
    assertThat(references).containsExactly(EXACT, INSIDE, ABOVE, CHAPTER);
  }

  @Test
  void shouldGiveEveryKindOfTargetAsItWasRead() {
    // given
    var act = actWithAStructure("lamps", "bells");
    repository.replaceUnlessStored(
        "lamps", () -> List.of(searchable(act), searchable(act("bells"))));

    // when
    var references = structure.outOf(ProvisionAddress.parse("lamps:1"));

    // then
    assertThat(references).isEqualTo(act.structure().references());
  }

  @Test
  void shouldGiveADivisionWithItsArticlesInTheActsOrder() {
    // when
    var division = structure.division("shop", "Title III");

    // then
    assertThat(division)
        .isEqualTo(new Division("shop", "Title III", "FINAL", List.of("110", "110a", "111")));
  }

  @Test
  void shouldGiveEveryDefinedTerm() {
    // when
    var terms = structure.terms();

    // then
    assertThat(terms).containsExactly(term("shop", "shop:2(1)"), term("keeper", "shop:2(2)"));
  }
}
