package com.agentlab.platform.tool;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

@AutoConfiguration(
    beforeName = "org.springframework.ai.model.tool.autoconfigure.ToolCallingAutoConfiguration")
@ConditionalOnBean(ToolErrorCodes.class)
public class ToolErrorAutoConfiguration {

  static final String FALLBACK = "spring.ai.tools.resolution.fallback.enabled";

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
      ObjectProvider<ToolCallback> callbacks,
      Environment environment) {
    if (!environment.getProperty(FALLBACK, Boolean.class, false)) {
      throw new IllegalStateException(
          "The unknown-tool resolver is never asked while tool resolution fallback is off; set "
              + FALLBACK
              + "=true");
    }
    return new UnknownToolResolver(
        codes, () -> providers.orderedStream().toList(), () -> callbacks.orderedStream().toList());
  }

  @Bean
  SmartInitializingSingleton unknownToolResolverCheck(
      ObjectProvider<UnknownToolResolver> resolver) {
    return () -> resolver.ifAvailable(UnknownToolResolver::requireTools);
  }
}
