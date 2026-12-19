package com.agentlab.repodesk.infrastructure.client.github;

import com.agentlab.repodesk.domain.repository.CodeMatch;
import com.agentlab.repodesk.domain.repository.CodeSearch;
import com.agentlab.repodesk.domain.repository.FolderEntry;

import java.util.List;
import java.util.Objects;

import org.jspecify.annotations.Nullable;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper
interface GitHubResultMapper {

  @Mapping(target = "folder", expression = "java(\"dir\".equals(item.type()))")
  @Mapping(target = "size", source = "size", defaultValue = "0L")
  FolderEntry toDomain(FolderItem item);

  List<FolderEntry> toDomain(List<FolderItem> items);

  @Mapping(target = "fragments", source = "textMatches")
  CodeMatch toDomain(SearchCodeResult.Item item);

  default CodeSearch toDomain(SearchCodeResult result) {
    var matches =
        Objects.requireNonNullElse(result.items(), List.<SearchCodeResult.Item>of()).stream()
            .map(this::toDomain)
            .toList();
    return new CodeSearch(Objects.requireNonNullElse(result.totalCount(), matches.size()), matches);
  }

  default List<String> toFragments(@Nullable List<SearchCodeResult.TextMatch> matches) {
    return matches == null
        ? List.of()
        : matches.stream()
            .map(SearchCodeResult.TextMatch::fragment)
            .filter(Objects::nonNull)
            .toList();
  }
}
