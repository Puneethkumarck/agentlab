package com.agentlab.regulation;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "spring.ai.anthropic.api-key=")
class StartWithoutAKeyIntegrationTest extends RegulationIntegrationTest {

  @Autowired private ProvisionLookup lookup;

  @Test
  void shouldSearchWithoutAKeyForTheModel() {
    // when
    var results = lookup.search(new SearchQuery("fine", List.of(), 5));

    // then
    assertThat(results).isNotEmpty();
  }
}
