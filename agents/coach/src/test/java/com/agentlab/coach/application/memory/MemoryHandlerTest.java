package com.agentlab.coach.application.memory;

import static com.agentlab.coach.test.fixtures.MemoryFixtures.memory;
import static com.agentlab.coach.test.fixtures.SessionFixtures.ADA;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;

import com.agentlab.coach.domain.exceptions.MemoryNotFoundException;
import com.agentlab.coach.domain.exceptions.TurnInProgressException;
import com.agentlab.coach.domain.memory.MemoryRepository;
import com.agentlab.coach.domain.review.ReviewRepository;
import com.agentlab.coach.domain.session.StudySessionRepository;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MemoryHandlerTest {

  private static final UUID ID = new UUID(2, 1);

  @Mock private MemoryRepository memories;
  @Mock private StudySessionRepository sessions;
  @Mock private ReviewRepository reviews;
  @InjectMocks private MemoryHandler handler;

  @Test
  void shouldListTheLearnersMemories() {
    // given
    var evenings = memory(1, "Studies in the evenings");
    given(memories.all(ADA)).willReturn(List.of(evenings));

    // when
    var listed = handler.list(ADA);

    // then
    assertThat(listed).containsExactly(evenings);
  }

  @Test
  void shouldDeleteAMemory() {
    // given
    given(memories.delete(ADA, ID)).willReturn(true);

    // when / then
    assertThatCode(() -> handler.delete(ADA, ID)).doesNotThrowAnyException();
  }

  @Test
  void shouldSayThatThereIsNoMemoryToDelete() {
    // given
    given(memories.delete(ADA, ID)).willReturn(false);

    // when / then
    assertThatThrownBy(() -> handler.delete(ADA, ID))
        .isInstanceOf(MemoryNotFoundException.class)
        .hasMessage("The learner has no memory " + ID);
  }

  @Test
  void shouldDeleteSessionsAndMemories() {
    // when
    handler.deleteEverything(ADA);

    // then
    then(sessions).should().deleteAll(ADA);
    then(memories).should().deleteAll(ADA);
    then(reviews).should().deleteAll(ADA);
  }

  @Test
  void shouldKeepTheMemoriesWhenATurnRuns() {
    // given
    var busy = TurnInProgressException.of(new UUID(0, 1));
    willThrow(busy).given(sessions).deleteAll(ADA);

    // when
    var thrown = catchThrowable(() -> handler.deleteEverything(ADA));

    // then
    assertThat(thrown).isEqualTo(busy);
    then(memories).shouldHaveNoInteractions();
    then(reviews).shouldHaveNoInteractions();
  }
}
