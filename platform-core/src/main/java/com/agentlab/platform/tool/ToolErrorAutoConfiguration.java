package com.agentlab.platform.tool;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;

@AutoConfiguration(
    beforeName = "org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration")
@ConditionalOnBean(ToolErrorCodes.class)
public class ToolErrorAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean(ToolExecutionExceptionProcessor.class)
  ToolErrorProcessor toolErrorProcessor(
      ToolErrorCodes codes, ObjectProvider<ToolErrorRules> rules) {
    return new ToolErrorProcessor(codes, rules.orderedStream().toList());
  }

  @Bean
  @ConditionalOnMissingBean(ToolCallbackResolver.class)
  UnknownToolResolver unknownToolResolver(
      ToolErrorCodes codes,
      ObjectProvider<ToolCallbackProvider> providers,
      ObjectProvider<ToolCallback> callbacks) {
    return new UnknownToolResolver(
        codes, () -> providers.orderedStream().toList(), () -> callbacks.orderedStream().toList());
  }
}
