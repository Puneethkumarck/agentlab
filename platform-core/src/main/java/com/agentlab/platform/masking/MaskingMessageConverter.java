package com.agentlab.platform.masking;

import ch.qos.logback.classic.pattern.MessageConverter;
import ch.qos.logback.classic.spi.ILoggingEvent;

/** The log message with PII and secrets masked (AG-G6). */
public class MaskingMessageConverter extends MessageConverter {

  @Override
  public String convert(ILoggingEvent event) {
    return PiiMasker.mask(super.convert(event));
  }
}
