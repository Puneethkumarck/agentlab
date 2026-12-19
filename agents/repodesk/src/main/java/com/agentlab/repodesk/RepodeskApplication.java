package com.agentlab.repodesk;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class RepodeskApplication {

  public static void main(String[] args) {
    SpringApplication.run(RepodeskApplication.class, args);
  }
}
