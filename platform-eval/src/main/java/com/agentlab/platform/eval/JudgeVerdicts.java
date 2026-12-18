package com.agentlab.platform.eval;

import com.agentlab.platform.eval.JudgeVerdict.Result;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

public final class JudgeVerdicts {

  public static final String SCHEMA =
      """
      {"type":"object",\
      "properties":{"verdict":{"type":"string","enum":["pass","fail"]},"reason":{"type":"string"}},\
      "required":["verdict","reason"],"additionalProperties":false}\
      """;

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final Pattern CODE_FENCE =
      Pattern.compile("\\A```[a-z]*\\s*\\n(.*?)\\n?```\\z", Pattern.DOTALL);
  private static final Set<String> FIELDS = Set.of("verdict", "reason");
  private static final int SHOWN = 200;

  private JudgeVerdicts() {}

  public static JudgeVerdict parse(String reply, String promptVersion, BigDecimal cost) {
    return read(unfenced(reply.strip()))
        .map(verdict -> new JudgeVerdict(verdict.result(), verdict.reason(), promptVersion, cost))
        .orElseGet(() ->
            new JudgeVerdict(
                Result.ERROR, "unreadable judge reply: " + shown(reply), promptVersion, cost));
  }

  private static String unfenced(String reply) {
    var fenced = CODE_FENCE.matcher(reply);
    return fenced.matches() ? fenced.group(1).strip() : reply;
  }

  private static Optional<Read> read(String reply) {
    JsonNode node;
    try {
      node = JSON.readTree(reply);
    } catch (JacksonException e) {
      return Optional.empty();
    }
    if (!node.isObject() || !FIELDS.equals(Set.copyOf(node.propertyNames()))) {
      return Optional.empty();
    }
    var verdict = node.get("verdict");
    var reason = node.get("reason");
    if (!verdict.isString() || !reason.isString() || reason.asString().isBlank()) {
      return Optional.empty();
    }
    return switch (verdict.asString().toLowerCase(Locale.ROOT)) {
      case "pass" -> Optional.of(new Read(Result.PASS, reason.asString().strip()));
      case "fail" -> Optional.of(new Read(Result.FAIL, reason.asString().strip()));
      default -> Optional.empty();
    };
  }

  private static String shown(String reply) {
    var text = reply.strip();
    return text.length() <= SHOWN ? text : text.substring(0, SHOWN) + "…";
  }

  private record Read(Result result, String reason) {}
}
