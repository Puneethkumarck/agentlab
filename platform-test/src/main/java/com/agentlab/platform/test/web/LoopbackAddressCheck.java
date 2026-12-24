package com.agentlab.platform.test.web;

import static com.agentlab.platform.test.web.LoopbackAddressEnvironmentPostProcessor.ADDRESS;
import static com.agentlab.platform.test.web.LoopbackAddressEnvironmentPostProcessor.LOOPBACK;

import org.springframework.boot.context.event.ApplicationPreparedEvent;
import org.springframework.context.ApplicationListener;

public class LoopbackAddressCheck implements ApplicationListener<ApplicationPreparedEvent> {

  @Override
  public void onApplicationEvent(ApplicationPreparedEvent event) {
    var address = event.getApplicationContext().getEnvironment().getProperty(ADDRESS);
    if (!LOOPBACK.equals(address)) {
      throw new IllegalStateException(
          "%s is '%s': an agent that a test starts listens on 127.0.0.1 only, or another program can answer in its place"
              .formatted(ADDRESS, address));
    }
  }
}
