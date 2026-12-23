package com.agentlab.newsdesk;

import com.agentlab.newsdesk.application.label.LabelCommand;
import com.agentlab.platform.slack.SlackAutoConfiguration;

import lombok.extern.slf4j.Slf4j;

import java.util.List;

import org.springframework.boot.WebApplicationType;
import org.springframework.boot.autoconfigure.task.TaskSchedulingAutoConfiguration;
import org.springframework.boot.builder.SpringApplicationBuilder;

@Slf4j
public final class LabelTool {

  private static final String WITHOUT_SLACK_AND_JOBS =
      "--spring.autoconfigure.exclude="
          + SlackAutoConfiguration.class.getName()
          + ","
          + TaskSchedulingAutoConfiguration.class.getName();

  private LabelTool() {}

  public static void main(String[] args) {
    System.exit(run(args) ? 0 : 1);
  }

  static boolean run(String... args) {
    try (var context =
        new SpringApplicationBuilder(NewsdeskApplication.class)
            .web(WebApplicationType.NONE)
            .lazyInitialization(true)
            .run(WITHOUT_SLACK_AND_JOBS)) {
      var result = context.getBean(LabelCommand.class).run(List.of(args));
      result.lines().forEach(log::info);
      return result.succeeded();
    }
  }
}
