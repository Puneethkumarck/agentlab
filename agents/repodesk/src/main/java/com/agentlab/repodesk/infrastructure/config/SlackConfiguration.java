package com.agentlab.repodesk.infrastructure.config;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class SlackConfiguration {

  @Bean(destroyMethod = "shutdownNow")
  ExecutorService slackWork() {
    return Executors.newVirtualThreadPerTaskExecutor();
  }
}
