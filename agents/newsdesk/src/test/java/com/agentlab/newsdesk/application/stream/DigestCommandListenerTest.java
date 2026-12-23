package com.agentlab.newsdesk.application.stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.then;
import static org.mockito.Mockito.timeout;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.application.digest.DigestCommandHandler;
import com.agentlab.platform.slack.SlackCalls;
import com.agentlab.platform.slack.SlackCommand;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.function.Consumer;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DigestCommandListenerTest {

  private static final String CHANNEL = "C0NEWS001";
  private static final String DAY = "2026-02-10";

  private final ArrayList<String> notes = new ArrayList<>();

  @Mock private DigestCommandHandler commands;
  @Mock private SlackCalls slack;
  @Captor private ArgumentCaptor<LocalDate> day;
  @Captor private ArgumentCaptor<Consumer<String>> tellPrivately;

  private DigestCommandListener listener;

  @BeforeEach
  void listen() {
    listener =
        new DigestCommandListener(commands, slack, new NewsChannelProperties(CHANNEL, 20, 4));
  }

  @Test
  void shouldHandOnTheDayOnceTheCommandIsNoted() {
    // when
    listener.command(new SlackCommand("/digest", DAY, CHANNEL, "address"), notes::add);

    // then
    then(commands).should(timeout(2000)).handle(day.capture(), tellPrivately.capture());
    assertThat(day.getValue()).isEqualTo(LocalDate.parse(DAY));
    assertThat(notes)
        .containsExactly("Getting the digest of 2026-02-10. A new one takes a few minutes.");
  }

  @Test
  void shouldSayThatItIsStoppingAndStartNothing() {
    // given
    listener.stopping();

    // when
    listener.command(new SlackCommand("/digest", DAY, CHANNEL, "address"), notes::add);

    // then
    assertThat(notes).containsExactly("The news desk is stopping. Ask again in a minute.");
    then(commands).shouldHaveNoInteractions();
  }

  @Test
  void shouldStartNothingForAnotherCommand() {
    // when
    listener.command(new SlackCommand("/deploy", DAY, CHANNEL, "address"), notes::add);

    // then
    assertThat(notes).containsExactly("The news desk knows only the command `/digest`.");
    then(commands).shouldHaveNoInteractions();
  }

  @Test
  void shouldStartNothingWhenTheNoteWasNotSent() {
    // when
    listener.command(
        new SlackCommand("/digest", DAY, CHANNEL, "address"),
        _ -> {
          throw new IllegalStateException("closed");
        });

    // then
    then(commands).shouldHaveNoInteractions();
  }
}
