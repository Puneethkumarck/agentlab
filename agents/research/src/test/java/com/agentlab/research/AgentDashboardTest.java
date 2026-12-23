package com.agentlab.research;

import static java.util.stream.Collectors.joining;
import static java.util.stream.Collectors.toSet;
import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.dataformat.yaml.YAMLMapper;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AgentDashboardTest {

  private static final Path ROOT = Path.of("../..");
  private static final Path GRAFANA = ROOT.resolve("observability/grafana");
  private static final YAMLMapper YAML = new YAMLMapper();
  private static final JsonNode LGTM =
      YAML.readTree(ROOT.resolve("compose.yaml").toFile()).at("/services/lgtm");
  private static final JsonNode DASHBOARD =
      JsonMapper.shared().readTree(GRAFANA.resolve("dashboards/agents.json").toFile());
  private static final JsonNode RULES =
      YAML.readTree(GRAFANA.resolve("provisioning/alerts.yaml").toFile()).at("/groups/0/rules");
  private static final String LABELS_AND_FUNCTIONS =
      "\\{[^}]*}|\\[[^]]*]|\\b(by|on) \\([^)]*\\)|histogram_quantile|last_over_time|count_over_time";
  private static final Pattern ESTIMATED_INCREASE =
      Pattern.compile("increase\\([^\\[]*\\[[^]]*]\\)");
  private static final Pattern METRIC = Pattern.compile("[a-z0-9]+(_[a-z0-9]+)+");
  private static final Pattern METER = Pattern.compile("\"(agentlab(?:\\.[a-z0-9]+)+)\"");
  private static final String UNIT_AND_KIND =
      "(_usd|_milliseconds|_seconds)?(_total|_bucket|_sum|_count)?";

  @Test
  void shouldNameOnlyMetricsThatTheAgentsExport() throws IOException {
    // given
    var expressions = new HashSet<>(DASHBOARD.findValuesAsString("expr"));
    expressions.addAll(RULES.findValuesAsString("expr"));
    var exported = Files.readAllLines(Path.of("src/test/resources/exported-metrics.txt"));
    var sources = new StringBuilder();
    for (var module :
        List.of("platform-core", "platform-slack", "agents/repodesk", "agents/newsdesk")) {
      try (var files = Files.walk(ROOT.resolve(module).resolve("src/main/java"))) {
        for (var file : files.filter(Files::isRegularFile).toList()) {
          sources.append(Files.readString(file));
        }
      }
    }
    var own =
        METER
            .matcher(sources)
            .results()
            .map(meter -> meter.group(1).replace('.', '_'))
            .collect(joining("|", "(", ")" + UNIT_AND_KIND));

    // when
    var named =
        expressions.stream()
            .map(expression -> expression.replaceAll(LABELS_AND_FUNCTIONS, ""))
            .flatMap(expression -> METRIC.matcher(expression).results())
            .map(MatchResult::group)
            .collect(toSet());

    // then
    assertThat(named)
        .hasSizeGreaterThan(30)
        .allMatch(exported::contains)
        .allMatch(name -> !name.startsWith("agentlab_") || name.matches(own));
  }

  @Test
  void shouldCountExactly() {
    // given
    var expressions = new HashSet<>(DASHBOARD.findValuesAsString("expr"));
    expressions.addAll(RULES.findValuesAsString("expr"));

    // when
    var estimated = expressions.stream().filter(ESTIMATED_INCREASE.asPredicate());

    // then
    assertThat(estimated).isEmpty();
  }

  @ParameterizedTest
  @ValueSource(strings = {"Succeeded", "Not found", "Final answers sent back"})
  void shouldShowAShareOfZeroAsZero(String title) {
    // when
    var panel =
        DASHBOARD.get("panels").valueStream().filter(p -> title.equals(p.get("title").asString()));

    // then
    assertThat(panel)
        .singleElement()
        .satisfies(found ->
            assertThat(found.at("/targets/0/expr").asString()).contains("or vector(0)) /"));
  }

  @Test
  void shouldShowWhatTheCacheSavesInDollars() {
    // when
    var panel =
        DASHBOARD
            .get("panels")
            .valueStream()
            .filter(p -> "Saved by caching".equals(p.get("title").asString()));

    // then
    assertThat(panel)
        .singleElement()
        .satisfies(found -> {
          assertThat(found.at("/fieldConfig/defaults/unit").asString()).isEqualTo("currencyUSD");
          assertThat(found.at("/targets/0/expr").asString())
              .containsSubsequence("agentlab_run_cache_saved", " - ", "agentlab_run_cache_extra");
        });
  }

  @Test
  void shouldShowTheShareOfTheInputThatCameFromTheCache() {
    // when
    var panel =
        DASHBOARD
            .get("panels")
            .valueStream()
            .filter(p -> "Input from the cache".equals(p.get("title").asString()));

    // then
    assertThat(panel)
        .singleElement()
        .satisfies(found -> {
          assertThat(found.at("/fieldConfig/defaults/unit").asString()).isEqualTo("percentunit");
          assertThat(found.at("/targets/0/expr").asString())
              .containsSubsequence("cache_read", " / ", "input|cache_read|cache_write");
        });
  }

  @Test
  void shouldEndTheToolErrorRateAtOneHundredPercent() {
    // when
    var panel =
        DASHBOARD
            .get("panels")
            .valueStream()
            .filter(p -> "Tool error rate".equals(p.get("title").asString()));

    // then
    assertThat(panel)
        .singleElement()
        .satisfies(found -> assertThat(found.at("/fieldConfig/defaults/max").asInt()).isEqualTo(1));
  }

  @Test
  void shouldReadNoLogRecords() {
    // when
    var sources =
        DASHBOARD.findValues("datasource").stream()
            .map(source -> source.path("uid").asString())
            .collect(toSet());

    // then
    assertThat(sources).containsExactlyInAnyOrder("prometheus", "tempo");
  }

  @Test
  void shouldHaveARuleForEverythingThatNeedsAPerson() {
    // when
    var rules = RULES.findValuesAsString("uid");

    // then
    assertThat(rules)
        .containsExactlyInAnyOrder(
            "agentlab-silent",
            "agentlab-success",
            "agentlab-p95",
            "agentlab-tool-errors",
            "agentlab-guard-trips",
            "agentlab-cost",
            "agentlab-spending-80",
            "agentlab-spending-100",
            "agentlab-breaker",
            "agentlab-slack",
            "agentlab-daily-message",
            "agentlab-log-errors");
  }

  @Test
  void shouldPointEachRuleToAPanelAndStayQuietWithoutData() {
    // given
    var panels = DASHBOARD.get("panels").findValuesAsString("id");

    // when
    var rules = RULES.valueStream();

    // then
    assertThat(rules)
        .allSatisfy(rule -> {
          assertThat(rule.get("noDataState").asString()).isEqualTo("OK");
          assertThat(rule.at("/labels/severity").asString()).isIn("warning", "critical");
          assertThat(rule.at("/annotations/summary").asString()).isNotBlank();
          assertThat(rule.at("/annotations/__dashboardUid__").asString())
              .isEqualTo(DASHBOARD.get("uid").asString());
          assertThat(panels).contains(rule.at("/annotations/__panelId__").asString());
        });
  }

  @Test
  void shouldMountFilesThatExistAndKeepTheDataInAVolume() {
    // when
    var mounts = LGTM.get("volumes").valueStream().map(JsonNode::asString).toList();

    // then
    assertThat(mounts)
        .containsExactly(
            "lgtm:/data",
            "./observability/grafana/dashboards:/etc/agentlab/dashboards:ro",
            "./observability/grafana/provisioning/dashboards.yaml"
                + ":/otel-lgtm/grafana/conf/provisioning/dashboards/agentlab.yaml:ro",
            "./observability/grafana/provisioning/alerts.yaml"
                + ":/otel-lgtm/grafana/conf/provisioning/alerting/agentlab.yaml:ro");
    assertThat(mounts.stream().skip(1).map(mount -> ROOT.resolve(mount.split(":")[0])))
        .allMatch(Files::exists);
  }

  @Test
  void shouldKeepMetricsFor90DaysAndCountTheFirstEvent() {
    // when
    var environment = YAML.convertValue(LGTM.get("environment"), Map.class);

    // then
    assertThat(environment)
        .isEqualTo(
            Map.of(
                "PROMETHEUS_EXTRA_ARGS",
                "--enable-feature=created-timestamp-zero-ingestion"
                    + ",promql-extended-range-selectors --storage.tsdb.retention.time=90d"));
  }
}
