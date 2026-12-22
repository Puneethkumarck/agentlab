package com.agentlab.regulation.application.controller.mapper;

import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResponse;
import com.agentlab.regulation.api.model.SearchResultResponse;
import com.agentlab.regulation.domain.corpus.ProvisionAddress;
import com.agentlab.regulation.domain.search.SearchQuery;
import com.agentlab.regulation.domain.search.SearchResult;

import java.util.List;

import org.mapstruct.Mapper;

@Mapper
public interface SearchMapper {

  default SearchQuery toQuery(SearchRequest request) {
    var acts = request.acts();
    return new SearchQuery(
        request.words(), acts == null ? List.of() : acts, SearchQuery.DEFAULT_LIMIT);
  }

  default SearchResponse toResponse(List<SearchResult> results) {
    return new SearchResponse(results.stream().map(this::toResponse).toList());
  }

  SearchResultResponse toResponse(SearchResult result);

  default String toText(ProvisionAddress address) {
    return address.toString();
  }
}
