package com.agentlab.regulation;

import static org.assertj.core.api.Assertions.assertThat;

import com.agentlab.regulation.domain.search.ProvisionLookup;
import com.agentlab.regulation.domain.search.SearchQuery;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.availability.ApplicationAvailability;
import org.springframework.boot.availability.ReadinessState;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "spring.ai.anthropic.api-key=")
class StartWithoutAKeyIntegrationTest extends RegulationIntegrationTest {

  @Autowired private ProvisionLookup lookup;
  @Autowired private ApplicationAvailability availability;

  @Test
  void shouldBeReadyWithItsActs() {
    // when
    var acts = lookup.heldActs();

    // then
    assertThat(acts).hasSize(1);
    assertThat(availability.getReadinessState()).isEqualTo(ReadinessState.ACCEPTING_TRAFFIC);
  }

  @Test
  void shouldSearchWithoutAKeyForTheModel() {
    // when
    var results = lookup.search(new SearchQuery("fine", List.of(), 5));

    // then
    assertThat(results).isNotEmpty();
  }
}
