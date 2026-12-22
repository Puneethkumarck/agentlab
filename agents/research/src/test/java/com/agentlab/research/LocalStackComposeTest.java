package com.agentlab.research;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

class LocalStackComposeTest {

  private static final YAMLMapper YAML = new YAMLMapper();
  private static final JsonNode SERVICES =
      YAML.readTree(Path.of("../../compose.yaml").toFile()).get("services");
  private static final Pattern DOCKERFILE_IMAGE =
      Pattern.compile("(?i)^\\s*(?:FROM\\s+(\\S+)|COPY\\s+--from=(\\S+)\\s|#\\s*syntax=(\\S+))");
  private static final Pattern BUILD_STAGE =
      Pattern.compile("(?i)^\\s*FROM\\s+\\S+\\s+AS\\s+(\\S+)");

  @Test
  void shouldRunExactlyTheAgentsPostgresGitHubsServerAndLgtm() {
    // when
    var services = SERVICES.propertyNames();

    // then
    assertThat(services)
        .containsExactlyInAnyOrder(
            "research",
            "newsdesk",
            "repodesk",
            "regulation",
            "coach",
            "postgres",
            "github-mcp",
            "lgtm");
  }

  @Test
  void shouldCheckTheHealthOfEveryServiceButGitHubsWhichHasNoShell() {
    // when
    var unchecked =
        SERVICES.properties().stream()
            .filter(service -> !service.getValue().has("healthcheck"))
            .map(Map.Entry::getKey);

    // then
    assertThat(unchecked).containsExactly("github-mcp");
  }

  @Test
  void shouldCheckResearchHealthThroughItsReadinessProbe() {
    // when
    var test =
        YAML.convertValue(SERVICES.get("research").get("healthcheck").get("test"), String[].class);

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
  void shouldCheckLgtmHealthWithItsImageScript() {
    // when
    var test =
        YAML.convertValue(SERVICES.get("lgtm").get("healthcheck").get("test"), String[].class);

    // then
    assertThat(test).containsExactly("CMD", "/otel-lgtm/docker/healthcheck.sh");
  }

  @Test
  void shouldPinEveryImageToAVersionTag() throws IOException {
    // given
    var composeImages =
        SERVICES.properties().stream()
            .map(Map.Entry::getValue)
            .filter(service -> service.has("image") && !service.has("build"))
            .map(service -> service.get("image").asString());
    var dockerfile = Files.readAllLines(Path.of("Dockerfile"));
    var stages =
        dockerfile.stream()
            .map(BUILD_STAGE::matcher)
            .filter(Matcher::find)
            .map(match -> match.group(1))
            .toList();
    var dockerfileImages =
        dockerfile.stream()
            .map(DOCKERFILE_IMAGE::matcher)
            .filter(Matcher::find)
            .map(match ->
                Stream.of(match.group(1), match.group(2), match.group(3))
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElseThrow())
            .filter(image -> !stages.contains(image));

    // when
    var images = Stream.concat(composeImages, dockerfileImages).toList();

    // then
    assertThat(images)
        .hasSizeGreaterThanOrEqualTo(3)
        .allSatisfy(image ->
            assertThat(image)
                .as("image %s", image)
                .matches(".+:[^:/]+$")
                .doesNotEndWith(":latest"));
  }

  @Test
  void shouldRunResearchOnClaudeByDefaultWithNvidiaAsTheOnlyOtherKey() {
    // given
    var expected =
        Map.of(
            "CHAT_MODEL", "${CHAT_MODEL:-anthropic}",
            "ANTHROPIC_API_KEY", "${ANTHROPIC_API_KEY:-}",
            "NVIDIA_API_KEY", "${NVIDIA_API_KEY:-}",
            "SPRING_PROFILES_ACTIVE", "nvidia",
            "AGENTLAB_OTLP_ENABLED", "true",
            "OTEL_EXPORTER_OTLP_ENDPOINT", "http://lgtm:4318");

    // when
    var environment = YAML.convertValue(SERVICES.get("research").get("environment"), Map.class);

    // then
    assertThat(environment).isEqualTo(expected);
  }

  @Test
  void shouldStartResearchOnlyAfterLgtmIsHealthy() {
    // given
    var expected = Map.of("lgtm", Map.of("condition", "service_healthy"));

    // when
    var dependsOn = YAML.convertValue(SERVICES.get("research").get("depends_on"), Map.class);

    // then
    assertThat(dependsOn).isEqualTo(expected);
  }

  @Test
  void shouldPointTheNvidiaProfileAtNvidiasOpenAiCompatibleApi() {
    // when
    var baseUrl =
        YAML.readTree(Path.of("src/main/resources/application-nvidia.yml").toFile())
            .at("/spring/ai/openai/base-url")
            .asString();

    // then
    assertThat(baseUrl).isEqualTo("${NVIDIA_BASE_URL:https://integrate.api.nvidia.com/v1}");
  }
}
