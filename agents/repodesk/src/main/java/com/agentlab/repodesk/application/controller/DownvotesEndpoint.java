package com.agentlab.repodesk.application.controller;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.channel.SlackChannel;
import com.agentlab.repodesk.domain.feedback.Downvoted;
import com.agentlab.repodesk.domain.feedback.FeedbackRepository;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

@Component
@Endpoint(id = "downvotes")
public class DownvotesEndpoint {

  private static final DateTimeFormatter MINUTE =
      DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);

  private final FeedbackRepository feedback;
  private final SlackChannel slack;
  private final TraceLink traces;

  public DownvotesEndpoint(
      FeedbackRepository feedback, SlackChannel slack, RepodeskProperties properties) {
    this.feedback = feedback;
    this.slack = slack;
    this.traces = new TraceLink(properties.feedback().grafanaUrl());
  }

  @ReadOperation(produces = "text/plain;charset=UTF-8")
  public String downvotes() {
    var answers = feedback.downvoted();
    return answers.isEmpty()
        ? "No answer has a 👎.\n"
        : answers.stream().map(this::line).collect(Collectors.joining("\n"));
  }

  private String line(Downvoted answer) {
    return """
    %s  👎 %d
      thread %s
      trace  %s
    """
        .formatted(
            MINUTE.format(answer.answeredAt()),
            answer.people(),
            slack.link(answer.channel(), answer.thread(), answer.reply()),
            traces.to(answer));
  }
}
