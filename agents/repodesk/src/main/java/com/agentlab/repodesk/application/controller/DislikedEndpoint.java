package com.agentlab.repodesk.application.controller;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.feedback.Disliked;
import com.agentlab.repodesk.domain.feedback.FeedbackHandler;

import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.boot.actuate.endpoint.annotation.Endpoint;
import org.springframework.boot.actuate.endpoint.annotation.ReadOperation;
import org.springframework.stereotype.Component;

@Component
@Endpoint(id = "disliked")
public class DislikedEndpoint {

  private static final DateTimeFormatter MINUTE =
      DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm 'UTC'", Locale.ROOT).withZone(ZoneOffset.UTC);

  private final FeedbackHandler feedback;
  private final TraceLink traces;

  public DislikedEndpoint(FeedbackHandler feedback, RepodeskProperties properties) {
    this.feedback = feedback;
    this.traces = new TraceLink(properties.feedback().grafanaUrl());
  }

  @ReadOperation(produces = "text/plain;charset=UTF-8")
  public String disliked() {
    var answers = feedback.dislikedWithLinks();
    return answers.isEmpty()
        ? "No answer has a 👎.\n"
        : answers.entrySet().stream()
            .map(answer -> line(answer.getKey(), answer.getValue()))
            .collect(Collectors.joining("\n"));
  }

  private String line(Disliked answer, String thread) {
    return """
    %s  👎 %d
      thread %s
      trace  %s
    """
        .formatted(MINUTE.format(answer.answeredAt()), answer.people(), thread, traces.to(answer));
  }
}
