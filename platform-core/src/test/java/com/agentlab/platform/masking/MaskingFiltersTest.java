package com.agentlab.platform.masking;

import static org.assertj.core.api.Assertions.assertThat;

import io.micrometer.common.KeyValue;
import io.micrometer.common.KeyValues;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.Observation;

import java.util.List;

import org.junit.jupiter.api.Test;

class MaskingFiltersTest {

  @Test
  void shouldMaskObservationKeyValues() {
    // given
    var context = new Observation.Context();
    context.addLowCardinalityKeyValue(KeyValue.of("tool", "wiki_search"));
    context.addHighCardinalityKeyValue(KeyValue.of("query", "mail jane@example.com"));

    // when
    var masked = new MaskingObservationFilter().map(context);

    // then
    assertThat(masked.getLowCardinalityKeyValues())
        .containsExactly(KeyValue.of("tool", "wiki_search"));
    assertThat(masked.getHighCardinalityKeyValues())
        .isEqualTo(KeyValues.of(KeyValue.of("query", "mail [EMAIL]")));
  }

  @Test
  void shouldMaskMeterTags() {
    // given
    var registry = new SimpleMeterRegistry();
    registry.config().meterFilter(new MaskingMeterFilter());

    // when
    var counter =
        registry.counter("guard.trips", "rule", "email", "sample", "call +351 21 123 4567");

    // then
    assertThat(counter.getId().getTags())
        .containsExactlyInAnyOrderElementsOf(
            List.of(Tag.of("rule", "email"), Tag.of("sample", "call [PHONE]")));
  }
}
