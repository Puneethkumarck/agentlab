package com.agentlab.regulation;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class RegulationComposeTest {

  private static final YAMLMapper YAML = new YAMLMapper();
  private static final JsonNode SERVICE =
      YAML.readTree(Path.of("../../compose.yaml").toFile()).at("/services/regulation");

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
  void shouldHoldOnlyTheModelsKeyPostgresAndTheOtlpSettings() {
    // given
    var expected =
        Map.of(
            "ANTHROPIC_API_KEY", "${ANTHROPIC_API_KEY:-}",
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
  void shouldListenOnAHostPortOfItsOwnOnLoopback() {
    // when
    var ports = YAML.convertValue(SERVICE.get("ports"), List.class);

    // then
    assertThat(ports).isEqualTo(List.of("127.0.0.1:8083:8080"));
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
  void shouldBuildFromImagesPinnedByTagAndDigestWithTheCorpus() throws IOException {
    // when
    var dockerfile = Files.readAllLines(Path.of("Dockerfile"));

    // then
    assertThat(dockerfile)
        .filteredOn(line -> line.startsWith("FROM "))
        .hasSize(2)
        .allMatch(
            line -> line.matches("FROM [^:@ ]+:(?!latest)[^:@ ]+@sha256:[0-9a-f]{64}( AS \\w+)?"));
    assertThat(dockerfile).contains("COPY agents/regulation/corpus ./corpus");
  }

  @Test
  void shouldKeepTheCorpusInTheBuildContext() throws IOException {
    // when
    var ignored = Files.readAllLines(Path.of("../../.dockerignore"));

    // then
    assertThat(ignored)
        .filteredOn(line -> !line.startsWith("#") && !line.endsWith("/corpus-local/"))
        .isNotEmpty()
        .noneMatch(line -> line.matches(".*(agents/regulation|corpus).*"));
  }

  @Test
  void shouldKeepInstalledPackagesOutOfTheBuildContext() throws IOException {
    // when
    var ignored = Files.readAllLines(Path.of("../../.dockerignore"));

    // then
    assertThat(ignored).contains("**/node_modules/");
  }
}
