package com.agentlab.platform.masking;

import ch.qos.logback.classic.spi.IThrowableProxy;

import org.springframework.boot.logging.logback.ExtendedWhitespaceThrowableProxyConverter;

/** Boot's throwable rendering with PII and secrets masked in messages and causes (AG-G6). */
public class MaskingThrowableConverter extends ExtendedWhitespaceThrowableProxyConverter {

  @Override
  protected String throwableProxyToString(IThrowableProxy proxy) {
    return PiiMasker.mask(super.throwableProxyToString(proxy));
  }
}
