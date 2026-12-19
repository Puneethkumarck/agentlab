package com.agentlab.repodesk.infrastructure.client.github;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.exceptions.GitHubResponseException;
import com.agentlab.repodesk.domain.exceptions.GitHubServerException;
import com.agentlab.repodesk.domain.exceptions.PathNotFoundException;
import com.agentlab.repodesk.domain.repository.CodeSearch;
import com.agentlab.repodesk.domain.repository.RepositoryName;
import com.agentlab.repodesk.domain.repository.RepositoryProvider;
import com.agentlab.repodesk.domain.repository.RepositoryRead;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.client.transport.McpHttpClientTransportAuthorizationException;
import io.modelcontextprotocol.spec.McpError;
import io.modelcontextprotocol.spec.McpSchema.BlobResourceContents;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.EmbeddedResource;
import io.modelcontextprotocol.spec.McpSchema.ResourceContents;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;
import io.modelcontextprotocol.spec.McpTransportException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.resilience.annotation.Retryable;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Slf4j
@Component
@RequiredArgsConstructor
public class GitHubMcpAdapter implements RepositoryProvider {

  static final String READ = "get_file_contents";
  static final String SEARCH = "search_code";

  private static final String MAIN = "refs/heads/main";
  private static final String NOT_FOUND = "does not exist in the repository";
  private static final String BAD_TOKEN = "Bad Request. Status code:400";
  private static final String SIMILAR = "Resolved potential matches";
  private static final Pattern SIMILAR_PATHS = Pattern.compile("matching files: (\\[.*?])");
  private static final Pattern COMMIT = Pattern.compile("/sha/([0-9a-f]{40})/contents/");
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final McpSyncClient client;
  private final RepositoryName repository;
  private final RepodeskProperties properties;
  private final GitHubResultMapper mapper;

  @Override
  @Retryable(
      includes = GitHubServerException.class,
      maxRetries = 2,
      delay = 200,
      multiplier = 2,
      maxDelay = 2000,
      jitter = 100)
  public RepositoryRead read(String path) {
    var result =
        call(
            READ,
            Map.of(
                "owner", repository.owner(),
                "repo", repository.name(),
                "path", path,
                "ref", MAIN,
                "fields", List.of("type", "path", "size")));
    var text = text(result);
    if (Boolean.TRUE.equals(result.isError())) {
      throw text.contains(NOT_FOUND)
          ? PathNotFoundException.of(path, List.of())
          : GitHubClientException.refused(READ, text);
    }
    return result.content().stream()
        .filter(EmbeddedResource.class::isInstance)
        .map(content -> file(path, ((EmbeddedResource) content).resource()))
        .findFirst()
        .orElseGet(() -> folder(path, text));
  }

  @Override
  @Retryable(
      includes = GitHubServerException.class,
      maxRetries = 2,
      delay = 200,
      multiplier = 2,
      maxDelay = 2000,
      jitter = 100)
  public CodeSearch search(String query, int page) {
    var result =
        call(
            SEARCH,
            Map.of(
                "query",
                "repo:" + repository + " " + query,
                "page",
                page,
                "perPage",
                properties.tools().searchPageSize(),
                "fields",
                List.of("path", "repository", "text_matches")));
    var text = text(result);
    if (Boolean.TRUE.equals(result.isError())) {
      throw GitHubClientException.refused(SEARCH, text);
    }
    return mapper.toDomain(parsed(SEARCH, () -> JSON.readValue(text, SearchCodeResult.class)));
  }

  private CallToolResult call(String tool, Map<String, Object> arguments) {
    try {
      return client.callTool(CallToolRequest.builder(tool).arguments(arguments).build());
    } catch (McpError refused) {
      throw GitHubClientException.refused(
          tool, Objects.requireNonNullElse(refused.getMessage(), "no reason given"));
    } catch (RuntimeException failure) {
      if (isUnauthorized(failure)) {
        throw GitHubClientException.refused(tool, "no valid token");
      }
      log.warn("GitHub's MCP server failed tool={}", tool, failure);
      throw GitHubServerException.of(tool, failure);
    }
  }

  private static boolean isUnauthorized(Throwable failure) {
    return Stream.<Throwable>iterate(failure, Objects::nonNull, Throwable::getCause)
        .anyMatch(cause ->
            cause instanceof McpHttpClientTransportAuthorizationException
                || (cause instanceof McpTransportException
                    && String.valueOf(cause.getMessage()).contains(BAD_TOKEN)));
  }

  private RepositoryRead file(String path, ResourceContents resource) {
    var commit = COMMIT.matcher(resource.uri());
    if (!commit.find()) {
      throw GitHubResponseException.unexpected(READ, "no commit");
    }
    var url = url("blob", commit.group(1), path);
    return switch (resource) {
      case TextResourceContents file -> new RepositoryRead.TextFile(path, url, file.text());
      case BlobResourceContents file ->
          new RepositoryRead.BinaryFile(
              path, url, Objects.requireNonNullElse(file.mimeType(), "unknown"));
      default -> throw GitHubResponseException.unexpected(READ, "an unknown kind of content");
    };
  }

  private RepositoryRead folder(String path, String text) {
    if (text.startsWith(SIMILAR)) {
      throw PathNotFoundException.of(path, similarPaths(text));
    }
    var items = parsed(READ, () -> JSON.readValue(text, new TypeReference<List<FolderItem>>() {}));
    return new RepositoryRead.Folder(path, url("tree", "main", path), mapper.toDomain(items));
  }

  private static List<String> similarPaths(String text) {
    var paths = SIMILAR_PATHS.matcher(text);
    return paths.find()
        ? parsed(READ, () -> JSON.readValue(paths.group(1), new TypeReference<List<String>>() {}))
        : List.of();
  }

  private String url(String kind, String ref, String path) {
    return UriComponentsBuilder.fromUriString("https://github.com")
        .pathSegment(repository.owner(), repository.name(), kind, ref)
        .pathSegment(path.isEmpty() ? new String[0] : path.split("/"))
        .encode()
        .toUriString();
  }

  private static String text(CallToolResult result) {
    return result.content().stream()
        .filter(TextContent.class::isInstance)
        .map(content -> ((TextContent) content).text())
        .collect(Collectors.joining("\n"));
  }

  private static <T> T parsed(String tool, Supplier<T> reader) {
    try {
      return reader.get();
    } catch (JacksonException unreadable) {
      throw GitHubResponseException.unexpected(tool, "unreadable JSON");
    }
  }
}
