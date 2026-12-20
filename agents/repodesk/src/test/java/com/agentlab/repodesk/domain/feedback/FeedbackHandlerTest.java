package com.agentlab.repodesk.domain.feedback;

import static org.mockito.BDDMockito.then;

import com.agentlab.repodesk.domain.channel.Reaction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FeedbackHandlerTest {

  private static final Reaction DOWN = new Reaction("C1", "1.5", "U1", "-1");
  private static final Reaction PARTY = new Reaction("C1", "1.5", "U1", "tada");

  @Mock private FeedbackRepository feedback;
  @InjectMocks private FeedbackHandler handler;

  @Test
  void shouldSaveAThumb() {
    // when
    handler.add(DOWN);

    // then
    then(feedback).should().save(DOWN, Thumb.DOWN);
  }

  @Test
  void shouldRemoveAThumb() {
    // when
    handler.remove(DOWN);

    // then
    then(feedback).should().remove(DOWN, Thumb.DOWN);
  }

  @Test
  void shouldNotSaveAnotherEmoji() {
    // when
    handler.add(PARTY);

    // then
    then(feedback).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotRemoveAnotherEmoji() {
    // when
    handler.remove(PARTY);

    // then
    then(feedback).shouldHaveNoInteractions();
  }
}
