package com.agentlab.repodesk.infrastructure.config;

import static com.agentlab.repodesk.infrastructure.engine.RepodeskToolErrors.CODES;

import com.agentlab.platform.advisor.ModelFallbackAdvisor;
import com.agentlab.platform.answer.RepairingToolCallingManager;
import com.agentlab.platform.prompt.PromptRegistry;
import com.agentlab.platform.telemetry.ToolCallingManagerDecorator;
import com.agentlab.platform.tool.ToolErrorCodes;
import com.agentlab.platform.tool.ToolErrorRule;
import com.agentlab.platform.tool.ToolErrorRules;
import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.exceptions.GitHubRateLimitException;
import com.agentlab.repodesk.domain.exceptions.GitHubResponseException;
import com.agentlab.repodesk.domain.exceptions.GitHubServerException;
import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.repodesk.domain.exceptions.OutsideRepositoryException;
import com.agentlab.repodesk.domain.exceptions.PathNotFoundException;
import com.agentlab.repodesk.domain.exceptions.ProjectItemNotFoundException;
import com.agentlab.repodesk.infrastructure.engine.RepodeskToolErrors;

import java.time.Clock;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class AnswerConfiguration {

  static final ToolErrorRules RULES =
      new ToolErrorRules(
          List.of(
              new ToolErrorRule(
                  List.of(InvalidToolArgumentException.class),
                  CODES.invalidArgument(),
                  "Correct the argument and call the tool again."),
              new ToolErrorRule(
                  List.of(PathNotFoundException.class),
                  CODES.notFound(),
                  "Search for the file, or list its folder, and read a path that exists."),
              new ToolErrorRule(
                  List.of(ProjectItemNotFoundException.class),
                  CODES.notFound(),
                  "Search or list first, and use a number, an ID or a file name from the result."),
              new ToolErrorRule(
                  List.of(OutsideRepositoryException.class),
                  RepodeskToolErrors.OUTSIDE_REPOSITORY,
                  "Leave out the repository, the ref and the commit; they are set for you."
                      + " Nothing else can be read."),
              new ToolErrorRule(
                  List.of(GitHubServerException.class),
                  CODES.sourceUnavailable(),
                  "GitHub is down after retries. Do not try the same call again."),
              new ToolErrorRule(
                  List.of(GitHubRateLimitException.class),
                  RepodeskToolErrors.RATE_LIMITED,
                  "Do not call this tool again before the time in the message has passed, or for a"
                      + " minute when it names none. Go on with the other tools. After a search, that"
                      + " means to read files you know or to list a folder."),
              new ToolErrorRule(
                  List.of(GitHubClientException.class),
                  CODES.sourceRejected(),
                  "Change the arguments before calling the tool again."),
              new ToolErrorRule(
                  List.of(GitHubResponseException.class),
                  CODES.unusableResponse(),
                  "GitHub answered with something unusable. Do not try the same call again.")));

  @Bean
  ToolErrorCodes toolErrorCodes() {
    return CODES;
  }

  @Bean
  ToolErrorRules repodeskToolErrorRules() {
    return RULES;
  }

  @Bean
  ToolCallingManagerDecorator repairingToolCallingManager() {
    return manager -> new RepairingToolCallingManager(manager, RepodeskToolErrors.FINAL_ANSWER);
  }

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  PromptRegistry promptRegistry() {
    return new PromptRegistry();
  }

  @Bean
  ChatClient repodeskChatClient(ChatClient.Builder builder, ModelFallbackAdvisor fallback) {
    return builder.defaultAdvisors(fallback).build();
  }
}
