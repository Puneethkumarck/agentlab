package com.agentlab.regulation.application.corpus;

import static com.agentlab.regulation.test.fixtures.ActFixtures.act;
import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.agentlab.regulation.domain.corpus.CorpusFiles;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.corpus.ListedActs;
import com.agentlab.regulation.domain.exceptions.CorpusUnreadableException;
import com.agentlab.regulation.domain.exceptions.LawsNotLoadedException;
import com.agentlab.regulation.domain.search.Embedding;
import com.agentlab.regulation.domain.search.SearchEntry;
import com.agentlab.regulation.domain.search.SearchableAct;
import com.agentlab.regulation.domain.search.TextEmbedder;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CorpusHandlerTest {

  @Mock private CorpusFiles files;
  @Mock private TextEmbedder embedder;
  @Mock private CorpusRepository repository;
  @Mock private CorpusReadiness readiness;
  @InjectMocks private CorpusHandler handler;

  @Test
  void shouldGiveTheRepositoryTheHashAndAWayToReadTheActsWithTheirVectors() {
    // given
    var act = act("lamps");
    var text = "Scope\nText of lamps:1(1)";
    var embedding = new Embedding(List.of(0.5f, 0.25f));
    given(files.hash()).willReturn("a hash");
    given(files.read()).willReturn(List.of(act));
    given(embedder.version()).willReturn("a model");
    given(embedder.fits(text)).willReturn(true);
    given(embedder.embedProvisions(List.of(text))).willReturn(List.of(embedding));

    // when
    handler.load();

    // then
    ArgumentCaptor<Supplier<List<SearchableAct>>> read = ArgumentCaptor.captor();
    then(repository)
        .should()
        .replaceUnlessStored(
            assertArg(hash ->
                assertThat(hash)
                    .isEqualTo("files a hash, search texts 2, embedding model a model")),
            read.capture());
    assertThat(read.getValue().get())
        .containsExactly(
            new SearchableAct(
                act,
                Map.of(
                    act.provisions().get(1).address(), new SearchEntry(text, List.of(embedding)))));
  }

  @Test
  void shouldGiveALongTextTheVectorOfEachOfItsPieces() {
    // given
    var act = act("lamps");
    var first = new Embedding(List.of(1f, 0f));
    var second = new Embedding(List.of(0f, 1f));
    given(files.read()).willReturn(List.of(act));
    given(files.hash()).willReturn("a hash");
    given(embedder.version()).willReturn("a model");
    given(embedder.fits("Scope\nText of lamps:1(1)")).willReturn(false);
    given(embedder.fits("Scope\nText of")).willReturn(true);
    given(embedder.fits("Scope\nlamps:1(1)")).willReturn(true);
    given(embedder.embedProvisions(List.of("Scope\nText of", "Scope\nlamps:1(1)")))
        .willReturn(List.of(first, second));

    // when
    handler.load();

    // then
    ArgumentCaptor<Supplier<List<SearchableAct>>> read = ArgumentCaptor.captor();
    then(repository)
        .should()
        .replaceUnlessStored(
            assertArg(hash ->
                assertThat(hash)
                    .isEqualTo("files a hash, search texts 2, embedding model a model")),
            read.capture());
    assertThat(read.getValue().get().getFirst().entries())
        .containsExactly(
            Map.entry(
                act.provisions().get(1).address(),
                new SearchEntry("Scope\nText of lamps:1(1)", List.of(first, second))));
  }

  @Test
  void shouldListTheActsTheRepositoryHoldsAndTheLocalOnesOfTheManifest() {
    // given
    var held = List.of(new HeldAct(details("lamps"), 2));
    var local = List.of(details("chimes"));
    given(repository.heldActs()).willReturn(held);
    given(files.localActs()).willReturn(local);
    handler.load();

    // when
    var acts = handler.acts();

    // then
    assertThat(acts).isEqualTo(new ListedActs(held, local));
  }

  @Test
  void shouldGoOnListingTheLocalActsOfTheStartWhenTheManifestChanges() {
    // given
    var local = List.of(details("chimes"));
    given(files.localActs()).willReturn(local).willThrow(new IllegalStateException("half saved"));
    handler.load();

    // when
    var acts = handler.acts();

    // then
    assertThat(acts).isEqualTo(new ListedActs(List.of(), local));
  }

  @Test
  void shouldListNoActsUntilTheyAreStored() {
    // given
    var tooEarly = LawsNotLoadedException.of();
    willThrow(tooEarly).given(readiness).refuseUntilStored();

    // when
    var thrown = catchThrowable(handler::acts);

    // then
    assertThat(thrown).isSameAs(tooEarly);
    then(repository).shouldHaveNoInteractions();
  }

  @Test
  void shouldStoreNothingWhenTheFolderCannotBeTrusted() {
    // given
    var changed = CorpusUnreadableException.changed(Path.of("corpus/act.xhtml"));
    given(files.hash()).willThrow(changed);

    // when
    var thrown = catchThrowable(handler::load);

    // then
    assertThat(thrown).isSameAs(changed);
    then(repository).shouldHaveNoInteractions();
  }
}
