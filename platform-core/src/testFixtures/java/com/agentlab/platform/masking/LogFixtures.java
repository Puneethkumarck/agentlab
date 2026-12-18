package com.agentlab.platform.masking;

import static lombok.AccessLevel.PRIVATE;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.LoggerContext;
import ch.qos.logback.classic.PatternLayout;
import ch.qos.logback.classic.spi.LoggingEvent;
import lombok.NoArgsConstructor;

import org.jspecify.annotations.Nullable;

@NoArgsConstructor(access = PRIVATE)
public final class LogFixtures {

  public static PatternLayout layout(LoggerContext context, String pattern) {
    var layout = new PatternLayout();
    layout.setContext(context);
    layout.setPattern(pattern);
    layout.start();
    return layout;
  }

  public static LoggingEvent event(
      LoggerContext context, String message, @Nullable Throwable failure, Object... arguments) {
    var logger = context.getLogger("test");
    return new LoggingEvent(
        logger.getClass().getName(), logger, Level.INFO, message, failure, arguments);
  }
}
