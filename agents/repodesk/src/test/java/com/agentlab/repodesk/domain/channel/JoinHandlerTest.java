package com.agentlab.repodesk.domain.channel;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class JoinHandlerTest {

  private static final String AGENT = "U9";
  private static final Reply LINE = Reply.of("Hi!");

  @Mock private SlackChannel channel;
  @Mock private ReplyWriter writer;
  @Mock private Screener screener;
  @InjectMocks private JoinHandler handler;

  @Test
  void shouldIntroduceItselfWhenTheAgentJoins() {
    // given
    given(channel.agentId()).willReturn(AGENT);
    given(writer.introduce()).willReturn(LINE);

    // when
    handler.handle("C1", AGENT);

    // then
    then(channel).should().announce("C1", LINE);
  }

  @Test
  void shouldAskForMentionsWhenNothingIsScreened() {
    // given
    var mentionsOnly = new JoinHandler(channel, writer, null);
    given(channel.agentId()).willReturn(AGENT);
    given(writer.introduceForMentions()).willReturn(LINE);

    // when
    mentionsOnly.handle("C1", AGENT);

    // then
    then(channel).should().announce("C1", LINE);
  }

  @Test
  void shouldSayNothingWhenSomeoneElseJoins() {
    // given
    given(channel.agentId()).willReturn(AGENT);

    // when
    handler.handle("C1", "U1");

    // then
    then(channel).shouldHaveNoMoreInteractions();
    then(writer).shouldHaveNoInteractions();
  }
}
