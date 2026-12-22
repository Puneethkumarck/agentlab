package com.agentlab.regulation.application.corpus;

import static com.agentlab.regulation.test.fixtures.ActFixtures.act;
import static com.agentlab.regulation.test.fixtures.ActFixtures.details;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.assertArg;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.regulation.domain.corpus.Act;
import com.agentlab.regulation.domain.corpus.CorpusFiles;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.corpus.HeldAct;
import com.agentlab.regulation.domain.exceptions.CorpusUnreadableException;

import java.nio.file.Path;
import java.util.List;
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
  @Mock private CorpusRepository repository;
  @InjectMocks private CorpusHandler handler;

  @Test
  void shouldGiveTheRepositoryTheHashAndAWayToReadTheActs() {
    // given
    var acts = List.of(act("lamps"));
    given(files.hash()).willReturn("a hash");
    given(files.read()).willReturn(acts);

    // when
    handler.load();

    // then
    ArgumentCaptor<Supplier<List<Act>>> read = ArgumentCaptor.captor();
    then(repository)
        .should()
        .replaceUnlessStored(
            assertArg(hash -> assertThat(hash).isEqualTo("a hash")), read.capture());
    assertThat(read.getValue().get()).isEqualTo(acts);
  }

  @Test
  void shouldListTheActsTheRepositoryHolds() {
    // given
    var held = List.of(new HeldAct(details("lamps"), 2));
    given(repository.heldActs()).willReturn(held);

    // when
    var acts = handler.heldActs();

    // then
    assertThat(acts).isEqualTo(held);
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
