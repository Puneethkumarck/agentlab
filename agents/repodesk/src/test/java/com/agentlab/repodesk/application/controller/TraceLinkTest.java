package com.agentlab.repodesk.application.controller;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.platform.run.RunId;
import com.agentlab.repodesk.domain.feedback.Downvoted;

import tools.jackson.databind.json.JsonMapper;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

import org.junit.jupiter.api.Test;

class TraceLinkTest {

  private static final String START =
      "http://localhost:3000/explore?schemaVersion=1&orgId=1&panes=";
  private static final RunId RUN = RunId.random();

  @Test
  void shouldSearchForTheRunAroundItsTime() {
    // given
    var answer =
        new Downvoted(
            "C1",
            "1.2",
            "1.5",
            RUN,
            Instant.parse("2026-03-05T08:00:00Z"),
            Instant.parse("2026-03-05T08:01:00Z"),
            1);

    // when
    var link = new TraceLink("http://localhost:3000").to(answer);

    // then
    assertThat(link).startsWith(START).doesNotContain(" ");
    var pane =
        JsonMapper.builder()
            .build()
            .readTree(URLDecoder.decode(link.substring(START.length()), StandardCharsets.UTF_8))
            .get("run");
    assertThat(pane.at("/queries/0/query").asString())
        .isEqualTo("{span.agentlab.run.id=\"" + RUN + "\"}");
    assertThat(pane.at("/range/from").asString()).isEqualTo("1772697300000");
    assertThat(pane.at("/range/to").asString()).isEqualTo("1772697960000");
  }
}
