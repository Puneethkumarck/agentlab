package com.agentlab.regulation.domain.search;

import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static com.agentlab.regulation.test.fixtures.ProvisionTextFixtures.heldProvision;
import static com.agentlab.regulation.test.fixtures.SearchFixtures.result;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.exceptions.ProvisionNotHeldException;
import com.agentlab.regulation.domain.exceptions.UnknownActException;
import com.agentlab.regulation.test.fixtures.SearchFixtures;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProvisionLookupTest {

  @Mock private CorpusRepository repository;
  @Mock private TextEmbedder embedder;
  @Mock private ProvisionSearch provisions;
  @InjectMocks private ProvisionLookup lookup;

  @ParameterizedTest
  @ValueSource(strings = {"", "lamps", "lamps,bells"})
  void shouldSearchWithTheVectorOfTheWords(String acts) {
    // given
    var query = new SearchQuery("stock", acts.isEmpty() ? List.of() : List.of(acts.split(",")), 5);
    var embedding = new Embedding(List.of(1f, 0f));
    var results = List.of(result("lamps:1(1)"));
    given(repository.heldActs())
        .willReturn(List.of(new HeldAct(details("lamps"), 2), new HeldAct(details("bells"), 2)));
    given(embedder.fitsSearch("stock")).willReturn(true);
    given(embedder.embedSearch("stock")).willReturn(embedding);
    given(provisions.search(query, embedding)).willReturn(results);

    // when
    var found = lookup.search(query);

    // then
    assertThat(found).isEqualTo(results);
  }

  @Test
  void shouldRefuseAnActThatIsNotHeld() {
    // given
    given(repository.heldActs()).willReturn(List.of(new HeldAct(details("lamps"), 2)));
    var query = new SearchQuery("stock", List.of("lamps", "psd2"), 5);

    // when
    var thrown = catchThrowable(() -> lookup.search(query));

    // then
    assertThat(thrown)
        .isInstanceOf(UnknownActException.class)
        .hasMessage("Not held: psd2. The acts held are: lamps");
    then(provisions).shouldHaveNoInteractions();
  }

  @Test
  void shouldGiveWholeEachResultThatStillFits() {
    // given
    var query = new SearchQuery("stock", List.of(), 3);
    var embedding = new Embedding(List.of(1f, 0f));
    var found = Stream.of("aaaa", "bbbbbbbb", "cc").map(SearchFixtures::saying).toList();
    given(embedder.fitsSearch("stock")).willReturn(true);
    given(embedder.embedSearch("stock")).willReturn(embedding);
    given(provisions.search(query, embedding)).willReturn(found);
    found.forEach(result ->
        given(repository.withAllBelow(result.address()))
            .willReturn(List.of(heldProvision(result.address().toString(), result.text()))));

    // when
    var results = lookup.find(query, 6);

    // then
    assertThat(results).extracting(FoundProvision::result).isEqualTo(found);
    assertThat(results)
        .extracting(result -> result.whole() == null ? null : result.whole().text())
        .containsExactly("aaaa", null, "cc");
  }

  @Test
  void shouldReadAProvisionWithTheOnesAbove() {
    // given
    var address = ProvisionAddress.parse("lamps:1(1)");
    var held = List.of(heldProvision("lamps:1(1)", "Each lamp shall be safe."));
    var above = List.of(heldProvision("lamps:1", "Safety"));
    given(repository.withAllBelow(address)).willReturn(held);
    given(repository.above(address)).willReturn(above);

    // when
    var reading = lookup.read(address);

    // then
    assertThat(reading.text().provision()).isEqualTo(held.getFirst());
    assertThat(reading.above()).isEqualTo(above);
  }

  @Test
  void shouldRefuseToReadWhatIsNotHeld() {
    // given
    var address = ProvisionAddress.parse("lamps:99");
    given(repository.withAllBelow(address)).willReturn(List.of());

    // when
    var thrown = catchThrowable(() -> lookup.read(address));

    // then
    assertThat(thrown)
        .isInstanceOf(ProvisionNotHeldException.class)
        .hasMessage("No provision has the address lamps:99");
  }
}
