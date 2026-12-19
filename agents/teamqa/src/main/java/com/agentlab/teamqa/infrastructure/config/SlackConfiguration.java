package com.agentlab.teamqa.infrastructure.config;

import com.agentlab.teamqa.application.config.SlackProperties;

import com.slack.api.Slack;
import com.slack.api.SlackConfig;
import com.slack.api.methods.MethodsClient;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SlackConfiguration {

  @Bean
  Slack slack(SlackProperties properties) {
    var config = new SlackConfig();
    config.setMethodsEndpointUrlPrefix(properties.apiUrl());
    config.setHttpClientCallTimeoutMillis(Math.toIntExact(properties.callTimeout().toMillis()));
    return Slack.getInstance(config);
  }

  @Bean
  MethodsClient slackMethods(Slack slack, SlackProperties properties) {
    return slack.methods(properties.botToken());
  }

  @Bean
  ExecutorService slackWork() {
    return Executors.newVirtualThreadPerTaskExecutor();
  }
}
