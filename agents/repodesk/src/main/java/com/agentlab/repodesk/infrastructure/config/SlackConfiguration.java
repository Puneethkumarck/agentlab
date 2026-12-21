package com.agentlab.repodesk.infrastructure.config;

import com.agentlab.repodesk.application.config.SlackProperties;

import com.slack.api.Slack;
import com.slack.api.SlackConfig;
import com.slack.api.methods.MethodsClient;
import com.slack.api.util.http.SlackHttpClient;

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
    config.setStatsEnabled(false);
    var http =
        new SlackHttpClient(
            SlackHttpClient.buildOkHttpClient(config)
                .newBuilder()
                .connectTimeout(properties.connectTimeout())
                .readTimeout(properties.readTimeout())
                .retryOnConnectionFailure(false)
                .build());
    http.setConfig(config);
    return Slack.getInstance(config, http);
  }

  @Bean
  MethodsClient slackMethods(Slack slack, SlackProperties properties) {
    return slack.methods(properties.botToken());
  }

  @Bean(destroyMethod = "shutdownNow")
  ExecutorService slackWork() {
    return Executors.newVirtualThreadPerTaskExecutor();
  }
}
