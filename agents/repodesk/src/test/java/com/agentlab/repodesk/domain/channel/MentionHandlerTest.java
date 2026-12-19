package com.agentlab.repodesk.domain.channel;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.inOrder;

import com.agentlab.repodesk.domain.exceptions.SlackClientException;

import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class MentionHandlerTest {

  private static final MessageRef MESSAGE = new MessageRef("C1", "1766142000.000100", null);
  private static final Mention MENTION = new Mention(MESSAGE, false, false, false);
  private static final SlackClientException REFUSED =
      SlackClientException.refused("chat.postMessage", "is_archived");

  @Mock private SlackChannel channel;
  @InjectMocks private MentionHandler handler;

  static Stream<Mention> ignoredMentions() {
    return Stream.of(
        new Mention(MESSAGE, true, false, false),
        new Mention(MESSAGE, false, true, false),
        new Mention(MESSAGE, false, false, true));
  }

  @Test
  void shouldShowWorkingThenReplyThenClearIt() {
    // when
    handler.handle(MENTION);

    // then
    var order = inOrder(channel);
    then(channel).should(order).showWorking(MESSAGE);
    then(channel).should(order).reply(MESSAGE, MentionHandler.REPLY);
    then(channel).should(order).clearWorking(MESSAGE);
  }

  @ParameterizedTest
  @MethodSource("ignoredMentions")
  void shouldDoNothingForMentionsFromBotsEditsAndDirectMessages(Mention mention) {
    // when
    handler.handle(mention);

    // then
    then(channel).shouldHaveNoInteractions();
  }

  @Test
  void shouldReplyWhenReactionFails() {
    // given
    willThrow(REFUSED).given(channel).showWorking(MESSAGE);

    // when
    handler.handle(MENTION);

    // then
    then(channel).should().reply(MESSAGE, MentionHandler.REPLY);
  }

  @Test
  void shouldKeepWorkingMarkWhenReplyFails() {
    // given
    willThrow(REFUSED).given(channel).reply(MESSAGE, MentionHandler.REPLY);

    // when/then
    assertThatThrownBy(() -> handler.handle(MENTION)).isSameAs(REFUSED);
    then(channel).should().showWorking(MESSAGE);
    then(channel).shouldHaveNoMoreInteractions();
  }
}
