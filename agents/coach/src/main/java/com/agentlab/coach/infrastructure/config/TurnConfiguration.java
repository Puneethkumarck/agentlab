package com.agentlab.coach.infrastructure.config;

import static com.agentlab.coach.infrastructure.engine.CoachToolErrors.CODES;

import com.agentlab.coach.domain.exceptions.ConceptNotFoundException;
import com.agentlab.coach.domain.memory.MemoryRules;
import com.agentlab.coach.infrastructure.engine.CoachToolErrors;
import com.agentlab.coach.infrastructure.engine.ModelOptionsFactory;
import com.agentlab.platform.advisor.GuardAdvisor;
import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.answer.RepairingToolCallingManager;
import com.agentlab.platform.guard.Guardrails;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.stage.StageCaller;
import com.agentlab.platform.telemetry.ToolCallingManagerDecorator;
import com.agentlab.platform.tool.ToolErrorCodes;
import com.agentlab.platform.tool.ToolErrorRule;
import com.agentlab.platform.tool.ToolErrorRules;

import java.util.List;
import java.util.Set;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tokenizer.JTokkitTokenCountEstimator;
import org.springframework.ai.tokenizer.TokenCountEstimator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class TurnConfiguration {

  private static final Set<String> PROPOSALS = Set.of("memories");
  private static final ToolErrorRules RULES =
      new ToolErrorRules(
          List.of(
              new ToolErrorRule(
                  List.of(ConceptNotFoundException.class),
                  CODES.notFound(),
                  "Use an ID from the list of concepts, or give notFound when none covers it.")));

  @Bean
  ToolErrorCodes toolErrorCodes() {
    return CODES;
  }

  @Bean
  ToolErrorRules coachToolErrorRules() {
    return RULES;
  }

  @Bean
  ToolCallingManagerDecorator repairingToolCallingManager() {
    return manager -> new RepairingToolCallingManager(manager, CoachToolErrors.FINAL_ANSWER);
  }

  @Bean
  PromptRegistry promptRegistry() {
    return new PromptRegistry();
  }

  @Bean
  ChatClient coachChatClient(ChatClient.Builder builder, ModelFallbackAdvisor fallback) {
    return builder.defaultAdvisors(fallback).build();
  }

  @Bean
  StageCaller stageCaller(
      ChatClient.Builder builder,
      ModelFallbackAdvisor fallback,
      GuardAdvisor guard,
      ModelOptionsFactory options) {
    return new StageCaller(builder, fallback, guard, options.forSummaries());
  }

  @Bean
  TokenCountEstimator tokenCountEstimator() {
    return new JTokkitTokenCountEstimator();
  }

  @Bean
  GuardAdvisor guardAdvisor(Guardrails guardrails) {
    return new GuardAdvisor(guardrails, PROPOSALS);
  }

  @Bean
  MemoryRules memoryRules(Guardrails guardrails) {
    return new MemoryRules(guardrails::passesOutput);
  }
}
