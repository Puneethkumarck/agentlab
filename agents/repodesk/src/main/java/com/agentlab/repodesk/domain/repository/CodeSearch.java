package com.agentlab.repodesk.domain.repository;

import java.util.List;

public record CodeSearch(int total, List<CodeMatch> matches) {

  CodeSearch within(RepositoryName repository) {
    var own = matches.stream().filter(match -> repository.matches(match.repository())).toList();
    return new CodeSearch(total - (matches.size() - own.size()), own);
  }
}
