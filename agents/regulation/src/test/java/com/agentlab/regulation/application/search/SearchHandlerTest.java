package com.agentlab.regulation.application.search;

import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static com.agentlab.regulation.test.fixtures.SearchFixtures.result;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.exceptions.UnknownActException;
import com.agentlab.regulation.domain.search.Embedding;
import com.agentlab.regulation.domain.search.ProvisionSearch;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.TextEmbedder;

import java.util.List;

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
class SearchHandlerTest {

  @Mock private CorpusRepository repository;
  @Mock private TextEmbedder embedder;
  @Mock private ProvisionSearch provisions;
  @InjectMocks private SearchHandler handler;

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
    var found = handler.search(query);

    // then
    assertThat(found).isEqualTo(results);
  }

  @Test
  void shouldRefuseAnActThatIsNotHeld() {
    // given
    given(repository.heldActs()).willReturn(List.of(new HeldAct(details("lamps"), 2)));
    var query = new SearchQuery("stock", List.of("lamps", "psd2"), 5);

    // when
    var thrown = catchThrowable(() -> handler.search(query));

    // then
    assertThat(thrown)
        .isInstanceOf(UnknownActException.class)
        .hasMessage("Not held: psd2. The acts held are: lamps");
    then(provisions).shouldHaveNoInteractions();
  }
}
