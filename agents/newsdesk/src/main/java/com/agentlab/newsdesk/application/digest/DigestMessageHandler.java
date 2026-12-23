package com.agentlab.newsdesk.application.digest;

import com.agentlab.newsdesk.application.controller.ErrorCodes;
import com.agentlab.newsdesk.domain.digest.DigestQuery;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.message.DigestMessage;
import com.agentlab.newsdesk.domain.message.MessageRecord;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.MessageStatus;
import com.agentlab.newsdesk.domain.message.MessageTelemetry;
import com.agentlab.newsdesk.domain.message.NewsChannel;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.newsdesk.domain.newsday.FeedGap;
import com.agentlab.platform.run.RunId;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import java.time.LocalDate;
import java.util.UUID;

import jakarta.annotation.PostConstruct;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class DigestMessageHandler {

  private final DigestHandler digests;
  private final NewsChannel channel;
  private final MessageRecordRepository records;
  private final MessageTelemetry telemetry;

  public DigestMessageResult post(LocalDate newsDay, MessageStarter startedBy) {
    var result = digests.digest(new DigestQuery(newsDay, null, false));
    var gaps = result.gaps().stream().map(FeedGap::feed).toList();
    return switch (result.run()) {
      case DigestRun.Answered answered ->
          post(
              new DigestMessage.Stories(newsDay, answered.digest(), gaps),
              startedBy,
              answered.runId());
      case DigestRun.NotFound notFound ->
          post(new DigestMessage.NoNews(newsDay, gaps), startedBy, notFound.runId());
      case DigestRun.InvalidAnswer invalid -> new DigestMessageResult.NoDigest(invalid);
      case DigestRun.Stopped stopped -> new DigestMessageResult.NoDigest(stopped);
    };
  }

  public DigestMessageResult postLine(DigestMessage line, MessageStarter startedBy) {
    return post(line, startedBy, null);
  }

  @PostConstruct
  void endInterrupted() {
    var interrupted = records.endInterrupted();
    interrupted.forEach(startedBy -> telemetry.ended(startedBy, MessageStatus.UNKNOWN));
    if (!interrupted.isEmpty()) {
      log.warn(
          "{} digest messages may or may not have reached Slack before a stop", interrupted.size());
    }
  }

  private DigestMessageResult post(
      DigestMessage message, MessageStarter startedBy, @Nullable RunId runId) {
    var record =
        new MessageRecord(UUID.randomUUID(), message.newsDay(), channel.id(), startedBy, runId);
    if (!begins(record)) {
      return new DigestMessageResult.SentBefore();
    }
    var posting = posted(message);
    logEnding(record, posting);
    try {
      records.end(record.id(), posting);
      telemetry.ended(startedBy, posting.status());
    } catch (RuntimeException failure) {
      log.error(
          "The digest message of {}, run {}, ended {}, which was not recorded",
          record.newsDay(),
          runOf(record),
          posting.status(),
          failure);
    }
    return new DigestMessageResult.Tried(runId, posting);
  }

  private boolean begins(MessageRecord record) {
    return switch (record.startedBy()) {
      case COMMAND -> {
        records.begin(record);
        yield true;
      }
      case JOB -> records.beginUnlessSent(record);
    };
  }

  private static String runOf(MessageRecord record) {
    var runId = record.runId();
    return runId == null ? "none" : runId.toString();
  }

  private static void logEnding(MessageRecord record, Posting posting) {
    switch (posting) {
      case Posting.Sent _ ->
          log.info("Digest message of {}, run {}, sent", record.newsDay(), runOf(record));
      case Posting.Refused(var reason, _) ->
          log.error(
              "{} Digest message of {}, run {}: {}",
              ErrorCodes.SLACK_REFUSED,
              record.newsDay(),
              runOf(record),
              reason);
      case Posting.Unknown(var reason, _) ->
          log.error(
              "{} The outcome of the digest message of {}, run {}, is unknown, and it is not sent again: {}",
              ErrorCodes.SLACK_OUTCOME_UNKNOWN,
              record.newsDay(),
              runOf(record),
              reason);
    }
  }

  private Posting posted(DigestMessage message) {
    try {
      return channel.post(message);
    } catch (RuntimeException failure) {
      log.error("Posting the digest message of {} failed", message.newsDay(), failure);
      return new Posting.Unknown(failure.toString(), 1);
    }
  }
}
