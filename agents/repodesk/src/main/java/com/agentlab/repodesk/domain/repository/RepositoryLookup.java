package com.agentlab.repodesk.domain.repository;

import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.repodesk.domain.exceptions.OutsideRepositoryException;

import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RepositoryLookup {

  private static final Set<String> MAIN = Set.of("main", "heads/main", "refs/heads/main");
  private static final Set<String> DOTS = Set.of(".", "..");
  private static final Pattern OWN_QUALIFIER =
      Pattern.compile("(?<!\\S)repo:(\\S+)(?!\\S)", Pattern.CASE_INSENSITIVE);
  private static final Pattern SCOPE_QUALIFIER =
      Pattern.compile("(?<![\\w.])(repo|org|user|enterprise)\\s*:", Pattern.CASE_INSENSITIVE);

  private final RepositoryName repository;
  private final RepositoryProvider provider;

  public RepositoryRead read(ReadRequest request) {
    requireOwnRepository(request.owner(), request.repo());
    if (request.sha() != null || (request.ref() != null && !MAIN.contains(request.ref()))) {
      throw OutsideRepositoryException.onlyMainOf(repository);
    }
    return provider.read(cleaned(Objects.requireNonNullElse(request.path(), "")));
  }

  public CodeSearch search(SearchRequest request) {
    requireOwnRepository(request.owner(), request.repo());
    var query = withoutOwnName(Objects.requireNonNullElse(request.query(), ""));
    if (SCOPE_QUALIFIER.matcher(query).find()) {
      throw OutsideRepositoryException.onlyMainOf(repository);
    }
    if (query.isBlank()) {
      throw InvalidToolArgumentException.because("The query is empty");
    }
    var page = Objects.requireNonNullElse(request.page(), 1);
    if (page < 1) {
      throw InvalidToolArgumentException.because("The page starts at 1");
    }
    return provider.search(query, page).within(repository);
  }

  private void requireOwnRepository(@Nullable String owner, @Nullable String repo) {
    var asked =
        Objects.requireNonNullElse(owner, repository.owner())
            + "/"
            + Objects.requireNonNullElse(repo, repository.name());
    if (!repository.matches(asked)) {
      throw OutsideRepositoryException.onlyMainOf(repository);
    }
  }

  private String withoutOwnName(String query) {
    return OWN_QUALIFIER
        .matcher(query)
        .replaceAll(match -> repository.matches(match.group(1)) ? "" : "$0")
        .strip();
  }

  private static String cleaned(String path) {
    if (path.contains("\\")
        || Arrays.stream(path.split("/")).map(String::strip).anyMatch(DOTS::contains)) {
      throw InvalidToolArgumentException.because(
          "The path may not hold '.' or '..' segments or a backslash");
    }
    return path.strip().replaceAll("^/+|/+$", "");
  }
}
