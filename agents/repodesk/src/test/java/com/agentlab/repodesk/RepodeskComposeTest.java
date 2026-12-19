package com.agentlab.repodesk;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class RepodeskComposeTest {

  private static final YAMLMapper YAML = new YAMLMapper();
  private static final JsonNode COMPOSE = YAML.readTree(Path.of("../../compose.yaml").toFile());
  private static final JsonNode SERVICE = COMPOSE.at("/services/repodesk");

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
  void shouldHoldOnlyItsKeysTheServersAddressAndTheOtlpSettings() {
    // given
    var expected =
        Map.of(
            "ANTHROPIC_API_KEY", "${ANTHROPIC_API_KEY:-}",
            "TYPESAFE_API_KEY", "${TYPESAFE_API_KEY:-}",
            "GITHUB_READ_TOKEN", "${GITHUB_READ_TOKEN:-}",
            "GITHUB_MCP_URL", "http://github-mcp:8082",
            "REPODESK_REPOSITORY", "${REPODESK_REPOSITORY:-Puneethkumarck/agentlab}",
            "SLACK_APP_TOKEN", "${SLACK_APP_TOKEN:-}",
            "SLACK_BOT_TOKEN", "${SLACK_BOT_TOKEN:-}",
            "AGENTLAB_OTLP_ENABLED", "true",
            "OTEL_EXPORTER_OTLP_ENDPOINT", "http://lgtm:4318");

    // when
    var environment = YAML.convertValue(SERVICE.get("environment"), Map.class);

    // then
    assertThat(environment).isEqualTo(expected);
  }

  @Test
  void shouldListenOnAHostPortOfItsOwnOnLoopback() {
    // when
    var ports = YAML.convertValue(SERVICE.get("ports"), List.class);

    // then
    assertThat(ports).isEqualTo(List.of("127.0.0.1:8082:8080"));
  }

  @Test
  void shouldStartOnlyAfterLgtmIsHealthy() {
    // given
    var expected = Map.of("lgtm", Map.of("condition", "service_healthy"));

    // when
    var dependsOn = YAML.convertValue(SERVICE.get("depends_on"), Map.class);

    // then
    assertThat(dependsOn).isEqualTo(expected);
  }

  @Test
  void shouldRunGitHubsServerPinnedReadOnlyWithNineToolsAndNoTokenOrPort() {
    // given
    var expected =
        Map.of(
            "image",
            "ghcr.io/github/github-mcp-server:v2.4.1"
                + "@sha256:7eae7f2c66ead4304e5695676cdcb17469fbf3eaa557c1fcb664adb934af7bf6",
            "command",
            List.of(
                "http",
                "--read-only",
                "--tools",
                "get_file_contents,search_code,issue_read,list_issues,search_issues,"
                    + "pull_request_read,search_pull_requests,actions_list,get_job_logs"));

    // when
    var server = YAML.convertValue(COMPOSE.at("/services/github-mcp"), Map.class);

    // then
    assertThat(server).isEqualTo(expected);
  }

  @Test
  void shouldBuildFromImagesPinnedByTagAndDigest() throws IOException {
    // when
    var dockerfile = Files.readAllLines(Path.of("Dockerfile"));

    // then
    assertThat(dockerfile)
        .filteredOn(line -> line.startsWith("FROM "))
        .hasSize(2)
        .allMatch(
            line -> line.matches("FROM [^:@ ]+:(?!latest)[^:@ ]+@sha256:[0-9a-f]{64}( AS \\w+)?"));
  }
}
