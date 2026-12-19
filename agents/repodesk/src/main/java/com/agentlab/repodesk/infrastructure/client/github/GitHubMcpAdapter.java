package com.agentlab.repodesk.infrastructure.client.github;

import com.agentlab.repodesk.application.config.RepodeskProperties;
import com.agentlab.repodesk.domain.exceptions.GitHubClientException;
import com.agentlab.repodesk.domain.exceptions.GitHubResponseException;
import com.agentlab.repodesk.domain.exceptions.PathNotFoundException;
import com.agentlab.repodesk.domain.repository.CodeSearch;
import com.agentlab.repodesk.domain.repository.RepositoryName;
import com.agentlab.repodesk.domain.repository.RepositoryProvider;
import com.agentlab.repodesk.domain.repository.RepositoryRead;

import io.modelcontextprotocol.spec.McpSchema.BlobResourceContents;
import io.modelcontextprotocol.spec.McpSchema.EmbeddedResource;
import io.modelcontextprotocol.spec.McpSchema.ResourceContents;
import io.modelcontextprotocol.spec.McpSchema.TextResourceContents;
import lombok.RequiredArgsConstructor;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

import org.springframework.stereotype.Component;
import org.springframework.web.util.UriComponentsBuilder;

@Component
@RequiredArgsConstructor
public class GitHubMcpAdapter implements RepositoryProvider {

  static final String READ = "get_file_contents";
  static final String SEARCH = "search_code";

  private static final String MAIN = "refs/heads/main";
  private static final String NOT_FOUND = "does not exist in the repository";
  private static final String SIMILAR = "Resolved potential matches";
  private static final Pattern SIMILAR_PATHS = Pattern.compile("matching files: (\\[.*?])");
  private static final Pattern COMMIT = Pattern.compile("/sha/([0-9a-f]{40})/contents/");
  private static final JsonMapper JSON = JsonMapper.builder().build();

  private final GitHubMcpCalls calls;
  private final RepositoryName repository;
  private final RepodeskProperties properties;
  private final GitHubResultMapper mapper;

  @Override
  public RepositoryRead read(String path) {
    var result =
        calls.call(
            READ,
            Map.of(
                "owner", repository.owner(),
                "repo", repository.name(),
                "path", path,
                "ref", MAIN,
                "fields", List.of("type", "path", "size")));
    var text = GitHubMcpCalls.text(result);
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
  public CodeSearch search(String query, int page) {
    var result =
        calls.call(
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
    var text = GitHubMcpCalls.text(result);
    if (Boolean.TRUE.equals(result.isError())) {
      throw GitHubClientException.refused(SEARCH, text);
    }
    return mapper.toDomain(
        GitHubMcpCalls.parsed(SEARCH, () -> JSON.readValue(text, SearchCodeResult.class)));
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
    var items =
        GitHubMcpCalls.parsed(
            READ, () -> JSON.readValue(text, new TypeReference<List<FolderItem>>() {}));
    return new RepositoryRead.Folder(path, url("tree", "main", path), mapper.toDomain(items));
  }

  private static List<String> similarPaths(String text) {
    var paths = SIMILAR_PATHS.matcher(text);
    return paths.find()
        ? GitHubMcpCalls.parsed(
            READ, () -> JSON.readValue(paths.group(1), new TypeReference<List<String>>() {}))
        : List.of();
  }

  private String url(String kind, String ref, String path) {
    return UriComponentsBuilder.fromUriString("https://github.com")
        .pathSegment(repository.owner(), repository.name(), kind, ref)
        .pathSegment(path.isEmpty() ? new String[0] : path.split("/"))
        .encode()
        .toUriString();
  }
}
