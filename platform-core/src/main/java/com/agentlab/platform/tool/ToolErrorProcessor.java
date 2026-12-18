package com.agentlab.platform.tool;

import com.agentlab.platform.masking.PiiMasker;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Objects;

import org.springframework.ai.tool.execution.ToolExecutionException;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;

@Slf4j
public class ToolErrorProcessor implements ToolExecutionExceptionProcessor {

  private static final JsonMapper JSON = JsonMapper.builder().build();
  private static final String FAILED_FIX =
      "Check the arguments against the tool's schema; do not retry the same call.";

  private final ToolErrorCodes codes;
  private final List<ToolErrorRule> rules;

  public ToolErrorProcessor(ToolErrorCodes codes, List<ToolErrorRules> rules) {
    this.codes = codes;
    this.rules = rules.stream().flatMap(group -> group.rules().stream()).toList();
  }

  @Override
  public String process(ToolExecutionException exception) {
    var tool = exception.getToolDefinition().name();
    var cause = exception.getCause();
    var error =
        rules.stream()
            .filter(rule -> rule.matches(cause))
            .findFirst()
            .map(rule ->
                ToolError.of(
                    rule.code(),
                    PiiMasker.mask(Objects.requireNonNullElse(cause.getMessage(), "")),
                    rule.fix()))
            .orElse(null);
    if (error == null) {
      log.warn("Unexpected tool failure tool={} code={}", tool, codes.failed(), cause);
      error = ToolError.of(codes.failed(), "The " + tool + " tool failed", FAILED_FIX);
    } else {
      log.info(
          "Tool error tool={} code={} message={}", tool, error.error().code(), cause.getMessage());
    }
    return JSON.writeValueAsString(error);
  }
}
