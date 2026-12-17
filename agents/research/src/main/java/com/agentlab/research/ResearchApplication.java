package com.agentlab.research;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class ResearchApplication {

  public static void main(String[] args) {
    SpringApplication.run(ResearchApplication.class, args);
  }
}
