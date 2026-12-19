package com.agentlab.teamqa;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TeamqaApplication {

  public static void main(String[] args) {
    SpringApplication.run(TeamqaApplication.class, args);
  }
}
