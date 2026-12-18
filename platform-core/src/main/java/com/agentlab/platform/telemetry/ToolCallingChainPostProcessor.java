package com.agentlab.platform.telemetry;

import com.agentlab.platform.guard.FencingToolCallingManager;

import io.micrometer.core.instrument.MeterRegistry;

import java.util.List;
import java.util.function.Supplier;

import org.springframework.ai.model.tool.ToolCallingManager;
import org.springframework.beans.factory.config.BeanPostProcessor;

/**
 * Wraps every tool-calling manager as metering(fencing(agent decorators(manager))). One place
 * builds the whole chain, so its nesting does not depend on the order post-processors run in.
 */
public class ToolCallingChainPostProcessor implements BeanPostProcessor {

  private final String agent;
  private final Supplier<MeterRegistry> meters;
  private final Supplier<List<ToolCallingManagerDecorator>> decorators;

  public ToolCallingChainPostProcessor(
      String agent,
      Supplier<MeterRegistry> meters,
      Supplier<List<ToolCallingManagerDecorator>> decorators) {
    this.agent = agent;
    this.meters = meters;
    this.decorators = decorators;
  }

  @Override
  public Object postProcessAfterInitialization(Object bean, String beanName) {
    if (!(bean instanceof ToolCallingManager manager)
        || bean instanceof MeteredToolCallingManager) {
      return bean;
    }
    var decorated = manager;
    for (var decorator : decorators.get()) {
      decorated = decorator.decorate(decorated);
    }
    return new MeteredToolCallingManager(
        new FencingToolCallingManager(decorated), agent, meters.get());
  }
}
