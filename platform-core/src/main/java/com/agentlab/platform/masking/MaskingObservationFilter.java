package com.agentlab.platform.masking;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationFilter;

public class MaskingObservationFilter implements ObservationFilter {

  @Override
  public Observation.Context map(Observation.Context context) {
    for (var keyValue : context.getLowCardinalityKeyValues()) {
      context.addLowCardinalityKeyValue(masked(keyValue));
    }
    for (var keyValue : context.getHighCardinalityKeyValues()) {
      context.addHighCardinalityKeyValue(masked(keyValue));
    }
    return context;
  }

  private static KeyValue masked(KeyValue keyValue) {
    return KeyValue.of(keyValue.getKey(), PiiMasker.mask(keyValue.getValue()));
  }
}
