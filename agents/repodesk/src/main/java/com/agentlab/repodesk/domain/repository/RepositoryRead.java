package com.agentlab.repodesk.domain.repository;

import java.util.List;

public sealed interface RepositoryRead {

  String path();

  String url();

  record TextFile(String path, String url, String text) implements RepositoryRead {}

  record BinaryFile(String path, String url, String mimeType) implements RepositoryRead {}

  record Folder(String path, String url, List<FolderEntry> entries) implements RepositoryRead {}
}
