package com.agentlab.repodesk.domain.feedback;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.channel.Reaction;
import com.agentlab.repodesk.domain.channel.SlackChannel;

import java.time.Instant;
import java.util.List;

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
  @Mock private SlackChannel slack;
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

  @Test
  void shouldLinkToEachDislikedAnswer() {
    // given
    var answer = new Disliked("C1", "1.2", "1.5", RunId.random(), Instant.EPOCH, Instant.EPOCH, 1);
    given(feedback.disliked()).willReturn(List.of(answer));
    given(slack.link("C1", "1.2", "1.5")).willReturn("https://acme.slack.com/1");

    // when
    var links = handler.dislikedWithLinks();

    // then
    assertThat(links).containsOnly(entry(answer, "https://acme.slack.com/1"));
  }
}
