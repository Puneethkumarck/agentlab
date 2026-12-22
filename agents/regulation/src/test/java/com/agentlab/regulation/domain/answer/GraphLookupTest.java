package com.agentlab.regulation.domain.answer;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.heldProvision;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.reference;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.term;
import static com.agentlab.regulation.test.fixtures.ReferenceFixtures.toProvision;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;

import com.agentlab.regulation.domain.answer.Followed.FollowedProvision;
import com.agentlab.regulation.domain.answer.Followed.Mention;
import com.agentlab.regulation.domain.corpus.Division;
import com.agentlab.regulation.domain.corpus.LawStructure;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.Reference;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.NotUnderstood;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToAnnex;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToDivision;
import com.agentlab.regulation.domain.corpus.ReferenceTarget.ToOutsideAct;
import com.agentlab.regulation.domain.exceptions.ActNotAllowedException;
import com.agentlab.regulation.domain.exceptions.InvalidLookupException;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.ProvisionSearch;
import com.agentlab.regulation.domain.search.TextEmbedder;
import com.agentlab.regulation.test.fixtures.EveryProvisionHeld;

import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GraphLookupTest {

  private static final ProvisionAddress START = ProvisionAddress.parse("shop:3(1)");
  private static final Reference STAYS_INSIDE =
      reference("shop:3(1)(b)", 0, "point (a)", toProvision("shop:3(1)(a)"));
  private static final LookupSizes SIZES = new LookupSizes(4_000, 8, 200);

  private final GivenProvisions given = new GivenProvisions();
  private final Asking asking = new Asking(new Question("?", List.of()), given, 1, SIZES);
  private final Asking inShop = new Asking(new Question("?", List.of("shop")), given, 1, SIZES);

  @Mock private LawStructure structure;
  @Mock private TextEmbedder embedder;
  @Mock private ProvisionSearch search;
  private GraphLookup lookup;

  @BeforeEach
  void holdEveryProvision() {
    lookup =
        new GraphLookup(
            structure,
            new ProvisionLookup(new EveryProvisionHeld("shop", "bell"), embedder, search));
  }

  @Test
  void shouldGiveEachProvisionOnceWithTheWordsThatNameIt() {
    // given
    given(structure.outOf(START))
        .willReturn(
            List.of(
                reference("shop:3(1)", 0, "Article 5", toProvision("shop:5")),
                reference("shop:3(1)", 30, "Article 4(2)", toProvision("shop:4(2)")),
                reference("shop:3(1)(b)", 0, "Articles 4 and 5", toProvision("shop:5"))));

    // when
    var followed = lookup.follow("shop:3(1)", "out", asking);

    // then
    assertThat(followed.provisions())
        .containsExactly(
            new FollowedProvision(
                heldProvision("shop:5", "Text of shop:5"),
                false,
                List.of(
                    new Mention(START, "Article 5"),
                    new Mention(START.child("b"), "Articles 4 and 5"))),
            new FollowedProvision(
                heldProvision("shop:4(2)", "Text of shop:4(2)"),
                false,
                List.of(new Mention(START, "Article 4(2)"))));
    assertThat(given.inFullBefore(2, ProvisionAddress.parse("shop:5"))).isPresent();
  }

  @Test
  void shouldPutTheClosestReferencesIntoAProvisionFirst() {
    // given
    given(structure.into(START))
        .willReturn(
            List.of(
                reference("shop:1", 0, "Title II", new ToDivision("shop", "Title II")),
                reference("shop:2(1)", 0, "Article 3", toProvision("shop:3")),
                reference("shop:2(2)", 0, "point (b)", toProvision("shop:3(1)(b)")),
                reference("shop:5(2)", 0, "Article 3(1)", toProvision("shop:3(1)"))));

    // when
    var followed = lookup.follow("shop:3(1)", "into", asking);

    // then
    assertThat(followed.provisions())
        .extracting(provision -> provision.provision().address().toString())
        .containsExactly("shop:5(2)", "shop:2(2)", "shop:2(1)", "shop:1");
  }

  @Test
  void shouldLeaveOutReferencesOutThatStayInsideTheProvision() {
    // given
    given(structure.outOf(START)).willReturn(List.of(STAYS_INSIDE));

    // when
    var followed = lookup.follow("shop:3(1)", "out", asking);

    // then
    assertThat(followed).isEqualTo(Followed.NOTHING);
  }

  @Test
  void shouldLeaveOutReferencesIntoTheProvisionFromInsideIt() {
    // given
    given(structure.into(START)).willReturn(List.of(STAYS_INSIDE));

    // when
    var followed = lookup.follow("shop:3(1)", "into", asking);

    // then
    assertThat(followed).isEqualTo(Followed.NOTHING);
  }

  @Test
  void shouldNameWhatHasNoText() {
    // given
    var division = new Division("shop", "Title II", "SHOPS", List.of("3", "4"));
    given(structure.division("shop", "Title II")).willReturn(Optional.of(division));
    given(structure.outOf(START))
        .willReturn(
            List.of(
                reference("shop:3(1)", 0, "this Title", new ToDivision("shop", "Title II")),
                reference(
                    "shop:3(1)",
                    9,
                    "Article 6",
                    new ToOutsideAct("Directive 2014/65/EU", "Article 6")),
                reference("shop:3(1)", 20, "Annex I", new ToAnnex("Annex I")),
                reference("shop:3(1)", 30, "Article 44 thereof", new NotUnderstood())));

    // when
    var followed = lookup.follow("shop:3(1)", "out", asking);

    // then
    assertThat(followed)
        .isEqualTo(
            Followed.NOTHING.toBuilder()
                .divisions(List.of(division))
                .outsideActs(List.of(new ToOutsideAct("Directive 2014/65/EU", "Article 6")))
                .annexes(List.of("Annex I"))
                .notRead(List.of("Article 44 thereof"))
                .build());
    assertThat(given.outsideAct("Directive 2014/65/EU")).contains("Directive 2014/65/EU");
  }

  @Test
  void shouldBoundALongList() {
    // given
    var references =
        IntStream.rangeClosed(1, 60)
            .mapToObj(number ->
                reference("shop:" + (100 + number), 0, "Article 3(1)", toProvision("shop:3(1)")))
            .toList();
    given(structure.into(START)).willReturn(references);

    // when
    var followed = lookup.follow("shop:3(1)", "into", asking);

    // then
    assertThat(followed.provisions()).hasSize(8);
    assertThat(followed.more()).hasSize(40).startsWith(ProvisionAddress.parse("shop:109"));
    assertThat(followed.leftOut()).isEqualTo(12);
    assertThat(given.inFullBefore(2, ProvisionAddress.parse("shop:109"))).isEmpty();
  }

  @Test
  void shouldShortenATextThatNoLongerFits() {
    // given
    given(structure.outOf(START))
        .willReturn(List.of(reference("shop:3(1)", 0, "Article 5", toProvision("shop:5"))));
    var small = new Asking(asking.question(), given, 1, new LookupSizes(6, 8, 4));

    // when
    var followed = lookup.follow("shop:3(1)", "out", small);

    // then
    assertThat(followed.provisions())
        .containsExactly(
            new FollowedProvision(
                heldProvision("shop:5", "Text of shop:5").toBuilder().text("Text …").build(),
                true,
                List.of(new Mention(START, "Article 5"))));
    assertThat(given.inFullBefore(2, ProvisionAddress.parse("shop:5"))).isEmpty();
  }

  @Test
  void shouldShowOnlyTheAddressInAnActOutsideTheLimit() {
    // given
    given(structure.outOf(START))
        .willReturn(List.of(reference("shop:3(1)", 0, "Article 1", toProvision("bell:1"))));

    // when
    var followed = lookup.follow("shop:3(1)", "out", inShop);

    // then
    assertThat(followed)
        .isEqualTo(
            Followed.NOTHING.toBuilder()
                .outsideTheLimit(List.of(ProvisionAddress.parse("bell:1")))
                .build());
  }

  @Test
  void shouldNeitherShowNorCountAReferenceFromAnActOutsideTheLimit() {
    // given
    given(structure.into(START))
        .willReturn(List.of(reference("bell:1", 0, "Article 3(1)", toProvision("shop:3(1)"))));

    // when
    var followed = lookup.follow("shop:3(1)", "into", inShop);

    // then
    assertThat(followed).isEqualTo(Followed.NOTHING);
  }

  @Test
  void shouldNotFollowFromAnActOutsideTheLimit() {
    // when
    var thrown = catchThrowable(() -> lookup.follow("bell:1", "out", inShop));

    // then
    assertThat(thrown).isInstanceOf(ActNotAllowedException.class);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "up"})
  void shouldRefuseADirectionItDoesNotKnow(String direction) {
    // when
    var thrown = catchThrowable(() -> lookup.follow("shop:3(1)", direction, asking));

    // then
    assertThat(thrown).isInstanceOf(InvalidLookupException.class).hasMessageContaining("out");
  }

  @ParameterizedTest
  @ValueSource(strings = {"Paper lanterns", "‘paper lantern’", "  PAPER  lantern "})
  void shouldFindATermInAnotherForm(String asked) {
    // given
    given(structure.terms())
        .willReturn(List.of(term("paper lantern", "shop:2(1)"), term("keeper", "shop:2(2)")));

    // when
    var found = lookup.lookUp(asked, null, asking);

    // then
    assertThat(found)
        .isEqualTo(
            new FoundTerm(
                List.of(new ShownText(heldProvision("shop:2(1)", "Text of shop:2(1)"), false)),
                List.of()));
    assertThat(given.inFullBefore(2, ProvisionAddress.parse("shop:2(1)"))).isPresent();
  }

  @ParameterizedTest
  @CsvSource(
      nullValues = "none",
      value = {"none, 2", "bell, 1", "shop, 1", "' bell ', 1"})
  void shouldLookInAllActsOrInOne(String act, int definitions) {
    // given
    given(structure.terms())
        .willReturn(List.of(term("keeper", "shop:2(2)"), term("keeper", "bell:1")));

    // when
    var found = lookup.lookUp("keeper", act, asking);

    // then
    assertThat(found.definitions()).hasSize(definitions);
  }

  @Test
  void shouldGiveOnlyDefinitionsWithinTheLimit() {
    // given
    given(structure.terms())
        .willReturn(List.of(term("keeper", "shop:2(2)"), term("bell keeper", "bell:1")));

    // when
    var found = lookup.lookUp("keepers of shops", null, inShop);

    // then
    assertThat(found).isEqualTo(new FoundTerm(List.of(), List.of("keeper")));
  }

  @Test
  void shouldNotLookInAnActOutsideTheLimit() {
    // when
    var thrown = catchThrowable(() -> lookup.lookUp("keeper", "bell", inShop));

    // then
    assertThat(thrown).isInstanceOf(ActNotAllowedException.class);
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", " ", "‘’"})
  void shouldRefuseATermWithoutWords(String asked) {
    // when
    var thrown = catchThrowable(() -> lookup.lookUp(asked, null, asking));

    // then
    assertThat(thrown).isInstanceOf(InvalidLookupException.class).hasMessageContaining("term");
  }

  @Test
  void shouldGiveEveryDefinitionOfATerm() {
    // given
    var terms =
        IntStream.rangeClosed(1, 12).mapToObj(number -> term("keeper", "shop:" + number)).toList();
    given(structure.terms()).willReturn(terms);

    // when
    var found = lookup.lookUp("keeper", null, asking);

    // then
    assertThat(found.definitions()).hasSize(12);
  }

  @ParameterizedTest
  @CsvSource({"own, own funds", "means of keys, none"})
  void shouldNameTermsThatShareAWordThatTellsSomething(String asked, String similar) {
    // given
    given(structure.terms())
        .willReturn(List.of(term("own funds", "shop:2(1)"), term("offer of goods", "shop:2(2)")));

    // when
    var found = lookup.lookUp(asked, null, asking);

    // then
    assertThat(found.similar())
        .isEqualTo(similar.equals("none") ? List.of() : List.of(similar));
  }
}
