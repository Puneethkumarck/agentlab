package com.agentlab.research;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class LocalStackComposeTest {

  private static final YAMLMapper YAML = new YAMLMapper();
  private static final JsonNode SERVICES =
      YAML.readTree(Path.of("../../compose.yaml").toFile()).get("services");
  private static final JsonNode MODEL =
      YAML.readTree(Path.of("src/main/resources/application.yml").toFile())
          .get("research")
          .get("model");

  @ParameterizedTest
  @ValueSource(strings = {"research", "ollama", "lgtm"})
  void shouldDeclareHealthCheckOnLongRunningService(String service) {
    // when
    var test = SERVICES.get(service).path("healthcheck").path("test");

    // then
    assertThat(test.isArray() && !test.isEmpty()).as("%s healthcheck.test", service).isTrue();
  }

  @Test
  void shouldPinEveryImageToAVersionTag() throws IOException {
    // given
    var composeImages =
        SERVICES.properties().stream()
            .map(Map.Entry::getValue)
            .filter(service -> service.has("image"))
            .map(service -> service.get("image").asString());
    var dockerfileImages =
        Files.readAllLines(Path.of("Dockerfile")).stream()
            .map(String::trim)
            .filter(line -> line.startsWith("FROM "))
            .map(line -> line.split("\\s+")[1]);

    // when
    var images = Stream.concat(composeImages, dockerfileImages).toList();

    // then
    assertThat(images)
        .isNotEmpty()
        .allSatisfy(image ->
            assertThat(image)
                .as("image %s", image)
                .matches(".+:[^:/]+$")
                .doesNotEndWith(":latest"));
  }

  @Test
  void shouldPullExactlyThePinnedOllamaModels() {
    // given
    var pinned =
        List.of(
            MODEL.get("ids").get("ollama").asString(),
            MODEL.get("fallback-ids").get("ollama").asString());

    // when
    var pulled =
        Arrays.asList(
            SERVICES
                .get("ollama-models")
                .get("environment")
                .get("PULL_MODELS")
                .asString()
                .split(" "));

    // then
    assertThat(pulled).containsExactlyElementsOf(pinned);
  }

  @Test
  void shouldRunResearchOnAnthropicByDefaultAndExportToLgtm() {
    // when
    var environment = SERVICES.get("research").get("environment");

    // then
    assertThat(environment.get("CHAT_MODEL").asString()).isEqualTo("${CHAT_MODEL:-anthropic}");
    assertThat(environment.get("ANTHROPIC_API_KEY").asString()).isEqualTo("${ANTHROPIC_API_KEY:-}");
    assertThat(environment.get("AGENTLAB_OTLP_ENABLED").asString()).isEqualTo("true");
    assertThat(environment.get("OTEL_EXPORTER_OTLP_ENDPOINT").asString())
        .isEqualTo("http://lgtm:4318");
    assertThat(environment.get("SPRING_AI_OLLAMA_BASE_URL").asString())
        .isEqualTo("http://ollama:11434");
  }

  @Test
  void shouldStartResearchOnlyAfterItsDependenciesAreReady() {
    // when
    var dependsOn = SERVICES.get("research").get("depends_on");

    // then
    assertThat(dependsOn.get("lgtm").get("condition").asString()).isEqualTo("service_healthy");
    assertThat(dependsOn.get("ollama").get("condition").asString()).isEqualTo("service_healthy");
    assertThat(dependsOn.get("ollama-models").get("condition").asString())
        .isEqualTo("service_completed_successfully");
  }
}
