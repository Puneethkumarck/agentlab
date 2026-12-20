package com.agentlab.repodesk.application.controller;

import com.agentlab.repodesk.domain.feedback.Downvoted;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

record TraceLink(String grafanaUrl) {

  private static final Duration MARGIN = Duration.ofMinutes(5);
  private static final String PANES =
      """
      {"run":{"datasource":"tempo","queries":[{"refId":"A",\
      "datasource":{"type":"tempo","uid":"tempo"},"queryType":"traceql",\
      "query":"{span.agentlab.run.id=\\"%s\\"}"}],\
      "range":{"from":"%d","to":"%d"}}}\
      """;

  String to(Downvoted answer) {
    var panes =
        PANES.formatted(
            answer.run(),
            answer.askedAt().minus(MARGIN).toEpochMilli(),
            answer.answeredAt().plus(MARGIN).toEpochMilli());
    return grafanaUrl
        + "/explore?schemaVersion=1&orgId=1&panes="
        + URLEncoder.encode(panes, StandardCharsets.UTF_8);
  }
}
