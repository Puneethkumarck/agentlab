package com.agentlab.regulation.infrastructure.config;

import static com.agentlab.regulation.infrastructure.engine.RegulationToolErrors.CODES;

import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.answer.RepairingToolCallingManager;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.telemetry.ToolCallingManagerDecorator;
import com.agentlab.platform.tool.ToolErrorCodes;
import com.agentlab.platform.tool.ToolErrorRule;
import com.agentlab.platform.tool.ToolErrorRules;
import com.agentlab.regulation.domain.exceptions.ActNotAllowedException;
import com.agentlab.regulation.domain.exceptions.InvalidLookupException;
import com.agentlab.regulation.domain.exceptions.ProvisionNotHeldException;
import com.agentlab.regulation.domain.exceptions.SearchTooLongException;
import com.agentlab.regulation.domain.exceptions.UnknownActException;
import com.agentlab.regulation.infrastructure.engine.ModelOptionsFactory;
import com.agentlab.regulation.infrastructure.engine.RegulationToolErrors;

import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AnswerConfiguration {

  private static final ToolErrorRules RULES =
      new ToolErrorRules(
          List.of(
              new ToolErrorRule(
                  List.of(InvalidLookupException.class),
                  CODES.invalidArgument(),
                  "Correct the argument and call the tool again."),
              new ToolErrorRule(
                  List.of(SearchTooLongException.class),
                  CODES.invalidArgument(),
                  "Search with fewer words."),
              new ToolErrorRule(
                  List.of(ProvisionNotHeldException.class),
                  CODES.notFound(),
                  "Search first, and read an address from the results."),
              new ToolErrorRule(
                  List.of(UnknownActException.class),
                  CODES.invalidArgument(),
                  "Leave the act out, or give the key of an act that is held."),
              new ToolErrorRule(
                  List.of(ActNotAllowedException.class),
                  RegulationToolErrors.ACT_NOT_ALLOWED,
                  "Answer from the acts named, or give notFound for what they do not say.")));

  @Bean
  ToolErrorCodes toolErrorCodes() {
    return CODES;
  }

  @Bean
  ToolErrorRules regulationToolErrorRules() {
    return RULES;
  }

  @Bean
  ToolCallingManagerDecorator repairingToolCallingManager() {
    return manager -> new RepairingToolCallingManager(manager, RegulationToolErrors.FINAL_ANSWER);
  }

  @Bean
  PromptRegistry promptRegistry() {
    return new PromptRegistry();
  }

  @Bean
  ChatClient regulationChatClient(ChatClient.Builder builder, ModelFallbackAdvisor fallback) {
    return builder.defaultAdvisors(fallback).build();
  }

  @Bean
  StageCaller stageCaller(
      ChatClient.Builder builder,
      ModelFallbackAdvisor fallback,
      GuardAdvisor guard,
      ModelOptionsFactory options) {
    return new StageCaller(builder, fallback, guard, options.forOneSearch());
  }
}
