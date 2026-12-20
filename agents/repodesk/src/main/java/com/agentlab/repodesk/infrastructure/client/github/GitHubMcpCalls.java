package com.agentlab.repodesk.infrastructure.client.github;

import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.exceptions.GitHubRateLimitException;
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
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.core.NestedExceptionUtils;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubMcpCalls {

  private static final Pattern UNAVAILABLE = Pattern.compile(": 5\\d\\d ");
  private static final Pattern RATE_LIMITED =
      Pattern.compile(": 429 |\\brate limit", Pattern.CASE_INSENSITIVE);
  private static final Pattern ACCESS_DENIED = Pattern.compile(": 40[13] ");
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
      throw failed(tool, Objects.requireNonNullElse(refused.getMessage(), "no reason given"));
    } catch (RuntimeException failure) {
      if (isUnauthorized(failure)) {
        throw GitHubClientException.denied(tool, "no valid token");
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

  static RuntimeException failed(String tool, String reason) {
    if (UNAVAILABLE.matcher(reason).find()) {
      return GitHubServerException.of(tool);
    }
    if (RATE_LIMITED.matcher(reason).find()) {
      return GitHubRateLimitException.of(tool, reason);
    }
    return ACCESS_DENIED.matcher(reason).find()
        ? GitHubClientException.denied(tool, reason)
        : GitHubClientException.refused(tool, reason);
  }

  private static boolean isUnauthorized(Throwable failure) {
    return Stream.<Throwable>iterate(failure, Objects::nonNull, Throwable::getCause)
        .anyMatch(cause ->
            cause instanceof McpHttpClientTransportAuthorizationException
                || (cause instanceof McpTransportException
                    && String.valueOf(cause.getMessage()).contains(BAD_TOKEN)));
  }
}
