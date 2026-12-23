package com.agentlab.newsdesk.application.stream;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.newsdesk.application.digest.DigestCommandHandler;
import com.agentlab.platform.slack.SlackCalls;
import com.agentlab.platform.slack.SlackCommand;
import com.agentlab.platform.slack.SlackListener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DigestCommandListener implements SlackListener {

  private static final String COMMAND = "/digest";
  private static final String EXAMPLE =
      "Type `/digest` for the newest digest, or add a news day, such as `/digest 2026-02-10`.";

  private final DigestCommandHandler commands;
  private final SlackCalls slack;
  private final NewsChannelProperties newsChannel;
  private final ExecutorService work = Executors.newVirtualThreadPerTaskExecutor();

  private volatile boolean stopping;

  @Override
  public List<String> missingSettings() {
    return newsChannel.isMissing() ? List.of(NewsChannelProperties.VARIABLE) : List.of();
  }

  @Override
  public String notConnectedCode() {
    return ErrorCodes.SLACK_NOT_CONNECTED;
  }

  @Override
  public void stopping() {
    stopping = true;
  }

  @Override
  public void stopped() {
    work.shutdownNow();
  }

  @Override
  public void command(SlackCommand command, Consumer<String> acknowledge) {
    if (stopping) {
      note(acknowledge, "The news desk is stopping. Ask again in a minute.");
      return;
    }
    if (!COMMAND.equals(command.name())) {
      note(acknowledge, "The news desk knows only the command `" + COMMAND + "`.");
      return;
    }
    if (!newsChannel.channel().equals(command.channel())) {
      note(acknowledge, "This command works in <#" + newsChannel.channel() + "> only.");
      return;
    }
    switch (RequestedDay.in(command.text())) {
      case RequestedDay.Newest _ -> start(command, null, "the newest digest", acknowledge);
      case RequestedDay.On(var day) -> start(command, day, "the digest of " + day, acknowledge);
      case RequestedDay.Unreadable _ -> note(acknowledge, EXAMPLE);
    }
  }

  private void start(
      SlackCommand command, @Nullable LocalDate day, String what, Consumer<String> acknowledge) {
    if (note(acknowledge, "Getting " + what + ". A new one takes a few minutes.")) {
      work.execute(() -> commands.handle(day, problem -> slack.replyPrivately(command, problem)));
    }
  }

  private static boolean note(Consumer<String> acknowledge, String text) {
    try {
      acknowledge.accept(text);
      return true;
    } catch (RuntimeException failure) {
      log.warn("A digest command was not acknowledged, so nothing was started", failure);
      return false;
    }
  }
}
