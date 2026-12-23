package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.application.config.DailyDigestProperties;
import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.newsdesk.domain.exceptions.DigestStillRunningException;
import com.agentlab.newsdesk.domain.exceptions.ModelUnavailableException;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.NewsChannel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DailyDigestHandler {

  private final DigestMessageHandler messages;
  private final MessageRecordRepository records;
  private final RecentNewsDays recent;
  private final NewsChannel channel;
  private final DailyDigestProperties properties;
  private final Clock clock;

  public void sendNext() {
    var now = clock.instant().atOffset(ZoneOffset.UTC);
    if (!channel.isSetUp() || now.toLocalTime().isBefore(properties.notBefore())) {
      return;
    }
    recent.before(now.toLocalDate()).stream()
        .filter(day -> !records.isSent(day) && recent.canBeAskedFor(day))
        .findFirst()
        .ifPresent(this::send);
  }

  private void send(LocalDate day) {
    try {
      switch (messages.post(day, MessageStarter.JOB)) {
        case DigestMessageResult.Tried(var runId, var posting) ->
            log.info("Daily message of {}, run {}: {}", day, runId, posting.status());
        case DigestMessageResult.NoDigest(var run) ->
            log.error(
                "{} No daily message of {}: run {} ended {}",
                ErrorCodes.CODES.of(run.outcome()).orElse(ErrorCodes.INTERNAL_ERROR),
                day,
                run.runId(),
                run.outcome());
        case DigestMessageResult.SentBefore _ ->
            log.info("No daily message of {}: somebody just asked for it", day);
      }
    } catch (DigestStillRunningException running) {
      log.info("No daily message of {} yet: {}", day, running.getMessage());
    } catch (ModelUnavailableException failure) {
      log.error("{} No daily message of {}", ErrorCodes.MODEL_UNAVAILABLE, day, failure);
    }
  }
}
