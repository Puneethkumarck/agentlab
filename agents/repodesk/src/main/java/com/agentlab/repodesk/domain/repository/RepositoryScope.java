package com.agentlab.repodesk.domain.repository;

import com.agentlab.repodesk.domain.exceptions.InvalidToolArgumentException;
import com.agentlab.repodesk.domain.exceptions.OutsideRepositoryException;

import lombok.RequiredArgsConstructor;

import java.util.Objects;
import java.util.regex.Pattern;

import org.jspecify.annotations.Nullable;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class RepositoryScope {

  private static final Pattern OWN_QUALIFIER =
      Pattern.compile("(?<!\\S)repo:(\\S+)(?!\\S)", Pattern.CASE_INSENSITIVE);
  private static final Pattern SCOPE_QUALIFIER =
      Pattern.compile("(?<![\\w.])(repo|org|user|enterprise)\\s*:", Pattern.CASE_INSENSITIVE);

  private final RepositoryName repository;

  public void requireOwn(@Nullable String owner, @Nullable String repo) {
    var asked =
        Objects.requireNonNullElse(owner, repository.owner())
            + "/"
            + Objects.requireNonNullElse(repo, repository.name());
    if (!repository.matches(asked)) {
      throw OutsideRepositoryException.onlyMainOf(repository);
    }
  }

  public String query(@Nullable String asked) {
    var query =
        OWN_QUALIFIER
            .matcher(Objects.requireNonNullElse(asked, ""))
            .replaceAll(match -> repository.matches(match.group(1)) ? "" : "$0")
            .strip();
    if (SCOPE_QUALIFIER.matcher(query).find()) {
      throw OutsideRepositoryException.onlyMainOf(repository);
    }
    if (query.isBlank()) {
      throw InvalidToolArgumentException.because("The query is empty");
    }
    return query;
  }

  public int page(@Nullable Integer asked) {
    var page = Objects.requireNonNullElse(asked, 1);
    if (page < 1) {
      throw InvalidToolArgumentException.because("The page starts at 1");
    }
    return page;
  }
}
