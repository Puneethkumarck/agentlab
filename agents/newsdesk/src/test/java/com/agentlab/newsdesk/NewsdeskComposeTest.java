package com.agentlab.newsdesk;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class NewsdeskComposeTest {

  private static final YAMLMapper YAML = new YAMLMapper();
  private static final JsonNode SERVICE =
      YAML.readTree(Path.of("../../compose.yaml").toFile()).at("/services/newsdesk");

  @Test
  void shouldCheckHealthThroughTheReadinessProbe() {
    // when
    var test = YAML.convertValue(SERVICE.at("/healthcheck/test"), String[].class);

    // then
    assertThat(test)
        .containsExactly(
            "CMD",
            "bash",
            "-c",
            "exec 3<>/dev/tcp/127.0.0.1/8080"
                + " && printf 'GET /actuator/health/readiness HTTP/1.0\\r\\n\\r\\n' >&3"
                + " && grep -q '\"status\":\"UP\"' <&3");
  }

  @Test
  void shouldHoldOnlyItsKeysSlackSettingsPostgresAndTheOtlpSettings() {
    // given
    var expected =
        Map.of(
            "ANTHROPIC_API_KEY", "${ANTHROPIC_API_KEY:-}",
            "NEWSDESK_SLACK_APP_TOKEN", "${NEWSDESK_SLACK_APP_TOKEN:-}",
            "NEWSDESK_SLACK_BOT_TOKEN", "${NEWSDESK_SLACK_BOT_TOKEN:-}",
            "NEWSDESK_SLACK_CHANNEL", "${NEWSDESK_SLACK_CHANNEL:-}",
            "NEWSDESK_CORPUS_DIR", "/corpus",
            "DATABASE_HOST", "postgres",
            "DATABASE_PASSWORD", "${DATABASE_PASSWORD:-agentlab}",
            "AGENTLAB_OTLP_ENABLED", "true",
            "OTEL_EXPORTER_OTLP_ENDPOINT", "http://lgtm:4318");

    // when
    var environment = YAML.convertValue(SERVICE.get("environment"), Map.class);

    // then
    assertThat(environment).isEqualTo(expected);
  }

  @Test
  void shouldReadOnlyTheCapturesOfTheNamedCorpusOrTheFixtureDays() {
    // given
    var expected =
        Map.of(
            "type", "bind",
            "source", "${NEWSDESK_CORPUS_DIR:-./agents/newsdesk/fixture-days}/captures",
            "target", "/corpus/captures",
            "read_only", true,
            "bind", Map.of("create_host_path", false));

    // when
    var volumes = YAML.convertValue(SERVICE.get("volumes"), List.class);

    // then
    assertThat(volumes).isEqualTo(List.of(expected));
    assertThat(Path.of("fixture-days/captures")).isDirectory();
  }

  @Test
  void shouldListenOnAHostPortOfItsOwnOnLoopback() {
    // when
    var ports = YAML.convertValue(SERVICE.get("ports"), List.class);

    // then
    assertThat(ports).isEqualTo(List.of("127.0.0.1:8081:8080"));
  }

  @Test
  void shouldStartOnlyAfterLgtmAndPostgresAreHealthy() {
    // given
    var expected =
        Map.of(
            "lgtm", Map.of("condition", "service_healthy"),
            "postgres", Map.of("condition", "service_healthy"));

    // when
    var dependsOn = YAML.convertValue(SERVICE.get("depends_on"), Map.class);

    // then
    assertThat(dependsOn).isEqualTo(expected);
  }

  @Test
  void shouldBuildFromImagesPinnedByTagAndDigestWithTheFixtureDays() throws IOException {
    // when
    var dockerfile = Files.readAllLines(Path.of("Dockerfile"));

    // then
    assertThat(dockerfile)
        .filteredOn(line -> line.startsWith("FROM "))
        .hasSize(2)
        .allMatch(
            line -> line.matches("FROM [^:@ ]+:(?!latest)[^:@ ]+@sha256:[0-9a-f]{64}( AS \\w+)?"));
    assertThat(dockerfile).contains("COPY agents/newsdesk/fixture-days ./fixture-days");
  }

  @Test
  void shouldKeepTheFixtureDaysInTheBuildContext() throws IOException {
    // when
    var ignored = Files.readAllLines(Path.of("../../.dockerignore"));

    // then
    assertThat(ignored)
        .filteredOn(line -> !line.startsWith("#"))
        .isNotEmpty()
        .noneMatch(line -> line.matches(".*(agents/newsdesk|fixture).*"));
  }
}
