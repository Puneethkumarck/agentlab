package com.agentlab.regulation.application.controller.mapper;

import static com.agentlab.regulation.test.fixtures.SearchFixtures.result;
import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.api.model.SearchRequest;
import com.agentlab.regulation.api.model.SearchResponse;
import com.agentlab.regulation.api.model.SearchResultResponse;
import com.agentlab.regulation.domain.search.SearchQuery;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class SearchMapperTest {

  private final SearchMapper mapper = Mappers.getMapper(SearchMapper.class);

  @Test
  void shouldSearchEveryActWhenTheRequestNamesNone() {
    // when
    var query = mapper.toQuery(new SearchRequest("stock", null));

    // then
    assertThat(query).isEqualTo(new SearchQuery("stock", List.of(), 20));
  }

  @Test
  void shouldSearchTheActsTheRequestNames() {
    // when
    var query = mapper.toQuery(new SearchRequest("stock", List.of("lamps")));

    // then
    assertThat(query).isEqualTo(new SearchQuery("stock", List.of("lamps"), 20));
  }

  @Test
  void shouldGiveEachResultWithItsAddressAsText() {
    // given
    var expected =
        new SearchResponse(
            List.of(
                new SearchResultResponse(
                    "lamps:1(1)",
                    "The lamps act Art. 1(1)",
                    "Scope",
                    "Text of lamps:1(1)",
                    1,
                    null,
                    "Land of lamps")));

    // when
    var response = mapper.toResponse(List.of(result("lamps:1(1)")));

    // then
    assertThat(response).isEqualTo(expected);
  }
}
