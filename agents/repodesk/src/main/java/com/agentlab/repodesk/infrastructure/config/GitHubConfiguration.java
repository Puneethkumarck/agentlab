package com.agentlab.repodesk.infrastructure.config;

import com.agentlab.repodesk.application.config.GitHubProperties;
import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.answer.OldPlans;
import com.agentlab.repodesk.domain.repository.RepositoryName;

import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.Implementation;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;

@Configuration(proxyBeanMethods = false)
@EnableResilientMethods
public class GitHubConfiguration {

  @Bean
  RepositoryName repositoryName(RepodeskProperties properties) {
    return RepositoryName.of(properties.repository());
  }

  @Bean
  OldPlans oldPlans(RepodeskProperties properties) {
    return new OldPlans(properties.oldPlans());
  }

  @Bean(destroyMethod = "close")
  McpSyncClient gitHubMcpClient(GitHubProperties properties) {
    var transport =
        HttpClientStreamableHttpTransport.builder(properties.url())
            .endpoint("/")
            .connectTimeout(properties.connectTimeout())
            .addHttpRequestCustomizer((request, method, endpoint, body, context) ->
                request.header("Authorization", "Bearer " + properties.token()))
            .build();
    return McpClient.sync(transport)
        .clientInfo(Implementation.builder("agentlab-repodesk", "1").build())
        .requestTimeout(properties.readTimeout())
        .initializationTimeout(properties.readTimeout())
        .build();
  }
}
