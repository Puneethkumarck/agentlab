package com.agentlab.regulation.application.corpus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.regulation.domain.corpus.CorpusFiles;
import com.agentlab.regulation.domain.corpus.CorpusRepository;
import com.agentlab.regulation.domain.exceptions.CorpusUnreadableException;

import java.nio.file.Path;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CorpusHandlerTest {

  @Mock private CorpusFiles files;
  @Mock private CorpusRepository repository;
  @InjectMocks private CorpusHandler handler;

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
