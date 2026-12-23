package com.agentlab.newsdesk.application.stream;

import com.agentlab.newsdesk.application.config.NewsChannelProperties;
import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.newsdesk.application.digest.DigestMessageHandler;
import com.agentlab.newsdesk.application.digest.DigestMessageResult;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotCapturedException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayNotReadyException;
import com.agentlab.newsdesk.domain.exceptions.NewsDayTooManyGapsException;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.platform.run.RunId;
import com.agentlab.platform.slack.SlackCalls;
import com.agentlab.platform.slack.SlackCommand;
import com.agentlab.platform.slack.SlackListener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class DigestCommandListener implements SlackListener {

  static final String EXAMPLE = "Type a news day after the command, such as `/digest 2026-02-10`.";

  private final DigestMessageHandler messages;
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
  public void starting() {
    messages.endInterrupted();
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
      return;
    }
    if (!newsChannel.channel().equals(command.channel())) {
      note(acknowledge, "This command works in <#" + newsChannel.channel() + "> only.");
      return;
    }
    var newsDay = newsDay(command.text());
    if (newsDay.isEmpty()) {
      note(acknowledge, EXAMPLE);
      return;
    }
    var day = newsDay.get();
    if (note(acknowledge, "Getting the digest of " + day + ". A new one takes a few minutes.")) {
      work.execute(() -> answer(command, day));
    }
  }

  private static Optional<LocalDate> newsDay(String text) {
    try {
      return Optional.of(LocalDate.parse(text.strip()));
    } catch (DateTimeParseException _) {
      return Optional.empty();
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

  private void answer(SlackCommand command, LocalDate day) {
    problemWith(day)
        .ifPresent(problem -> {
          try {
            slack.replyPrivately(command, problem);
          } catch (RuntimeException failure) {
            log.warn("The person who asked for {} was not told: {}", day, failure.getMessage());
          }
        });
  }

  private Optional<String> problemWith(LocalDate day) {
    try {
      return switch (messages.post(day, MessageStarter.COMMAND)) {
        case DigestMessageResult.Tried(var runId, var posting) -> problemWith(runId, posting);
        case DigestMessageResult.NoDigest(var run) -> Optional.of(withoutDigest(day, run));
      };
    } catch (NewsDayNotCapturedException
        | NewsDayNotReadyException
        | NewsDayTooManyGapsException
        | DigestStillRunningException refused) {
      log.info("Refused command: {}", refused.getMessage());
      return Optional.of(refused.getMessage() + ".");
    } catch (ModelUnavailableException failure) {
      log.error("{} Model unavailable past the fallback", ErrorCodes.MODEL_UNAVAILABLE, failure);
      return Optional.of(notBuilt(day, ErrorCodes.MODEL_UNAVAILABLE));
    } catch (RuntimeException failure) {
      log.error("{} Digest command failed", ErrorCodes.INTERNAL_ERROR, failure);
      return Optional.of(notBuilt(day, ErrorCodes.INTERNAL_ERROR));
    }
  }

  private static Optional<String> problemWith(RunId runId, Posting posting) {
    return switch (posting) {
      case Posting.Sent _ -> Optional.empty();
      case Posting.Refused(var reason) -> {
        log.error("{} Digest message of run {}: {}", ErrorCodes.SLACK_REFUSED, runId, reason);
        yield Optional.of(
            "The digest is ready, but Slack did not take the message ("
                + ErrorCodes.SLACK_REFUSED
                + "). Ask again later.");
      }
      case Posting.Unknown(var reason) -> {
        log.error(
            "{} The outcome of the digest message of run {} is unknown, and it is not sent again: {}",
            ErrorCodes.SLACK_OUTCOME_UNKNOWN,
            runId,
            reason);
        yield Optional.of(
            "Slack did not say whether it took the message ("
                + ErrorCodes.SLACK_OUTCOME_UNKNOWN
                + "). If the digest does not appear in the channel, ask again.");
      }
    };
  }

  private static String withoutDigest(LocalDate day, DigestRun run) {
    if (run instanceof DigestRun.NotFound) {
      return "There was no news in scope on " + day + ".";
    }
    var code = ErrorCodes.CODES.of(run.outcome()).orElse(ErrorCodes.INTERNAL_ERROR);
    log.warn("{} Run {} ended {}", code, run.runId(), run.outcome());
    return notBuilt(day, code);
  }

  private static String notBuilt(LocalDate day, String code) {
    return "The digest of " + day + " could not be built (" + code + "). Ask again later.";
  }
}
