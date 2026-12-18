package com.agentlab.platform;

import static lombok.AccessLevel.PRIVATE;
import static org.assertj.core.api.Assertions.assertThat;

import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import io.opentelemetry.sdk.logs.data.LogRecordData;
import io.opentelemetry.sdk.testing.exporter.InMemoryLogRecordExporter;
import lombok.NoArgsConstructor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@NoArgsConstructor(access = PRIVATE)
public final class TestUtils {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  public static JsonNode onlyJson(ListAppender<ILoggingEvent> appender) {
    assertThat(appender.list).hasSize(1);
    return JSON.readTree(appender.list.getFirst().getFormattedMessage());
  }

  public static LogRecordData onlyRecord(InMemoryLogRecordExporter exporter) {
    assertThat(exporter.getFinishedLogRecordItems()).hasSize(1);
    return exporter.getFinishedLogRecordItems().getFirst();
  }
}
