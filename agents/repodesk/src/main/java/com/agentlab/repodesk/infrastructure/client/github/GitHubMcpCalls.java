package com.agentlab.repodesk.infrastructure.client.github;

import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.exceptions.GitHubResponseException;
import com.agentlab.repodesk.domain.exceptions.GitHubServerException;
import com.agentlab.repodesk.domain.repository.RepositoryName;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.McpHttpClientTransportAuthorizationException;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpTransportException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.core.NestedExceptionUtils;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubMcpCalls {

  private static final String BAD_TOKEN = "Bad Request. Status code:400";

  private final McpSyncClient client;
  private final RepositoryName repository;

  @Retryable(
      includes = GitHubServerException.class,
      maxRetries = 2,
      delay = 200,
      multiplier = 2,
      maxDelay = 2000,
      jitter = 100)
  public CallToolResult call(String tool, Map<String, Object> arguments) {
    try {
      return client.callTool(CallToolRequest.builder(tool).arguments(arguments).build());
    } catch (McpError refused) {
      throw GitHubClientException.refused(
          tool, Objects.requireNonNullElse(refused.getMessage(), "no reason given"));
    } catch (RuntimeException failure) {
      if (isUnauthorized(failure)) {
        throw GitHubClientException.refused(tool, GitHubClientException.NO_VALID_TOKEN);
      }
      log.warn(
          "GitHub's MCP server failed tool={} cause={}",
          tool,
          NestedExceptionUtils.getMostSpecificCause(failure).getClass().getSimpleName());
      throw GitHubServerException.of(tool, failure);
    }
  }

  public Map<String, Object> inRepository(Map<String, Object> arguments) {
    var all = new HashMap<>(arguments);
    all.put("owner", repository.owner());
    all.put("repo", repository.name());
    return all;
  }

  static String text(CallToolResult result) {
    return result.content().stream()
        .filter(TextContent.class::isInstance)
        .map(content -> ((TextContent) content).text())
        .collect(Collectors.joining("\n"));
  }

  static <T> T parsed(String tool, Supplier<T> reader) {
    try {
      return reader.get();
    } catch (JacksonException unreadable) {
      throw GitHubResponseException.unexpected(tool, "unreadable JSON");
    }
  }

  private static boolean isUnauthorized(Throwable failure) {
    return Stream.<Throwable>iterate(failure, Objects::nonNull, Throwable::getCause)
        .anyMatch(cause ->
            cause instanceof McpHttpClientTransportAuthorizationException
                || (cause instanceof McpTransportException
                    && String.valueOf(cause.getMessage()).contains(BAD_TOKEN)));
  }
}
