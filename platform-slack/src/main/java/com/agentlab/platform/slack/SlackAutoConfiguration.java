package com.agentlab.platform.slack;

import com.slack.api.Slack;
import com.slack.api.SlackConfig;
import com.slack.api.methods.MethodsClient;
import com.slack.api.util.http.SlackHttpClient;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;

@AutoConfiguration
@EnableConfigurationProperties(SlackProperties.class)
public class SlackAutoConfiguration {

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

  @Bean
  SlackCalls slackCalls(SlackProperties properties, Slack slack) {
    return new SlackCalls(properties, slack);
  }

  @Bean
  @ConditionalOnBean(SlackListener.class)
  SlackSocket slackSocket(Slack slack, SlackProperties properties, SlackListener listener) {
    return new SlackSocket(slack, properties, listener);
  }

  @Bean
  @ConditionalOnBean(SlackSocket.class)
  SlackConnectionMeters slackConnectionMeters(SlackSocket socket, SlackProperties properties) {
    return new SlackConnectionMeters(socket, properties);
  }
}
