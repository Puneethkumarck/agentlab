package com.agentlab.repodesk.domain.repository;

import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.repodesk.domain.exceptions.OutsideRepositoryException;

import lombok.RequiredArgsConstructor;

import java.util.Arrays;
import java.util.Objects;
import java.util.Set;

import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RepositoryLookup {

  private static final Set<String> MAIN = Set.of("main", "heads/main", "refs/heads/main");
  private static final Set<String> DOTS = Set.of(".", "..");

  private final RepositoryName repository;
  private final RepositoryScope scope;
  private final RepositoryProvider provider;

  public RepositoryRead read(ReadRequest request) {
    scope.requireOwn(request.owner(), request.repo());
    if (request.sha() != null || (request.ref() != null && !MAIN.contains(request.ref()))) {
      throw OutsideRepositoryException.onlyMainOf(repository);
    }
    return provider.read(cleaned(Objects.requireNonNullElse(request.path(), "")));
  }

  public CodeSearch search(SearchRequest request) {
    scope.requireOwn(request.owner(), request.repo());
    var query = scope.query(request.query());
    return provider.search(query, scope.page(request.page())).within(repository);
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
