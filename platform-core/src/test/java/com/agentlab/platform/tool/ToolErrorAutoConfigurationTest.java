package com.agentlab.platform.tool;

import static org.assertj.core.api.Assertions.assertThat;

import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.execution.DefaultToolExecutionExceptionProcessor;
import org.springframework.ai.tool.execution.ToolExecutionExceptionProcessor;
import org.springframework.ai.tool.function.FunctionToolCallback;
import org.springframework.ai.tool.resolution.StaticToolCallbackResolver;
import org.springframework.ai.tool.resolution.ToolCallbackResolver;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

class ToolErrorAutoConfigurationTest {

  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final ApplicationContextRunner runner =
      new ApplicationContextRunner()
          .withConfiguration(AutoConfigurations.of(ToolErrorAutoConfiguration.class));

  @Test
  void shouldWireTheProcessorAndResolverForAnAgentWithCodes() {
    // when
    runner
        .withUserConfiguration(Codes.class, Tools.class)
        .run(context -> {
          // then
          assertThat(context.getBean(ToolExecutionExceptionProcessor.class))
              .isInstanceOf(ToolErrorProcessor.class);
          var reply = context.getBean(ToolCallbackResolver.class).resolve("teleport").call("{}");
          assertThat(JSON.readValue(reply, ToolError.class))
              .isEqualTo(
                  ToolError.of(
                      "AGL-TST-0106",
                      "There is no tool named teleport",
                      "Use only these tools: search, answer."));
        });
  }

  @Test
  void shouldWireNothingWithoutCodes() {
    // when
    runner.run(context -> {
      // then
      assertThat(context).doesNotHaveBean(ToolExecutionExceptionProcessor.class);
      assertThat(context).doesNotHaveBean(ToolCallbackResolver.class);
    });
  }

  @Test
  void shouldBackOffWhenTheAgentDefinesItsOwnBeans() {
    // when
    runner
        .withUserConfiguration(Codes.class, OwnBeans.class)
        .run(context -> {
          // then
          assertThat(context.getBean(ToolExecutionExceptionProcessor.class))
              .isInstanceOf(DefaultToolExecutionExceptionProcessor.class);
          assertThat(context.getBean(ToolCallbackResolver.class))
              .isInstanceOf(StaticToolCallbackResolver.class);
        });
  }

  @Configuration(proxyBeanMethods = false)
  static class Codes {

    @Bean
    ToolErrorCodes toolErrorCodes() {
      return new ToolErrorCodes("TST");
    }
  }

  @Configuration(proxyBeanMethods = false)
  static class Tools {

    @Bean
    ToolCallbackProvider tools() {
      return ToolCallbackProvider.from(tool("search"));
    }

    @Bean
    ToolCallback answer() {
      return tool("answer");
    }
  }

  @Configuration(proxyBeanMethods = false)
  static class OwnBeans {

    @Bean
    ToolExecutionExceptionProcessor ownProcessor() {
      return DefaultToolExecutionExceptionProcessor.builder().build();
    }

    @Bean
    ToolCallbackResolver ownResolver() {
      return new StaticToolCallbackResolver(List.of());
    }
  }

  private static ToolCallback tool(String name) {
    return FunctionToolCallback.<String, String>builder(name, input -> input)
        .description(name)
        .inputType(String.class)
        .build();
  }
}
