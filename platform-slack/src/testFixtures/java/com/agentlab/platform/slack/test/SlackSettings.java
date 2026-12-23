package com.agentlab.platform.slack.test;

import static lombok.AccessLevel.PRIVATE;

import lombok.NoArgsConstructor;

@NoArgsConstructor(access = PRIVATE)
public final class SlackSettings {

  public static String[] of(StandInSlack slack) {
    return of(slack.apiUrl(), StandInSlack.APP_TOKEN, StandInSlack.BOT_TOKEN);
  }

  public static String[] withoutTokens(StandInSlack slack) {
    return of(slack.apiUrl(), "", "");
  }

  private static String[] of(String apiUrl, String appToken, String botToken) {
    return new String[] {
      "application.slack.api-url=" + apiUrl,
      "application.slack.app-token=" + appToken,
      "application.slack.bot-token=" + botToken,
      "application.slack.connect-timeout=2s",
      "application.slack.read-timeout=5s",
      "application.slack.open-timeout=5s",
      "application.slack.check-interval=200ms",
      "application.slack.retry-delay=200ms",
      "application.slack.call-retry-delay=1ms",
      "application.slack.call-retry-max-wait=2s"
    };
  }
}
