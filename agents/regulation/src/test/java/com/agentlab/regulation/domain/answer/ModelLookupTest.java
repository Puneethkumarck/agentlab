package com.agentlab.regulation.domain.answer;

import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.DUTIES;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.duties;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.heldProvision;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.corpus.ProvisionText;
import com.agentlab.regulation.domain.exceptions.ActNotAllowedException;
import com.agentlab.regulation.domain.exceptions.InvalidLookupException;
import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.ProvisionReading;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.test.fixtures.SearchFixtures;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ModelLookupTest {

  private static final ProvisionAddress ADDRESS = DUTIES.address();
  private static final ProvisionReading READING =
      new ProvisionReading(
          duties(),
          List.of(
              heldProvision("lantern:3", "Duties", ""),
              heldProvision("lantern:3(1)", "text", "Under the Securities Act of 1933:")));

  private final GivenProvisions given = new GivenProvisions();
  private final Asking asking =
      new Asking(new Question("?", List.of("lantern")), given, 1, new LookupSizes(110, 3, 2));

  @Mock private ProvisionLookup provisions;
  @InjectMocks private ModelLookup lookup;

  @Test
  void shouldShowWholeEachResultThatStillFitsOrIsShortAnyway() {
    // given
    var sizes = new LookupSizes(6, 4, 2);
    var found = Stream.of("aaaa", "bbbbbbbb", "cc", "dd").map(SearchFixtures::saying).toList();
    given(provisions.search(new SearchQuery("stock", List.of("lamps"), 4))).willReturn(found);
    Stream.of(0, 2, 3)
        .map(found::get)
        .forEach(result ->
            given(provisions.text(result.address()))
                .willReturn(
                    ProvisionText.of(
                        List.of(heldProvision(result.address().toString(), result.text())))));

    // when
    var shown =
        lookup.search("stock", new Asking(new Question("?", List.of("lamps")), given, 1, sizes));

    // then
    assertThat(shown)
        .containsExactly(
            new ShownProvision(found.get(0), false),
            new ShownProvision(found.get(1).toBuilder().text("bb …").build(), true),
            new ShownProvision(found.get(2), false),
            new ShownProvision(found.get(3), false));
    assertThat(found.stream().map(result -> given.inFullBefore(2, result.address()).isPresent()))
        .containsExactly(true, false, true, true);
  }

  static Stream<String> wordsItCannotTake() {
    return Stream.of(null, " ", "a".repeat(401), "oil\0lamp");
  }

  @ParameterizedTest
  @MethodSource("wordsItCannotTake")
  void shouldRefuseWordsItCannotSearchWith(String words) {
    // when
    var thrown = catchThrowable(() -> lookup.search(words, asking));

    // then
    assertThat(thrown).isInstanceOf(InvalidLookupException.class);
    then(provisions).shouldHaveNoInteractions();
  }

  @Test
  void shouldShowTheFirstPartWhenNoneIsNamed() {
    // given
    given(provisions.read(ADDRESS)).willReturn(READING);

    // when
    var shown = lookup.read(ADDRESS.toString(), null, asking);

    // then
    assertThat(shown)
        .isEqualTo(
            new ShownPart(DUTIES, List.of(READING.above().getLast()), 1, duties().parts(110)));
    assertThat(given.inFullBefore(2, ADDRESS.child("a"))).isPresent();
    assertThat(given.inFullBefore(2, ADDRESS.child("b"))).isEmpty();
  }

  @Test
  void shouldKnowTheActsThatOpeningWordsName() {
    // given
    given(provisions.read(ADDRESS)).willReturn(READING);

    // when
    lookup.read(ADDRESS.toString(), 2, asking);

    // then
    assertThat(given.outsideAct("Securities Act of 1933")).isPresent();
    assertThat(given.inFullBefore(2, ADDRESS.child("b"))).isPresent();
  }

  @ParameterizedTest
  @ValueSource(ints = {0, 4})
  void shouldRefuseAPartThatDoesNotExist(int part) {
    // given
    given(provisions.read(ADDRESS)).willReturn(READING);

    // when
    var thrown = catchThrowable(() -> lookup.read(ADDRESS.toString(), part, asking));

    // then
    assertThat(thrown)
        .isInstanceOf(InvalidLookupException.class)
        .hasMessage("lantern:3(1) has the parts 1 to 3");
  }

  @ParameterizedTest
  @NullSource
  @ValueSource(strings = {"", "Article 3"})
  void shouldRefuseWhatIsNoAddress(String address) {
    // when
    var thrown = catchThrowable(() -> lookup.read(address, null, asking));

    // then
    assertThat(thrown).isInstanceOf(InvalidLookupException.class);
  }

  @Test
  void shouldRefuseAnActOutsideTheLimitWithoutReadingIt() {
    // when
    var thrown = catchThrowable(() -> lookup.read("bell:1", null, asking));

    // then
    assertThat(thrown)
        .isInstanceOf(ActNotAllowedException.class)
        .hasMessage("bell:1 is outside the acts this question is limited to: lantern");
    then(provisions).shouldHaveNoInteractions();
  }
}
