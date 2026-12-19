package com.agentlab.repodesk.domain.repository;

public interface RepositoryProvider {

  RepositoryRead read(String path);

  CodeSearch search(String query, int page);
}
