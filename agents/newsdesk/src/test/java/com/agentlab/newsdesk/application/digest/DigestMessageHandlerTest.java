package com.agentlab.newsdesk.application.digest;

import static com.agentlab.newsdesk.test.fixtures.DigestFixtures.digestOf;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.mockito.BDDMockito.willThrow;
import static org.mockito.Mockito.never;

import com.agentlab.newsdesk.domain.digest.DigestQuery;
import com.agentlab.newsdesk.domain.digest.DigestResult;
import com.agentlab.newsdesk.domain.digest.DigestRun;
import com.agentlab.newsdesk.domain.message.DigestMessage;
import com.agentlab.newsdesk.domain.message.MessageRecord;
import com.agentlab.newsdesk.domain.message.MessageRecordRepository;
import com.agentlab.newsdesk.domain.message.MessageStarter;
import com.agentlab.newsdesk.domain.message.MessageStatus;
import com.agentlab.newsdesk.domain.message.MessageTelemetry;
import com.agentlab.newsdesk.domain.message.NewsChannel;
import com.agentlab.newsdesk.domain.message.Posting;
import com.agentlab.platform.run.RunId;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class DigestMessageHandlerTest {

  private static final LocalDate DAY = LocalDate.parse("2026-02-10");
  private static final DigestRun.Answered RUN = new DigestRun.Answered(RunId.random(), digestOf(0));

  @Mock private DigestHandler digests;
  @Mock private NewsChannel channel;
  @Mock private MessageRecordRepository records;
  @Mock private MessageTelemetry telemetry;
  @Captor private ArgumentCaptor<UUID> id;
  @Captor private ArgumentCaptor<MessageRecord> record;
  @Captor private ArgumentCaptor<Posting> posting;
  @InjectMocks private DigestMessageHandler handler;

  @BeforeEach
  void digestIsReady() {
    given(digests.digest(new DigestQuery(DAY, null, false)))
        .willReturn(new DigestResult(RUN, null, Instant.EPOCH, List.of()));
    given(channel.id()).willReturn("C1");
  }

  @Test
  void shouldEndAsUnknownWhenPostingFailsInAnUnforeseenWay() {
    // given
    var failure = new IllegalStateException("unreadable answer");
    given(channel.post(new DigestMessage.Stories(DAY, RUN.digest(), List.of()))).willThrow(failure);

    // when
    var result = handler.post(DAY, MessageStarter.COMMAND);

    // then
    var unknown = new Posting.Unknown(failure.toString(), 1);
    assertThat(result).isEqualTo(new DigestMessageResult.Tried(RUN.runId(), unknown));
    then(records).should().end(id.capture(), posting.capture());
    assertThat(posting.getValue()).isEqualTo(unknown);
    then(telemetry).should().ended(MessageStarter.COMMAND, MessageStatus.UNKNOWN);
  }

  @Test
  void shouldStillSayThatItWasSentWhenTheEndingIsNotRecorded() {
    // given
    var sent = new Posting.Sent("1.1", 1);
    given(channel.post(new DigestMessage.Stories(DAY, RUN.digest(), List.of()))).willReturn(sent);
    willThrow(new IllegalStateException("database away"))
        .given(records)
        .end(id.capture(), posting.capture());

    // when
    var result = handler.post(DAY, MessageStarter.COMMAND);

    // then
    assertThat(result).isEqualTo(new DigestMessageResult.Tried(RUN.runId(), sent));
    then(telemetry).shouldHaveNoInteractions();
  }

  @Test
  void shouldNotPostForTheJobWhenTheDayWasSentMeanwhile() {
    // given
    given(records.beginUnlessSent(record.capture())).willReturn(false);

    // when
    var result = handler.post(DAY, MessageStarter.JOB);

    // then
    assertThat(result).isEqualTo(new DigestMessageResult.SentBefore());
    then(channel).should(never()).post(new DigestMessage.Stories(DAY, RUN.digest(), List.of()));
    then(telemetry).shouldHaveNoInteractions();
  }
}
