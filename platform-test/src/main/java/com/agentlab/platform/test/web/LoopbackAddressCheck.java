package com.agentlab.platform.test.web;

import static com.agentlab.platform.test.web.LoopbackAddressEnvironmentPostProcessor.ADDRESS;

import java.net.InetAddress;

import org.springframework.boot.context.event.ApplicationPreparedEvent;
import org.springframework.context.ApplicationListener;

public class LoopbackAddressCheck implements ApplicationListener<ApplicationPreparedEvent> {

  @Override
  public void onApplicationEvent(ApplicationPreparedEvent event) {
    var environment = event.getApplicationContext().getEnvironment();
    var address = environment.getProperty(ADDRESS, InetAddress.class);
    if (address == null || !address.isLoopbackAddress()) {
      throw new IllegalStateException(
          "%s is '%s': an agent that a test starts listens on 127.0.0.1 only, or another program can answer in its place"
              .formatted(ADDRESS, environment.getProperty(ADDRESS)));
    }
  }
}
