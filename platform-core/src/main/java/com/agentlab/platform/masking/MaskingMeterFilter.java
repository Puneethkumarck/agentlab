package com.agentlab.platform.masking;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.config.MeterFilter;

public class MaskingMeterFilter implements MeterFilter {

  @Override
  public Meter.Id map(Meter.Id id) {
    return id.replaceTags(
        id.getTags().stream()
            .map(tag -> Tag.of(tag.getKey(), PiiMasker.mask(tag.getValue())))
            .toList());
  }
}
